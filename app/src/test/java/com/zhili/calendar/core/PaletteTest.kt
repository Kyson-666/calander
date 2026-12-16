package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    @Test
    fun userThemes_andNames() {
        assertEquals(listOf("auto", "ink", "jade", "cinnabar", "paper"), Palettes.USER_THEMES)
        assertEquals(5, Palettes.THEME_NAMES.size)
        Palettes.USER_THEMES.forEach { assertTrue(Palettes.THEME_NAMES.containsKey(it)) }
        assertEquals("自动", Palettes.THEME_NAMES["auto"])
        assertEquals("墨夜", Palettes.THEME_NAMES["ink"])
        assertEquals("青瓷", Palettes.THEME_NAMES["jade"])
        assertEquals("朱砂", Palettes.THEME_NAMES["cinnabar"])
        assertEquals("素笺", Palettes.THEME_NAMES["paper"])
    }

    @Test
    fun allPalettes_areWellFormed() {
        assertEquals(11, Palettes.ALL.size)
        assertEquals(11, Palettes.ALL.values.map { it.id }.toSet().size)
        val hex6 = Regex("^[0-9a-fA-F]{6}$")
        for (p in Palettes.ALL.values) {
            for (f in listOf(p.bgTop, p.bgMid, p.bgBottom, p.text, p.text2, p.muted, p.accent, p.accentB, p.accent2, p.panel, p.ring)) {
                assertTrue("非法颜色 ${p.id}: $f", hex6.matches(f))
            }
        }
        assertEquals(listOf("ink", "predawn", "dawn", "morning", "noon", "afternoon", "dusk", "evening", "ink"), Palettes.AUTO_SEQ.toList())
        assertEquals(9, Palettes.AUTO_HOURS.size)
        assertEquals(9, Palettes.AUTO_SEQ.size)
        assertEquals(0.0, Palettes.AUTO_HOURS.first(), 0.0)
        assertEquals(24.0, Palettes.AUTO_HOURS.last(), 0.0)
        assertTrue(Palettes.ALL.getValue("paper").light)
        assertFalse(Palettes.ALL.getValue("ink").light)
        assertFalse(Palettes.ALL.getValue("jade").light)
        assertFalse(Palettes.ALL.getValue("cinnabar").light)
    }

    @Test
    fun fixedThemes_returnExactPalette() {
        assertSame(Palettes.ALL.getValue("ink"), Palettes.forTheme("ink", 3.0))
        assertSame(Palettes.ALL.getValue("ink"), Palettes.forTheme("ink", 22.0))
        assertSame(Palettes.ALL.getValue("jade"), Palettes.forTheme("jade", 12.0))
        assertSame(Palettes.ALL.getValue("cinnabar"), Palettes.forTheme("cinnabar", 0.0))
        assertSame(Palettes.ALL.getValue("paper"), Palettes.forTheme("paper", 18.0))
        // 未知主题回退到墨夜
        assertSame(Palettes.ALL.getValue("ink"), Palettes.forTheme("unknown", 12.0))
    }

    @Test
    fun autoTheme_exactNodes() {
        val cases = listOf(
            0.0 to "ink", 4.5 to "predawn", 6.5 to "dawn", 9.0 to "morning", 12.0 to "noon",
            16.0 to "afternoon", 18.5 to "dusk", 21.0 to "evening", 24.0 to "ink"
        )
        for ((hour, id) in cases) {
            val p = Palettes.forTheme("auto", hour)
            val ref = Palettes.ALL.getValue(id)
            assertEquals("hour=$hour id", "auto", p.id)
            assertEquals("hour=$hour bgTop", ref.bgTop, p.bgTop)
            assertEquals("hour=$hour bgMid", ref.bgMid, p.bgMid)
            assertEquals("hour=$hour bgBottom", ref.bgBottom, p.bgBottom)
            assertEquals("hour=$hour accent", ref.accent, p.accent)
            assertEquals("hour=$hour accentB", ref.accentB, p.accentB)
            assertEquals("hour=$hour text", ref.text, p.text)
            assertEquals("hour=$hour panel", ref.panel, p.panel)
            assertFalse(p.light)
        }
    }

    @Test
    fun autoTheme_midpointsInterpolateSmoothly() {
        // 00:00 墨夜 → 04:30 破晓，02:15 处于正中且 smoothstep(0.5)=0.5
        val mid = Palettes.forTheme("auto", 2.25)
        assertEquals("060810", mid.bgTop)
        assertEquals("D1AA85", mid.accent)
        assertEquals("auto", mid.id)

        // 12:00 正午 → 16:00 午后，14:00 中点
        val a = Palettes.ALL.getValue("noon")
        val b = Palettes.ALL.getValue("afternoon")
        val mid2 = Palettes.forTheme("auto", 14.0)
        assertEquals(Palettes.lerpHex(a.bgTop, b.bgTop, 0.5), mid2.bgTop)
        assertEquals(Palettes.lerpHex(a.accent, b.accent, 0.5), mid2.accent)

        // 16:00 午后 → 18:30 黄昏，17:15 中点
        val c = Palettes.ALL.getValue("afternoon")
        val d = Palettes.ALL.getValue("dusk")
        val mid3 = Palettes.forTheme("auto", 17.25)
        assertEquals(Palettes.lerpHex(c.bgBottom, d.bgBottom, 0.5), mid3.bgBottom)

        // 超出范围按边界处理
        assertEquals(Palettes.forTheme("auto", 0.0).bgTop, Palettes.forTheme("auto", -3.0).bgTop)
        assertEquals(Palettes.forTheme("auto", 24.0).bgTop, Palettes.forTheme("auto", 30.0).bgTop)
    }

    @Test
    fun autoTheme_isSmoothAndContinuous() {
        // 相邻 1 分钟的变化幅度很小，且一天 1440 分钟全程颜色合法
        val hex6 = Regex("^[0-9a-fA-F]{6}$")
        var prev = Palettes.forTheme("auto", 0.0)
        for (minute in 1..1440) {
            val cur = Palettes.forTheme("auto", minute / 60.0)
            assertTrue(hex6.matches(cur.bgTop) && hex6.matches(cur.accent) && hex6.matches(cur.muted))
            val r1 = Palettes.hexToRgb(prev.accent); val r2 = Palettes.hexToRgb(cur.accent)
            val diff = Math.abs(r1[0] - r2[0]) + Math.abs(r1[1] - r2[1]) + Math.abs(r1[2] - r2[2])
            assertTrue("分钟 $minute 变化过大：$diff", diff <= 12)
            prev = cur
        }
        // 12 点整与 24 点整都应回落到墨夜
        assertEquals(Palettes.ALL.getValue("ink").bgTop, Palettes.forTheme("auto", 24.0).bgTop)
        assertEquals(Palettes.ALL.getValue("ink").accent, Palettes.forTheme("auto", 0.0).accent)
    }

    @Test
    fun colorHelpers() {
        assertEquals(listOf(216, 179, 106), Palettes.hexToRgb("D8B36A").toList())
        assertEquals(listOf(216, 179, 106), Palettes.hexToRgb("#D8B36A").toList())
        assertEquals("808080", Palettes.lerpHex("000000", "FFFFFF", 0.5))
        assertEquals("000000", Palettes.lerpHex("000000", "FFFFFF", 0.0))
        assertEquals("FFFFFF", Palettes.lerpHex("000000", "FFFFFF", 1.0))
        assertEquals("0A1020", Palettes.rgbToHex(10.0, 16.0, 32.0))
        assertEquals("FF0080", Palettes.rgbToHex(300.0, -5.0, 127.6))
        assertEquals("000000", Palettes.rgbToHex(-100.0, -1.0, -200.0))
    }
}