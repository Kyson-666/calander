package com.zhili.calendar.data

import android.content.Context
import android.content.SharedPreferences
import com.zhili.calendar.core.Anniversary
import com.zhili.calendar.core.Digest
import com.zhili.calendar.core.SeniorLevel
import com.zhili.calendar.core.HolidayPack
import com.zhili.calendar.core.HolidayYear
import com.zhili.calendar.core.Holidays
import org.json.JSONArray
import org.json.JSONObject

/** 全部偏好设置（SharedPreferences）：仅保存在本机，不上传服务器。 */
class AppPrefs(context: Context) {
    private val app: Context = context.applicationContext
    private val sp: SharedPreferences = app.getSharedPreferences("zhili_prefs", Context.MODE_PRIVATE)

    var theme: String
        get() = sp.getString("theme", "auto") ?: "auto"
        set(v) { sp.edit().putString("theme", v).apply() }

    /** 旧版布尔长辈偏好（保留读写兼容既有测试与旧数据）；新逻辑以 [seniorLevelCode] 为准。 */
    var senior: Boolean
        get() = sp.getBoolean("senior", false)
        set(v) { sp.edit().putBoolean("senior", v).apply() }

    /**
     * 长辈模式三档偏好（键 "senior_level"，存 SeniorLevel.code）。
     * 读取时若新键缺失，用 [SeniorLevel.migrate] 从旧 `senior` 布尔迁移：true→大字，false/未设置→标准。
     * 写入时同步回写旧布尔键（大字=true，其余=false），保证旧版本读取一致。
     */
    var seniorLevelCode: String
        get() {
            val raw = sp.getString("senior_level", null)
            if (!raw.isNullOrBlank()) return SeniorLevel.fromCode(raw).code
            return SeniorLevel.migrate(sp.getBoolean("senior", false)).code
        }
        set(v) {
            val level = SeniorLevel.fromCode(v)
            sp.edit()
                .putString("senior_level", level.code)
                .putBoolean("senior", level == SeniorLevel.LARGE)
                .apply()
        }

    /** 1 = 周一为一周开始（默认），0 = 周日 */
    var weekStart: Int
        get() = sp.getInt("week_start", 1)
        set(v) { sp.edit().putInt("week_start", v).apply() }

    var showLunar: Boolean
        get() = sp.getBoolean("show_lunar", true)
        set(v) { sp.edit().putBoolean("show_lunar", v).apply() }

    var showTerm: Boolean
        get() = sp.getBoolean("show_term", true)
        set(v) { sp.edit().putBoolean("show_term", v).apply() }

    var showBadge: Boolean
        get() = sp.getBoolean("show_badge", true)
        set(v) { sp.edit().putBoolean("show_badge", v).apply() }

    var showSeconds: Boolean
        get() = sp.getBoolean("show_seconds", true)
        set(v) { sp.edit().putBoolean("show_seconds", v).apply() }

    var showTips: Boolean
        get() = sp.getBoolean("show_tips", true)
        set(v) { sp.edit().putBoolean("show_tips", v).apply() }

    var remindersOn: Boolean
        get() = sp.getBoolean("reminders_on", false)
        set(v) { sp.edit().putBoolean("reminders_on", v).apply() }

    var remindWork: Boolean
        get() = sp.getBoolean("remind_work", true)
        set(v) { sp.edit().putBoolean("remind_work", v).apply() }

    var remindTerm: Boolean
        get() = sp.getBoolean("remind_term", true)
        set(v) { sp.edit().putBoolean("remind_term", v).apply() }

    var remindAnniversary: Boolean
        get() = sp.getBoolean("remind_anniv", true)
        set(v) { sp.edit().putBoolean("remind_anniv", v).apply() }

    /** 每日宜忌早报（每天 08:00 本地通知，默认关闭）；偏好键独立于既有提醒键。 */
    var digestOn: Boolean
        get() = sp.getBoolean(Digest.PREF_ON, Digest.DEFAULT_ON)
        set(v) { sp.edit().putBoolean(Digest.PREF_ON, v).apply() }

    /** 时辰提示音（默认关闭） */
    var soundOn: Boolean
        get() = sp.getBoolean("sound_on", false)
        set(v) { sp.edit().putBoolean("sound_on", v).apply() }

    var customPackJson: String
        get() = sp.getString("custom_pack", "") ?: ""
        set(v) { sp.edit().putString("custom_pack", v).apply() }

    // ---------- 节假日自动更新状态 ----------

    /** 自动更新下载并合并后的年度数据包 */
    var autoPackJson: String
        get() = sp.getString("auto_pack", "") ?: ""
        set(v) { sp.edit().putString("auto_pack", v).apply() }

    /** 上次成功同步的时间戳（毫秒），0 表示尚未同步 */
    var lastSyncAt: Long
        get() = sp.getLong("last_sync_at", 0L)
        set(v) { sp.edit().putLong("last_sync_at", v).apply() }

