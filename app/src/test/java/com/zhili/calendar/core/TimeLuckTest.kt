package com.zhili.calendar.core

import com.nlf.calendar.Solar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 十二时辰吉凶测试。
 * 覆盖：13→12 去重、区间映射、吉数统计、空宜忌显示。
 */
class TimeLuckTest {

    private val date: LocalDate = LocalDate.of(2026, 12, 21)

    private val expectedRanges = listOf(
        "子" to "23:00–00:59",
        "丑" to "01:00–02:59",
        "寅" to "03:00–04:59",
        "卯" to "05:00–06:59",
        "辰" to "07:00–08:59",
        "巳" to "09:00–10:59",
        "午" to "11:00–12:59",
        "未" to "13:00–14:59",
        "申" to "15:00–16:59",
        "酉" to "17:00–18:59",
        "戌" to "19:00–20:59",
        "亥" to "21:00–22:59"
    )

    @Test
    fun rawTimesHas13_withDuplicateZi() {
        // lunar-java 返回 13 条（含 23:00 子时重复），是去重前提
        val times = Solar.fromYmd(date.year, date.monthValue, date.dayOfMonth).lunar.times
        assertEquals(13, times.size)
        val zhiList = times.map { it.zhi }
        assertEquals(2, zhiList.count { it == "子" })
    }

    @Test
    fun dedupTo12_orderedByBranch() {
        val items = TimeLuck.of(date)
        assertEquals(12, items.size)
        assertEquals((0..11).toList(), items.map { it.branchIndex })
        assertEquals(expectedRanges.map { it.first }, items.map { it.zhi })
    }

    @Test
    fun rangeMapping_matchesPrototype() {
        val items = TimeLuck.of(date)
        expectedRanges.forEach { (zhi, range) ->
            val item = items.first { it.zhi == zhi }
            assertEquals(range, item.range)
        }
    }

    @Test
    fun luckLabel_isGood_consistent() {
        val items = TimeLuck.of(date)
        items.forEach {
            assertTrue(it.luckLabel == "吉" || it.luckLabel == "凶")
            assertEquals(it.luckLabel == "吉", it.isGood)
        }
        val good = items.count { it.isGood }
        assertEquals(good, TimeLuck.goodCount(items))
        assertTrue(good in 0..12)
    }

    @Test
    fun emptyYiJi_shownWithoutPlaceholder() {
        val items = TimeLuck.of(date)
        items.forEach { item ->
            assertTrue("宜忌含占位词「无」：${item.zhi}", "无" !in item.yi)
            assertTrue("宜忌含占位词「无」：${item.zhi}", "无" !in item.ji)
            item.yi.forEach { assertTrue(it.isNotBlank()) }
            item.ji.forEach { assertTrue(it.isNotBlank()) }
        }
    }

    @Test
    fun ofDayInfo_matchesOfLocalDate() {
        val day = LunarEngine.day(Dates.key(date))
        val byInfo = TimeLuck.of(day)
        val byDate = TimeLuck.of(date)
        assertEquals(byDate.size, byInfo.size)
        byInfo.forEachIndexed { i, item ->
            assertEquals(byDate[i].zhi, item.zhi)
            assertEquals(byDate[i].luckLabel, item.luckLabel)
            assertEquals(byDate[i].god, item.god)
        }
    }
}
