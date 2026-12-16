package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidaySyncTest {
    private fun res(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.bufferedReader(Charsets.UTF_8).use { it.readText() }

    @Test
    fun parse2026_matchesBuiltin() {
        val hy = HolidaySync.parseYear(res("holiday-cn-2026.json"), 2026)
        assertEquals(2026, hy.year)
        assertEquals(Holidays.BUILTIN.getValue(2026).items, hy.items)
    }

    @Test
    fun parse2027_matchesBuiltin() {
        val hy = HolidaySync.parseYear(res("holiday-cn-2027.json"), 2027)
        assertEquals(2027, hy.year)
        assertEquals(Holidays.BUILTIN.getValue(2027).items, hy.items)
    }

    @Test
    fun parse2026_urlsContainMirrors() {
        val urls = HolidaySync.urlsFor(2028)
        assertEquals(3, urls.size)
        assertTrue(urls.all { it.contains("/2028.json") })
        assertTrue(urls.any { it.contains("cdn.jsdelivr.net") })
        assertTrue(urls.any { it.contains("raw.githubusercontent.com") })
    }

    @Test
    fun parse_syntheticNewYear_mergesConsecutiveRestAndCollectsWork() {
        val json = """
            { "year": 2028, "days": [
              { "name": "元旦", "date": "2028-01-01", "isOffDay": true },
              { "name": "元旦", "date": "2028-01-02", "isOffDay": true },
              { "name": "元旦", "date": "2028-01-03", "isOffDay": true },
              { "name": "元旦", "date": "2028-01-08", "isOffDay": false },
              { "name": "劳动节", "date": "2028-05-01", "isOffDay": true },
              { "name": "劳动节", "date": "2028-05-02", "isOffDay": true },
              { "name": "劳动节", "date": "2028-04-29", "isOffDay": false }
            ] }
        """.trimIndent()
        val hy = HolidaySync.parseYear(json, 2028)
        assertEquals(2028, hy.year)
        assertEquals(2, hy.items.size)
        assertEquals(HolidayItem("元旦", "2028-01-01", "2028-01-03", 3, listOf("2028-01-08")), hy.items[0])
        assertEquals(HolidayItem("劳动节", "2028-05-01", "2028-05-02", 2, listOf("2028-04-29")), hy.items[1])
        // 生成的数据可直接进入现有数据包序列化 / 解析流程
        val pack = HolidayPack("自动同步", mapOf(2028 to hy))
        assertEquals(Holidays.parsePack(Holidays.packToJson(pack)), pack)
    }

    @Test
    fun parse_splitsNonConsecutiveRestSpans() {
        val json = """
            { "year": 2029, "days": [
              { "name": "测试节", "date": "2029-03-01", "isOffDay": true },
              { "name": "测试节", "date": "2029-03-03", "isOffDay": true },
              { "name": "测试节", "date": "2029-03-04", "isOffDay": true }
            ] }
        """.trimIndent()
        val hy = HolidaySync.parseYear(json, 2029)
        assertEquals(2, hy.items.size)
        assertEquals(HolidayItem("测试节", "2029-03-01", "2029-03-01", 1, emptyList()), hy.items[0])
        assertEquals(HolidayItem("测试节", "2029-03-03", "2029-03-04", 2, emptyList()), hy.items[1])
    }

    @Test
    fun parse_deduplicatesRepeatedDays() {
        val json = """
            { "year": 2029, "days": [
              { "name": "元旦", "date": "2029-01-01", "isOffDay": true },
              { "name": "元旦", "date": "2029-01-01", "isOffDay": true }
            ] }
        """.trimIndent()
        val hy = HolidaySync.parseYear(json, 2029)
        assertEquals(1, hy.items.size)
        assertEquals(1, hy.items[0].days)
    }

    @Test
    fun parse_rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException::class.java) { HolidaySync.parseYear("not json", 2026) }
        assertThrows(IllegalArgumentException::class.java) { HolidaySync.parseYear("""{"year":2026}""", 2026) }
        assertThrows(IllegalArgumentException::class.java) { HolidaySync.parseYear("""{"year":2026,"days":[]}""", 2026) }
        // 年份不匹配
        assertThrows(IllegalArgumentException::class.java) { HolidaySync.parseYear(res("holiday-cn-2026.json"), 2027) }
        // 日期不属于该年
        val wrongYear = """{"year":2026,"days":[{"name":"元旦","date":"2027-01-01","isOffDay":true}]}"""
        assertThrows(IllegalArgumentException::class.java) { HolidaySync.parseYear(wrongYear, 2026) }
        // 非法日期
        val badDate = """{"year":2026,"days":[{"name":"元旦","date":"2026-02-30","isOffDay":true}]}"""
        assertThrows(IllegalArgumentException::class.java) { HolidaySync.parseYear(badDate, 2026) }
        // 缺少 isOffDay
        val missingFlag = """{"year":2026,"days":[{"name":"元旦","date":"2026-01-01"}]}"""
        assertThrows(IllegalArgumentException::class.java) { HolidaySync.parseYear(missingFlag, 2026) }
        // 只有调休没有放假
        val workOnly = """{"year":2026,"days":[{"name":"元旦","date":"2026-01-04","isOffDay":false}]}"""
        assertThrows(IllegalArgumentException::class.java) { HolidaySync.parseYear(workOnly, 2026) }
    }
}