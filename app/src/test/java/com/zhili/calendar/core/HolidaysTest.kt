package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidaysTest {
    private val years = Holidays.BUILTIN.values

    @Test
    fun builtinYears_andDocs() {
        assertEquals(listOf(2026, 2027), Holidays.BUILTIN.keys.toList())
        val y26 = Holidays.BUILTIN.getValue(2026)
        val y27 = Holidays.BUILTIN.getValue(2027)
        assertEquals("国办发明电〔2025〕7号", y26.doc)
        assertEquals("2025-11-04", y26.pub)
        assertEquals("国办发明电〔2026〕10号", y27.doc)
        assertEquals("2026-11-05", y27.pub)
        assertEquals(7, y26.items.size)
        assertEquals(7, y27.items.size)
        assertEquals(14, Holidays.allSorted(years).size)
        val sorted = Holidays.allSorted(years).map { it.second.start }
        assertEquals(sorted.sorted(), sorted)
        assertEquals("2026-01-01", sorted.first())
    }

    @Test
    fun items2026_daysAndWork() {
        val y = Holidays.BUILTIN.getValue(2026)
        val map = y.items.associateBy { it.name }
        assertEquals(listOf("元旦", "春节", "清明节", "劳动节", "端午节", "中秋节", "国庆节"), y.items.map { it.name })
        assertEquals(HolidayItem("元旦", "2026-01-01", "2026-01-03", 3, listOf("2026-01-04")), map.getValue("元旦"))
        assertEquals(HolidayItem("春节", "2026-02-15", "2026-02-23", 9, listOf("2026-02-14", "2026-02-28")), map.getValue("春节"))
        assertEquals(HolidayItem("清明节", "2026-04-04", "2026-04-06", 3, emptyList()), map.getValue("清明节"))
        assertEquals(HolidayItem("劳动节", "2026-05-01", "2026-05-05", 5, listOf("2026-05-09")), map.getValue("劳动节"))
        assertEquals(HolidayItem("端午节", "2026-06-19", "2026-06-21", 3, emptyList()), map.getValue("端午节"))
        assertEquals(HolidayItem("中秋节", "2026-09-25", "2026-09-27", 3, emptyList()), map.getValue("中秋节"))
        assertEquals(HolidayItem("国庆节", "2026-10-01", "2026-10-07", 7, listOf("2026-09-20", "2026-10-10")), map.getValue("国庆节"))
        y.items.forEach { assertEquals(Dates.diffDays(it.start, it.end).toInt() + 1, it.days) }
    }

    @Test
    fun items2027_daysAndWork() {
        val y = Holidays.BUILTIN.getValue(2027)
        val map = y.items.associateBy { it.name }
        assertEquals(HolidayItem("元旦", "2027-01-01", "2027-01-03", 3, emptyList()), map.getValue("元旦"))
        assertEquals(HolidayItem("春节", "2027-02-05", "2027-02-13", 9, listOf("2027-01-31", "2027-02-14")), map.getValue("春节"))
        assertEquals(HolidayItem("清明节", "2027-04-03", "2027-04-05", 3, emptyList()), map.getValue("清明节"))
        assertEquals(HolidayItem("劳动节", "2027-05-01", "2027-05-05", 5, listOf("2027-05-08")), map.getValue("劳动节"))
        assertEquals(HolidayItem("端午节", "2027-06-09", "2027-06-09", 1, emptyList()), map.getValue("端午节"))
        assertEquals(HolidayItem("中秋节", "2027-09-15", "2027-09-15", 1, emptyList()), map.getValue("中秋节"))
        assertEquals(HolidayItem("国庆节", "2027-10-01", "2027-10-07", 7, listOf("2027-09-26", "2027-10-09")), map.getValue("国庆节"))
    }

    @Test
    fun marks_coverRestAndWorkDays() {
        val marks = Holidays.marks(years)
        assertEquals(33 + 29 + 6 + 5, marks.size)
        // 2026
        assertEquals(HolidayMark("rest", "元旦", 2026), marks["2026-01-01"])
        assertEquals(HolidayMark("rest", "元旦", 2026), marks["2026-01-03"])
        assertEquals(HolidayMark("work", "元旦", 2026), marks["2026-01-04"])
        assertNull(marks["2026-01-05"])
        assertEquals("work", marks.getValue("2026-02-14").type)
        assertEquals("rest", marks.getValue("2026-02-15").type)
        assertEquals("rest", marks.getValue("2026-02-23").type)
        assertNull(marks["2026-02-24"])
        assertEquals("work", marks.getValue("2026-09-20").type)
        assertEquals("rest", marks.getValue("2026-09-25").type)
        assertEquals("rest", marks.getValue("2026-10-07").type)
        assertEquals("work", marks.getValue("2026-10-10").type)
        // 2027
        assertEquals("work", marks.getValue("2027-01-31").type)
        assertEquals("rest", marks.getValue("2027-02-05").type)
        assertEquals("work", marks.getValue("2027-02-14").type)
        assertEquals("rest", marks.getValue("2027-06-09").type)
        assertEquals("rest", marks.getValue("2027-09-15").type)
        assertEquals("work", marks.getValue("2027-10-09").type)
        val rest = marks.values.count { it.type == "rest" }
        val work = marks.values.count { it.type == "work" }
        assertEquals(33 + 29, rest)
        assertEquals(6 + 5, work)
        // 每个标记的日期都能反解析为合法日期
        marks.keys.forEach { assertEquals(10, it.length) }
    }

    @Test
    fun marks_holidayDoesNotOverlapWork() {
        val y26 = Holidays.BUILTIN.getValue(2026)
        for (it in y26.items) {
            for (w in it.work) {
                assertFalse("调休日落在假期内：$w", w >= it.start && w <= it.end)
            }
        }
    }

    @Test
    fun next_occurrenceLogic() {
        val occ1 = Holidays.next("2026-01-01", years)!!
        assertTrue(occ1.current)
        assertEquals(1, occ1.dayIndex)
        assertEquals(0L, occ1.inDays)
        assertEquals("元旦", occ1.item.name)
        assertEquals(2026, occ1.holiday.year)

        val occ2 = Holidays.next("2026-01-04", years)!!
        assertFalse(occ2.current)
        assertEquals("春节", occ2.item.name)
        assertEquals(42L, occ2.inDays) // 2026-01-04 → 2026-02-15

        val occ3 = Holidays.next("2025-12-31", years)!!
        assertEquals("元旦", occ3.item.name)
        assertEquals(1L, occ3.inDays)

        val occ4 = Holidays.next("2026-02-20", years)!!
        assertTrue(occ4.current)
        assertEquals(6, occ4.dayIndex)
        assertEquals("春节", occ4.item.name)

        val occ5 = Holidays.next("2026-02-24", years)!!
        assertEquals("清明节", occ5.item.name)
        assertEquals(39L, occ5.inDays)

        val occ6 = Holidays.next("2027-10-08", years)
        assertNull(occ6)

        val occ7 = Holidays.next("2026-12-31", years)!!
        assertEquals("元旦", occ7.item.name)
        assertEquals(2027, occ7.holiday.year)
        assertEquals(1L, occ7.inDays)
    }

    @Test
    fun nextYear_helper() {
        assertEquals(2026, Holidays.nextYear("2026-01-04", years))
        assertEquals(2027, Holidays.nextYear("2027-01-01", years))
        assertNull(Holidays.nextYear("2028-01-01", years))
    }

    @Test
    fun packRoundTrip() {
        val pack = HolidayPack(Holidays.BUILTIN_VERSION, Holidays.BUILTIN)
        val json = Holidays.packToJson(pack)
        val parsed = Holidays.parsePack(json)
        assertEquals(Holidays.BUILTIN_VERSION, parsed.version)
        assertEquals(Holidays.BUILTIN.keys.toList(), parsed.years.keys.toList())
        for ((year, hy) in Holidays.BUILTIN) {
            val py = parsed.years.getValue(year)
            assertEquals(hy.doc, py.doc)
            assertEquals(hy.pub, py.pub)
            assertEquals(hy.items, py.items)
        }
        // 再序列化应稳定
        assertEquals(json, Holidays.packToJson(parsed))
    }

    @Test
    fun packRoundTrip_custom2028_optionalDocAndWork() {
        val json = """
            {
              "schema": 1,
              "version": "2028.02",
              "years": {
                "2028": {
                  "items": [
                    { "name": "元旦", "start": "2028-01-01", "end": "2028-01-03" },
                    { "name": "春节", "start": "2028-01-25", "end": "2028-01-31", "work": ["2028-01-23", "2028-02-05"] }
                  ]
                }
              }
            }
        """.trimIndent()
        val pack = Holidays.parsePack(json)
        assertEquals("2028.02", pack.version)
        val y = pack.years.getValue(2028)
        assertEquals("", y.doc)
        assertEquals("", y.pub)
        assertEquals(2, y.items.size)
        assertEquals(3, y.items[0].days)
        assertEquals(emptyList<String>(), y.items[0].work)
        assertEquals(7, y.items[1].days)
        assertEquals(listOf("2028-01-23", "2028-02-05"), y.items[1].work)
        // schema 缺省按 1 处理，version 缺省为 custom
        val minimal = """{"years":{"2028":{"items":[{"name":"元旦","start":"2028-01-01","end":"2028-01-01"}]}}}"""
        val p2 = Holidays.parsePack(minimal)
        assertEquals("custom", p2.version)
        assertEquals(1, p2.years.getValue(2028).items[0].days)
        // 合并后可用
        val merged = LinkedHashMap(Holidays.BUILTIN).apply { putAll(pack.years) }
        assertEquals(listOf(2026, 2027, 2028), merged.keys.toList())
        val occ = Holidays.next("2027-10-08", merged.values)!!
        assertEquals("元旦", occ.item.name)
        assertEquals(2028, occ.holiday.year)
    }

    private fun expectFail(json: String, vararg keywords: String) {
        try {
            Holidays.parsePack(json)
            throw AssertionError("应当解析失败：$json")
        } catch (e: IllegalArgumentException) {
            val msg = e.message ?: ""
            for (k in keywords) assertTrue("错误信息应包含「$k」，实际：$msg", msg.contains(k))
        }
    }

    @Test
    fun parsePack_invalidInputs_throwWithReason() {
        expectFail("not json", "JSON")
        expectFail("""{"schema":2,"years":{}}""", "schema", "2")
        expectFail("""{"schema":1}""", "years")
        expectFail("""{"schema":1,"years":{}}""", "没有任何年份")
        expectFail("""{"schema":1,"years":{"abc":{"items":[]}}}""", "年份格式错误")
        expectFail("""{"schema":1,"years":{"1999":{"items":[]}}}""", "年份超出范围")
        expectFail("""{"schema":1,"years":{"2028":{"doc":"x"}}}""", "items")
        expectFail("""{"schema":1,"years":{"2028":{"items":[]}}}""", "没有任何假期")
        expectFail("""{"schema":1,"years":{"2028":{"items":[{"start":"2028-01-01","end":"2028-01-01"}]}}}""", "缺少 name")
        expectFail("""{"schema":1,"years":{"2028":{"items":[{"name":"元旦","start":"2028-13-40","end":"2028-01-01"}]}}}""", "start 日期非法")
        expectFail("""{"schema":1,"years":{"2028":{"items":[{"name":"元旦","start":"2028-01-01","end":"2028-02-30"}]}}}""", "end 日期非法")
        expectFail("""{"schema":1,"years":{"2028":{"items":[{"name":"元旦","start":"2028-01-05","end":"2028-01-01"}]}}}""", "结束日期早于开始日期")
        expectFail("""{"schema":1,"years":{"2028":{"items":[{"name":"元旦","start":"2027-12-31","end":"2028-01-02"}]}}}""", "不属于")
        expectFail("""{"schema":1,"years":{"2028":{"items":[{"name":"元旦","start":"2028-01-01","end":"2028-01-03","work":["bad-date"]}]}}}""", "调休日期非法")
    }

    @Test
    fun parsePack_nullJsonFieldsHandled() {
        val json = """{"schema":1,"version":"x","years":{"2028":{"doc":null,"pub":null,"items":[{"name":"元旦","start":"2028-01-01","end":"2028-01-01","work":null}]}}}"""
        val pack = Holidays.parsePack(json)
        assertNotNull(pack.years[2028])
        assertEquals("", pack.years.getValue(2028).doc)
        assertEquals(emptyList<String>(), pack.years.getValue(2028).items[0].work)
    }
}