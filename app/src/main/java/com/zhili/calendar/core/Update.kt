package com.zhili.calendar.core

import org.json.JSONObject

/** GitHub Release 中解析出的版本更新信息。 */
data class UpdateInfo(
    val version: String,
    val tag: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val apkSize: Long,
    val digest: String,
    val releaseUrl: String,
    val publishedAt: String
)

/** 版本更新检测的纯逻辑（可独立 JVM 测试）：版本比较、GitHub Release JSON 解析、文件大小格式化。 */
object Update {
    const val REPO = "Kyson-666/calander"
    const val API_LATEST = "https://api.github.com/repos/$REPO/releases/latest"
    const val RELEASES_LATEST = "https://github.com/$REPO/releases/latest"
    const val RELEASES_PAGE = "https://github.com/$REPO/releases"

    /** 去掉前缀 v / V，并截取形如 1.3.2 的数字版本段；无法识别时返回空串。 */
    fun normalizeVersion(raw: String): String {
        val s = raw.trim().removePrefix("v").removePrefix("V").trim()
        val m = Regex("^\\d+(\\.\\d+)*").find(s) ?: return ""
        return m.value
    }

    /** 比较两个版本号：a 比 b 新返回正数，相同返回 0，更旧返回负数。缺失段按 0 处理。 */
    fun compareVersions(a: String, b: String): Int {
        val pa = normalizeVersion(a).split('.').map { it.toIntOrNull() ?: 0 }
        val pb = normalizeVersion(b).split('.').map { it.toIntOrNull() ?: 0 }
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    fun isNewer(latest: String, current: String): Boolean {
        val l = normalizeVersion(latest)
        val c = normalizeVersion(current)
        if (l.isEmpty()) return false
        if (c.isEmpty()) return true
        return compareVersions(l, c) > 0
    }

    /** 从 GitHub 发布页跳转后的 URL（.../releases/tag/v1.4.0）中提取 tag。 */
    fun tagFromReleaseUrl(url: String): String {
        val m = Regex("/releases/tag/([^/?#]+)").find(url) ?: return ""
        return m.groupValues[1].trim()
    }

    /**
     * 解析 GitHub Releases API 的 latest 响应。
     * 不是更新版本、草稿 / 预发布或 JSON 非法时返回 null。
     */
    fun parseRelease(json: String, currentVersion: String, repo: String = REPO): UpdateInfo? {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            return null
        }
        if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) return null
        val tag = root.optString("tag_name").trim()
        if (tag.isEmpty()) return null
        val version = normalizeVersion(tag)
        if (version.isEmpty() || !isNewer(version, currentVersion)) return null

        var apkUrl = ""
        var apkSize = 0L
        var digest = ""
        val assets = root.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val name = a.optString("name")
                val url = a.optString("browser_download_url")
                if (url.isBlank()) continue
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = url
                    apkSize = a.optLong("size", 0L)
                    digest = a.optString("digest", "")
                    break
                }
            }
        }
        if (apkUrl.isBlank()) {
            // 发布界面只上传了 zhili-vX.apk 这一种命名；缺失 assets 字段时按约定规则回退
            apkUrl = "https://github.com/$repo/releases/download/$tag/zhili-$tag.apk"
        }
        val page = root.optString("html_url").ifBlank { "https://github.com/$repo/releases/tag/$tag" }
        val title = root.optString("name").trim().ifBlank { "v$version" }
        return UpdateInfo(
            version = version,
            tag = tag,
            title = title,
            notes = root.optString("body").trim(),
            apkUrl = apkUrl,
            apkSize = apkSize,
            digest = digest.trim(),
            releaseUrl = page,
            publishedAt = root.optString("published_at").trim()
        )
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "大小未知"
        val mb = bytes / 1048576.0
        return if (mb >= 1.0) String.format("%.1f MB", mb) else "${(bytes + 1023) / 1024} KB"
    }

    /** 将发布说明整理成适合在手机窄屏上展示的纯文本：统一换行、去掉 Markdown 标题符号。 */
    fun cleanNotes(raw: String): String {
        val lines = raw.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val out = ArrayList<String>()
        for (line in lines) {
            val t = line.trimEnd()
            val cleaned = t.trimStart().removePrefix("### ").removePrefix("## ").removePrefix("# ")
            out.add(cleaned.trim())
        }
        return out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }
}