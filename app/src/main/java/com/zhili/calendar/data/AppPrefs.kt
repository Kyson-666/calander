package com.zhili.calendar.data

import android.content.Context
import android.content.SharedPreferences
import com.zhili.calendar.core.Anniversary
import com.zhili.calendar.core.HolidayPack
import com.zhili.calendar.core.HolidayYear
import com.zhili.calendar.core.Holidays
import org.json.JSONArray
import org.json.JSONObject

/** 全部偏好设置（SharedPreferences），不联网、不上传。 */
class AppPrefs(context: Context) {
    private val app: Context = context.applicationContext
    private val sp: SharedPreferences = app.getSharedPreferences("zhili_prefs", Context.MODE_PRIVATE)

    var theme: String
        get() = sp.getString("theme", "auto") ?: "auto"
        set(v) { sp.edit().putString("theme", v).apply() }

    var senior: Boolean
        get() = sp.getBoolean("senior", false)
        set(v) { sp.edit().putBoolean("senior", v).apply() }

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

    /** 时辰提示音（默认关闭） */
    var soundOn: Boolean
        get() = sp.getBoolean("sound_on", false)
        set(v) { sp.edit().putBoolean("sound_on", v).apply() }

    var customPackJson: String
        get() = sp.getString("custom_pack", "") ?: ""
        set(v) { sp.edit().putString("custom_pack", v).apply() }

    var anniversariesJson: String
        get() = sp.getString("anniversaries", "") ?: ""
        set(v) { sp.edit().putString("anniversaries", v).apply() }

    // ---------- 节假日数据包 ----------

    /** 已导入的自定义数据包；无或损坏时返回 null */
    fun customPack(): HolidayPack? {
        val raw = customPackJson
        if (raw.isBlank()) return null
        return try { Holidays.parsePack(raw) } catch (e: Exception) { null }
    }

    /** 生效的节假日数据：内置 2026 / 2027 + 自定义数据包（同年份覆盖内置） */
    fun holidayYears(): Map<Int, HolidayYear> {
        val out = java.util.TreeMap<Int, HolidayYear>()
        out.putAll(Holidays.BUILTIN)
        customPack()?.let { out.putAll(it.years) }
        return out
    }

    fun packVersion(): String {
        val c = customPack()
        return if (c != null) "${Holidays.BUILTIN_VERSION} + ${c.version}" else Holidays.BUILTIN_VERSION
    }

    fun saveCustomPack(json: String) { customPackJson = json }

    fun clearCustomPack() { customPackJson = "" }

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
                    remind = o.optBoolean("remind", true)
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
            arr.put(o)
        }
        anniversariesJson = arr.toString()
    }
}