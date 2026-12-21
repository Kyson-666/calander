package com.zhili.calendar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhili.calendar.core.ShichenData
import java.time.LocalDateTime
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@OptIn(ExperimentalTextApi::class)
@Composable
fun ShichenDial(state: AppState, now: LocalDateTime, modifier: Modifier = Modifier) {
    val c = LocalZh.current
    val curIdx = ShichenData.indexOf(now.hour)
    val cur = ShichenData.of(curIdx)
    val elapsed = ShichenData.elapsedSeconds(now.hour, now.minute, now.second)
    val progress = (elapsed / 7200f).coerceIn(0f, 1f)
    val selIdx = state.shichenSheetIdx
    val textMeasurer = rememberTextMeasurer()
    val timeText = String.format("%02d:%02d", now.hour, now.minute) + if (state.flags.seconds) String.format(":%02d", now.second) else ""

    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { off ->
                        val w = size.width.toFloat()
                        val cx = w / 2f
                        val cy = size.height / 2f
                        val k = w / 340f
                        val dx = off.x - cx
                        val dy = off.y - cy
                        val r = hypot(dx.toDouble(), dy.toDouble()) / k
                        if (r in 98.0..152.0) {
                            var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0
                            if (deg < 0) deg += 360.0
                            val idx = (((deg + 15.0) % 360.0) / 30.0).toInt().coerceIn(0, 11)
                            state.shichenSheetIdx = idx
                            state.sheet = "shichen"
                        }
                    }
                }
        ) {
            val w = size.width
            val k = w / 340f
            val cx = w / 2f
            val cy = size.height / 2f
            fun pt(rad: Float, deg: Float): Offset {
                val t = Math.toRadians(deg - 90.0)
                return Offset(cx + (rad * k * cos(t)).toFloat(), cy + (rad * k * sin(t)).toFloat())
            }
            drawCircle(c.hairline, radius = 164f * k, center = Offset(cx, cy), style = Stroke(1f * k))
            for (i in 0 until 24) {
                val a = i * 15f
                val major = i % 2 == 0
                drawLine(
                    if (major) c.muted.copy(alpha = 0.8f) else c.hairline,
                    pt(160f, a), pt(if (major) 150f else 155f, a),
                    strokeWidth = (if (major) 1.3f else 1f) * k, cap = StrokeCap.Round
                )
            }
            for (j in 0 until 12) {
                val a1 = j * 30f - 15f
                val sector = Path().apply {
                    val p1 = pt(146f, a1)
                    moveTo(p1.x, p1.y)
                    arcTo(Rect(cx - 146f * k, cy - 146f * k, cx + 146f * k, cy + 146f * k), a1 - 90f, 30f, false)
                    val p3 = pt(106f, a1 + 30f)
                    lineTo(p3.x, p3.y)
                    arcTo(Rect(cx - 106f * k, cy - 106f * k, cx + 106f * k, cy + 106f * k), a1 + 30f - 90f, -30f, false)
                    close()
                }
                val fill = when {
                    j == curIdx -> c.accent.copy(alpha = 0.14f)
                    j == selIdx -> c.accent.copy(alpha = 0.09f)
                    else -> Color.Transparent
                }
                val sc = when {
                    j == curIdx -> c.accent
                    j == selIdx -> c.accentLine
                    else -> c.dialLine
                }
                drawPath(sector, fill)
                drawPath(sector, sc, style = Stroke((if (j == curIdx) 1.25f else 1f) * k))
            }
            if (progress > 0.002f) {
                drawArc(
                    color = c.accent,
                    startAngle = curIdx * 30f - 15f - 90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(cx - 95f * k, cy - 95f * k),
                    size = Size(190f * k, 190f * k),
                    style = Stroke(2.6f * k, cap = StrokeCap.Round)
                )
            }
            drawCircle(c.panel.copy(alpha = 0.9f), 101f * k, Offset(cx, cy))
            drawCircle(c.hairline, 101f * k, Offset(cx, cy), style = Stroke(1f * k))
            for (j in 0 until 12) {
                val sc = ShichenData.LIST[j]
                // 沿扇区中线旋转排布：上半圈径向朝外，下半圈翻转 180° 保证文字正向可读；
                // 时辰大字与经络小字均居中于各自扇区的角平分线上，避免“心包经 / 三焦经”等横向溢出边框。
                val theta = j * 30f
                val flip = theta > 90f && theta <= 270f
                val rot = if (flip) theta + 180f else theta
                val radialSign = if (flip) 1f else -1f
                val bStyle = TextStyle(
                    fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = (19f * k).toSp(),
                    color = when {
                        j == curIdx -> c.accent
                        j == selIdx -> c.accentB
                        else -> c.text
                    }
                )
                val bl = textMeasurer.measure(sc.branch, bStyle)
                val mStyle = TextStyle(
                    fontFamily = Sans, fontSize = (9.2f * k).toSp(),
                    color = if (j == curIdx) c.accent else c.muted
                )
                val ml = textMeasurer.measure(sc.meridian, mStyle)
                rotate(degrees = rot, pivot = Offset(cx, cy)) {
                    val branchCenterY = cy + radialSign * 132f * k
                    drawText(bl, topLeft = Offset(cx - bl.size.width / 2f, branchCenterY - bl.size.height / 2f))
                    val meridianCenterY = cy + radialSign * 114.5f * k
                    drawText(ml, topLeft = Offset(cx - ml.size.width / 2f, meridianCenterY - ml.size.height / 2f))
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(timeText, fontFamily = Serif, fontSize = 33.sp, fontWeight = FontWeight.SemiBold, color = c.text)
            Text("${cur.branch}时 · ${cur.meridian}当令", fontSize = 12.sp, color = c.accentB, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 1.dp))
            Text(cur.phrase, fontSize = 10.5.sp, color = c.muted, modifier = Modifier.padding(top = 2.dp), maxLines = 1)
        }
    }
}

