package com.zhili.calendar.core

import com.nlf.calendar.Lunar
import com.nlf.calendar.LunarMonth
import com.nlf.calendar.Solar
import java.time.LocalDate

/** 农历生日 / 纪念日。kind: "solar" 公历每年重复，"lunar" 农历每年重复 */
data class Anniversary(
    val id: String,
    val title: String,
    val kind: String,
    val month: Int,
    val day: Int,
    val year: Int? = null,
    val leap: Boolean = false,
    val remind: Boolean = true
)

object Anniversaries {
    fun nextSolar(from: LocalDate, month: Int, day: Int): LocalDate {
        var y = from.year
        var d = safeSolarDate(y, month, day)
        if (d.isBefore(from)) {
            y += 1
            d = safeSolarDate(y, month, day)
        }
        return d
    }

    /** 2 月 29 日在平年顺延到 2 月 28 日 */
    private fun safeSolarDate(y: Int, month: Int, day: Int): LocalDate {
        val len = java.time.YearMonth.of(y, month.coerceIn(1, 12)).lengthOfMonth()
        return LocalDate.of(y, month.coerceIn(1, 12), day.coerceIn(1, len))
    }

    fun lunarToSolarClamped(lunarYear: Int, month: Int, day: Int, leap: Boolean): Solar {
        if (leap) {
            try {
                val cnt = LunarMonth.fromYm(lunarYear, -month).dayCount
                return Lunar.fromYmd(lunarYear, -month, minOf(day, cnt)).solar
            } catch (e: Exception) {
                // 当年没有该闰月，按平月处理
            }
        }
        val cnt = LunarMonth.fromYm(lunarYear, month).dayCount
        return Lunar.fromYmd(lunarYear, month, minOf(day, cnt)).solar
    }

    fun nextLunar(from: LocalDate, month: Int, day: Int, leap: Boolean = false): LocalDate {
        val s = Solar.fromYmd(from.year, from.monthValue, from.dayOfMonth)
        val lunarYear = s.lunar.year
        for (y in intArrayOf(lunarYear, lunarYear + 1)) {
            val sol = lunarToSolarClamped(y, month, day, leap)
            val d = LocalDate.of(sol.year, sol.month, sol.day)
            if (!d.isBefore(from)) return d
        }
        val sol = lunarToSolarClamped(lunarYear + 2, month, day, leap)
        return LocalDate.of(sol.year, sol.month, sol.day)
    }

    fun next(a: Anniversary, from: LocalDate): LocalDate =
        if (a.kind == "lunar") nextLunar(from, a.month, a.day, a.leap) else nextSolar(from, a.month, a.day)

    /** 下一年（用于计算倒数第二次以展示「已过」状态可选，当前未用） */
    fun daysUntil(a: Anniversary, from: LocalDate): Long = Dates.diffDays(Dates.key(from), Dates.key(next(a, from)))
}