package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DatesTest {
    @Test
    fun keyAndParse() {
        assertEquals("2026-12-16", Dates.key(LocalDate.of(2026, 12, 16)))
        assertEquals("2026-01-05", Dates.key(2026, 1, 5))
        assertEquals(LocalDate.of(2026, 12, 16), Dates.parse("2026-12-16"))
        assertEquals("2027-01-01", Dates.addDays("2026-12-31", 1))
        assertEquals("2026-12-30", Dates.addDays("2026-12-31", -1))
        assertEquals(6L, Dates.diffDays("2026-12-16", "2026-12-22"))
        assertEquals(-6L, Dates.diffDays("2026-12-22", "2026-12-16"))
        assertEquals(0L, Dates.diffDays("2026-12-16", "2026-12-16"))
    }

    @Test
    fun weekday_mapping() {
        assertEquals(3, Dates.weekdayIndex(LocalDate.of(2026, 12, 16)))
        assertEquals(0, Dates.weekdayIndex(LocalDate.of(2026, 12, 20)))
        assertEquals(1, Dates.weekdayIndex(LocalDate.of(2026, 12, 21)))
        assertEquals(6, Dates.weekdayIndex(LocalDate.of(2026, 12, 19)))
        assertEquals("三", Dates.weekdayCN(LocalDate.of(2026, 12, 16)))
        assertEquals("日", Dates.weekdayCN(LocalDate.of(2026, 12, 20)))
        assertEquals("一", Dates.weekdayCN(LocalDate.of(2026, 12, 21)))
        assertEquals(5, Dates.weekdayIndex(LocalDate.of(2027, 1, 1)))
        assertEquals("五", Dates.weekdayCN(LocalDate.of(2027, 1, 1)))
        assertEquals("四", Dates.weekdayCN(LocalDate.of(2026, 10, 1)))
        assertEquals(listOf("一", "二", "三", "四", "五", "六", "日"), Dates.weekdays(1))
        assertEquals(listOf("日", "一", "二", "三", "四", "五", "六"), Dates.weekdays(0))
    }

    @Test
    fun monthCells_december2026_mondayStart() {
        val cells = Dates.monthCells(YearMonth.of(2026, 12), 1)
        assertEquals(42, cells.size)
        assertEquals("2026-11-30", cells.first().key) // 2026-12-01 是周二，周一开头需借 11-30
        assertFalse(cells.first().inMonth)
        assertEquals("2027-01-10", cells.last().key)
        assertEquals(1, Dates.weekdayIndex(cells.first().date))
        assertEquals(31, cells.count { it.inMonth })
        assertEquals("2026-12-01", cells[1].key)
        assertTrue(cells[1].inMonth)
        assertEquals("2026-12-31", cells[31].key)
        assertTrue(cells[31].inMonth)
        assertFalse(cells[32].inMonth)
        assertEquals("2027-01-01", cells[32].key)
        // 连续且无重复
        for (i in 1 until cells.size) assertEquals(cells[i - 1].date.plusDays(1), cells[i].date)
    }

    @Test
    fun monthCells_december2026_sundayStart() {
        val cells = Dates.monthCells(YearMonth.of(2026, 12), 0)
        assertEquals(42, cells.size)
        assertEquals("2026-11-29", cells.first().key)
        assertEquals(0, Dates.weekdayIndex(cells.first().date))
        assertEquals("2026-12-01", cells[2].key)
        assertEquals(31, cells.count { it.inMonth })
        assertEquals("2027-01-09", cells.last().key)
    }

    @Test
    fun monthCells_february2026And2027() {
        val f26 = Dates.monthCells(YearMonth.of(2026, 2), 1)
        assertEquals("2026-01-26", f26.first().key) // 2026-02-01 是周日
        assertEquals(28, f26.count { it.inMonth })
        assertEquals(1, Dates.weekdayIndex(f26.first().date))
        val f27 = Dates.monthCells(YearMonth.of(2027, 2), 1)
        assertEquals("2027-02-01", f27.first().key) // 2027-02-01 是周一
        assertTrue(f27.first().inMonth)
        assertEquals(28, f27.count { it.inMonth })
        val f28 = Dates.monthCells(YearMonth.of(2028, 2), 1)
        assertEquals(29, f28.count { it.inMonth }) // 闰年
    }

    @Test
    fun monthCells_allMonths_satisfyInvariants() {
        var ym = YearMonth.of(2026, 1)
        val end = YearMonth.of(2027, 12)
        while (!ym.isAfter(end)) {
            for (ws in listOf(0, 1)) {
                val cells = Dates.monthCells(ym, ws)
                assertEquals(42, cells.size)
                assertEquals(if (ws == 1) 1 else 0, Dates.weekdayIndex(cells.first().date))
                val firstIdx = cells.indexOfFirst { it.inMonth }
                assertTrue("$ym ws=$ws firstIdx=$firstIdx", firstIdx in 0..6)
                assertEquals("${ym.year}-${ym.monthValue.toString().padStart(2, '0')}-01", cells[firstIdx].key)
                assertEquals(ym.lengthOfMonth(), cells.count { it.inMonth })
                // inMonth 的格子必须连续
                val idxs = cells.indices.filter { cells[it].inMonth }
                assertEquals((idxs.first()..idxs.last()).toList(), idxs)
                for (i in 1 until cells.size) assertEquals(cells[i - 1].date.plusDays(1), cells[i].date)
            }
            ym = ym.plusMonths(1)
        }
    }

    @Test
    fun weekCells_containsAnchorAndStartsOnWeekStart() {
        val anchor = LocalDate.of(2026, 12, 16) // 周三
        val monday = Dates.weekCells(anchor, 1)
        assertEquals(7, monday.size)
        assertEquals("2026-12-14", monday.first().key)
        assertEquals("2026-12-20", monday.last().key)
        assertEquals(1, Dates.weekdayIndex(monday.first().date))
        assertTrue(monday.all { it.inMonth })
        assertTrue(monday.any { it.key == "2026-12-16" })

        val sunday = Dates.weekCells(anchor, 0)
        assertEquals("2026-12-13", sunday.first().key)
        assertEquals("2026-12-19", sunday.last().key)
        assertEquals(0, Dates.weekdayIndex(sunday.first().date))

        // 跨月 / 跨年周
        val cross = Dates.weekCells(LocalDate.of(2026, 12, 31), 1)
        assertEquals("2026-12-28", cross.first().key)
        assertEquals("2027-01-03", cross.last().key)

        // 锚点恰好是周首日
        val onMonday = Dates.weekCells(LocalDate.of(2026, 12, 14), 1)
        assertEquals("2026-12-14", onMonday.first().key)
        val onSunday = Dates.weekCells(LocalDate.of(2026, 12, 20), 0)
        assertEquals("2026-12-20", onSunday.first().key)
        val sundayAsMondayStart = Dates.weekCells(LocalDate.of(2026, 12, 20), 1)
        assertEquals("2026-12-14", sundayAsMondayStart.first().key)
    }
}