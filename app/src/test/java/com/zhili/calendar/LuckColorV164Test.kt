package com.zhili.calendar

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.zhili.calendar.core.LuckColors
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.core.Palettes
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.share.PosterRenderer
import com.zhili.calendar.ui.hexColor
import com.zhili.calendar.ui.paletteToColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.sqrt

/**
 * v1.6.4 吉凶语义配色统一 + 诸神方位居中对齐：常量/纯函数、源码静态审计、渲染回归。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LuckColorV164Test {

    private lateinit var ctx: Context
    private lateinit var prefs: AppPrefs

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        prefs = AppPrefs(ctx)
    }

    private fun locateSource(rel: String): File {
        val candidates = LinkedHashSet<File>()
        val dir = System.getProperty("user.dir")
        if (!dir.isNullOrBlank()) {
            val base = File(dir)
            candidates += File(base, rel)
            candidates += File(base, "app/$rel")
            var cur: File? = base
            while (cur != null) {
                candidates += File(cur, "app/$rel")
                candidates += File(cur, rel)
                cur = cur.parentFile
            }
        }
        return candidates.firstOrNull { it.isFile } ?: error("找不到源码：$rel（user.dir=$dir）")
    }

    private fun readSource(rel: String): String = locateSource(rel).readText(Charsets.UTF_8)

    private fun rgb(hex: String): IntArray {
        val n = hex.trimStart('#').toInt(16)
        return intArrayOf((n shr 16) and 0xFF, (n shr 8) and 0xFF, n and 0xFF)
    }

    private fun dist(a: String, b: String): Double {
        val x = rgb(a); val y = rgb(b)
        return sqrt(((x[0] - y[0]) * (x[0] - y[0]) + (x[1] - y[1]) * (x[1] - y[1]) + (x[2] - y[2]) * (x[2] - y[2])).toDouble())
    }

    // ===== ① 常量 / 纯函数 =====

    @Test
    fun `good is green and bad is red across light and dark`() {
        val gd = rgb(LuckColors.goodHex(false)); val bd = rgb(LuckColors.badHex(false))
        assertTrue("深色吉色 G 应最高", gd[1] > gd[0] && gd[1] > gd[2])
        assertTrue("深色凶色 R 应最高", bd[0] > bd[1] && bd[0] > bd[2])
        val gl = rgb(LuckColors.goodHex(true)); val bl = rgb(LuckColors.badHex(true))
        assertTrue("浅色吉色 G 应最高", gl[1] > gl[0] && gl[1] > gl[2])
        assertTrue("浅色凶色 R 应最高", bl[0] > bl[1] && bl[0] > bl[2])
    }

    @Test
    fun `good and bad are far apart and distinct`() {
        assertTrue("深色 good/bad 距离 ≥120", dist(LuckColors.goodHex(false), LuckColors.badHex(false)) >= 120)
        assertTrue("浅色 good/bad 距离 ≥120", dist(LuckColors.goodHex(true), LuckColors.badHex(true)) >= 120)
        assertTrue("深色 good != bad", LuckColors.goodHex(false) != LuckColors.badHex(false))
        assertTrue("浅色 good != bad", LuckColors.goodHex(true) != LuckColors.badHex(true))
    }

    @Test
    fun `luck colors differ from theme accents`() {
        val palettes = Palettes.ALL.values
        val accents = palettes.map { it.accent.uppercase() }
        val accentBs = palettes.map { it.accentB.uppercase() }
        val accent2s = palettes.map { it.accent2.uppercase() }
        val candidates = listOf(
            "深色吉 goodHex(false)" to LuckColors.goodHex(false),
            "深色凶 badHex(false)" to LuckColors.badHex(false),
            "浅色吉 goodHex(true)" to LuckColors.goodHex(true),
            "浅色凶 badHex(true)" to LuckColors.badHex(true)
        )
        candidates.forEach { (label, hex) ->
            val h = hex.uppercase()
            assertFalse("$label 不应等于任何主题 accent", accents.contains(h))
            assertFalse("$label 不应等于任何主题 accentB", accentBs.contains(h))
            assertFalse("$label 不应等于任何主题 accent2", accent2s.contains(h))
        }
    }

    @Test
    fun `paletteToColors exposes good bad and keeps holiday`() {
        val ink = paletteToColors(Palettes.ALL.getValue("ink"))
        assertEquals(hexColor(LuckColors.goodHex(false)).value, ink.good.value)
        assertEquals(hexColor(LuckColors.badHex(false)).value, ink.bad.value)
        assertEquals(hexColor("E2604A").value, ink.holiday.value)

        val paper = paletteToColors(Palettes.ALL.getValue("paper"))
        assertEquals(hexColor(LuckColors.goodHex(true)).value, paper.good.value)
        assertEquals(hexColor(LuckColors.badHex(true)).value, paper.bad.value)
        assertEquals(hexColor("C0392B").value, paper.holiday.value)
    }

    // ===== ② 源码静态审计 =====

    @Test
    fun `luck colors file exists with constants and accessors`() {
        val src = readSource("app/src/main/java/com/zhili/calendar/core/LuckColors.kt")
        listOf("4FD1A5", "FF7A6B", "0B7A5B", "C0392B").forEach {
            assertTrue("LuckColors 应含 $it", src.contains(it))
        }
        assertTrue("应含 fun goodHex(", src.contains("fun goodHex("))
        assertTrue("应含 fun badHex(", src.contains("fun badHex("))
    }

    @Test
    fun `theme wires good bad from LuckColors and keeps holiday`() {
        val src = readSource("app/src/main/java/com/zhili/calendar/ui/Theme.kt")
        assertTrue("ZhColors 应含 good", src.contains("val good: Color"))
        assertTrue("ZhColors 应含 bad", src.contains("val bad: Color"))
        assertTrue("应取 LuckColors.goodHex(light)", src.contains("LuckColors.goodHex(light)"))
        assertTrue("应取 LuckColors.badHex(light)", src.contains("LuckColors.badHex(light)"))
        assertTrue("holiday 旧逻辑应保留", src.contains("holiday = if (light) hexColor(\"C0392B\") else hexColor(\"E2604A\")"))
    }

    private fun bodyOf(src: String, fnStart: String): String {
        val start = src.indexOf(fnStart)
        assertTrue("应存在 $fnStart", start >= 0)
        val next = src.indexOf("private fun ", start + 1)
        return if (next >= 0) src.substring(start, next) else src.substring(start)
    }

    @Test
    fun `poster gods card centers label and value`() {
        val src = readSource("app/src/main/java/com/zhili/calendar/share/PosterRenderer.kt")
        val body = bodyOf(src, "private fun drawGodsCard(")
        assertTrue("诸神标签应 CENTER", body.contains("Paint.Align.CENTER"))
        val centerCount = Regex("Paint\\.Align\\.CENTER").findAll(body).count()
        assertTrue("标签与值两处都应 CENTER（实际 $centerCount）", centerCount >= 2)
    }

    @Test
    fun `poster shichen card uses luck colors and drops accent holiday split`() {
        val src = readSource("app/src/main/java/com/zhili/calendar/share/PosterRenderer.kt")
        val body = bodyOf(src, "private fun drawShichenCard(")
        assertTrue("时辰格应引用 goodHex", body.contains("LuckColors.goodHex"))
        assertTrue("时辰格应引用 badHex", body.contains("LuckColors.badHex"))
        assertFalse("时辰格不应再按 good 分配 accent", body.contains("if (good) accent"))
        assertFalse("时辰格不应再出现 else jiColor", body.contains("else jiColor"))
        assertFalse("时辰格不应再用 accentLine 作格边", body.contains("accentLine"))
        assertFalse("时辰格不应再用 accentSoft 作格底", body.contains("accentSoft"))
        assertTrue("吉时数应用 good 色", body.contains("LuckColors.goodHex(p.light)"))
    }

    @Test
    fun `poster huangli values tint by luck`() {
        val src = readSource("app/src/main/java/com/zhili/calendar/share/PosterRenderer.kt")
        val body = bodyOf(src, "private fun drawHuangliCard(")
        assertTrue("黄历卡应按 good 着色", body.contains("LuckColors.goodHex"))
        assertTrue("黄历卡应按 bad 着色", body.contains("LuckColors.badHex"))
    }

    @Test
    fun `dayDetail uses good bad for luck and keeps yi ji holiday`() {
        val src = readSource("app/src/main/java/com/zhili/calendar/ui/DayDetail.kt")
        assertFalse("时辰不应再用 accent/holiday 分配吉凶", src.contains("if (t.isGood) c.accent else c.holiday"))
        assertFalse("时辰不应再出现 if (t.isGood) c.accent", src.contains("if (t.isGood) c.accent"))
        assertTrue("应声明 luckColor = if (t.isGood) c.good else c.bad", src.contains("val luckColor = if (t.isGood) c.good else c.bad"))
        assertTrue("选中格软底 0.20", src.contains("luckColor.copy(alpha = 0.20f)"))
        assertTrue("未选中格软底 0.10", src.contains("luckColor.copy(alpha = 0.10f)"))
        assertTrue("未选中格描边 0.38", src.contains("luckColor.copy(alpha = 0.38f)"))
        assertTrue("详解头部 Pill 应用 good/bad", src.contains("Pill(t.luckLabel, if (t.isGood) c.good else c.bad)"))
        assertTrue("吉时 N 个应用 c.good", src.contains("Text(\"吉时 ${'$'}goodCount 个\""))
        assertTrue("吉神宜趋应用 c.good", src.contains("AlmanacListBlock(\"吉神宜趋\", info.jiShen, c.good)"))
        assertTrue("凶煞宜忌应用 c.bad", src.contains("AlmanacListBlock(\"凶煞宜忌\", info.xiongSha, c.bad)"))
        // 宜忌未误改
        assertTrue("忌圆章仍用 holiday", src.contains("CircleBadge(\"忌\", c.holiday)"))
        assertTrue("忌词条仍用 holiday", src.contains("TermChip(term, c.holiday, on)"))
    }

    @Test
    fun `auspicious huangdao pill uses good`() {
        val src = readSource("app/src/main/java/com/zhili/calendar/ui/AuspiciousScreen.kt")
        assertTrue("黄道胶囊应 c.good", src.contains("Pill(\"黄道\", c.good)"))
        assertFalse("黄道胶囊不应再 c.accent", src.contains("Pill(\"黄道\", c.accent)"))
        assertTrue("节气胶囊仍 c.accent", src.contains("Pill(d.jieQi, c.accent)"))
    }

    // ===== ③ 渲染回归 =====

    @Test
    fun `render 12 29 ink and paper without error`() {
        listOf("ink", "paper").forEach { theme ->
            prefs.theme = theme
            val info = LunarEngine.day(2026, 12, 29)
            val now = LocalDateTime.of(2026, 12, 29, 21, 10, 0)
            val f = PosterRenderer.buildPoster(ctx, prefs, info, LocalDate.of(2026, 12, 29), now)
            assertTrue("海报文件不存在", f.exists())
            assertTrue("海报太小：${f.length()}", f.length() > 15_000)
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, opts)
            assertEquals(1080, opts.outWidth)
            assertTrue("高度应 ≥ 1920，实际 ${opts.outHeight}", opts.outHeight >= 1920)
            assertEquals("image/png", opts.outMimeType)
            val full = BitmapFactory.decodeFile(f.absolutePath)
            assertNotNull(full)
            full.recycle()
        }
    }
}
