package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 日期工具测试。
 * 覆盖：公农历双向、闰月与大小月非法输入、间隔含首不含尾、工作日跨节假日与调休、
 * 推算边界 0/9999/跨年、节气倒数与节日列表。
 */
class DateToolsTest {

    // ---------- 公历 → 农历 ----------

    @Test
    fun solarToLunar_matchesEngine() {
        val view = DateTools.solarToLunar(LocalDate.of(2026, 12, 16))
        assertEquals("2026-12-16", view.solarKey)
        assertEquals("冬月", view.lunarMonthCn)
        assertEquals("初八", view.lunarDayCn)
        assertEquals("丙午", view.yearGz)
        assertEquals("庚子", view.monthGz)
        assertEquals("甲子", view.dayGz)
        assertEquals("马", view.zodiac)
        // 无节气 / 节日时缺省为「—」
        assertEquals("—", view.jieQi)
        assertEquals("—", view.festivalText)
        assertEquals("三", view.weekdayCN)
    }

    // ---------- 农历 → 公历 ----------

    @Test
    fun lunarToSolar_validRoundTrip() {
        // 2026 年冬月十三 → 公历 2026-12-21（原型示例日）
        val r = DateTools.lunarToSolar(2026, 11, 13, false)
        assertTrue(r is LunarConvertResult.Success)
        val view = (r as LunarConvertResult.Success).view
        assertEquals(LocalDate.of(2026, 12, 21), view.solarDate)
        assertEquals("冬月", view.lunarMonthCn)
        assertEquals("十三", view.lunarDayCn)

        // 2025 年闰六月十五 → 公历 2025-08-08（真实闰月往返）
        val leap = DateTools.lunarToSolar(2025, 6, 15, true)
        assertTrue(leap is LunarConvertResult.Success)
        assertEquals(LocalDate.of(2025, 8, 8), (leap as LunarConvertResult.Success).view.solarDate)
    }

    @Test
    fun lunarToSolar_invalidLeapMonth() {
        // 2026 年没有闰月，闰六月输入非法
        val r = DateTools.lunarToSolar(2026, 6, 15, true)
        assertTrue(r is LunarConvertResult.Invalid)
        assertTrue((r as LunarConvertResult.Invalid).reason.contains("闰6月"))
    }

    @Test
    fun lunarToSolar_invalidShortMonthDay() {
        // 2026 年二月只有 29 天，三十非法
        val r = DateTools.lunarToSolar(2026, 2, 30, false)
        assertTrue(r is LunarConvertResult.Invalid)
        assertTrue((r as LunarConvertResult.Invalid).reason.contains("29 天"))
    }

    @Test
    fun lunarToSolar_outOfRangeInput_rejected() {
        assertTrue(DateTools.lunarToSolar(2026, 0, 1, false) is LunarConvertResult.Invalid)
        assertTrue(DateTools.lunarToSolar(2026, 13, 1, false) is LunarConvertResult.Invalid)
        assertTrue(DateTools.lunarToSolar(2026, 1, 31, false) is LunarConvertResult.Invalid)
        assertTrue(DateTools.lunarToSolar(2026, 1, 0, false) is LunarConvertResult.Invalid)
    }

    // ---------- 日期间隔与工作日 ----------