    /** 上次同步结果：ok / fail / 空 */
    var lastSyncStatus: String
        get() = sp.getString("last_sync_status", "") ?: ""
        set(v) { sp.edit().putString("last_sync_status", v).apply() }

    /** 上次同步的结果说明（用于界面展示） */
    var lastSyncMsg: String
        get() = sp.getString("last_sync_msg", "") ?: ""
        set(v) { sp.edit().putString("last_sync_msg", v).apply() }

    // ---------- 版本更新检测状态 ----------

    /** 上次成功检查版本更新的时间戳（毫秒），0 表示尚未检查 */
    var lastUpdateCheckAt: Long
        get() = sp.getLong("last_update_check_at", 0L)
        set(v) { sp.edit().putLong("last_update_check_at", v).apply() }

    /** 上次更新检查结果：ok（发现新版本）/ none（已是最新）/ fail / 空 */
    var updateCheckStatus: String
        get() = sp.getString("update_check_status", "") ?: ""
        set(v) { sp.edit().putString("update_check_status", v).apply() }

    /** 上次更新检查的结果说明（用于界面展示） */
    var updateCheckMsg: String
        get() = sp.getString("update_check_msg", "") ?: ""
        set(v) { sp.edit().putString("update_check_msg", v).apply() }

    /** 上次提示过的版本号，避免同一版本每次打开应用都弹窗 */
    var lastPromptedUpdateVersion: String
        get() = sp.getString("last_prompted_update_version", "") ?: ""
        set(v) { sp.edit().putString("last_prompted_update_version", v).apply() }

    var anniversariesJson: String
        get() = sp.getString("anniversaries", "") ?: ""
        set(v) { sp.edit().putString("anniversaries", v).apply() }

    /**
     * 桌面组件固定展示的纪念日 id；空串 / null 表示自动选择最近即将到来的纪念日。
     * 对应 core/Anniversaries.kt 的 selectForWidget(list, pinnedAnnivId, from)。
     */
    var pinnedAnnivId: String
        get() = sp.getString("pinned_anniv", "") ?: ""
        set(v) { sp.edit().putString("pinned_anniv", v).apply() }

    // ---------- 节假日数据包 ----------

    /** 已导入的手动数据包；无或损坏时返回 null */
    fun customPack(): HolidayPack? {
        val raw = customPackJson
        if (raw.isBlank()) return null
        return try { Holidays.parsePack(raw) } catch (e: Exception) { null }
    }

    /** 自动更新写入的数据包；无或损坏时返回 null */
    fun autoPack(): HolidayPack? {
        val raw = autoPackJson
        if (raw.isBlank()) return null
        return try { Holidays.parsePack(raw) } catch (e: Exception) { null }
    }

    /** 生效的节假日数据：内置 2026 / 2027 → 自动更新 → 手动数据包（后者覆盖前者） */
    fun holidayYears(): Map<Int, HolidayYear> {
        val out = java.util.TreeMap<Int, HolidayYear>()
        out.putAll(Holidays.BUILTIN)
        autoPack()?.let { out.putAll(it.years) }
        customPack()?.let { out.putAll(it.years) }
        return out
    }

    fun packVersion(): String {
        val parts = ArrayList<String>()
        parts.add(Holidays.BUILTIN_VERSION)
        autoPack()?.let { parts.add("自动 ${it.years.keys.sorted().joinToString("、")}") }
        customPack()?.let { parts.add(it.version) }
        return parts.joinToString(" + ")
    }

    fun saveCustomPack(json: String) { customPackJson = json }

    fun clearCustomPack() { customPackJson = "" }

    fun clearAutoPack() { autoPackJson = "" }

    // ---------- 农历生日与纪念日 ----------

    fun loadAnniversaries(): List<Anniversary> {
        val raw = anniversariesJson
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Anniversary(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    kind = o.optString("kind", "solar"),
                    month = o.optInt("month", 1),
                    day = o.optInt("day", 1),
                    year = if (o.has("year") && !o.isNull("year")) o.optInt("year") else null,
                    leap = o.optBoolean("leap", false),
                    remind = o.optBoolean("remind", true),
                    onWidget = o.optBoolean("onWidget", false)
                )
            }
        } catch (e: Exception) { emptyList() }
    }

    fun saveAnniversaries(list: List<Anniversary>) {
        val arr = JSONArray()
        for (a in list) {
            val o = JSONObject()
            o.put("id", a.id)
            o.put("title", a.title)
            o.put("kind", a.kind)
            o.put("month", a.month)
            o.put("day", a.day)
            if (a.year != null) o.put("year", a.year)
            o.put("leap", a.leap)
            o.put("remind", a.remind)
            o.put("onWidget", a.onWidget)
            arr.put(o)
        }
        anniversariesJson = arr.toString()
    }
}