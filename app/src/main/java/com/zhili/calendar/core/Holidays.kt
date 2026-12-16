package com.zhili.calendar.core

import org.json.JSONArray
import org.json.JSONObject

data class HolidayItem(val name: String, val start: String, val end: String, val days: Int, val work: List<String>)
data class HolidayYear(val year: Int, val doc: String, val pub: String, val items: List<HolidayItem>)
data class HolidayMark(val type: String, val name: String, val year: Int)
data class HolidayOccurrence(val holiday: HolidayYear, val item: HolidayItem, val current: Boolean, val dayIndex: Int, val inDays: Long)
data class HolidayPack(val version: String, val years: Map<Int, HolidayYear>)

/**
 * 法定节假日与调休数据。
 * 2026：国办发明电〔2025〕7 号（2025-11-04 发布）
 * 2027：国办发明电〔2026〕10 号（2026-11-05 发布）
 * 支持通过 JSON 数据包导入后续年份。
 */
object Holidays {
    const val BUILTIN_VERSION = "2026.11"
    const val SCHEMA = 1

    val BUILTIN: Map<Int, HolidayYear> = linkedMapOf(
        2026 to HolidayYear(
            2026, "国办发明电〔2025〕7号", "2025-11-04", listOf(
                HolidayItem("元旦", "2026-01-01", "2026-01-03", 3, listOf("2026-01-04")),
                HolidayItem("春节", "2026-02-15", "2026-02-23", 9, listOf("2026-02-14", "2026-02-28")),
                HolidayItem("清明节", "2026-04-04", "2026-04-06", 3, emptyList()),
                HolidayItem("劳动节", "2026-05-01", "2026-05-05", 5, listOf("2026-05-09")),
                HolidayItem("端午节", "2026-06-19", "2026-06-21", 3, emptyList()),
                HolidayItem("中秋节", "2026-09-25", "2026-09-27", 3, emptyList()),
                HolidayItem("国庆节", "2026-10-01", "2026-10-07", 7, listOf("2026-09-20", "2026-10-10"))
            )
        ),
        2027 to HolidayYear(
            2027, "国办发明电〔2026〕10号", "2026-11-05", listOf(
                HolidayItem("元旦", "2027-01-01", "2027-01-03", 3, emptyList()),
                HolidayItem("春节", "2027-02-05", "2027-02-13", 9, listOf("2027-01-31", "2027-02-14")),
                HolidayItem("清明节", "2027-04-03", "2027-04-05", 3, emptyList()),
                HolidayItem("劳动节", "2027-05-01", "2027-05-05", 5, listOf("2027-05-08")),
                HolidayItem("端午节", "2027-06-09", "2027-06-09", 1, emptyList()),
                HolidayItem("中秋节", "2027-09-15", "2027-09-15", 1, emptyList()),
                HolidayItem("国庆节", "2027-10-01", "2027-10-07", 7, listOf("2027-09-26", "2027-10-09"))
            )
        )
    )

    fun allSorted(years: Collection<HolidayYear>): List<Pair<HolidayYear, HolidayItem>> =
        years.flatMap { hy -> hy.items.map { hy to it } }.sortedBy { it.second.start }

    /** 每日休 / 班标记 */
    fun marks(years: Collection<HolidayYear>): Map<String, HolidayMark> {
        val out = HashMap<String, HolidayMark>()
        for (hy in years) {
            for (it in hy.items) {
                var k = it.start
                while (true) {
                    out[k] = HolidayMark("rest", it.name, hy.year)
                    if (k == it.end) break
                    k = Dates.addDays(k, 1)
                }
                for (w in it.work) out[w] = HolidayMark("work", it.name, hy.year)
            }
        }
        return out
    }