@Composable
private fun SheetHandleBar() {
    val c = LocalZh.current
    Box(Modifier.padding(top = 10.dp, bottom = 4.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.muted.copy(alpha = 0.5f)))
}

@Composable
fun ShichenScreen(state: AppState, now: LocalDateTime) {
    val c = LocalZh.current
    val curIdx = ShichenData.indexOf(now.hour)
    val cur = ShichenData.of(curIdx)
    val next = ShichenData.of(ShichenData.nextIndex(curIdx))
    val elapsed = ShichenData.elapsedSeconds(now.hour, now.minute, now.second)
    val remain = ShichenData.remainingSeconds(now.hour, now.minute, now.second)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("十二时辰", fontFamily = Serif, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = c.text)
            Spacer(Modifier.width(8.dp))
            Text("十二经纳子法 · 传统文化", fontSize = 11.sp, color = c.text2, modifier = Modifier.padding(bottom = 3.dp))
            Spacer(Modifier.weight(1f))
            Text(
                "知识库 ›",
                fontSize = 13.sp,
                color = c.accentB,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { state.openKnowledge("") }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        ShichenDial(state, now, Modifier.fillMaxWidth().padding(horizontal = 10.dp))
        Spacer(Modifier.height(6.dp))
        ZhCard(Modifier.fillMaxWidth(), padding = 12.dp, radius = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${cur.branch}时 · ${cur.meridian}当令", fontSize = 13.sp, color = c.accentB, fontWeight = FontWeight.Medium)
                    Text("${cur.range} · 已过 ${elapsed / 60} 分钟", fontSize = 10.5.sp, color = c.muted, modifier = Modifier.padding(top = 2.dp))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("距${next.branch}时还有", fontSize = 10.sp, color = c.muted)
                    Text(ShichenData.fmtCountdown(remain), fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.accentB, modifier = Modifier.padding(top = 1.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        ZhCard(
            Modifier.fillMaxWidth(),
            onClick = { state.openKnowledge("") },
            padding = 12.dp,
            radius = 16.dp
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("查找时辰养生知识", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.text)
                    Text("心经 · 失眠 · 养心 · 食疗 · 十二经络", fontSize = 10.sp, color = c.muted, modifier = Modifier.padding(top = 2.dp))
                }
                Text("›", fontSize = 15.sp, color = c.muted)
            }
        }
        Spacer(Modifier.height(8.dp))
        ZhCard(Modifier.fillMaxWidth(), padding = 8.dp, radius = 18.dp) {
            ShichenData.LIST.forEachIndexed { i, sc ->
                val on = i == curIdx
                val shape = RoundedCornerShape(12.dp)
                var rowMod = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (on) c.accentSoft else Color.Transparent)
                if (on) rowMod = rowMod.border(1.dp, c.accentLine, shape)
                Row(
                    rowMod.clickable {
                        state.shichenSheetIdx = i
                        state.sheet = "shichen"
                    }.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(if (on) c.accent else c.text.copy(alpha = 0.06f)).border(1.dp, if (on) c.accent else c.hairline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(sc.branch, fontFamily = Serif, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (on) c.onAccent else c.text2)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${sc.branch}时 · ${sc.meridian}", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (on) c.accentB else c.text)
                            if (on) {
                                Spacer(Modifier.width(6.dp))
                                Pill("此刻", c.accent, filled = true, fontSize = 9.sp)
                            }
                        }
                        Text(
                            "${sc.range} · ${sc.phrase}",
                            fontSize = 11.sp, color = c.text2, modifier = Modifier.padding(top = 1.dp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("›", fontSize = 15.sp, color = c.muted)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "时辰养生内容属传统中医养生文化展示，不构成医疗建议。",
            fontSize = 10.5.sp, color = c.muted, lineHeight = 16.sp
        )
        Spacer(Modifier.height(14.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShichenSheet(state: AppState, now: LocalDateTime) {
    val c = LocalZh.current
    val idx = state.shichenSheetIdx.coerceIn(0, 11)
    val sc = ShichenData.of(idx)
    val isCur = idx == ShichenData.indexOf(now.hour)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = {
            state.sheet = ""
            state.shichenSheetIdx = -1
        },
        sheetState = sheetState,
        containerColor = c.bgMid,
        contentColor = c.text,
        scrimColor = c.scrim,
        dragHandle = { SheetHandleBar() }
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 26.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(46.dp).clip(CircleShape).background(c.accentSoft).border(1.dp, c.accentLine, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(sc.branch, fontFamily = Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = c.accentB)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${sc.branch}时 · ${sc.meridian}当令", fontFamily = Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.text)
                    Text("${sc.range} · ${sc.organ}经", fontSize = 11.5.sp, color = c.text2, modifier = Modifier.padding(top = 2.dp))
                }
                if (isCur) Pill("此刻", c.accent, filled = true)
            }
            Spacer(Modifier.height(12.dp))
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Text("「${sc.phrase}」", fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.accentB)
                Spacer(Modifier.height(6.dp))
                Text(sc.intro, fontSize = 13.sp, color = c.text, lineHeight = 21.sp)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
                Spacer(Modifier.height(10.dp))
                Text("三条养护提示", fontSize = 11.sp, color = c.muted)
                Spacer(Modifier.height(4.dp))
                sc.points.forEachIndexed { i, pt ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("${i + 1}", color = c.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(16.dp))
                        Text(pt, fontSize = 13.sp, color = c.text, lineHeight = 20.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                ZhCard(Modifier.weight(1f), padding = 12.dp) {
                    Text("宜", fontSize = 11.sp, color = c.accent, fontWeight = FontWeight.Bold)
                    Text(sc.yi, fontSize = 14.sp, color = c.text, modifier = Modifier.padding(top = 4.dp), fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.width(10.dp))
                ZhCard(Modifier.weight(1f), padding = 12.dp) {
                    Text("忌", fontSize = 11.sp, color = c.holiday, fontWeight = FontWeight.Bold)
                    Text(sc.ji, fontSize = 14.sp, color = c.text, modifier = Modifier.padding(top = 4.dp), fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(12.dp))
            ZhButton("查看相关养生知识 ›", Modifier.fillMaxWidth(), filled = false) { state.openKnowledge(sc.meridian) }
            Spacer(Modifier.height(10.dp))
            Text("传统中医养生文化展示，不构成医疗建议。身体不适请及时就医。", fontSize = 10.5.sp, color = c.muted, lineHeight = 16.sp)
        }
    }
}