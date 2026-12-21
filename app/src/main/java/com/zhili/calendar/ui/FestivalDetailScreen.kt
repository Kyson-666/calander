package com.zhili.calendar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhili.calendar.core.CultureContent
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.Hou
import java.time.LocalDate

/**
 * 节日详情子页：英雄区 → 简介 →（清明三候）习俗/饮食/小贴士 → 免责声明 → 查看下一次节日当日黄历 + 返回假日页。
 */
@Composable
fun FestivalDetailScreen(state: AppState) {
    val c = LocalZh.current
    val name = state.cultureName
    val info = remember(name) { CultureContent.festivalByName(name) }
    val today = remember { LocalDate.now() }
    val nextDate = remember(name, today) { CultureContent.nextFestivalDate(name, today) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(6.dp))

        // 英雄区
        Text("传统节日 · 农历", fontSize = 10.sp, color = c.muted, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Text(name, fontFamily = Serif, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = c.text)
        if (info != null) {
            Spacer(Modifier.height(6.dp))
            Text("「${info.quote}」", fontSize = 14.sp, color = c.text2)
            Spacer(Modifier.height(6.dp))
            Text(info.sub, fontSize = 11.sp, color = c.muted)
        }

        Spacer(Modifier.height(12.dp))
        if (info != null) {
            ZhCard(Modifier.fillMaxWidth(), padding = 16.dp) {
                Text(info.intro, fontSize = 12.5.sp, color = c.text2, lineHeight = 21.sp)
            }

            if (info.hou.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                SectionLabel("三候", "节气兼节日")
                ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                    info.hou.forEachIndexed { i, hou ->
                        FestivalHouRow(i, hou)
                        if (i < info.hou.size - 1) Spacer(Modifier.height(10.dp))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel("习俗", "民间传统")
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                info.customs.forEach { item ->
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Text("·", fontSize = 13.sp, color = c.accentB)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(item.name, fontFamily = Serif, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                            if (item.note.isNotBlank()) Text(item.note, fontSize = 11.sp, color = c.text2, lineHeight = 16.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel("饮食建议", "节日味道")
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                info.foods.forEach { item ->
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Text(item.name, fontFamily = Serif, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                        Spacer(Modifier.width(8.dp))
                        Text(item.note, fontSize = 11.sp, color = c.text2, lineHeight = 16.sp, modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel("健康小贴士", "日常参考")
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Text(info.health, fontSize = 12.5.sp, color = c.text, lineHeight = 20.sp)
            }
        }

        if (nextDate != null) {
            Spacer(Modifier.height(12.dp))
            ZhButton("查看下一次节日当日黄历 ›", Modifier.fillMaxWidth()) {
                state.openDayDetail(Dates.key(nextDate))
            }
        }
        Spacer(Modifier.height(10.dp))
        ZhButton("返回假日页", Modifier.fillMaxWidth(), filled = false) {
            state.subPage = ""
            state.tab = "holiday"
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "节日习俗与饮食建议整理自传统民俗文化，仅供文化参考；饮食请结合个人体质，不构成医疗建议。",
            fontSize = 10.5.sp,
            color = c.muted,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun FestivalHouRow(index: Int, hou: Hou) {
    val c = LocalZh.current
    Row(verticalAlignment = Alignment.Top) {
        androidx.compose.foundation.layout.Box(
            Modifier.width(34.dp).padding(top = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(listOf("一候", "二候", "三候")[index], fontSize = 10.sp, color = c.accentB)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(hou.name, fontFamily = Serif, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
            Text(hou.note, fontSize = 11.sp, color = c.text2, lineHeight = 16.sp)
        }
    }
}
