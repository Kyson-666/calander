package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AnniversariesTest {
    private fun d(y: Int, m: Int, day: Int): LocalDate = LocalDate.of(y, m, day)

    @Test
    fun nextSolar_basicRollover() {
        assertEquals(d(2026, 12, 16), Anniversaries.nextSolar(d(2026, 12, 16), 12, 16)) // 当天算「下一次」
        assertEquals(d(2027, 12, 16), Anniversaries.nextSolar(d(2026, 12, 17), 12, 16))
        assertEquals(d(2027, 1, 1), Anniversaries.nextSolar(d(2026, 12, 16), 1, 1))
        assertEquals(d(2026, 12, 20), Anniversaries.nextSolar(d(2026, 12, 16), 12, 20))
        assertEquals(d(2026, 1, 1), Anniversaries.nextSolar(d(2026, 1, 1), 1, 1))
    }

    @Test
    fun nextSolar_feb29ClampsInCommonYears() {
        assertEquals(d(2026, 2, 28), Anniversaries.nextSolar(d(2026, 1, 1), 2, 29))
        assertEquals(d(2026, 2, 28), Anniversaries.nextSolar(d(2026, 2, 28), 2, 29))
        assertEquals(d(2027, 2, 28), Anniversaries.nextSolar(d(2026, 3, 1), 2, 29))
        assertEquals(d(2028, 2, 29), Anniversaries.nextSolar(d(2028, 1, 1), 2, 29))
        assertEquals(d(2028, 2, 29), Anniversaries.nextSolar(d(2027, 3, 1), 2, 29))
        // 公历 31 日在 30 天的月份被夹到月末
        assertEquals(d(2026, 4, 30), Anniversaries.nextSolar(d(2026, 4, 1), 4, 31))
    }

    @Test
    fun nextLunar_basic() {
        // 2026-12-16 是农历丙午年冬月初八
        assertEquals(d(2026, 12, 16), Anniversaries.nextLunar(d(2026, 12, 16), 11, 8))
        // 过了生日则顺延到下一年：2027 年冬月初八 = 2027-12-05
        assertEquals(d(2027, 12, 5), Anniversaries.nextLunar(d(2026, 12, 17), 11, 8))
        // 腊月初八：2026 农历年腊月初八 = 2027-01-15
        assertEquals(d(2027, 1, 15), Anniversaries.nextLunar(d(2026, 12, 17), 12, 8))
        // 农历新年：正月初一
        assertEquals(d(2027, 2, 6), Anniversaries.nextLunar(d(2026, 12, 17), 1, 1))
    }

    @Test
    fun nextLunar_day30ClampsToMonthEnd() {
        // 2026 年腊月只有 29 天：腊月三十被夹到腊月廿九 = 2027-02-05
        assertEquals(d(2027, 2, 5), Anniversaries.nextLunar(d(2026, 12, 17), 12, 30))
        assertEquals(d(2027, 2, 5), Anniversaries.nextLunar(d(2026, 12, 17), 12, 29))
        // 2026 年六月有 30 天：六月三十 = 2026-08-12
        assertEquals(d(2026, 8, 12), Anniversaries.nextLunar(d(2026, 7, 1), 6, 30))
        val clamped = Anniversaries.lunarToSolarClamped(2027, 12, 30, false)
        assertEquals("2028-01-25", clamped.toYmd())
        val clamped2026 = Anniversaries.lunarToSolarClamped(2026, 12, 30, false)
        assertEquals("2027-02-05", clamped2026.toYmd())
    }

    @Test
    fun nextLunar_leapMonth_fallsBackToNormalMonthWhenMissing() {
        // 2025 年有闰六月：2025-07-01 之后最近的闰六月十五 = 2025-08-08
        assertEquals(d(2025, 8, 8), Anniversaries.nextLunar(d(2025, 7, 1), 6, 15, true))
        // 2026 年没有闰六月：退回平月六月十五 = 2026-07-28
        assertEquals(d(2026, 7, 28), Anniversaries.nextLunar(d(2026, 1, 1), 6, 15, true))
        // 2026-08-01 之后：2026 无闰六月 → 平月六月十五已在 07-28 之前 → 2027 也无闰六月 → 顺延到 2027 年平月六月十五
        val after = Anniversaries.nextLunar(d(2026, 8, 1), 6, 15, true)
        val lib = com.nlf.calendar.Lunar.fromYmd(2027, 6, 15).solar
        assertEquals(LocalDate.of(lib.year, lib.month, lib.day), after)
        assertEquals(2027, after.year)
        val solar = Anniversaries.lunarToSolarClamped(2026, 6, 15, true)
        assertEquals("2026-07-28", solar.toYmd())
    }

    @Test
    fun next_usesKind_andDaysUntil() {
        val lunar = Anniversary("a", "母亲生日", "lunar", 11, 8)
        assertEquals(d(2026, 12, 16), Anniversaries.next(lunar, d(2026, 12, 16)))
        assertEquals(0L, Anniversaries.daysUntil(lunar, d(2026, 12, 16)))
        assertEquals(d(2027, 12, 5), Anniversaries.next(lunar, d(2026, 12, 17)))
        assertEquals(353L, Anniversaries.daysUntil(lunar, d(2026, 12, 17)))

        val solar = Anniversary("b", "结婚纪念日", "solar", 1, 1)
        assertEquals(d(2027, 1, 1), Anniversaries.next(solar, d(2026, 12, 16)))
        assertEquals(16L, Anniversaries.daysUntil(solar, d(2026, 12, 16)))
    }

    @Test
    fun lunarClamped_matchesDirectLibraryForValidDates() {
        // 抽样验证：对每个农历月 1 日，换算结果与库一致且落在合理区间
        for (month in 1..12) {
            val s = Anniversaries.lunarToSolarClamped(2026, month, 1, false)
            val back = com.nlf.calendar.Solar.fromYmd(s.year, s.month, s.day).lunar
            assertEquals(2026, back.year)
            assertEquals(month, back.month)
            assertEquals(1, back.day)
        }
    }
}