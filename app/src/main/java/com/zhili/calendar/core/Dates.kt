package com.zhili.calendar.core

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

object Dates {
    val WEEK_CN = arrayOf("日", "一", "二", "三", "四", "五", "六")

    fun key(d: LocalDate): String = String.format("%04d-%02d-%02d", d.year, d.monthValue, d.dayOfMonth)
    fun key(y: Int, m: Int, d: Int): String = String.format("%04d-%02d-%02d", y, m, d)
    fun parse(key: String): LocalDate = LocalDate.parse(key)
    fun addDays(key: String, n: Long): String = key(parse(key).plusDays(n))
    fun diffDays(a: String, b: String): Long = ChronoUnit.DAYS.between(parse(a), parse(b))

    /** 0 = 周日, 1 = 周一 ... 6 = 周六 */
    fun weekdayIndex(d: LocalDate): Int = d.dayOfWeek.value % 7
    fun weekdayCN(d: LocalDate): String = WEEK_CN[weekdayIndex(d)]

    fun monthCells(ym: YearMonth, weekStart: Int): List<DateCell> {
        val first = ym.atDay(1)
        val offset = if (weekStart == 1) (weekdayIndex(first) + 6) % 7 else weekdayIndex(first)
        val start = first.minusDays(offset.toLong())
        return (0 until 42).map { i ->
            val d = start.plusDays(i.toLong())
            DateCell(key(d), d, YearMonth.from(d) == ym)
        }
    }

    fun weekCells(anchor: LocalDate, weekStart: Int): List<DateCell> {
        val offset = if (weekStart == 1) (weekdayIndex(anchor) + 6) % 7 else weekdayIndex(anchor)
        val start = anchor.minusDays(offset.toLong())
        return (0 until 7).map { i ->
            val d = start.plusDays(i.toLong())
            DateCell(key(d), d, true)
        }
    }

    fun weekdays(weekStart: Int): List<String> =
        if (weekStart == 1) listOf("一", "二", "三", "四", "五", "六", "日")
        else listOf("日", "一", "二", "三", "四", "五", "六")
}

data class DateCell(val key: String, val date: LocalDate, val inMonth: Boolean)