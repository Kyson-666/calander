package com.zhili.calendar.core

import com.nlf.calendar.Lunar
import com.nlf.calendar.LunarMonth
import com.nlf.calendar.Solar
import java.time.LocalDate

/** 农历生日 / 纪念日。kind: "solar" 公历每年重复，"lunar" 农历每年重复；year 非空表示单次纪念日 */
data class Anniversary(
    val id: String,
    val title: String,
    val kind: String,
    val month: Int,
    val day: Int,
    val year: Int? = null,
    val leap: Boolean = false,
    val remind: Boolean = true,
    /** 是否被标记为桌面组件展示项（JSON 向后兼容旧数据：缺省为 false） */
    val onWidget: Boolean = false
)

/** 桌面纪念日组件的展示状态（纯数据，渲染层只负责绘制）。 */
data class AnnivWidgetState(
    val anniversary: Anniversary?,
    val mode: Mode,
    /** 大标签：还有 / 已 / 就是今天；空态为空串 */
    val label: String,
    /** 下一次到来的日期（倒数 / 当天）；正计时为开始日期；空态为 null */
    val target: LocalDate?,
    /** 倒数天数 / 已过天数；当天为 0 */
    val days: Long,
    val title: String,
    /** 公历日期 + 农历 / 星期副文案 */
    val dateLabel: String,
    /** 祝福语 / 正计时副文案 */
    val wish: String
) {
    enum class Mode { TODAY, COUNTDOWN, ELAPSED, EMPTY }

    val isEmpty: Boolean get() = mode == Mode.EMPTY
}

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

    /** 单次纪念日的起始公历日期；农历按当年换算并夹到月末，每年纪念日兜底为下一次公历日期 */
    fun singleStart(a: Anniversary): LocalDate {
        val y = a.year ?: return nextSolar(from = LocalDate.now(), a.month, a.day)
        return if (a.kind == "lunar") {
            val sol = lunarToSolarClamped(y, a.month, a.day, a.leap)
            LocalDate.of(sol.year, sol.month, sol.day)
        } else safeSolarDate(y, a.month, a.day)
    }

    private fun lunarLabel(d: LocalDate): String {
        val info = LunarEngine.day(Dates.key(d))
        return "${info.lunarMonthCn}${info.lunarDayCn} · 周${Dates.weekdayCN(d)}"
    }

    private fun dateLabel(d: LocalDate): String =
        "${d.year}年${d.monthValue}月${d.dayOfMonth}日 · ${lunarLabel(d)}"

    /** 计算单条纪念日在给定日期的组件状态：每年 / 单次已过 / 未到 / 当天。 */
    fun stateFor(a: Anniversary, from: LocalDate): AnnivWidgetState {
        if (a.year == null) {
            val target = next(a, from)
            val days = Dates.diffDays(Dates.key(from), Dates.key(target))
            return if (days == 0L) todayState(a, target) else countdownState(a, target, days)
        }
        val start = singleStart(a)
        return when {
            start.isEqual(from) -> todayState(a, start)
            start.isAfter(from) -> countdownState(a, start, Dates.diffDays(Dates.key(from), Dates.key(start)))
            else -> elapsedState(a, start, Dates.diffDays(Dates.key(start), Dates.key(from)))
        }
    }

    private fun todayState(a: Anniversary, d: LocalDate) = AnnivWidgetState(
        anniversary = a, mode = AnnivWidgetState.Mode.TODAY, label = "就是今天",
        target = d, days = 0L, title = a.title, dateLabel = lunarLabel(d),
        wish = "祝 ${a.title} 顺遂喜乐"
    )

    private fun countdownState(a: Anniversary, d: LocalDate, days: Long) = AnnivWidgetState(
        anniversary = a, mode = AnnivWidgetState.Mode.COUNTDOWN, label = "还有",
        target = d, days = days, title = a.title, dateLabel = dateLabel(d),
        wish = "静待 ${a.title} 到来"
    )

    private fun elapsedState(a: Anniversary, d: LocalDate, days: Long) = AnnivWidgetState(
        anniversary = a, mode = AnnivWidgetState.Mode.ELAPSED, label = "已",
        target = d, days = days, title = a.title,
        dateLabel = "${d.year}年${d.monthValue}月${d.dayOfMonth}日",
        wish = "铭记这段时光"
    )

    private fun emptyState() = AnnivWidgetState(
        anniversary = null, mode = AnnivWidgetState.Mode.EMPTY, label = "",
        target = null, days = 0L, title = "", dateLabel = "", wish = ""
    )

    /**
     * 选择桌面组件展示的纪念日：
     * 指定 pinned id 优先；未指定 / 失效则自动选最近即将到来的；全部已过则取最近正计时；无数据返回空态。
     * 同一时间只展示 1 个。
     */
    fun selectForWidget(list: List<Anniversary>, pinnedId: String?, from: LocalDate): AnnivWidgetState {
        if (list.isEmpty()) return emptyState()
        val pinned = pinnedId?.takeIf { it.isNotBlank() }?.let { pid -> list.firstOrNull { it.id == pid } }
        val candidates = listOfNotNull(pinned).ifEmpty { list }
        val states = candidates.map { stateFor(it, from) }
        return states.filter { it.mode != AnnivWidgetState.Mode.ELAPSED }.minByOrNull { it.days }
            ?: states.minByOrNull { it.days }!!
    }
}