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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhili.calendar.core.Article
import com.zhili.calendar.core.KnowledgeBase

/**
 * 时辰养生知识库子页：搜索框（空格分词 AND）+ 分类胶囊 + 结果计数 + 文章卡片列表。
 * 文章详情在卡片内原位展开，不叠第二层抽屉；相关时辰点击跳回时辰页。
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun KnowledgeScreen(state: AppState) {
    val c = LocalZh.current
    val query = state.knowledgeQuery
    val category = state.kCategory
    val items = remember(query, category) { KnowledgeBase.search(query, category) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(6.dp))

        // 搜索框
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.text.copy(alpha = 0.05f))
                .border(1.dp, c.hairline, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⌕", fontSize = 14.sp, color = c.muted)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = { state.knowledgeQuery = it },
                singleLine = true,
                textStyle = TextStyle(color = c.text, fontSize = 14.sp, fontFamily = Sans),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.weight(1f)
            )
            if (query.isNotEmpty()) {
                Box(Modifier.clickable { state.knowledgeQuery = "" }.padding(horizontal = 4.dp)) {
                    Text("×", fontSize = 15.sp, color = c.muted)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KnowledgeBase.KNOW_CATS.forEach { cat ->
                val on = cat == category
                val shape = RoundedCornerShape(50)
                Box(
                    Modifier
                        .clip(shape)
                        .background(if (on) c.accent else c.text.copy(alpha = 0.05f))
                        .border(1.dp, if (on) c.accentLine else c.hairline, shape)
                        .clickable { state.kCategory = cat }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        cat,
                        fontSize = 11.sp,
                        color = if (on) c.onAccent else c.text2,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("共 ${items.size} 篇", fontSize = 11.sp, color = c.muted)
            Spacer(Modifier.weight(1f))
            Text("本地内容 · 无需联网", fontSize = 10.sp, color = c.muted)
        }

        Spacer(Modifier.height(8.dp))
        if (items.isEmpty()) {
            ZhCard(Modifier.fillMaxWidth(), padding = 22.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("没有找到相关内容", fontFamily = Serif, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "试试搜索「心经」「午睡」「饮水」「食疗」，\n或切换上方分类查看全部知识。",
                        fontSize = 11.sp,
                        color = c.muted,
                        lineHeight = 16.sp
                    )
                }
            }
        } else {
            items.forEach { a ->
                ArticleCard(state, a)
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "知识内容整理自传统时辰养生文化与日常健康常识，仅供文化参考，不构成医疗建议。",
            fontSize = 10.5.sp,
            color = c.muted,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun ArticleCard(state: AppState, a: Article) {
    val c = LocalZh.current
    val expanded = state.articleId == a.id
    ZhCard(
        Modifier.fillMaxWidth(),
        onClick = { state.articleId = if (expanded) "" else a.id },
        padding = 13.dp,
        radius = 16.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(a.title, fontFamily = Serif, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text, lineHeight = 20.sp)
                Spacer(Modifier.height(3.dp))
                Text(a.summary, fontSize = 11.5.sp, color = c.text2, lineHeight = 17.sp)
                Spacer(Modifier.height(5.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Pill(a.cat, c.accent, fontSize = 9.5.sp)
                    a.tags.take(4).forEach { tag -> Pill(tag, c.muted, fontSize = 9.5.sp) }
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(if (expanded) "−" else "›", fontSize = 15.sp, color = c.muted)
        }

        if (expanded) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
            Spacer(Modifier.height(10.dp))
            a.body.forEach { p ->
                Text(p, fontSize = 12.5.sp, color = c.text2, lineHeight = 20.sp)
                Spacer(Modifier.height(6.dp))
            }
            if (a.mer != null) {
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.accentSoft)
                        .clickable { state.openShichenForMeridian(a.mer) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("相关时辰 · ${a.mer}", fontSize = 11.sp, color = c.text2, modifier = Modifier.weight(1f))
                    Text("看时辰表盘 ›", fontSize = 11.sp, color = c.accentB)
                }
            }
        }
    }
}
