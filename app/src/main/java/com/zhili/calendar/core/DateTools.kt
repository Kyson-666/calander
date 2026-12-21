package com.zhili.calendar.core

import com.nlf.calendar.Lunar
import com.nlf.calendar.LunarMonth
import com.nlf.calendar.LunarYear
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 某日的公农历视图（公历 → 农历结果）。
 *
 * @param solarKey 公历日期键 yyyy-MM-dd
 * @param solarDate 公历日期
 * @param weekdayCN 星期单字（日/一/二/三/四/五/六），展示时由 UI 拼接「周」/「星期」
 * @param lunarMonthCn 农历月名（含「闰」前缀），如「闰六月」
 * @param lunarDayCn 农历日名，如「廿三」
 * @param yearGz 年干支
 * @param monthGz 月干支
 * @param dayGz 日干支
 * @param zodiac 生肖
 * @param jieQi 节气名，无则为「—」
 * @param festivals 节日列表（已缩写）
 * @param festivalText 节日文案，无则为「—」
 */
data class CalendarView(
    val solarKey: String,
    val solarDate: LocalDate,
    val weekdayCN: String,
    val lunarMonthCn: String,
    val lunarDayCn: String,
    val yearGz: String,
    val monthGz: String,
    val dayGz: String,
    val zodiac: String,
    val jieQi: String,
    val festivals: List<String>,
    val festivalText: String
)

/** 农历 → 公历换算结果；非法日期返回可判定的失败，绝不产生错误日期 */
sealed class LunarConvertResult {
    /** 换算成功，[view] 为公农历视图 */
    data class Success(val view: CalendarView) : LunarConvertResult()

    /** 换算失败，[reason] 为中文原因 */
    data class Invalid(val reason: String) : LunarConvertResult()
}

/** 日期间隔结果。 */
data class GapResult(
    val start: LocalDate,
    val end: LocalDate,
    /** 相差天数（结束日 - 开始日，含开始日、不含结束日） */
    val totalDays: Long,
    /** 工作日天数（已排除法定休假日、计入调休上班日） */
    val workdays: Int,
    /** 是否存在超出内置放假数据范围、按周一至周五估算的天数 */
    val estimated: Boolean,
    /** 工作日口径说明文案 */
    val note: String
)

/** 日期推算结果。 */
data class ShiftResult(
    val base: LocalDate,
    /** 方向：1 往后推，-1 往前推 */
    val direction: Int,
    /** 夹取到 0..9999 的天数 */
    val offset: Int,
    val view: CalendarView
)

/** 节气视图。 */
data class TermView(
    val name: String,
    val date: LocalDate,
    val dateKey: String,
    /** 交节时刻 HH:mm（北京时间） */
    val time: String,
    /** 距 [date] 的倒计时天数；当天交节为 0 */
    val countdownDays: Long,
    /** 三候名称（由内容模块补齐，本模块默认为空） */
    val hou: List<String> = emptyList()
)

/** 传统节日视图。 */
data class FestivalView(
    val name: String,
    val date: LocalDate,
    val dateKey: String,
    /** 农历说明，如「正月初一」 */
    val lunarLabel: String,
    val countdownDays: Long
)

/**
 * 日期工具：公农历双向换算、日期间隔与工作日、日期推算、节气与节日倒数。
 * 全部为纯函数；农历 → 公历使用 lunar-java 校验闰月与大小月，非法日期返回失败。
 */
object DateTools {

    /** 传统节日目标清单（与原型 FEST_ORDER 一致） */
    private val FEST_TARGET: Set<String> = setOf(
        "春节", "元宵", "龙抬头", "清明", "端午", "七夕", "中秋", "重阳", "腊八", "除夕", "元旦"
    )

    /** 节日原名 → 标准名别名映射，兼容 lunar-java 原始名与既有缩写 */
    private val FEST_ALIAS: Map<String, String> = mapOf(
        "春节" to "春节", "元宵节" to "元宵", "元宵" to "元宵",
        "龙头节" to "龙抬头", "龙抬头" to "龙抬头",
        "清明节" to "清明", "清明" to "清明",
        "端午节" to "端午", "端午" to "端午",
        "七夕节" to "七夕", "七夕" to "七夕",
        "中秋节" to "中秋", "中秋" to "中秋",
        "重阳节" to "重阳", "重阳" to "重阳",
        "腊八节" to "腊八", "腊八" to "腊八",
        "除夕" to "除夕", "元旦节" to "元旦", "元旦" to "元旦"
    )

    /** 公历 → 农历视图 */
    fun solarToLunar(date: LocalDate): CalendarView {
        val info = LunarEngine.day(Dates.key(date))
        val festivals = info.festivals
        return CalendarView(
            solarKey = info.key,
            solarDate = date,
            weekdayCN = Dates.weekdayCN(date),
            lunarMonthCn = info.lunarMonthCn,
            lunarDayCn = info.lunarDayCn,
            yearGz = info.yearGz,
            monthGz = info.monthGz,
            dayGz = info.dayGz,
            zodiac = info.zodiac,
            jieQi = info.jieQi.ifBlank { "—" },
            festivals = festivals,
            festivalText = festivals.joinToString("、").ifBlank { "—" }
        )
    }

