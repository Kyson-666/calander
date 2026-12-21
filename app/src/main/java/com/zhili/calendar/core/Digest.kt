package com.zhili.calendar.core

import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 每日宜忌早报（本地通知，默认关闭）。
 *
 * 本模块只提供纯常量与纯函数：偏好键、action、触发时刻计算、通知标题 / 正文生成；
 * 实际闹钟调度、通知发送由提醒层接入，不占用 [com.zhili.calendar.remind.Reminders] 的 24 条计划。
 * 早报内容为传统黄历文化展示，仅供参考，不构成医疗 / 决策建议。
 */
object Digest {

    /** 偏好键（独立于 Reminders 现有键）。 */
    const val PREF_ON: String = "digest_on"

    /** 早报广播 action（独立于现有 REMINDER action）。 */
    const val ACTION_DIGEST: String = "com.zhili.calendar.action.DIGEST"

    /** 早报通知 id（独立于现有通知编号段）。 */
    const val NOTIFY_ID: Int = 7301

    /** 默认关闭。 */
    const val DEFAULT_ON: Boolean = false

    /** 推送时间：每天 08:00（本地时区）。 */
    const val HOUR: Int = 8
    const val MINUTE: Int = 0

    /**
     * 计算下一次触发时刻（纯函数）。
     * - 当天 08:00 尚未到 → 当天 08:00；
     * - 当天 08:00 已到（含恰好 08:00）→ 次日 08:00；
     * - 按 [zone] 换算，跨日 / 跨时区正确。
     */
    fun nextTrigger(now: Instant, zone: ZoneId): ZonedDateTime {
        val zdt = now.atZone(zone)
        var at = LocalDateTime.of(zdt.toLocalDate(), LocalTime.of(HOUR, MINUTE))
        if (!at.isAfter(zdt.toLocalDateTime())) at = at.plusDays(1)
        return at.atZone(zone)
    }

    /** [nextTrigger] 的本地时间重载；默认取系统时区。 */
    fun nextTriggerLocal(now: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
        nextTrigger(now.atZone(zone).toInstant(), zone).toLocalDateTime()

    /** 通知标题（含「知历」）。 */
    @Suppress("UNUSED_PARAMETER")
    fun title(day: DayInfo): String = "知历 · 每日宜忌早报"

    /** 当日「宜」列表文案（以「 · 」连接）。 */
    fun yiText(day: DayInfo): String = day.yi.joinToString(" · ")

    /** 当日「忌」列表文案（以「 · 」连接）。 */
    fun jiText(day: DayInfo): String = day.ji.joinToString(" · ")

    /**
     * 通知正文：首行日期 + 农历，随后「宜」「忌」两行。
     * 示例：
     * ```
     * 12月21日 · 冬月初八
     * 宜：祭祀 · 祈福 · 求嗣
     * 忌：开光 · 出行
     * ```
     */
    fun body(day: DayInfo): String {
        val d = Dates.parse(day.key)
        return buildString {
            append("${d.monthValue}月${d.dayOfMonth}日 · ${day.lunarMonthCn}${day.lunarDayCn}")
            append('\n').append("宜：").append(yiText(day))
            append('\n').append("忌：").append(jiText(day))
        }
    }
}
