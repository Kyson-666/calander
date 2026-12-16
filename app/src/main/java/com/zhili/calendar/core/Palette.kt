package com.zhili.calendar.core

/**
 * 配色取自参考项目 ziwu-clock（知午）的 Palette.java：
 * 5 套用户可选主题（自动 / 墨夜 / 青瓷 / 朱砂 / 素笺），
 * 「自动」按 9 个时刻节点在 8 组时段色板之间插值。
 */
data class Palette(
    val id: String,
    val name: String,
    val bgTop: String,
    val bgMid: String,
    val bgBottom: String,
    val text: String,
    val text2: String,
    val muted: String,
    val accent: String,
    val accentB: String,
    val accent2: String,
    val panel: String,
    val ring: String,
    val light: Boolean = false
)

object Palettes {
    val ALL: Map<String, Palette> = linkedMapOf(
        "ink" to Palette("ink", "墨夜", "05070D", "0A1020", "111A2A", "FAF4E8", "D6D0C4", "A9A59B", "D8B36A", "F4D99E", "7896AA", "0B111C", "3A3D3C"),
        "predawn" to Palette("predawn", "破晓", "070812", "141226", "281A2A", "FAF4E8", "D6D0C4", "A9A59B", "C9A0A0", "E8C3A8", "8C9DBB", "0B0A16", "3B3544"),
        "dawn" to Palette("dawn", "晨曦", "0A1018", "1A2327", "383129", "FAF4E8", "D6D0C4", "A9A59B", "D8A86E", "F0D0A0", "91A9A4", "111820", "464A44"),
        "morning" to Palette("morning", "上午", "071312", "112320", "23423A", "FAF4E8", "D6D0C4", "A9A59B", "C9BE8E", "E8DDB0", "9EC6B8", "0A1A17", "394B43"),
        "noon" to Palette("noon", "正午", "0A1715", "15302B", "2B4E43", "FAF4E8", "D6D0C4", "A9A59B", "D9C28C", "F4E2B4", "A8C7BA", "0B1E1A", "41564C"),
        "afternoon" to Palette("afternoon", "午后", "101210", "24221B", "3B3224", "FAF4E8", "D6D0C4", "A9A59B", "DDB071", "F2D09A", "B5AD8C", "151711", "4A493C"),
        "dusk" to Palette("dusk", "黄昏", "130C13", "28141B", "401E22", "FAF4E8", "D6D0C4", "A9A59B", "DE855F", "F2B08C", "C49A84", "1A0D12", "4E3733"),
        "evening" to Palette("evening", "入夜", "070A16", "0D1426", "171E33", "FAF4E8", "D6D0C4", "A9A59B", "C9A96E", "E8C98F", "8FA3BE", "0A101C", "3A3F48"),
        "jade" to Palette("jade", "青瓷", "04100F", "0A1C1A", "102A25", "F3F8EF", "C6D8CF", "9DB3A9", "A9D0BE", "D9EFE4", "C9A96E", "0A1A17", "2F4540"),
        "cinnabar" to Palette("cinnabar", "朱砂", "120608", "240C0F", "341114", "FFF2E7", "E0C8BE", "B99B91", "E06A4E", "F3A082", "D8B36A", "1B0A0D", "4A2A28"),
        "paper" to Palette("paper", "素笺", "F5EFE2", "EDE3D0", "E2D4BC", "211E19", "4E463A", "6D6253", "A8442E", "C15B3E", "3E5C55", "FFFAEE", "D8C9B2", light = true)
    )

    val AUTO_HOURS = doubleArrayOf(0.0, 4.5, 6.5, 9.0, 12.0, 16.0, 18.5, 21.0, 24.0)
    val AUTO_SEQ = arrayOf("ink", "predawn", "dawn", "morning", "noon", "afternoon", "dusk", "evening", "ink")

    /** 用户可选的五套外观：自动、墨夜、青瓷、朱砂、素笺 */
    val USER_THEMES = listOf("auto", "ink", "jade", "cinnabar", "paper")

    val THEME_NAMES = mapOf("auto" to "自动", "ink" to "墨夜", "jade" to "青瓷", "cinnabar" to "朱砂", "paper" to "素笺")

    fun hexToRgb(hex: String): IntArray {
        val n = hex.replace("#", "").toInt(16)
        return intArrayOf((n shr 16) and 0xFF, (n shr 8) and 0xFF, n and 0xFF)
    }

    /** 输出大写 6 位十六进制，与 ALL 中的常量写法保持一致 */
    fun rgbToHex(r: Double, g: Double, b: Double): String {
        fun c(v: Double) = Math.round(v).toInt().coerceIn(0, 255).toString(16).padStart(2, '0').uppercase()
        return c(r) + c(g) + c(b)
    }

    fun lerpHex(a: String, b: String, t: Double): String {
        val x = hexToRgb(a); val y = hexToRgb(b)
        return rgbToHex(x[0] + (y[0] - x[0]) * t, x[1] + (y[1] - x[1]) * t, x[2] + (y[2] - x[2]) * t)
    }

    /** hour: 0.0 .. 24.0 */
    fun forTheme(theme: String, hour: Double): Palette {
        if (theme != "auto") return ALL[theme] ?: ALL.getValue("ink")
        val h = hour.coerceIn(0.0, 24.0)
        var i = 0
        while (i < AUTO_HOURS.size - 2 && h >= AUTO_HOURS[i + 1]) i++
        val span = AUTO_HOURS[i + 1] - AUTO_HOURS[i]
        var t = if (span <= 0.0) 0.0 else ((h - AUTO_HOURS[i]) / span).coerceIn(0.0, 1.0)
        t = t * t * (3 - 2 * t)
        val a = ALL.getValue(AUTO_SEQ[i]); val b = ALL.getValue(AUTO_SEQ[i + 1])
        return Palette(
            id = "auto", name = "自动",
            bgTop = lerpHex(a.bgTop, b.bgTop, t), bgMid = lerpHex(a.bgMid, b.bgMid, t), bgBottom = lerpHex(a.bgBottom, b.bgBottom, t),
            text = lerpHex(a.text, b.text, t), text2 = lerpHex(a.text2, b.text2, t), muted = lerpHex(a.muted, b.muted, t),
            accent = lerpHex(a.accent, b.accent, t), accentB = lerpHex(a.accentB, b.accentB, t), accent2 = lerpHex(a.accent2, b.accent2, t),
            panel = lerpHex(a.panel, b.panel, t), ring = lerpHex(a.ring, b.ring, t), light = false
        )
    }
}