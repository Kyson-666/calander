package com.zhili.calendar.core

import org.json.JSONObject

/**
 * 将开放的年度节假日数据（holiday-cn JSON）转换为本应用的 HolidayYear。
 *
 * 源格式：
 * { "year": 2026, "papers": ["https://..."], "days": [
 *     { "name": "元旦", "date": "2026-01-01", "isOffDay": true }, ... ] }
 * 其中 isOffDay=true 为放假日期，false 为调休上班日期。
 */
object HolidaySync {
    const val SOURCE_NAME = "holiday-cn"
    const val SOURCE_URL = "https://github.com/NateScarlet/holiday-cn"
    const val SOURCE_DOC = "国务院办公厅放假安排"

    /** 按顺序尝试的镜像地址（优先国内可访问的 CDN，再回退到 GitHub 原始文件） */
    fun urlsFor(year: Int): List<String> = listOf(
        "https://cdn.jsdelivr.net/gh/NateScarlet/holiday-cn@master/$year.json",
        "https://raw.githubusercontent.com/NateScarlet/holiday-cn/master/$year.json",
        "https://fastly.jsdelivr.net/gh/NateScarlet/holiday-cn@master/$year.json"
    )

    private data class Entry(val name: String, val date: String, val off: Boolean)

    /** 解析并转换；格式非法时抛出 IllegalArgumentException（中文原因） */
    fun parseYear(json: String, expectYear: Int? = null): HolidayYear {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("不是有效的节假日 JSON")
        }
        val year = root.optInt("year", 0)
        if (year < 2000 || year > 2100) throw IllegalArgumentException("年份超出范围：$year")
        if (expectYear != null && year != expectYear) throw IllegalArgumentException("年份不匹配：期望 $expectYear，实际 $year")
        val days = root.optJSONArray("days") ?: throw IllegalArgumentException("缺少 days 字段")
        if (days.length() == 0) throw IllegalArgumentException("$year 年没有节假日数据")

        val entries = ArrayList<Entry>()
        val seen = HashSet<String>()
        for (i in 0 until days.length()) {
            val o = try {
                days.getJSONObject(i)
            } catch (e: Exception) {
                throw IllegalArgumentException("第 ${i + 1} 项格式错误")
            }
            val name = o.optString("name", "").trim()
            val date = o.optString("date", "").trim()
            if (name.isEmpty()) throw IllegalArgumentException("第 ${i + 1} 项缺少 name")
            val d = try {
                Dates.parse(date)
            } catch (e: Exception) {
                throw IllegalArgumentException("$name 的日期非法：$date")
            }
            if (d.year != year) throw IllegalArgumentException("$name 的日期不属于 $year 年：$date")
            if (!o.has("isOffDay")) throw IllegalArgumentException("$name 缺少 isOffDay 字段")
            val off = o.optBoolean("isOffDay", true)
            if (seen.add("$name|$date")) entries.add(Entry(name, date, off))
        }

        val byName = LinkedHashMap<String, MutableList<Entry>>()
        for (e in entries) byName.getOrPut(e.name) { ArrayList() }.add(e)

        val items = ArrayList<HolidayItem>()
        for ((name, list) in byName) {
            val rest = list.filter { it.off }.map { it.date }.distinct().sorted()
            if (rest.isEmpty()) continue
            val work = list.filter { !it.off }.map { it.date }.distinct().sorted()
            // 连续放假日期合并为一段
            val spans = ArrayList<Pair<String, String>>()
            var start = rest[0]
            var prev = rest[0]
            for (k in rest.drop(1)) {
                if (Dates.diffDays(prev, k) == 1L) {
                    prev = k
                } else {
                    spans.add(start to prev)
                    start = k
                    prev = k
                }
            }
            spans.add(start to prev)
            spans.forEachIndexed { idx, (st, en) ->
                val daysCount = Dates.diffDays(st, en).toInt() + 1
                items.add(HolidayItem(name, st, en, daysCount, if (idx == 0) work else emptyList()))
            }
        }
        if (items.isEmpty()) throw IllegalArgumentException("$year 年没有放假日期")
        items.sortBy { it.start }
        return HolidayYear(year, SOURCE_DOC, "", items)
    }
}