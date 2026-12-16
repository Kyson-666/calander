package com.zhili.calendar.data

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.zhili.calendar.core.HolidayPack
import com.zhili.calendar.core.HolidaySync
import com.zhili.calendar.core.HolidayYear
import com.zhili.calendar.core.Holidays
import com.zhili.calendar.remind.Reminders
import com.zhili.calendar.widget.WidgetUpdater
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * 法定节假日自动更新。
 *
 * 数据来源：社区开放的年度节假日数据 holiday-cn（依据国务院办公厅公开通知整理），
 * 每个年份一个 JSON，应用只读取公开数据，不上传任何个人信息。
 * 应用启动时静默检查一次，后台通过 JobScheduler 周期性检查当前年与下一年，
 * 新一年安排发布后自动写入本地并刷新日历、假日页、提醒与小组件。
 */
object HolidayUpdater {
    const val JOB_ID = 7301
    const val SYNC_INTERVAL_HOURS = 12L
    private const val MAX_BYTES = 512 * 1024
    private const val CONNECT_TIMEOUT_MS = 7000
    private const val READ_TIMEOUT_MS = 8000

    data class SyncResult(
        val ok: Boolean,
        val changed: Boolean,
        val message: String,
        val updatedYears: List<Int>,
        val pendingYears: List<Int>
    )

    private data class YearFetch(
        val year: HolidayYear? = null,
        val reachable: Boolean = false,
        val pending: Boolean = false,
        val error: String = ""
    )

    private class HttpStatusException(val code: Int) : IOException("HTTP $code")

    private fun download(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ZhiLiCalendar/1.3 (Android)")
        }
        try {
            val code = conn.responseCode
            if (code != 200) throw HttpStatusException(code)
            val bytes = conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MAX_BYTES) throw IOException("响应内容过大")
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8)
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchYear(year: Int): YearFetch {
        var reachable = false
        var lastError = ""
        for (url in HolidaySync.urlsFor(year)) {
            try {
                val text = download(url)
                reachable = true
                return YearFetch(year = HolidaySync.parseYear(text, year), reachable = true)
            } catch (e: HttpStatusException) {
                reachable = true
                if (e.code == 404) return YearFetch(reachable = true, pending = true)
                lastError = "HTTP ${e.code}"
            } catch (e: IllegalArgumentException) {
                reachable = true
                lastError = e.message ?: "数据格式错误"
            } catch (e: Exception) {
                lastError = e.message ?: "网络错误"
            }
        }
        return YearFetch(reachable = reachable, error = lastError)
    }

    /**
     * 同步节假日数据（阻塞调用，请放在 IO 线程）。
     * @param force false 时距上次成功同步不足 [SYNC_INTERVAL_HOURS] 小时则直接跳过。
     */
    fun syncBlocking(context: Context, force: Boolean = false): SyncResult {
        val app = context.applicationContext
        val prefs = AppPrefs(app)
        val nowMs = System.currentTimeMillis()
        if (!force && prefs.lastSyncAt > 0 && nowMs - prefs.lastSyncAt < SYNC_INTERVAL_HOURS * 3600_000L) {
            return SyncResult(true, false, prefs.lastSyncMsg.ifBlank { "已是最新" }, emptyList(), emptyList())
        }

        val thisYear = LocalDate.now().year
        val targets = listOf(thisYear, thisYear + 1)
        val fetched = LinkedHashMap<Int, HolidayYear>()
        val pending = ArrayList<Int>()
        val errors = ArrayList<String>()
        var anyReachable = false

        for (y in targets) {
            val r = fetchYear(y)
            if (r.reachable) anyReachable = true
            when {
                r.year != null -> fetched[y] = r.year
                r.pending -> pending.add(y)
                r.error.isNotEmpty() -> errors.add("$y 年：${r.error}")
            }
        }

        if (!anyReachable) {
            val msg = "网络不可用，继续使用本地数据"
            prefs.lastSyncStatus = "fail"
            prefs.lastSyncMsg = msg
            return SyncResult(false, false, msg, emptyList(), pending)
        }

        val existingAuto = prefs.autoPack()
        val autoYears = LinkedHashMap<Int, HolidayYear>()
        existingAuto?.years?.let { autoYears.putAll(it) }

        // 以当前生效数据（内置 + 自动 + 手动）作为对比基准之一；手动数据包优先，不被自动更新覆盖
        val currentEffective = prefs.holidayYears()
        val manualYears = prefs.customPack()?.years?.keys ?: emptySet()
        val updated = ArrayList<Int>()
        var autoChanged = false
        val sortedFetched = fetched.entries.sortedBy { it.key }
        for ((y, hy) in sortedFetched) {
            val builtin = Holidays.BUILTIN[y]
            if (builtin != null && builtin.items == hy.items) {
                // 与内置数据一致：沿用内置的完整文号信息，不写入自动包
                if (autoYears.remove(y) != null) autoChanged = true
                continue
            }
            val prevAuto = autoYears[y]
            if (prevAuto == null || prevAuto.items != hy.items) {
                autoYears[y] = hy
                autoChanged = true
            }
            if (y !in manualYears) {
                val before = currentEffective[y]
                if (before == null || before.items != hy.items) updated.add(y)
            }
        }

        if (autoChanged) {
            prefs.autoPackJson = if (autoYears.isEmpty()) "" else Holidays.packToJson(HolidayPack("自动同步", autoYears))
        }

        prefs.lastSyncAt = nowMs
        prefs.lastSyncStatus = if (errors.isEmpty()) "ok" else "partial"
        val fetchedDesc = fetched.keys.sorted().joinToString("、") { "$it 年" }
        val msg = when {
            updated.isNotEmpty() -> buildString {
                append("已更新 ${updated.joinToString("、") { "$it 年" }}")
                if (pending.isNotEmpty()) append("（${pending.joinToString("、")} 年安排尚未发布）")
                if (errors.isNotEmpty()) append("；部分失败：${errors.joinToString("；")}")
            }
            errors.isNotEmpty() -> "部分更新失败：${errors.joinToString("；")}"
            pending.isNotEmpty() -> "已是最新（${fetchedDesc}）；${pending.joinToString("、")} 年安排尚未发布"
            else -> "已是最新（$fetchedDesc）"
        }
        prefs.lastSyncMsg = msg

        val effectiveChanged = updated.isNotEmpty()
        if (effectiveChanged) {
            Reminders.reschedule(app)
            WidgetUpdater.updateAll(app)
        }
        return SyncResult(true, effectiveChanged, msg, updated, pending)
    }

    /** 注册后台周期性检查（约每 12 小时一次，需联网；重复调用会刷新已有任务） */
    fun schedulePeriodic(context: Context) {
        try {
            val app = context.applicationContext
            val js = app.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val job = JobInfo.Builder(JOB_ID, ComponentName(app, HolidaySyncJobService::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(TimeUnit.HOURS.toMillis(SYNC_INTERVAL_HOURS))
                .setPersisted(true)
                .build()
            js.schedule(job)
        } catch (e: Exception) {
            // 部分定制系统可能限制 JobScheduler，前台启动时的同步仍然有效
        }
    }
}

class HolidaySyncJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        val app = applicationContext
        Thread {
            var retry = false
            try {
                val r = HolidayUpdater.syncBlocking(app, force = true)
                retry = !r.ok
            } catch (e: Exception) {
                retry = true
            }
            jobFinished(params, retry)
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}