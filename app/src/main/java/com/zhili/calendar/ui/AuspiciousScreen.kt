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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhili.calendar.core.Auspicious
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.Hit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * 择吉日子页：8 事项单选 → 范围分段 → 结果列表。
 * 重计算在 Dispatchers.Default 调度，Auspicious 内部按输入缓存。
 */
@Composable
fun AuspiciousScreen(state: AppState) {
    val c = LocalZh.current
    val today = LocalDate.now()
    val scene = remember { mutableStateOf(Auspicious.scenes.first().id) }
    val range = remember { mutableIntStateOf(30) }

    val hits by produceState<List<Hit>>(emptyList(), scene.value, range.intValue, today) {
        value = withContext(Dispatchers.Default) {
            Auspicious.find(scene.value, range.intValue, today)
        }
    }

    val active = Auspicious.sceneOf(scene.value)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(6.dp))
        SectionLabel("要办什么事", "单选")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Auspicious.scenes.forEach { s ->
                val on = s.id == scene.value
                val shape = RoundedCornerShape(50)
                Box(
                    Modifier
                        .clip(shape)
                        .background(if (on) c.accent else c.text.copy(alpha = 0.05f))
                        .border(1.dp, if (on) c.accentLine else c.hairline, shape)
                        .clickable { scene.value = s.id }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        s.name,
                        fontSize = 12.sp,
                        color = if (on) c.onAccent else c.text2,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("筛选范围", fontSize = 11.sp, color = c.muted)
            Spacer(Modifier.weight(1f))
            Segmented(listOf("30 天", "90 天", "180 天"), when (range.intValue) {
                90 -> 1
                180 -> 2
                else -> 0
            }) {
                range.intValue = when (it) {
                    1 -> 90
                    2 -> 180
                    else -> 30
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${active.name} · 未来 ${range.intValue} 天找到 ",
                fontSize = 12.sp,
                color = c.text2
            )
            Text("${hits.size}", fontFamily = Serif, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.accentB)
            Text(" 个合适日子", fontSize = 12.sp, color = c.text2)
        }

        Spacer(Modifier.height(8.dp))
        if (hits.isEmpty()) {
            ZhCard(Modifier.fillMaxWidth(), padding = 18.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "未来 ${range.intValue} 天内没有匹配吉日",
                        fontFamily = Serif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.text
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "可以试试放宽天数，或更换一个事项",
                        fontSize = 11.sp,
                        color = c.muted,
                        lineHeight = 16.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    ZhButton("放宽到 180 天", filled = false) { range.intValue = 180 }
                }
            }
        } else {
            hits.forEach { hit ->
                AuspiciousHitCard(hit) { state.openDayDetail(hit.day.key) }
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "择吉结果仅按传统黄历宜忌做本地筛选，供传统文化参考；重要事项请结合现实条件理性安排。",
            fontSize = 10.5.sp,
            color = c.muted,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun AuspiciousHitCard(hit: Hit, onClick: () -> Unit) {
    val c = LocalZh.current
    val d = hit.day
    val date = Dates.parse(d.key)
    val weekday = "周${Dates.weekdayCN(date)}"
    ZhCard(Modifier.fillMaxWidth(), onClick = onClick, padding = 13.dp, radius = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(52.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${date.dayOfMonth}", fontFamily = Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = c.text)
                    Text("${date.monthValue}月 · $weekday", fontSize = 9.5.sp, color = c.muted, modifier = Modifier.padding(top = 1.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${d.lunarMonthCn}${d.lunarDayCn}", fontFamily = Serif, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                    if (d.jieQi.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Pill(d.jieQi, c.accent)
                    }
                    if (d.tianShenLuck == "吉") {
                        Spacer(Modifier.width(6.dp))
                        Pill("黄道", c.accent)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "${date.year}年${date.monthValue}月${date.dayOfMonth}日 · ${d.sub} · ${d.tianShen}值神",
                    fontSize = 10.5.sp,
                    color = c.text2
                )
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    hit.matchedYi.take(3).forEach { yi -> Pill("宜 $yi", c.accent, fontSize = 9.5.sp) }
                    d.ji.take(2).forEach { ji -> Pill("避 $ji", c.holiday, fontSize = 9.5.sp) }
                }
            }
            Spacer(Modifier.width(6.dp))
            Text("›", fontSize = 15.sp, color = c.muted)
        }
    }
}
