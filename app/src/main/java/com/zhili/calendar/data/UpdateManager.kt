package com.zhili.calendar.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.zhili.calendar.core.Update
import com.zhili.calendar.core.UpdateInfo
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * 版本更新检测与 APK 下载（非热更新）。
 *
 * 检测 GitHub Release 最新版本：优先请求公开 API，失败时回退到 releases/latest 页面跳转提取 tag。
 * 只在发现新版本时提示用户，由用户确认后下载完整 APK 并交给系统安装器安装。
 */
object UpdateManager {
    const val CHECK_INTERVAL_HOURS = 12L
    private const val CONNECT_TIMEOUT_MS = 8000
    private const val READ_TIMEOUT_MS = 12000
    private const val MAX_JSON_BYTES = 512 * 1024
    private const val MAX_APK_BYTES = 120L * 1024 * 1024
    private const val USER_AGENT = "ZhiLiCalendar (Android)"

    data class CheckResult(
        val ok: Boolean,
        val info: UpdateInfo?,
        val message: String,
        val checkedAtMs: Long
    )

    private class HttpStatusException(val code: Int) : IOException("HTTP $code")

    private fun readText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = conn.responseCode
            if (code != 200) throw HttpStatusException(code)
            val bytes = conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MAX_JSON_BYTES) throw IOException("响应内容过大")
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8)
        } finally {
            conn.disconnect()
        }
    }

    /** 兜底：GitHub 被限流或 API 不可用时，从 releases/latest 的跳转地址读取最新 tag */
    private fun resolveLatestTagByRedirect(): Pair<String, String>? {
        val conn = (URL(Update.RELEASES_LATEST).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = conn.responseCode
            val finalUrl = conn.url.toString()
            val tag = Update.tagFromReleaseUrl(finalUrl)
            if (code == 200 && tag.isNotEmpty()) return tag to finalUrl
            return null
        } catch (e: Exception) {
            return null
        } finally {
            conn.disconnect()
        }
    }

    /**
     * 检查更新（阻塞调用，请放在 IO 线程）。
     * force=false 时距上次成功检查不足 [CHECK_INTERVAL_HOURS] 小时直接跳过网络请求。
     */
    fun checkBlocking(context: Context, currentVersion: String, force: Boolean = false): CheckResult {
        val app = context.applicationContext
        val prefs = AppPrefs(app)
        val now = System.currentTimeMillis()
        if (!force && prefs.lastUpdateCheckAt > 0 && now - prefs.lastUpdateCheckAt < CHECK_INTERVAL_HOURS * 3600_000L) {
            return CheckResult(true, null, prefs.updateCheckMsg.ifBlank { "已是最新版本" }, prefs.lastUpdateCheckAt)
        }

        var apiError = ""
        try {
            val json = readText(Update.API_LATEST)
            val info = Update.parseRelease(json, currentVersion)
            val checkedAt = System.currentTimeMillis()
            prefs.lastUpdateCheckAt = checkedAt
            if (info != null) {
                prefs.updateCheckStatus = "ok"
                prefs.updateCheckMsg = "发现新版本 ${info.version}"
                return CheckResult(true, info, "发现新版本 ${info.version}", checkedAt)
            } else {
                prefs.updateCheckStatus = "none"
                prefs.updateCheckMsg = "已是最新版本"
                return CheckResult(true, null, "已是最新版本", checkedAt)
            }
        } catch (e: Exception) {
            apiError = e.message ?: "网络错误"
        }

        // 回退：releases/latest 页面跳转
        try {
            val resolved = resolveLatestTagByRedirect()
            if (resolved != null) {
                val (tag, page) = resolved
                val version = Update.normalizeVersion(tag)
                val checkedAt = System.currentTimeMillis()
                if (version.isNotEmpty() && Update.isNewer(version, currentVersion)) {
                    val info = UpdateInfo(
                        version = version,
                        tag = tag,
                        title = "v$version",
                        notes = "",
                        apkUrl = "https://github.com/${Update.REPO}/releases/download/$tag/zhili-$tag.apk",
                        apkSize = 0L,
                        digest = "",
                        releaseUrl = page,
                        publishedAt = ""
                    )
                    prefs.lastUpdateCheckAt = checkedAt
                    prefs.updateCheckStatus = "ok"
                    prefs.updateCheckMsg = "发现新版本 $version"
                    return CheckResult(true, info, "发现新版本 $version", checkedAt)
                }
                prefs.lastUpdateCheckAt = checkedAt
                prefs.updateCheckStatus = "none"
                prefs.updateCheckMsg = "已是最新版本"
                return CheckResult(true, null, "已是最新版本", checkedAt)
            }
        } catch (_: Exception) {
        }

        val failMsg = "检查失败：网络不可用（$apiError）"
        prefs.updateCheckStatus = "fail"
        prefs.updateCheckMsg = failMsg
        // 失败不写入 lastUpdateCheckAt，下次启动会重试
        return CheckResult(false, null, failMsg, prefs.lastUpdateCheckAt)
    }

    private fun openWithRedirects(url: String): HttpURLConnection {
        var current = URL(url)
        var redirects = 0
        while (true) {
            val conn = (current.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = false
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "*/*")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank() || redirects >= 6) throw IOException("下载地址重定向异常")
                current = URL(current, loc)
                redirects++
                continue
            }
            if (code != 200) {
                conn.disconnect()
                throw HttpStatusException(code)
            }
            return conn
        }
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16384)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** 校验 ZIP / APK 文件头：前两字节必须是 "PK"（0x50 0x4B），且文件不小于 1 KB。 */
    internal fun hasValidApkHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 1024) return false
        return try {
            val header = ByteArray(2)
            val n = file.inputStream().use { it.read(header) }
            n == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 下载新版本 APK 到应用私有目录 updates/（阻塞调用，请放在 IO 线程）。
     * @param onProgress 下载进度 0f..1f
     */
    fun downloadApk(context: Context, info: UpdateInfo, onProgress: (Float) -> Unit): File {
        val app = context.applicationContext
        val dir = File(app.filesDir, "updates").apply { mkdirs() }
        val file = File(dir, "zhili-${info.version}.apk")
        // 已下载完整则直接复用
        if (
            file.exists() && file.length() > 0 &&
            (info.apkSize <= 0 || file.length() == info.apkSize) &&
            hasValidApkHeader(file)
        ) {
            if (info.digest.startsWith("sha256:", ignoreCase = true)) {
                val expect = info.digest.substringAfter(":").trim().lowercase()
                if (sha256(file) == expect) {
                    onProgress(1f)
                    return file
                }
                file.delete()
            } else {
                onProgress(1f)
                return file
            }
        }
        val temp = File(dir, file.name + ".part")
        temp.delete()
        val conn = openWithRedirects(info.apkUrl)
        try {
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.apkSize
            var done = 0L
            var lastNotify = 0f
            conn.inputStream.use { input ->
                FileOutputStream(temp).use { out ->
                    val buf = ByteArray(16384)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        done += n
                        if (done > MAX_APK_BYTES) throw IOException("安装包超过大小限制")
                        out.write(buf, 0, n)
                        if (total > 0) {
                            val p = (done.toFloat() / total).coerceIn(0f, 0.99f)
                            if (p - lastNotify >= 0.01f || done == total) {
                                lastNotify = p
                                onProgress(p)
                            }
                        }
                    }
                }
            }
            if (info.apkSize > 0 && done != info.apkSize) throw IOException("下载文件大小不一致")
            if (info.digest.startsWith("sha256:", ignoreCase = true)) {
                val expect = info.digest.substringAfter(":").trim().lowercase()
                if (sha256(temp) != expect) throw IOException("安装包校验失败，请重试")
            }
            // 校验 ZIP / APK 文件头（前两字节 PK）
            if (!hasValidApkHeader(temp)) throw IOException("下载的文件不是有效的 APK")
            if (file.exists()) file.delete()
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
            onProgress(1f)
            return file
        } catch (e: Exception) {
            temp.delete()
            throw e
        } finally {
            conn.disconnect()
        }
    }

    /** 是否已允许「安装未知应用」 */
    fun canInstall(context: Context): Boolean =
        try { context.packageManager.canRequestPackageInstalls() } catch (e: Exception) { false }

    /** 打开系统的「安装未知应用」授权页（针对本应用） */
    fun openInstallPermission(context: Context) {
        val app = context.applicationContext
        try {
            app.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            try {
                app.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
            }
        }
    }

    /** 调起系统安装器安装已下载的 APK；需要已授予安装未知应用权限 */
    fun installApk(context: Context, file: File): Boolean {
        val app = context.applicationContext
        return try {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.clipData = ClipData.newRawUri("apk", uri)
            app.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }
}