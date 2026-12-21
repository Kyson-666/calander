package com.zhili.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhili.calendar.core.Anniversaries
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.Holidays
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.core.TermGlossary
import com.zhili.calendar.core.TimeLuck
import com.zhili.calendar.share.PosterRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
                    CulturePill("节气 · ${info.jieQi} ›", c.accent) { state.openCulture("term", info.jieQi) }
                    Spacer(Modifier.width(6.dp))
                    any = true
                }
                info.festivals.forEach { fest ->
                    CulturePill("$fest ›", c.accent) { state.openCulture("fest", fest) }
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
            // 宜忌：词条可点小胶囊，原位展开白话释义（同时只展开一个）
            var expandedTerm by remember { mutableStateOf<Pair<String, String>?>(null) }
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircleBadge("宜", c.accent)
                            Spacer(Modifier.width(8.dp))
                            Text("今日所宜", fontSize = 11.sp, color = c.muted)
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            info.yi.forEach { term ->
                                val on = expandedTerm == "yi" to term
                                TermChip(term, c.accent, on) {
                                    expandedTerm = if (on) null else "yi" to term
                                }
                            }
                            if (info.yi.isEmpty()) Text("无", fontSize = 11.sp, color = c.muted)
                        }
                        ExplainPanel("yi", expandedTerm, c.accent)
                    }
                    Box(Modifier.padding(horizontal = 10.dp).width(1.dp).fillMaxHeight().background(c.hairline))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircleBadge("忌", c.holiday)
                            Spacer(Modifier.width(8.dp))
                            Text("今日所忌", fontSize = 11.sp, color = c.muted)
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            info.ji.forEach { term ->
                                val on = expandedTerm == "ji" to term
                                TermChip(term, c.holiday, on) {
                                    expandedTerm = if (on) null else "ji" to term
                                }
                            }
                            if (info.ji.isEmpty()) Text("无", fontSize = 11.sp, color = c.muted)
                        }
                        ExplainPanel("ji", expandedTerm, c.holiday)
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
            ZhCard(
                Modifier.fillMaxWidth(),
                onClick = { state.openCulture("term", if (info.jieQi.isNotEmpty()) info.jieQi else next.name) },
                padding = 14.dp
            ) {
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
                        Spacer(Modifier.height(5.dp))
                        Text("月相 ${info.yueXiang} · 候应 ${info.wuHou}", fontSize = 10.5.sp, color = c.muted)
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
                    "纳音" to info.naYin,
                    "日禄" to info.dayLu,
                    "旬空" to info.xunKong
                )
                items.chunked(2).forEachIndexed { idx, pair ->
                    if (idx > 0) Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        pair.forEach { (k, v) ->
                            Column(Modifier.weight(1f)) {
                                Text(k, fontSize = 10.5.sp, color = c.muted)
                                Text(v, fontSize = 13.5.sp, color = c.text, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp), lineHeight = 19.sp)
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

            Spacer(Modifier.height(10.dp))
            // 十二时辰吉凶
            val times = remember(state.selected) { TimeLuck.of(info) }
            val goodCount = TimeLuck.goodCount(times)
            var expandedTime by remember { mutableStateOf<Int?>(null) }
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("十二时辰吉凶", fontSize = 13.sp, color = c.text, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text("吉时 $goodCount 个 · 点时辰看详解", fontSize = 10.5.sp, color = c.muted)
                }
                Spacer(Modifier.height(10.dp))
                times.chunked(6).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { t ->
                            val on = expandedTime == t.branchIndex
                            val luckColor = if (t.isGood) c.accent else c.holiday
                            Box(
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (on) c.accentSoft else Color.Transparent)
                                    .border(1.dp, if (on) c.accentLine else c.hairline, RoundedCornerShape(12.dp))
                                    .clickable { expandedTime = if (on) null else t.branchIndex }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${t.zhi}时", fontFamily = Serif, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = luckColor)
                                    Text(t.range, fontSize = 9.5.sp, color = c.muted, modifier = Modifier.padding(top = 1.dp))
                                    Text(t.luckLabel, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = luckColor, modifier = Modifier.padding(top = 1.dp))
                                }
                            }
                        }
                    }
                }
                expandedTime?.let { idx ->
                    val t = times[idx]
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.text.copy(alpha = 0.04f))
                            .padding(10.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${t.zhi}时 · ${t.range}", fontFamily = Serif, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                                Spacer(Modifier.weight(1f))
                                Pill(t.luckLabel, if (t.isGood) c.accent else c.holiday)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("值神 ${t.god}（${t.godType}） · 冲${t.chong} 煞${t.sha}", fontSize = 11.sp, color = c.text2)
                            Spacer(Modifier.height(5.dp))
                            Row {
                                Text("宜", fontSize = 11.sp, color = c.accent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 1.5.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (t.yi.isEmpty()) "无" else t.yi.joinToString(" · "), fontSize = 12.5.sp, color = c.text, lineHeight = 19.sp, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(3.dp))
                            Row {
                                Text("忌", fontSize = 11.sp, color = c.holiday, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 1.5.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (t.ji.isEmpty()) "无" else t.ji.joinToString(" · "), fontSize = 12.5.sp, color = c.text, lineHeight = 19.sp, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(5.dp))
                            Text("传统黄历时辰吉凶，仅供参考。", fontSize = 10.sp, color = c.muted)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            // 吉神 / 凶煞
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                AlmanacListBlock("吉神宜趋", info.jiShen, c.accent)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
                Spacer(Modifier.height(10.dp))
                AlmanacListBlock("凶煞宜忌", info.xiongSha, c.holiday)
            }

            Spacer(Modifier.height(10.dp))
            // 诸神方位
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Text("诸神方位", fontSize = 10.5.sp, color = c.muted)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth()) {
                    listOf(
                        "喜神" to info.xiShen,
                        "财神" to info.caiShen,
                        "福神" to info.fuShen,
                        "阳贵" to info.yangGui,
                        "阴贵" to info.yinGui
                    ).forEach { (k, v) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(k, fontSize = 10.5.sp, color = c.muted)
                            Spacer(Modifier.height(2.dp))
                            Text(v, fontSize = 14.sp, color = c.accentB, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            // 日九星
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("日九星", fontSize = 10.5.sp, color = c.muted)
                        Spacer(Modifier.height(3.dp))
                        Text(info.nineStar, fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                        Spacer(Modifier.height(3.dp))
                        Text("九星方位 ${info.nineStarDir} · 九星${info.nineStarLuck}", fontSize = 11.sp, color = if (info.nineStarLuck == "吉") c.accentB else c.holiday)
                    }
                    Spacer(Modifier.width(10.dp))
                    val good = info.nineStarLuck == "吉"
                    val badgeBg = if (good) c.accentSoft else c.holiday.copy(alpha = 0.12f)
                    val badgeLine = if (good) c.accentLine else c.holiday.copy(alpha = 0.45f)
                    val badgeFg = if (good) c.accentB else c.holiday
                    Box(Modifier.width(52.dp).height(52.dp).clip(CircleShape).background(badgeBg).border(1.dp, badgeLine, CircleShape), contentAlignment = Alignment.Center) {
                        Text(info.nineStarLuck, fontFamily = Serif, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = badgeFg)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            ZhButton("生成日签并分享", Modifier.fillMaxWidth()) {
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
            Spacer(Modifier.height(12.dp))
            Text(
                "宜忌、值神、吉神凶煞、诸神方位、九星、胎神、彭祖百忌等出自传统历法文献，为传统文化展示，仅供参考；节气交节时刻为北京时间（UTC+8）。",
                fontSize = 10.5.sp, color = c.muted, lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun AlmanacListBlock(title: String, values: List<String>, color: Color) {
    val c = LocalZh.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(title, fontSize = 10.5.sp, color = c.muted)
    }
    Spacer(Modifier.height(5.dp))
    Text(
        if (values.isEmpty()) "无" else values.joinToString(" · "),
        fontSize = 13.sp, color = c.text, lineHeight = 20.sp
    )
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

/** 宜忌词条小胶囊：圆角 8dp、hairline 边、text α .04 底；选中态 accentSoft + accentLine */
@Composable
private fun TermChip(term: String, color: Color, on: Boolean, onClick: () -> Unit) {
    val c = LocalZh.current
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .clip(shape)
            .background(if (on) c.accentSoft else c.text.copy(alpha = 0.04f))
            .border(1.dp, if (on) c.accentLine else c.hairline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(term, fontSize = 11.5.sp, color = color, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** 词条白话释义面板：徽章「宜/忌」+ 词条 + 白话解释 + 今日提示一句 */
@Composable
private fun ExplainPanel(type: String, selected: Pair<String, String>?, accent: Color) {
    if (selected == null || selected.first != type) return
    val c = LocalZh.current
    val ex = TermGlossary.explain(type, selected.second)
    Spacer(Modifier.height(8.dp))
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.07f))
            .padding(10.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (type == "yi") "宜" else "忌", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
                }
                Spacer(Modifier.width(6.dp))
                Text(ex.term, fontFamily = Serif, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = accent)
            }
            Spacer(Modifier.height(6.dp))
            Text(ex.explain, fontSize = 12.5.sp, color = c.text2, lineHeight = 19.sp)
            Spacer(Modifier.height(4.dp))
            Text(ex.tip, fontSize = 11.sp, color = c.muted, lineHeight = 16.sp)
        }
    }
}

/** 节气 / 节日可点胶囊（详情抽屉头部） */
@Composable
private fun CulturePill(text: String, color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, color = color, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}