    @Test
    fun gap_totalDays_exclusiveOfEnd() {
        val r = DateTools.gap(LocalDate.of(2026, 12, 21), LocalDate.of(2027, 1, 1))
        assertEquals(11, r.totalDays)
        // 相邻两天相差 1 天（含开始日、不含结束日）
        val one = DateTools.gap(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22))
        assertEquals(1, one.totalDays)
    }

    @Test
    fun gap_workdays_acrossHolidayAndAdjustedWorkday() {
        // 2026-02-14 周六调休上班；2026-02-15、16 春节放假
        val r = DateTools.gap(LocalDate.of(2026, 2, 14), LocalDate.of(2026, 2, 16))
        assertEquals(2, r.totalDays)
        assertEquals(1, r.workdays)
        assertFalse(r.estimated)
        assertEquals("已按法定节假日与调休校准", r.note)
    }

    @Test
    fun gap_workdays_normalWeekdays() {
        // 2026-12-21 周一、2026-12-22 周二，不在内置假期数据范围，按周一至周五估算
        val r = DateTools.gap(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22))
        assertEquals(1, r.workdays)
        assertTrue(r.estimated)
        assertEquals("按周一至周五估算", r.note)
    }

    @Test
    fun gap_outsideBuiltinRange_markedEstimated() {
        // 2028 年不在内置放假数据范围，按周一至周五估算并标记
        val r = DateTools.gap(LocalDate.of(2028, 1, 1), LocalDate.of(2028, 1, 4))
        assertTrue(r.estimated)
        assertEquals("按周一至周五估算", r.note)
    }

    @Test
    fun gap_swappedOrder_normalized() {
        val r = DateTools.gap(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 21))
        assertEquals(LocalDate.of(2026, 12, 21), r.start)
        assertEquals(LocalDate.of(2027, 1, 1), r.end)
        assertEquals(11, r.totalDays)
    }

    // ---------- 日期推算 ----------

    @Test
    fun shift_zeroOffset_returnsBase() {
        val base = LocalDate.of(2026, 12, 21)
        val r = DateTools.shift(base, 1, 0)
        assertEquals(base, r.view.solarDate)
        assertEquals(0, r.offset)
    }

    @Test
    fun shift_9999Days_clampedAndCorrect() {
        val base = LocalDate.of(2026, 12, 21)
        val r = DateTools.shift(base, 1, 9999)
        assertEquals(base.plusDays(9999), r.view.solarDate)
        assertEquals(9999, r.offset)
        // 超出 9999 也夹取到边界
        val clipped = DateTools.shift(base, 1, 12000)
        assertEquals(9999, clipped.offset)
        assertEquals(base.plusDays(9999), clipped.view.solarDate)
    }

    @Test
    fun shift_acrossYearBoundary_bothDirections() {
        val base = LocalDate.of(2026, 12, 31)
        val next = DateTools.shift(base, 1, 1)
        assertEquals(LocalDate.of(2027, 1, 1), next.view.solarDate)
        val prev = DateTools.shift(base, -1, 1)
        assertEquals(LocalDate.of(2026, 12, 30), prev.view.solarDate)
    }

    // ---------- 节气倒数 ----------

    @Test
    fun nextTerm_winterSolstice_countdown() {
        // 2026-12-21 的下一节气为冬至 2026-12-22，倒计时 1 天
        val t = DateTools.nextTerm(LocalDate.of(2026, 12, 21))
        assertNotNull(t)
        assertEquals("冬至", t!!.name)
        assertEquals(LocalDate.of(2026, 12, 22), t.date)
        assertEquals("2026-12-22", t.dateKey)
        assertEquals(1, t.countdownDays)
        assertTrue(t.time.matches(Regex("\\d{2}:\\d{2}")))

        // 当天交节：倒计时 0
        val onDay = DateTools.nextTerm(LocalDate.of(2026, 12, 22))
        assertNotNull(onDay)
        assertEquals("冬至", onDay!!.name)
        assertEquals(0, onDay.countdownDays)
    }

    @Test
    fun nextTerm_crossYearResolvesNext() {
        // 2026-12-22 之后下一节气为 2027-01-05 小寒
        val t = DateTools.nextTerm(LocalDate.of(2026, 12, 23))
        assertNotNull(t)
        assertEquals("小寒", t!!.name)
        assertEquals(LocalDate.of(2027, 1, 5), t.date)
        assertTrue(t.countdownDays > 0)
    }

    // ---------- 节日列表 ----------

    @Test
    fun nextFestivals_containsNewYearAndSpring() {
        val fests = DateTools.nextFestivals(LocalDate.of(2026, 12, 21), 6)
        assertTrue(fests.isNotEmpty())
        val newYear = fests.firstOrNull { it.name == "元旦" }
        assertNotNull(newYear)
        assertEquals(LocalDate.of(2027, 1, 1), newYear!!.date)
        assertEquals(11, newYear.countdownDays)

        val spring = fests.firstOrNull { it.name == "春节" }
        assertNotNull(spring)
        assertTrue(spring!!.countdownDays >= 0)
        assertTrue(spring.lunarLabel.isNotBlank())
        // 按日期升序、同名去重
        val dates = fests.map { it.date }
        assertEquals(dates.sorted(), dates)
        assertEquals(fests.map { it.name }.distinct(), fests.map { it.name })
    }

    @Test
    fun nextFestivals_limitRespected() {
        val fests = DateTools.nextFestivals(LocalDate.of(2026, 12, 21), 3)
        assertTrue(fests.size <= 3)
    }
}