    /**
     * 农历 → 公历换算。
     *
     * @param year 农历年
     * @param month 农历月 1..12
     * @param day 农历日 1..30
     * @param leap 是否闰月；该年无此闰月时返回失败
     */
    fun lunarToSolar(year: Int, month: Int, day: Int, leap: Boolean): LunarConvertResult {
        if (month !in 1..12) return LunarConvertResult.Invalid("月份须在 1–12 之间")
        if (day !in 1..30) return LunarConvertResult.Invalid("日期须在 1–30 之间")

        val leapMonth = try {
            LunarYear.fromYear(year).leapMonth
        } catch (e: Exception) {
            return LunarConvertResult.Invalid("农历年份 $year 无法识别")
        }
        if (leap && leapMonth != month) {
            return LunarConvertResult.Invalid("${year}年没有闰${month}月")
        }

        val signedMonth = if (leap) -month else month
        val lunarMonth = try {
            LunarMonth.fromYm(year, signedMonth)
        } catch (e: Exception) {
            null
        } ?: return LunarConvertResult.Invalid("农历${month}月不存在")

        val dayCount = lunarMonth.dayCount
        if (day > dayCount) {
            return LunarConvertResult.Invalid("农历${month}月只有 ${dayCount} 天，没有 ${day} 日")
        }

        val lunar = try {
            Lunar.fromYmd(year, signedMonth, day)
        } catch (e: Exception) {
            return LunarConvertResult.Invalid("农历${year}年${if (leap) "闰" else ""}${month}月${day}日不合法")
        }
        // 回算比对，防止库内自动进位到下一月
        if (lunar.month != signedMonth || lunar.day != day) {
            return LunarConvertResult.Invalid("农历${year}年${if (leap) "闰" else ""}${month}月${day}日不合法")
        }

        val solar = lunar.solar
        val date = LocalDate.of(solar.year, solar.month, solar.day)
        return LunarConvertResult.Success(solarToLunar(date))
    }

    /**
     * 日期间隔：相差天数 + 工作日。
     * 工作日口径：含开始日、不含结束日；优先用内置 [Holidays.marks] 排除法定休假日、计入调休上班日；
     * 超出内置数据范围的日期按周一至周五估算，并在 [GapResult.estimated] 标记。
     */
    fun gap(start: LocalDate, end: LocalDate): GapResult {
        val a = if (start.isBefore(end)) start else end
        val b = if (start.isBefore(end)) end else start
        val marks = Holidays.marks(Holidays.BUILTIN.values)

        var workdays = 0
        var estimated = false
        var cursor = a
        while (cursor.isBefore(b)) {
            val key = Dates.key(cursor)
            val mark = marks[key]
            when (mark?.type) {
                "work" -> workdays++
                "rest" -> Unit
                else -> {
                    estimated = true
                    if (Dates.weekdayIndex(cursor) in 1..5) workdays++
                }
            }
            cursor = cursor.plusDays(1)
        }

        val note = if (estimated) "按周一至周五估算" else "已按法定节假日与调休校准"
        return GapResult(
            start = a,
            end = b,
            totalDays = ChronoUnit.DAYS.between(a, b),
            workdays = workdays,
            estimated = estimated,
            note = note
        )
    }

    /**
     * 日期推算：基准日期 ± 0..9999 天（夹取边界）。
     *
     * @param direction 1 往后推，-1 往前推；其它值按往后推处理
     * @param offset 天数，夹取到 0..9999
     */
    fun shift(base: LocalDate, direction: Int, offset: Int): ShiftResult {
        val dir = if (direction < 0) -1 else 1
        val n = offset.coerceIn(0, 9999)
        val date = base.plusDays(dir * n.toLong())
        return ShiftResult(base, dir, n, solarToLunar(date))
    }

    /** 从 [from] 起的下一个节气；当天交节则返回当天节气（倒计时 0）。跨年节气由历法库自动覆盖。 */
    fun nextTerm(from: LocalDate): TermView? {
        val info = LunarEngine.day(Dates.key(from))
        val term = if (info.jieQi.isNotBlank()) {
            LunarEngine.termsOfYear(from.year).firstOrNull { it.name == info.jieQi }
                ?: Term(info.jieQi, Dates.key(from), "—")
        } else {
            info.nextTerm
        }
        val date = Dates.parse(term.date)
        return TermView(
            name = term.name,
            date = date,
            dateKey = term.date,
            time = term.time,
            countdownDays = ChronoUnit.DAYS.between(from, date)
        )
    }

    /**
     * 接下来的传统节日列表（按日期升序去重），范围覆盖约一年。
     *
     * @param from 起始日期（含当天）
     * @param limit 最多返回条数
     */
    fun nextFestivals(from: LocalDate, limit: Int = 6): List<FestivalView> {
        val out = LinkedHashMap<String, FestivalView>()
        var cursor = from
        val end = from.plusDays(400)
        while (!cursor.isAfter(end) && out.size < limit) {
            val info = LunarEngine.day(Dates.key(cursor))
            for (raw in info.festivals) {
                val std = FEST_ALIAS[raw] ?: continue
                if (std !in FEST_TARGET || out.containsKey(std)) continue
                out[std] = FestivalView(
                    name = std,
                    date = cursor,
                    dateKey = info.key,
                    lunarLabel = info.lunarMonthCn + info.lunarDayCn,
                    countdownDays = ChronoUnit.DAYS.between(from, cursor)
                )
            }
            cursor = cursor.plusDays(1)
        }
        return out.values.toList()
    }
}
