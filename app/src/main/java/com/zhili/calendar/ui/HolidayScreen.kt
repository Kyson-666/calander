@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.zhili.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhili.calendar.core.CultureContent
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.HolidayItem
import com.zhili.calendar.core.Holidays
import com.zhili.calendar.core.LunarEngine
import kotlinx.coroutines.delay
import java.time.LocalDateTime

private fun fmtMD(key: String): String {
    val d = Dates.parse(key)
    return "${d.monthValue}月${d.dayOfMonth}日"
}

private fun fmtMDW(key: String): String {
    val d = Dates.parse(key)
    return "${d.monthValue}月${d.dayOfMonth}日（周${Dates.weekdayCN(d)}）"
}

private fun fmtRange(item: HolidayItem): String {
    val s = Dates.parse(item.start)
    val e = Dates.parse(item.end)
    return if (s.monthValue == e.monthValue) "${s.monthValue}月${s.dayOfMonth}日 – ${e.dayOfMonth}日"
    else "${s.monthValue}月${s.dayOfMonth}日 – ${e.monthValue}月${e.dayOfMonth}日"
}

@Composable
fun HolidayScreen(state: AppState, now: LocalDateTime) {
    val c = LocalZh.current
    val today = now.toLocalDate()
    val todayKey = Dates.key(today)
    val years = state.holidayYears
    val yearList = years.keys.sorted()
    val selYear = if (state.holidayYear in years) state.holidayYear else (yearList.lastOrNull() ?: today.year)
    val hy = years[selYear]
    val occ = remember(todayKey, years) { Holidays.next(todayKey, years.values) }
    val todayInfo = remember(todayKey) { LunarEngine.day(todayKey) }
    val scroll = rememberScrollState()

    LaunchedEffect(state.holidayScrollBottom) {
        if (state.holidayScrollBottom) {
            delay(120)
            scroll.animateScrollTo(scroll.maxValue)
            state.holidayScrollBottom = false
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("节假日", fontFamily = Serif, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = c.text)
            Spacer(Modifier.width(8.dp))
            Text("国务院办公厅放假安排 · 自动更新", fontSize = 11.sp, color = c.text2, modifier = Modifier.padding(bottom = 3.dp))
        }
        Spacer(Modifier.height(10.dp))

        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            yearList.forEach { y ->
                val on = y == selYear
                val shape = RoundedCornerShape(50)
                var m = Modifier.clip(shape).background(if (on) c.accent else c.text.copy(alpha = 0.05f))
                if (!on) m = m.border(1.dp, c.hairline, shape)
                Box(m.clickable { state.applyHolidayYear(y) }.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text("$y 年", fontSize = 12.sp, color = if (on) c.onAccent else c.text2, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }

        if (occ != null) {
            Spacer(Modifier.height(12.dp))
            val item = occ.item
            ZhCard(Modifier.fillMaxWidth(), padding = 16.dp, borderColor = c.accentLine) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (occ.current) "正在放假" else "下一个法定假日", fontSize = 11.sp, color = c.muted)
                        Spacer(Modifier.height(4.dp))
                        Text(item.name, fontFamily = Serif, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = c.text)
                        Spacer(Modifier.height(4.dp))
                        Text("${fmtRange(item)} · 共 ${item.days} 天", fontSize = 12.sp, color = c.text2)
                        if (item.work.isNotEmpty()) {
                            Text("调休上班：${item.work.joinToString("、") { fmtMD(it) }}", fontSize = 11.sp, color = c.workday, modifier = Modifier.padding(top = 3.dp))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        if (occ.current) {
                            Text("${occ.dayIndex}", fontFamily = Serif, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = c.accent)
                            Text("共 ${item.days} 天", fontSize = 10.5.sp, color = c.muted)
                        } else {
                            Text("${occ.inDays}", fontFamily = Serif, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = c.accent)
                            Text("天后", fontSize = 10.5.sp, color = c.muted)
                        }
                    }
                }
            }
        }

        if (hy != null) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${hy.year} 年放假安排", fontSize = 13.sp, color = c.text, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text(if (hy.pub.isNotBlank()) "${hy.doc} · ${hy.pub} 发布" else hy.doc, fontSize = 10.sp, color = c.muted, textAlign = TextAlign.End)
            }
            Spacer(Modifier.height(8.dp))
            hy.items.forEach { item ->
                val inHoliday = todayKey >= item.start && todayKey <= item.end
                val status = when {
                    inHoliday -> "放假中 · 第 ${Dates.diffDays(item.start, todayKey) + 1} 天"
                    todayKey < item.start -> "${Dates.diffDays(todayKey, item.start)} 天后"
                    else -> "已结束"
                }
                ZhCard(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    onClick = {
                        val target = if (inHoliday) today else Dates.parse(item.start)
                        state.select(target)
                        state.tab = "calendar"
                    },
                    padding = 13.dp, radius = 16.dp,
                    borderColor = if (inHoliday) c.accentLine else null
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.name, fontFamily = Serif, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = c.text)
                                Pill("${item.days} 天", c.accent)
                                if (inHoliday) {
                                    Pill("放假中", c.accent, filled = true)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(fmtRange(item), fontSize = 12.sp, color = c.text2)
                            if (item.work.isNotEmpty()) {
                                Spacer(Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.Top) {
                                    Pill("班", c.workday, fontSize = 9.sp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(item.work.joinToString("、") { fmtMDW(it) }, fontSize = 11.sp, color = c.workday, lineHeight = 15.sp, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(status, fontSize = 10.5.sp, color = if (inHoliday) c.accentB else c.muted)
                            Spacer(Modifier.height(2.dp))
                            Text("›", fontSize = 15.sp, color = c.muted)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("${selYear} 年 · 二十四节气", fontSize = 13.sp, color = c.text, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text("交节时刻为北京时间（UTC+8）", fontSize = 10.5.sp, color = c.muted)
        Spacer(Modifier.height(8.dp))
        val terms = remember(selYear) { LunarEngine.termsOfYear(selYear) }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            terms.forEach { t ->
                val isNow = t.name == todayInfo.prevTerm.name && t.date == todayInfo.prevTerm.date
                val isNext = t.name == todayInfo.nextTerm.name && t.date == todayInfo.nextTerm.date
                val shape = RoundedCornerShape(12.dp)
                var m = Modifier.width(84.dp).clip(shape).background(if (isNow) c.accentSoft else c.panel.copy(alpha = 0.45f))
                m = m.border(1.dp, if (isNow) c.accentLine else c.hairline, shape)
                Column(
                    m.clickable { state.openCulture("term", t.name) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(t.name, fontFamily = Serif, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (isNow) c.accentB else c.text)
                    Spacer(Modifier.height(2.dp))
                    Text(fmtMD(t.date), fontSize = 10.sp, color = c.muted)
                    Text(t.time, fontSize = 10.sp, color = if (isNow) c.accentB else c.text2)
                    if (isNow || isNext) {
                        Spacer(Modifier.height(3.dp))
                        Text(if (isNow) "当前" else "下一", fontSize = 8.5.sp, color = c.accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        SectionLabel("传统节日")
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CultureContent.FEST_ORDER.forEach { name ->
                val sub = CultureContent.festivalSub(name) ?: ""
                val shape = RoundedCornerShape(12.dp)
                var m = Modifier.width(84.dp).clip(shape).background(c.panel.copy(alpha = 0.45f))
                m = m.border(1.dp, c.hairline, shape)
                Column(
                    m.clickable { state.openCulture("fest", name) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(name, fontFamily = Serif, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                    Spacer(Modifier.height(2.dp))
                    Text(sub, fontSize = 9.5.sp, color = c.muted, lineHeight = 13.sp)
                    Text("习俗 ›", fontSize = 9.sp, color = c.accentB, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "数据来源：内置 2026、2027 年放假安排；新一年安排发布后由应用自动联网更新（依据国务院办公厅公开通知整理）。节气时刻为北京时间（UTC+8）本地计算。",
            fontSize = 10.5.sp, color = c.muted, lineHeight = 16.sp
        )
        Spacer(Modifier.height(14.dp))
    }
}