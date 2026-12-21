@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.zhili.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhili.calendar.core.CalendarView
import com.zhili.calendar.core.CultureContent
import com.zhili.calendar.core.DateTools
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.LunarConvertResult
import java.time.LocalDate

/**
 * 日期工具子页：公农历 / 日期间隔 / 日期推算 / 节气倒数。
 * 换算为本地纯函数；结果卡均可「查看当日黄历」回到日历详情抽屉。
 */
@Composable
fun DateToolsScreen(state: AppState) {
    val today = remember { LocalDate.now() }
    var tool by remember { mutableStateOf("convert") }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(6.dp))
        Segmented(
            listOf("公农历", "日期间隔", "日期推算", "节气倒数"),
            when (tool) {
                "gap" -> 1
                "calc" -> 2
                "count" -> 3
                else -> 0
            },
            fillWidth = true
        ) {
            tool = when (it) {
                1 -> "gap"
                2 -> "calc"
                3 -> "count"
                else -> "convert"
            }
        }

        Spacer(Modifier.height(10.dp))
        when (tool) {
            "gap" -> GapTool(today)
            "calc" -> CalcTool(state, today)
            "count" -> CountTool(state, today)
            else -> ConvertTool(state, today)
        }
        Spacer(Modifier.height(14.dp))
    }
}

/* ---------------- 公农历换算 ---------------- */

