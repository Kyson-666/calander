@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.zhili.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhili.calendar.core.DateCell
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.DayInfo
import com.zhili.calendar.core.HolidayMark
import com.zhili.calendar.core.Holidays
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.core.ShichenData
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.math.abs

@Composable
fun CalendarScreen(state: AppState, now: LocalDateTime) {
    val c = LocalZh.current
    val today = now.toLocalDate()
    val todayKey = Dates.key(today)
    val ym = YearMonth.of(state.viewYear, state.viewMonth)
    val cells = remember(state.viewYear, state.viewMonth, state.weekStart) { Dates.monthCells(ym, state.weekStart) }
    val weekCells = remember(state.selected, state.weekStart) { Dates.weekCells(Dates.parse(state.selected), state.weekStart) }
    val marks = remember(state.holidayYears) { Holidays.marks(state.holidayYears.values) }
    val weekLabels = remember(state.weekStart) { Dates.weekdays(state.weekStart) }
    val viewKeys = if (state.viewMode == "week") weekCells.map { it.key } else cells.map { it.key }
    val infos = remember(viewKeys) { viewKeys.associateWith { LunarEngine.day(it) } }
    val selInfo = remember(state.selected) { LunarEngine.day(state.selected) }
    val selDate = Dates.parse(state.selected)
    val selMark = marks[state.selected]

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${state.viewYear}年${state.viewMonth}月",
                fontFamily = Serif, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = c.text
            )
            Spacer(Modifier.width(8.dp))
            Text("${selInfo.yearGz}年 · ${selInfo.zodiac}", fontSize = 11.sp, color = c.text2)
            Spacer(Modifier.weight(1f))
            ZhButton("今天", filled = false) { state.goToday() }
        }

        Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            NavArrow("‹") { state.shift(-1) }
            Spacer(Modifier.width(6.dp))
            NavArrow("›") { state.shift(1) }
            Spacer(Modifier.weight(1f))
            Text(
                "择吉 ›",
                fontSize = 13.sp,
                color = c.accentB,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { state.subPage = "auspicious" }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            )
            Spacer(Modifier.width(8.dp))
            Segmented(listOf("月", "周"), if (state.viewMode == "month") 0 else 1) {
                state.applyViewMode(if (it == 0) "month" else "week")
            }
        }

        Spacer(Modifier.height(8.dp))
        ShichenStrip(state, now)

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            weekLabels.forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, color = c.muted)
            }
        }
        Spacer(Modifier.height(2.dp))

        if (state.viewMode == "month") {
            Column(
                Modifier.fillMaxWidth().pointerInput(state.viewYear, state.viewMonth) {
                    var acc = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { acc = 0f },
                        onDragEnd = {
                            if (abs(acc) > 60f) state.shift(if (acc < 0) 1 else -1)
                            acc = 0f
                        },
                        onDragCancel = { acc = 0f }
                    ) { change, drag ->
                        change.consume()
                        acc += drag
                    }
                }
            ) {
                cells.chunked(7).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { cell ->
                            DayCellView(
                                cell = cell,
                                info = infos.getValue(cell.key),
                                mark = marks[cell.key],
                                selected = cell.key == state.selected,
                                isToday = cell.key == todayKey,
                                flags = state.flags,
                                modifier = Modifier.weight(1f),
                                onClick = { state.select(cell.date) }
                            )
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth()) {
                weekCells.forEach { cell ->
                    DayCellView(
                        cell = cell,
                        info = infos.getValue(cell.key),
                        mark = marks[cell.key],
                        selected = cell.key == state.selected,
                        isToday = cell.key == todayKey,
                        flags = state.flags,
                        modifier = Modifier.weight(1f),
                        height = 62.dp,
                        onClick = { state.select(cell.date) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            ZhCard(Modifier.fillMaxWidth(), padding = 10.dp, radius = 16.dp) {
                weekCells.forEach { cell ->
                    val info = infos.getValue(cell.key)
                    val d = cell.date
                    val on = cell.key == state.selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (on) c.accentSoft else Color.Transparent)
                            .clickable { state.select(d) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("周${Dates.weekdayCN(d)}", fontSize = 10.sp, color = c.muted)
                            Text("${d.dayOfMonth}", fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = if (on) c.accentB else c.text)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            val l1 = buildString {
                                append(info.lunarMonthCn).append(info.lunarDayCn)
                                if (info.jieQi.isNotEmpty()) append(" · ").append(info.jieQi)
                                if (info.festivals.isNotEmpty()) append(" · ").append(info.festivals.joinToString("、"))
                            }
                            Text(l1, fontSize = 12.5.sp, color = c.text, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "宜 ${info.yi.take(4).joinToString(" ")}",
                                fontSize = 10.5.sp, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        SummaryCard(state, selInfo, selDate, selMark, todayKey)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            TermMiniCard(Modifier.weight(1f), selInfo) {
                state.holidayScrollBottom = true
                state.tab = "holiday"
            }
            Spacer(Modifier.width(8.dp))
            HolidayMiniCard(Modifier.weight(1f), state, selInfo) {
                state.holidayScrollBottom = false
                state.tab = "holiday"
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun NavArrow(symbol: String, onClick: () -> Unit) {
    val c = LocalZh.current
    Box(
        Modifier
            .size(30.dp)
            .clip(CircleShape)
            .border(1.dp, c.hairline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = c.accentB, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 2.dp))
    }
}

@Composable
private fun ShichenStrip(state: AppState, now: LocalDateTime) {
    val c = LocalZh.current
    val idx = ShichenData.indexOf(now.hour)
    val sc = ShichenData.of(idx)
    val next = ShichenData.of(ShichenData.nextIndex(idx))
    val elapsed = ShichenData.elapsedSeconds(now.hour, now.minute, now.second)
    val remain = ShichenData.remainingSeconds(now.hour, now.minute, now.second)
    val progress = (elapsed / 7200f).coerceIn(0.01f, 1f)
    val timeText = String.format("%02d:%02d", now.hour, now.minute) + if (state.flags.seconds) String.format(":%02d", now.second) else ""

    ZhCard(Modifier.fillMaxWidth(), onClick = { state.tab = "shichen" }, padding = 12.dp, radius = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(timeText, fontFamily = Serif, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                    Spacer(Modifier.width(7.dp))
                    Text("${sc.branch}时 · ${sc.meridian}当令", fontSize = 12.sp, color = c.accentB, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 3.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (state.flags.tips) sc.phrase else sc.range,
                    fontSize = 10.5.sp, color = c.text2, lineHeight = 15.sp
                )
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(c.text.copy(alpha = 0.08f))) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(Brush.horizontalGradient(listOf(c.accent, c.accent2)))
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(min = 74.dp)) {
                Text("距${next.branch}时", fontSize = 10.sp, color = c.muted)
                Text(ShichenData.fmtCountdown(remain), fontFamily = Serif, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.accentB, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
fun DayCellView(
    cell: DateCell,
    info: DayInfo,
    mark: HolidayMark?,
    selected: Boolean,
    isToday: Boolean,
    flags: DisplayFlags,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    onClick: () -> Unit
) {
    val c = LocalZh.current
    val shape = RoundedCornerShape(10.dp)
    val bg = when {
        selected -> c.accent
        isToday -> c.accentSoft
        else -> Color.Transparent
    }
    var m = modifier.height(height).padding(1.5.dp).clip(shape).background(bg)
    if (isToday && !selected) m = m.border(1.dp, c.accent.copy(alpha = 0.6f), shape)
    Box(
        m.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val numColor = when {
                selected -> c.onAccent
                !cell.inMonth -> c.muted.copy(alpha = 0.5f)
                isToday -> c.accentB
                else -> c.text
            }
            Text(
                "${cell.date.dayOfMonth}",
                fontFamily = Serif, fontSize = if (height > 50.dp) 19.sp else 17.sp, fontWeight = FontWeight.SemiBold,
                color = numColor, lineHeight = if (height > 50.dp) 22.sp else 19.sp
            )
            val sub = when {
                info.kind == "fest" -> info.sub
                info.kind == "term" -> if (flags.term) info.sub else if (flags.lunar) info.lunarDayCn else ""
                else -> if (flags.lunar) info.sub else ""
            }
            if (sub.isNotEmpty()) {
                val subColor = when {
                    selected -> c.onAccent.copy(alpha = 0.85f)
                    info.kind == "term" || info.kind == "fest" -> if (cell.inMonth) c.accent else c.muted.copy(alpha = 0.5f)
                    cell.inMonth -> c.muted
                    else -> c.muted.copy(alpha = 0.5f)
                }
                Text(
                    sub, fontSize = if (height > 50.dp) 10.sp else 9.sp, color = subColor,
                    maxLines = 1, lineHeight = 11.sp
                )
            } else {
                Spacer(Modifier.height(11.dp))
            }
        }
        if (flags.badge && mark != null && cell.inMonth) {
            Text(
                if (mark.type == "rest") "休" else "班",
                fontSize = 8.sp, fontWeight = FontWeight.Bold, lineHeight = 9.sp,
                color = when {
                    selected -> c.onAccent
                    mark.type == "rest" -> c.holiday
                    else -> c.workday
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 3.dp)
            )
        }
    }
}

@Composable
private fun SummaryCard(state: AppState, info: DayInfo, date: LocalDate, mark: HolidayMark?, todayKey: String) {
    val c = LocalZh.current
    val daysFromToday = Dates.diffDays(todayKey, info.key)
    ZhCard(Modifier.fillMaxWidth(), onClick = { state.sheet = "detail" }, padding = 14.dp, radius = 18.dp) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${info.lunarMonthCn}${info.lunarDayCn}",
                        fontFamily = Serif, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = c.text
                    )
                    when {
                        daysFromToday == 0L -> Pill("今天", c.accent, filled = true)
                        mark != null -> Pill(if (mark.type == "rest") "休 · ${mark.name}" else "班 · ${mark.name}", if (mark.type == "rest") c.holiday else c.workday)
                        info.festivals.isNotEmpty() -> Pill(info.festivals[0], c.accent)
                        info.jieQi.isNotEmpty() -> Pill(info.jieQi, c.accent)
                        else -> {}
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "${date.year}年${date.monthValue}月${date.dayOfMonth}日 · 周${Dates.weekdayCN(date)} · ${info.yearGz}年 ${info.monthGz}月 ${info.dayGz}日",
                    fontSize = 11.sp, color = c.text2
                )
            }
            Text("详情 ›", fontSize = 12.sp, color = c.accentB, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp, top = 4.dp))
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Top) {
            Text("宜", color = c.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 1.5.dp))
            Spacer(Modifier.width(6.dp))
            Text(info.yi.joinToString(" · "), color = c.text2, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Top) {
            Text("忌", color = c.holiday, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 1.5.dp))
            Spacer(Modifier.width(6.dp))
            Text(info.ji.joinToString(" · "), color = c.text2, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun TermMiniCard(modifier: Modifier, info: DayInfo, onClick: () -> Unit) {
    val c = LocalZh.current
    val next = info.nextTerm
    val nextDate = Dates.parse(next.date)
    val days = Dates.diffDays(info.key, next.date)
    ZhCard(modifier, onClick = onClick, padding = 11.dp, radius = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (info.jieQi.isNotEmpty()) "今日节气" else "下一节气", fontSize = 10.sp, color = c.muted)
            Spacer(Modifier.weight(1f))
            Text("›", fontSize = 13.sp, color = c.muted)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            if (info.jieQi.isNotEmpty()) "${info.jieQi} ${info.prevTerm.time}" else "${next.name} ${nextDate.monthValue}.${nextDate.dayOfMonth}",
            fontFamily = Serif, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text, lineHeight = 21.sp
        )
        Text(
            if (info.jieQi.isNotEmpty()) "下一节气 ${next.name} · ${days} 天后" else "${next.time} 交节 · ${if (days == 0L) "今天" else "${days} 天后"}",
            fontSize = 10.5.sp, color = c.accentB, modifier = Modifier.padding(top = 2.dp), lineHeight = 15.sp
        )
    }
}

@Composable
private fun HolidayMiniCard(modifier: Modifier, state: AppState, info: DayInfo, onClick: () -> Unit) {
    val c = LocalZh.current
    val occ = remember(info.key, state.holidayYears) { Holidays.next(info.key, state.holidayYears.values) }
    ZhCard(modifier, onClick = onClick, padding = 11.dp, radius = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (occ?.current == true) "假期中" else "最近假日", fontSize = 10.sp, color = c.muted)
            Spacer(Modifier.weight(1f))
            Text("›", fontSize = 13.sp, color = c.muted)
        }
        Spacer(Modifier.height(3.dp))
        if (occ == null) {
            Text("暂无假日数据", fontFamily = Serif, fontSize = 16.sp, color = c.text)
            Text("可在「我的」导入数据包", fontSize = 10.5.sp, color = c.muted, modifier = Modifier.padding(top = 2.dp))
        } else {
            val it = occ.item
            val sd = Dates.parse(it.start)
            val ed = Dates.parse(it.end)
            Text("${it.name} ${it.days} 天", fontFamily = Serif, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text, lineHeight = 21.sp)
            val line = if (occ.current) "第 ${occ.dayIndex} 天 / 共 ${it.days} 天"
            else "${sd.monthValue}.${sd.dayOfMonth}–${ed.monthValue}.${ed.dayOfMonth} · ${occ.inDays} 天后"
            Text(line, fontSize = 10.5.sp, color = c.accentB, modifier = Modifier.padding(top = 2.dp), lineHeight = 15.sp)
        }
    }
}