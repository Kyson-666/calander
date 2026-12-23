package com.zhili.calendar.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.zhili.calendar.core.LuckColors
import com.zhili.calendar.core.Palette

/** 由 Palette（hex 字符串）派生出的 Compose 颜色集合 */
data class ZhColors(
    val palette: Palette,
    val light: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val text: Color,
    val text2: Color,
    val muted: Color,
    val accent: Color,
    val accentB: Color,
    val accent2: Color,
    val panel: Color,
    val holiday: Color,
    val good: Color,
    val bad: Color,
    val workday: Color,
    val onAccent: Color,
    val hairline: Color,
    val accentLine: Color,
    val accentSoft: Color,
    val dialLine: Color,
    val scrim: Color
)

fun hexColor(hex: String): Color {
    val h = hex.trimStart('#')
    val rgb = h.toLong(16)
    return Color((0xFF000000L or rgb).toInt())
}

fun paletteToColors(p: Palette): ZhColors {
    val light = p.light
    val text = hexColor(p.text)
    val accent = hexColor(p.accent)
    return ZhColors(
        palette = p, light = light,
        bgTop = hexColor(p.bgTop), bgMid = hexColor(p.bgMid), bgBottom = hexColor(p.bgBottom),
        text = text, text2 = hexColor(p.text2), muted = hexColor(p.muted),
        accent = accent, accentB = hexColor(p.accentB), accent2 = hexColor(p.accent2),
        panel = hexColor(p.panel),
        holiday = if (light) hexColor("C0392B") else hexColor("E2604A"),
        good = hexColor(LuckColors.goodHex(light)),
        bad = hexColor(LuckColors.badHex(light)),
        workday = if (light) hexColor("6B7280") else hexColor("8C93A3"),
        onAccent = if (light) hexColor("FFF8EE") else hexColor("0A0D12"),
        hairline = text.copy(alpha = if (light) 0.13f else 0.10f),
        accentLine = accent.copy(alpha = 0.45f),
        accentSoft = accent.copy(alpha = 0.12f),
        dialLine = text.copy(alpha = if (light) 0.22f else 0.16f),
        scrim = if (light) Color(0x571A1408) else Color(0x99000000)
    )
}

val LocalZh = staticCompositionLocalOf<ZhColors> { error("ZhColors not provided") }

val Serif: FontFamily = FontFamily.Serif
val Sans: FontFamily = FontFamily.SansSerif