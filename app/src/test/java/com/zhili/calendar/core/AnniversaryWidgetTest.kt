package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 纪念日桌面组件的纯函数规则：每年倒数 / 当天「就是今天」/ 单次未到倒数 / 单次已过正计时 /
 * 未指定自动选择 / 空态。不依赖 Android 框架。
 */
class AnniversaryWidgetTest {
    private fun d(y: Int, m: Int, day: Int): LocalDate = LocalDate.of(y, m, day)

    @Test
    fun annual_countdown_toNextOccurrence() {
        val from = d(2026, 12, 16)
        val a = Anniversary("a", "结婚纪念日", "solar", 1, 2)
        val s = Anniversaries.stateFor(a, from)
        assertEquals(AnnivWidgetState.Mode.COUNTDOWN, s.mode)
        assertEquals(d(2027, 1, 2), s.target)
        assertEquals(17L, s.days)
        assertEquals("还有", s.label)
        assertEquals("结婚纪念日", s.title)
        assertTrue(s.dateLabel.contains("2027年1月2日"))
    }

    @Test
    fun annual_today_isZeroDaysAndLabelToday() {
        val from = d(2026, 12, 16)
        val a = Anniversary("b", "生日", "solar", 12, 16)
        val s = Anniversaries.stateFor(a, from)
        assertEquals(AnnivWidgetState.Mode.TODAY, s.mode)
        assertEquals(0L, s.days)
        assertEquals("就是今天", s.label)
        assertEquals(d(2026, 12, 16), s.target)
        assertTrue(s.wish.isNotEmpty())
    }

    @Test
    fun single_upcoming_countdown() {
        val from = d(2026, 12, 16)
        val a = Anniversary("c", "乔迁之喜", "solar", 1, 1, year = 2027)
        val s = Anniversaries.stateFor(a, from)
        assertEquals(AnnivWidgetState.Mode.COUNTDOWN, s.mode)
        assertEquals(d(2027, 1, 1), s.target)
        assertEquals(16L, s.days)
    }

    @Test
    fun single_past_elapsedWithStartDate() {
        val from = d(2026, 12, 16)
        val a = Anniversary("d", "入职纪念日", "solar", 12, 21, year = 2025)
        val s = Anniversaries.stateFor(a, from)
        assertEquals(AnnivWidgetState.Mode.ELAPSED, s.mode)
        assertEquals(d(2025, 12, 21), s.target)
        assertTrue(s.days > 0)
        assertEquals("已", s.label)
        assertTrue(s.dateLabel.contains("2025年12月21日"))
    }

    @Test
    fun single_today_isToday() {
        val from = d(2026, 12, 21)
        val a = Anniversary("e", "搬家纪念", "solar", 12, 21, year = 2026)
        val s = Anniversaries.stateFor(a, from)
        assertEquals(AnnivWidgetState.Mode.TODAY, s.mode)
        assertEquals(0L, s.days)
    }

    @Test
    fun lunar_annual_countdown_rollsToNextYear() {
        val from = d(2026, 12, 17)
        val a = Anniversary("f", "母亲生日", "lunar", 11, 8)
        val s = Anniversaries.stateFor(a, from)
        assertEquals(AnnivWidgetState.Mode.COUNTDOWN, s.mode)
        assertEquals(d(2027, 12, 5), s.target)
        assertEquals(353L, s.days)
    }

    @Test
    fun select_autoPicksNearestUpcoming() {
        val from = d(2026, 12, 16)
        val list = listOf(
            Anniversary("a", "四天后", "solar", 12, 20),
            Anniversary("b", "十六天后", "solar", 1, 1)
        )
        val s = Anniversaries.selectForWidget(list, null, from)
        assertEquals("a", s.anniversary?.id)
        assertEquals(4L, s.days)
    }

    @Test
    fun select_pinnedValid_takesPinned() {
        val from = d(2026, 12, 16)
        val list = listOf(
            Anniversary("a", "四天后", "solar", 12, 20),
            Anniversary("b", "十六天后", "solar", 1, 1)
        )
        val s = Anniversaries.selectForWidget(list, "b", from)
        assertEquals("b", s.anniversary?.id)
    }

    @Test
    fun select_pinnedMissing_fallsBackToAuto() {
        val from = d(2026, 12, 16)
        val list = listOf(
            Anniversary("a", "四天后", "solar", 12, 20),
            Anniversary("b", "十六天后", "solar", 1, 1)
        )
        val s = Anniversaries.selectForWidget(list, "not-exist", from)
        assertEquals("a", s.anniversary?.id)
        // 空白串同样视为未指定
        val s2 = Anniversaries.selectForWidget(list, "  ", from)
        assertEquals("a", s2.anniversary?.id)
    }

    @Test
    fun select_allPast_picksNearestElapsed() {
        val from = d(2026, 12, 16)
        val list = listOf(
            Anniversary("x", "一年前", "solar", 12, 16, year = 2025),
            Anniversary("y", "更早", "solar", 1, 1, year = 2025)
        )
        val s = Anniversaries.selectForWidget(list, null, from)
        assertEquals(AnnivWidgetState.Mode.ELAPSED, s.mode)
        assertEquals("x", s.anniversary?.id)
    }

    @Test
    fun select_emptyList_returnsEmptyState() {
        val s = Anniversaries.selectForWidget(emptyList(), null, d(2026, 12, 16))
        assertTrue(s.isEmpty)
        assertNull(s.anniversary)
        assertEquals(0L, s.days)
        assertEquals("", s.title)
        assertEquals("", s.dateLabel)
    }
}