@Composable
private fun ConvertTool(state: AppState, today: LocalDate) {
    val c = LocalZh.current
    var dir by remember { mutableIntStateOf(0) } // 0 公历→农历, 1 农历→公历
    var solar by remember { mutableStateOf(today) }
    var lunarYear by remember { mutableIntStateOf(today.year) }
    var lunarMonth by remember { mutableIntStateOf(today.monthValue) }
    var lunarDay by remember { mutableIntStateOf(1) }
    var leap by remember { mutableStateOf(false) }

    ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
        Segmented(listOf("公历 → 农历", "农历 → 公历"), dir, fillWidth = true) { dir = it }
        Spacer(Modifier.height(10.dp))
        if (dir == 0) {
            DateStepper("选择公历日期", solar) { solar = it }
        } else {
            Column {
                Text("选择农历日期", fontSize = 11.sp, color = c.muted)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LunarStepGroup("${lunarYear}年",
                        { lunarYear = (lunarYear - 1).coerceIn(1900, 2100) },
                        { lunarYear = (lunarYear + 1).coerceIn(1900, 2100) })
                    LunarStepGroup("${lunarMonth}月",
                        { lunarMonth = if (lunarMonth <= 1) 12 else lunarMonth - 1 },
                        { lunarMonth = if (lunarMonth >= 12) 1 else lunarMonth + 1 })
                    LunarStepGroup("${lunarDay}日",
                        { lunarDay = if (lunarDay <= 1) 30 else lunarDay - 1 },
                        { lunarDay = if (lunarDay >= 30) 1 else lunarDay + 1 })
                }
                Spacer(Modifier.height(8.dp))
                val shape = RoundedCornerShape(50)
                Box(
                    Modifier
                        .clip(shape)
                        .background(if (leap) c.accentSoft else c.text.copy(alpha = 0.05f))
                        .border(1.dp, if (leap) c.accentLine else c.hairline, shape)
                        .clickable { leap = !leap }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(if (leap) "闰月 · 已选" else "闰月", fontSize = 11.sp, color = if (leap) c.accentB else c.text2)
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    if (dir == 0) {
        val v = DateTools.solarToLunar(solar)
        ConvertResultCard(v) { state.openDayDetail(v.solarKey) }
    } else {
        when (val res = DateTools.lunarToSolar(lunarYear, lunarMonth, lunarDay, leap)) {
            is LunarConvertResult.Success -> {
                ConvertResultCard(res.view) { state.openDayDetail(res.view.solarKey) }
            }
            is LunarConvertResult.Invalid -> {
                ZhCard(Modifier.fillMaxWidth(), padding = 16.dp) {
                    Text("对应公历", fontSize = 10.5.sp, color = c.muted)
                    Spacer(Modifier.height(6.dp))
                    Text(res.reason, fontFamily = Serif, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                    Spacer(Modifier.height(6.dp))
                    Text("该农历日期不合法，已自动校验闰月与大小月。", fontSize = 10.5.sp, color = c.muted, lineHeight = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun ConvertResultCard(v: CalendarView, onOpen: () -> Unit) {
    val c = LocalZh.current
    ZhCard(Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (v.festivalText == "—") "对应农历" else "对应公历", fontSize = 10.5.sp, color = c.muted)
            Spacer(Modifier.weight(1f))
            Pill("${v.yearGz} · 属${v.zodiac}", c.accent)
        }
        Spacer(Modifier.height(4.dp))
        Text("${v.lunarMonthCn}${v.lunarDayCn}", fontFamily = Serif, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = c.text)
        Spacer(Modifier.height(2.dp))
        val termLine = if (v.jieQi != "—") " · ${v.jieQi}" else ""
        Text("${labelDate(v.solarDate)}${termLine}", fontSize = 11.sp, color = c.text2)
        Spacer(Modifier.height(10.dp))
        KvGrid(v)
        Spacer(Modifier.height(10.dp))
        ZhButton("查看当日黄历 ›", Modifier.fillMaxWidth()) { onOpen() }
    }
}

@Composable
private fun KvGrid(v: CalendarView) {
    val c = LocalZh.current
    val rows = listOf(
        "公历" to "${v.solarDate.year}年${v.solarDate.monthValue}月${v.solarDate.dayOfMonth}日 · 周${v.weekdayCN}",
        "农历" to "${v.lunarMonthCn}${v.lunarDayCn}",
        "干支" to "${v.yearGz}年 ${v.monthGz}月 ${v.dayGz}日",
        "生肖" to "属${v.zodiac}",
        "节气" to v.jieQi,
        "节日" to v.festivalText
    )
    rows.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            pair.forEach { (k, val_) ->
                Column(Modifier.weight(1f)) {
                    Text(k, fontSize = 10.5.sp, color = c.muted)
                    Text(val_, fontSize = 13.sp, color = c.text, fontWeight = FontWeight.Medium, lineHeight = 19.sp)
                }
            }
        }
    }
}

/* ---------------- 日期间隔 ---------------- */

@Composable
private fun GapTool(today: LocalDate) {
    val c = LocalZh.current
    var start by remember { mutableStateOf(today.minusDays(7)) }
    var end by remember { mutableStateOf(today) }
    val gap = DateTools.gap(start, end)

    ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
        DateStepper("开始日期", start) { start = it }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (start > end) "结束日期早于开始日期，已自动按较早日期计算" else "结束日期",
                fontSize = 11.sp,
                color = c.muted,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, c.hairline, RoundedCornerShape(8.dp))
                    .clickable { val s = start; start = end; end = s }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("⇄", fontSize = 14.sp, color = c.accentB)
            }
        }
        Spacer(Modifier.height(6.dp))
        DateStepper("结束日期", end) { end = it }
    }

    Spacer(Modifier.height(10.dp))
    ZhCard(Modifier.fillMaxWidth(), padding = 16.dp) {
        Text("两个日期相差", fontSize = 10.5.sp, color = c.muted)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${gap.totalDays}", fontFamily = Serif, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = c.text)
            Spacer(Modifier.width(6.dp))
            Text("天", fontSize = 12.sp, color = c.muted)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text("开始 · 周${Dates.weekdayCN(gap.start)}", fontSize = 10.5.sp, color = c.muted)
                Text(labelDate(gap.start), fontSize = 13.sp, color = c.text, fontWeight = FontWeight.Medium)
            }
            Column(Modifier.weight(1f)) {
                Text("结束 · 周${Dates.weekdayCN(gap.end)}", fontSize = 10.5.sp, color = c.muted)
                Text(labelDate(gap.end), fontSize = 13.sp, color = c.text, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("工作日（含开始日、不含结束日）", fontSize = 10.5.sp, color = c.muted)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${gap.workdays}", fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.accentB)
                    Spacer(Modifier.width(4.dp))
                    Text("天 · ${gap.note}", fontSize = 10.5.sp, color = c.text2)
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "工作日统计使用本地内置放假安排；若日期超出已有节假日数据范围，将按周一至周五估算。",
        fontSize = 10.5.sp,
        color = c.muted,
        lineHeight = 16.sp
    )
}

/* ---------------- 日期推算 ---------------- */

@Composable
private fun CalcTool(state: AppState, today: LocalDate) {
    val c = LocalZh.current
    var base by remember { mutableStateOf(today) }
    var direction by remember { mutableIntStateOf(1) }
    var offsetText by remember { mutableStateOf("0") }

    val offset = offsetText.trim().toIntOrNull() ?: 0
    val shift = DateTools.shift(base, direction, offset)
    val v = shift.view

    ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
        DateStepper("基准日期", base) { base = it }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("推算方向", fontSize = 11.sp, color = c.muted)
            Spacer(Modifier.weight(1f))
            Segmented(listOf("往后推", "往前推"), if (direction >= 0) 0 else 1) {
                direction = if (it == 0) 1 else -1
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("天数（0–9999）", fontSize = 11.sp, color = c.muted)
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = offsetText,
            onValueChange = { t -> offsetText = t.filter { it.isDigit() }.take(4) },
            singleLine = true,
            textStyle = TextStyle(color = c.text, fontSize = 15.sp, fontFamily = Sans),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.text.copy(alpha = 0.05f))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(7, 30, 100, 365).forEach { n ->
                val shape = RoundedCornerShape(50)
                Box(
                    Modifier
                        .clip(shape)
                        .background(c.text.copy(alpha = 0.05f))
                        .clickable { offsetText = n.toString() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("+$n 天", fontSize = 11.sp, color = c.text2)
                }
            }
            val shape = RoundedCornerShape(50)
            Box(
                Modifier
                    .clip(shape)
                    .background(c.text.copy(alpha = 0.05f))
                    .clickable { offsetText = "0" }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("今天", fontSize = 11.sp, color = c.text2)
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    ZhCard(Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${if (direction >= 0) "往后推" else "往前推"} ${shift.offset} 天",
                fontSize = 11.sp,
                color = c.muted
            )
            Spacer(Modifier.weight(1f))
            Pill("周${v.weekdayCN}", c.accent)
        }
        Spacer(Modifier.height(4.dp))
        Text("${v.solarDate.year}年${v.solarDate.monthValue}月${v.solarDate.dayOfMonth}日", fontFamily = Serif, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = c.text)
        Spacer(Modifier.height(2.dp))
        val festLine = if (v.festivalText != "—") " · ${v.festivalText}" else ""
        val termLine = if (v.jieQi != "—") " · ${v.jieQi}" else ""
        Text("农历${v.lunarMonthCn}${v.lunarDayCn}$termLine$festLine", fontSize = 11.sp, color = c.text2)
        Spacer(Modifier.height(10.dp))
        KvGrid(v)
        Spacer(Modifier.height(10.dp))
        ZhButton("查看当日黄历 ›", Modifier.fillMaxWidth()) { state.openDayDetail(v.solarKey) }
    }
    Spacer(Modifier.height(10.dp))
    Text("日期推算基于本地历法计算，结果实时更新。", fontSize = 10.5.sp, color = c.muted, lineHeight = 16.sp)
}

/* ---------------- 节气倒数 ---------------- */

@Composable
private fun CountTool(state: AppState, today: LocalDate) {
    val c = LocalZh.current
    val term = remember(today) { DateTools.nextTerm(today) }
    val fests = remember(today) { DateTools.nextFestivals(today, 6) }

    if (term != null) {
        val info = CultureContent.termByName(term.name)
        val hou = info?.hou ?: emptyList()
        ZhCard(
            Modifier.fillMaxWidth(),
            onClick = { state.openCulture("term", term.name) },
            padding = 16.dp,
            borderColor = c.accentLine
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill("下一节气", c.accent)
                Spacer(Modifier.weight(1f))
                Text("三候 · 习俗 ›", fontSize = 11.sp, color = c.accentB)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(term.name, fontFamily = Serif, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = c.text)
                    Text("${labelDate(term.date)} ${term.time} 交节", fontSize = 11.sp, color = c.text2, modifier = Modifier.padding(top = 4.dp))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("还有", fontSize = 10.sp, color = c.muted)
                    Text("${term.countdownDays}", fontFamily = Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.accentB)
                    Text("天", fontSize = 10.sp, color = c.muted)
                }
            }
            if (hou.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
                Spacer(Modifier.height(6.dp))
                Text("三候 · ${hou.joinToString(" / ") { it.name }}", fontSize = 10.sp, color = c.muted)
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    SectionLabel("接下来的节日")
    ZhCard(Modifier.fillMaxWidth(), padding = 6.dp) {
        fests.forEach { f ->
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { state.openCulture("fest", f.name) }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(f.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.text)
                        Spacer(Modifier.width(6.dp))
                        Text(f.lunarLabel, fontSize = 10.sp, color = c.muted, lineHeight = 14.sp, modifier = Modifier.weight(1f))
                    }
                    Text(labelDate(f.date), fontSize = 10.5.sp, color = c.text2, modifier = Modifier.padding(top = 2.dp))
                }
                Text("${f.countdownDays} 天", fontSize = 12.sp, color = c.accentB)
                Spacer(Modifier.width(6.dp))
                Text("›", fontSize = 14.sp, color = c.muted)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "节气交节时刻为北京时间（UTC+8），节日按农历与公历固定日期本地推算。",
        fontSize = 10.5.sp,
        color = c.muted,
        lineHeight = 16.sp
    )
}

/* ---------------- 步进器通用 ---------------- */

@Composable
private fun DateStepper(label: String, date: LocalDate, onChange: (LocalDate) -> Unit) {
    val c = LocalZh.current
    Column {
        Text(label, fontSize = 11.sp, color = c.muted)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StepGroup("${date.year}年", { onChange(stepDate(date, 'y', -1)) }, { onChange(stepDate(date, 'y', 1)) })
            StepGroup("${date.monthValue}月", { onChange(stepDate(date, 'm', -1)) }, { onChange(stepDate(date, 'm', 1)) })
            StepGroup("${date.dayOfMonth}日", { onChange(stepDate(date, 'd', -1)) }, { onChange(stepDate(date, 'd', 1)) })
        }
    }
}

@Composable
private fun StepGroup(label: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val c = LocalZh.current
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .clip(shape)
            .background(c.text.copy(alpha = 0.05f))
            .border(1.dp, c.hairline, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.clickable(onClick = onMinus).padding(horizontal = 6.dp, vertical = 7.dp)) {
            Text("−", fontSize = 14.sp, color = c.accentB)
        }
        Text(label, fontSize = 11.sp, color = c.text)
        Box(Modifier.clickable(onClick = onPlus).padding(horizontal = 6.dp, vertical = 7.dp)) {
            Text("+", fontSize = 14.sp, color = c.accentB)
        }
    }
}

@Composable
private fun LunarStepGroup(label: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val c = LocalZh.current
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .clip(shape)
            .background(c.text.copy(alpha = 0.05f))
            .border(1.dp, c.hairline, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.clickable(onClick = onMinus).padding(horizontal = 6.dp, vertical = 7.dp)) {
            Text("−", fontSize = 14.sp, color = c.accentB)
        }
        Text(label, fontSize = 11.sp, color = c.text)
        Box(Modifier.clickable(onClick = onPlus).padding(horizontal = 6.dp, vertical = 7.dp)) {
            Text("+", fontSize = 14.sp, color = c.accentB)
        }
    }
}

private fun stepDate(date: LocalDate, part: Char, delta: Int): LocalDate = when (part) {
    'y' -> date.plusYears(delta.toLong())
    'm' -> date.plusMonths(delta.toLong())
    else -> {
        val max = date.lengthOfMonth()
        date.withDayOfMonth((date.dayOfMonth + delta).coerceIn(1, max))
    }
}

private fun labelDate(d: LocalDate): String = "${d.year}年${d.monthValue}月${d.dayOfMonth}日"
