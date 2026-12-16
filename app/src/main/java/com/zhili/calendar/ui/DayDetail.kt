package com.zhili.calendar.ui

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhili.calendar.core.Anniversaries
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.DayInfo
import com.zhili.calendar.core.Holidays
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.core.ShichenData
import com.zhili.calendar.share.PosterRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailSheet(state: AppState, now: LocalDateTime) {
    val c = LocalZh.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val info = remember(state.selected) { LunarEngine.day(state.selected) }
    val date = Dates.parse(state.selected)
    val todayKey = Dates.key(now.toLocalDate())
    val marks = remember(state.holidayYears) { Holidays.marks(state.holidayYears.values) }
    val mark = marks[state.selected]
    val annivHit = remember(state.selected, state.anniversaries) {
        val today = now.toLocalDate()
        state.anniversaries.map { it to Anniversaries.next(it, today) }.filter { Dates.key(it.second) == state.selected }
    }
    val daysFromToday = Dates.diffDays(todayKey, state.selected)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { state.sheet = "" },
        sheetState = sheetState,
        containerColor = c.bgMid,
        contentColor = c.text,
        scrimColor = c.scrim,
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 4.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.muted.copy(alpha = 0.5f)))
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                var any = false
                if (info.jieQi.isNotEmpty()) {
                    Pill("节气 · ${info.jieQi}", c.accent)
                    Spacer(Modifier.width(6.dp))
                    any = true
                }
                info.festivals.forEach {
                    Pill(it, c.accent)
                    Spacer(Modifier.width(6.dp))
                    any = true
                }
                if (mark != null) {
                    Pill(
                        (if (mark.type == "rest") "休 · " else "班 · ") + mark.name,
                        if (mark.type == "rest") c.holiday else c.workday
                    )
                    Spacer(Modifier.width(6.dp))
                    any = true
                }
                if (annivHit.isNotEmpty()) {
                    Pill("纪念日 · ${annivHit[0].first.title}", c.accent2)
                    Spacer(Modifier.width(6.dp))
                    any = true
                }
                if (!any) Pill("万年历", c.muted)
            }
            Spacer(Modifier.height(10.dp))
            Text("${info.lunarMonthCn}${info.lunarDayCn}", fontFamily = Serif, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = c.text)
            Spacer(Modifier.height(4.dp))
            Text(
                "${date.year}年${date.monthValue}月${date.dayOfMonth}日 · 星期${Dates.weekdayCN(date)}" +
                    when {
                        daysFromToday == 0L -> " · 今天"
                        daysFromToday > 0 -> " · ${daysFromToday} 天后"
                        else -> " · ${-daysFromToday} 天前"
                    },
                fontSize = 12.5.sp, color = c.text2
            )
            Spacer(Modifier.height(3.dp))
            Text("${info.yearGz}年 · ${info.monthGz}月 · ${info.dayGz}日 · 属${info.zodiac}", fontSize = 12.sp, color = c.muted)

            Spacer(Modifier.height(14.dp))
            // 宜忌
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircleBadge("宜", c.accent)
                            Spacer(Modifier.width(8.dp))
                            Text("今日所宜", fontSize = 11.sp, color = c.muted)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(info.yi.joinToString("  "), fontSize = 13.sp, color = c.text, lineHeight = 20.sp)
                    }
                    Box(Modifier.padding(horizontal = 10.dp).width(1.dp).fillMaxHeight().background(c.hairline))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircleBadge("忌", c.holiday)
                            Spacer(Modifier.width(8.dp))
                            Text("今日所忌", fontSize = 11.sp, color = c.muted)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(info.ji.joinToString("  "), fontSize = 13.sp, color = c.text, lineHeight = 20.sp)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            // 节气
            val next = info.nextTerm
            val nextDate = Dates.parse(next.date)
            val prev = info.prevTerm
            val prevDate = Dates.parse(prev.date)
            val toNext = Dates.diffDays(info.key, next.date)
            val fromPrev = Dates.diffDays(prev.date, info.key)
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (info.jieQi.isNotEmpty()) "今日节气" else "下一节气", fontSize = 10.5.sp, color = c.muted)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (info.jieQi.isNotEmpty()) "${info.jieQi} · ${prev.time} 交节" else "${next.name} · ${nextDate.monthValue}月${nextDate.dayOfMonth}日 ${next.time}",
                            fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.text
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (info.jieQi.isNotEmpty()) "下一节气 ${next.name} ${nextDate.monthValue}月${nextDate.dayOfMonth}日 · ${toNext} 天后"
                            else "还有 ${toNext} 天 · 当前节气「${prev.name}」第 ${fromPrev + 1} 天（${prevDate.monthValue}月${prevDate.dayOfMonth}日 ${prev.time} 交节）",
                            fontSize = 11.sp, color = c.accentB, lineHeight = 16.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.width(52.dp).height(52.dp).clip(CircleShape).background(c.accentSoft).border(1.dp, c.accentLine, CircleShape), contentAlignment = Alignment.Center) {
                        Text(if (info.jieQi.isNotEmpty()) info.jieQi else next.name, fontFamily = Serif, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.accentB)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            // 黄历信息
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                val items = listOf(
                    "值神" to "${info.tianShen} · ${info.tianShenType} · ${info.tianShenLuck}",
                    "十二建星" to "${info.zhiXing}日",
                    "冲煞" to "${info.chong} · 煞${info.sha}",
                    "星宿" to "${info.xiu} · ${info.xiuLuck}",
                    "胎神占方" to info.tai,
                    "纳音" to info.naYin
                )
                items.chunked(2).forEachIndexed { idx, pair ->
                    if (idx > 0) Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        pair.forEach { (k, v) ->
                            Column(Modifier.weight(1f)) {
                                Text(k, fontSize = 10.5.sp, color = c.muted)
                                Text(v, fontSize = 13.5.sp, color = c.text, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
                Spacer(Modifier.height(10.dp))
                Text("彭祖百忌", fontSize = 10.5.sp, color = c.muted)
                Spacer(Modifier.height(3.dp))
                Text("${info.pengZuGan}　${info.pengZuZhi}", fontSize = 12.5.sp, color = c.text2, lineHeight = 19.sp)
            }

            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                ZhButton("＋ 添加到日程", Modifier.weight(1f), filled = false) {
                    val ok = addToSystemCalendar(ctx, info, date)
                    state.say(if (ok) "已打开系统日历，确认即可保存" else "未找到可用的系统日历应用")
                }
                Spacer(Modifier.width(10.dp))
                ZhButton("生成日签并分享", Modifier.weight(1f)) {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            try {
                                val f = PosterRenderer.buildPoster(ctx, state.prefs, info, date, LocalDateTime.now())
                                PosterRenderer.shareFile(ctx, f, "image/png", "分享知历日签")
                                true
                            } catch (e: Exception) {
                                false
                            }
                        }
                        state.say(if (ok) "日签已生成" else "日签生成失败")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "宜忌、值神、胎神、彭祖百忌等出自传统历法文献，为传统文化展示，仅供参考；节气交节时刻为北京时间（UTC+8）。",
                fontSize = 10.5.sp, color = c.muted, lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun CircleBadge(text: String, color: Color) {
    Box(
        Modifier.width(26.dp).height(26.dp).clip(CircleShape).background(color.copy(alpha = 0.14f)).border(1.dp, color.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

/** 调起系统日历的新建日程界面（无需任何日历权限） */
fun addToSystemCalendar(ctx: Context, info: DayInfo, date: LocalDate): Boolean {
    return try {
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val title = "农历${info.lunarMonthCn}${info.lunarDayCn}" + (if (info.jieQi.isNotEmpty()) " · ${info.jieQi}" else if (info.festivals.isNotEmpty()) " · ${info.festivals[0]}" else "")
        val i = Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            .putExtra(CalendarContract.Events.TITLE, title)
            .putExtra(
                CalendarContract.Events.DESCRIPTION,
                "${info.yearGz}年 ${info.monthGz}月 ${info.dayGz}日 · 值神${info.tianShen}（${info.tianShenType}）\n宜：${info.yi.joinToString("、")}\n忌：${info.ji.joinToString("、")}\n—— 来自知历"
            )
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        true
    } catch (e: Exception) {
        false
    }
}