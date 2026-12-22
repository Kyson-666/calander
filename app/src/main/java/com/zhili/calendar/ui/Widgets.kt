package com.zhili.calendar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ZhCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 14.dp,
    radius: Dp = 20.dp,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalZh.current
    val shape = RoundedCornerShape(radius)
    var m = modifier
        .clip(shape)
        .background(Brush.verticalGradient(listOf(c.panel.copy(alpha = 0.66f), c.panel.copy(alpha = 0.38f))))
        .border(1.dp, borderColor ?: c.hairline, shape)
    if (onClick != null) m = m.clickable { onClick() }
    Column(m.padding(padding), content = content)
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier, filled: Boolean = false, fontSize: TextUnit = 10.5.sp) {
    val c = LocalZh.current
    val shape = RoundedCornerShape(50)
    var m = modifier.clip(shape).background(if (filled) color else color.copy(alpha = 0.10f))
    if (!filled) m = m.border(1.dp, color.copy(alpha = 0.45f), shape)
    Box(m.padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text, color = if (filled) c.onAccent else color, fontSize = fontSize, fontWeight = FontWeight.Medium, lineHeight = 14.sp)
    }
}

@Composable
fun ZhSwitch(checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val c = LocalZh.current
    val track = if (checked) c.accent.copy(alpha = if (enabled) 1f else 0.35f) else c.text.copy(alpha = 0.16f)
    val knob = if (checked) c.bgTop else c.muted
    Box(
        Modifier
            .size(44.dp, 26.dp)
            .clip(RoundedCornerShape(50))
            .background(track)
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(knob))
    }
}

@Composable
fun Segmented(
    options: List<String>,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    onSelect: (Int) -> Unit
) {
    val c = LocalZh.current
    Row(
        modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(RoundedCornerShape(50))
            .background(c.text.copy(alpha = 0.05f))
            .border(1.dp, c.hairline, RoundedCornerShape(50))
            .padding(3.dp)
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selectedIndex
            Box(
                (if (fillWidth) Modifier.weight(1f) else Modifier)
                    .clip(RoundedCornerShape(50))
                    .background(if (on) c.accent else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(horizontal = if (fillWidth) 6.dp else 8.dp, vertical = 5.dp),
                contentAlignment = if (fillWidth) Alignment.Center else Alignment.TopStart
            ) {
                Text(
                    label,
                    modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
                    fontSize = 11.sp,
                    color = if (on) c.onAccent else c.text2,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = if (fillWidth) TextAlign.Center else TextAlign.Start,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SettingRow(title: String, sub: String? = null, trailing: @Composable () -> Unit) {
    val c = LocalZh.current
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (sub != null) Text(sub, color = c.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 1.dp))
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

@Composable
fun SectionLabel(text: String, sub: String? = null, modifier: Modifier = Modifier) {
    val c = LocalZh.current
    Row(modifier.padding(start = 4.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            color = c.muted,
            fontSize = 11.sp,
            letterSpacing = 1.sp
        )
        if (sub != null) {
            Spacer(Modifier.width(8.dp))
            Text(sub, color = c.muted.copy(alpha = 0.7f), fontSize = 10.sp)
        }
    }
}

@Composable
fun ZhButton(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val c = LocalZh.current
    val shape = RoundedCornerShape(50)
    val bg = if (filled) c.accent.copy(alpha = if (enabled) 1f else 0.4f) else Color.Transparent
    var m = modifier.clip(shape).background(bg)
    if (!filled) m = m.border(1.dp, c.accentLine, shape)
    Box(m.clickable(enabled = enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            color = if (filled) c.onAccent.copy(alpha = if (enabled) 1f else 0.7f) else c.accentB,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

/** 底部 Tab 图标（Canvas 自绘，形状与原型 SVG 保持一致，避免引入图标库） */
@Composable
fun TabIcon(type: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val u = size.width / 24f
        val sw = 1.6f * u
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (type) {
            "calendar" -> {
                // <rect x="3.5" y="5" width="17" height="15.5" rx="3"/><path d="M3.5 10h17M8 3v4M16 3v4"/>
                drawRoundRect(color, topLeft = Offset(3.5f * u, 5f * u), size = Size(17f * u, 15.5f * u), cornerRadius = CornerRadius(3f * u), style = stroke)
                drawLine(color, Offset(3.5f * u, 10f * u), Offset(20.5f * u, 10f * u), sw, StrokeCap.Round)
                drawLine(color, Offset(8f * u, 3f * u), Offset(8f * u, 7f * u), sw, StrokeCap.Round)
                drawLine(color, Offset(16f * u, 3f * u), Offset(16f * u, 7f * u), sw, StrokeCap.Round)
            }
            "shichen", "dial" -> {
                // <circle cx="12" cy="12" r="8.5"/><circle cx="12" cy="12" r="2.2"/><path d="M12 3.5v2M12 18.5v2M3.5 12h2M18.5 12h2"/>
                drawCircle(color, radius = 8.5f * u, center = Offset(12f * u, 12f * u), style = stroke)
                drawCircle(color, radius = 2.2f * u, center = Offset(12f * u, 12f * u), style = stroke)
                drawLine(color, Offset(12f * u, 3.5f * u), Offset(12f * u, 5.5f * u), sw, StrokeCap.Round)
                drawLine(color, Offset(12f * u, 18.5f * u), Offset(12f * u, 20.5f * u), sw, StrokeCap.Round)
                drawLine(color, Offset(3.5f * u, 12f * u), Offset(5.5f * u, 12f * u), sw, StrokeCap.Round)
                drawLine(color, Offset(18.5f * u, 12f * u), Offset(20.5f * u, 12f * u), sw, StrokeCap.Round)
            }
            "holiday", "flag" -> {
                // <path d="M6 21V4"/><path d="M6 5h11.5l-2.3 3.6 2.3 3.6H6"/>
                drawLine(color, Offset(6f * u, 21f * u), Offset(6f * u, 4f * u), sw, StrokeCap.Round)
                val path = Path().apply {
                    moveTo(6f * u, 5f * u)
                    lineTo(17.5f * u, 5f * u)
                    lineTo(15.2f * u, 8.6f * u)
                    lineTo(17.5f * u, 12.2f * u)
                    lineTo(6f * u, 12.2f * u)
                }
                drawPath(path, color, style = stroke)
            }
            "mine" -> {
                // <path d="M4 7h10M18 7h2M4 17h2M10 17h10"/><circle cx="16" cy="7" r="2"/><circle cx="8" cy="17" r="2"/>
                drawLine(color, Offset(4f * u, 7f * u), Offset(14f * u, 7f * u), sw, StrokeCap.Round)
                drawLine(color, Offset(18f * u, 7f * u), Offset(20f * u, 7f * u), sw, StrokeCap.Round)
                drawCircle(color, radius = 2f * u, center = Offset(16f * u, 7f * u), style = stroke)
                drawLine(color, Offset(4f * u, 17f * u), Offset(6f * u, 17f * u), sw, StrokeCap.Round)
                drawLine(color, Offset(10f * u, 17f * u), Offset(20f * u, 17f * u), sw, StrokeCap.Round)
                drawCircle(color, radius = 2f * u, center = Offset(8f * u, 17f * u), style = stroke)
            }
        }
    }
}