    fun next(fromKey: String, years: Collection<HolidayYear>): HolidayOccurrence? {
        for ((hy, it) in allSorted(years)) {
            if (fromKey >= it.start && fromKey <= it.end) {
                return HolidayOccurrence(hy, it, true, (Dates.diffDays(it.start, fromKey) + 1).toInt(), 0)
            }
            if (it.start > fromKey) {
                return HolidayOccurrence(hy, it, false, 0, Dates.diffDays(fromKey, it.start))
            }
        }
        return null
    }

    fun nextYear(fromKey: String, years: Collection<HolidayYear>): Int? = next(fromKey, years)?.holiday?.year

    fun packToJson(pack: HolidayPack): String {
        val root = JSONObject()
        root.put("schema", SCHEMA)
        root.put("version", pack.version)
        val ys = JSONObject()
        for (hy in pack.years.values) {
            val y = JSONObject()
            y.put("doc", hy.doc)
            y.put("pub", hy.pub)
            val arr = JSONArray()
            for (it in hy.items) {
                val o = JSONObject()
                o.put("name", it.name)
                o.put("start", it.start)
                o.put("end", it.end)
                val w = JSONArray()
                it.work.forEach { x -> w.put(x) }
                o.put("work", w)
                arr.put(o)
            }
            y.put("items", arr)
            ys.put(hy.year.toString(), y)
        }
        root.put("years", ys)
        return root.toString(2)
    }

    /** 解析数据包，格式或日期非法时抛出 IllegalArgumentException（中文原因） */
    fun parsePack(json: String): HolidayPack {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("不是有效的 JSON 数据包")
        }
        val schema = root.optInt("schema", 1)
        if (schema != SCHEMA) throw IllegalArgumentException("数据包版本不受支持：schema=$schema")
        val version = root.optString("version", "").ifBlank { "custom" }
        val ys = root.optJSONObject("years") ?: throw IllegalArgumentException("数据包缺少 years 字段")
        val out = LinkedHashMap<Int, HolidayYear>()
        // 按年份升序解析，保证输出顺序稳定
        for (yk in ys.keys().asSequence().sorted().toList()) {
            val year = yk.toIntOrNull() ?: throw IllegalArgumentException("年份格式错误：$yk")
            if (year < 2000 || year > 2100) throw IllegalArgumentException("年份超出范围：$year")
            val yo = ys.getJSONObject(yk)
            val doc = yo.optString("doc", "")
            val pub = yo.optString("pub", "")
            val arr = yo.optJSONArray("items") ?: throw IllegalArgumentException("$year 年缺少 items")
            val items = ArrayList<HolidayItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val name = o.optString("name", "").trim()
                val start = o.optString("start", "").trim()
                val end = o.optString("end", "").trim()
                if (name.isEmpty()) throw IllegalArgumentException("$year 年第 ${i + 1} 项缺少 name")
                val sd = try { Dates.parse(start) } catch (e: Exception) { throw IllegalArgumentException("$name 的 start 日期非法：$start") }
                val ed = try { Dates.parse(end) } catch (e: Exception) { throw IllegalArgumentException("$name 的 end 日期非法：$end") }
                if (ed.isBefore(sd)) throw IllegalArgumentException("$name 的结束日期早于开始日期")
                if (sd.year != year || ed.year != year) throw IllegalArgumentException("$name 的日期不属于 $year 年")
                val work = ArrayList<String>()
                val wa = o.optJSONArray("work")
                if (wa != null) {
                    for (j in 0 until wa.length()) {
                        val w = wa.getString(j).trim()
                        try { Dates.parse(w) } catch (e: Exception) { throw IllegalArgumentException("$name 的调休日期非法：$w") }
                        work.add(w)
                    }
                }
                items.add(HolidayItem(name, start, end, Dates.diffDays(start, end).toInt() + 1, work))
            }
            if (items.isEmpty()) throw IllegalArgumentException("$year 年没有任何假期")
            out[year] = HolidayYear(year, doc, pub, items)
        }
        if (out.isEmpty()) throw IllegalArgumentException("数据包中没有任何年份")
        return HolidayPack(version, out)
    }
}