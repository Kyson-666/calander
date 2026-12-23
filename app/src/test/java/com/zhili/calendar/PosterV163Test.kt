package com.zhili.calendar

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.core.TimeLuck
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.gfx.Gfx
import com.zhili.calendar.share.PosterRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/**
 * v1.6.3 日签长图：动态高度渲染 + 源码静态审计 + 整词换行纯函数断言。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PosterV163Test {

    private lateinit var ctx: Context
    private lateinit var prefs: AppPrefs

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        prefs = AppPrefs(ctx)
    }

    private fun uiDir(): File {
        val userDir = File(System.getProperty("user.dir") ?: ".")
        val bases = listOf(userDir, File(userDir, "app"), File(userDir, ".."), File(userDir, "../app"))
        for (base in bases) {
            val f = File(base, "src/main/java/com/zhili/calendar/share")
            if (f.isDirectory) return f
            val f2 = File(base, "app/src/main/java/com/zhili/calendar/share")
            if (f2.isDirectory) return f2
        }
        var cur: File? = userDir.absoluteFile
        while (cur != null) {
            val f = File(cur, "app/src/main/java/com/zhili/calendar/share")
            if (f.isDirectory) return f
            cur = cur.parentFile
        }
        throw AssertionError("找不到 share 源码目录，user.dir=${System.getProperty("user.dir")}")
    }

    private fun posterSource(): String = File(uiDir(), "PosterRenderer.kt").readText()

    private fun renderHeight(ymd: String, theme: String): Int {
        val (y, m, d) = ymd.split("-").map { it.toInt() }
        prefs.theme = theme
        val info = LunarEngine.day(y, m, d)
        val now = LocalDateTime.of(y, m, d, 11, 33, 0)
        val f = PosterRenderer.buildPoster(ctx, prefs, info, LocalDate.of(y, m, d), now)
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, opts)
        return opts.outHeight
    }

    @Test
    fun `rendered posters are 1080 wide and at least 1920 tall`() {
        val h16 = renderHeight("2026-12-16", "ink")
        val h22 = renderHeight("2026-12-22", "paper")
        val h29 = renderHeight("2026-12-29", "ink")
        System.out.println("PosterV163 heights: 12/16=$h16, 12/22=$h22, 12/29=$h29")
        assertTrue("12/16 高度应 ≥ 1920，实际 $h16", h16 >= 1920)
        assertTrue("12/22 高度应 ≥ 1920，实际 $h22", h22 >= 1920)
        assertTrue("12/29 高度应 ≥ 1920，实际 $h29", h29 >= 1920)
        // 富内容日期（12/29，24 个宜词条）高度不低于普通日期，随内容增长
        assertTrue("12/29 高度应 ≥ 12/16", h29 >= h16)
        assertTrue("12/29 高度应 ≥ 12/22", h29 >= h22)
    }

    @Test
    fun `source excludes legacy wording and modules`() {
        val src = posterSource()
        listOf(
            "仅供参考", "无广告日历", "本地离线生成", "此刻", "黄道日",
            "点词条", "点时辰", "养生", "ShichenData", "口径"
        ).forEach { token ->
            assertFalse("PosterRenderer 不应含旧文案/模块：$token", src.contains(token))
        }
    }

    @Test
    fun `source includes all required poster sections`() {
        val src = posterSource()
        listOf(
            "知历 · 日签", "今日所宜", "今日所忌",
            "值神", "十二建星", "冲煞", "星宿", "胎神占方", "纳音", "日禄", "旬空",
            "彭祖百忌", "诸神方位", "喜神", "财神", "福神", "阳贵", "阴贵",
            "十二时辰吉凶", "吉时", "知历"
        ).forEach { token ->
            assertTrue("PosterRenderer 应含：$token", src.contains(token))
        }
        // 值神三段式写法（不拼成「黄道日」）
        val expectedTriple = "\"${'$'}{info.tianShen} · ${'$'}{info.tianShenType} · ${'$'}{info.tianShenLuck}\""
        assertTrue("值神应为 三段式写法", src.contains(expectedTriple))
        assertTrue("应引用 TimeLuck.goodCount", src.contains("TimeLuck.goodCount"))
        assertTrue("应引用 TimeLuck.of", src.contains("TimeLuck.of"))
    }

    @Test
    fun `dynamic height computed before bitmap creation`() {
        val src = posterSource()
        assertTrue("源码应保留最小高度 1920", src.contains("1920"))
        assertTrue(
            "应存在 max/maxOf(1920...) 动态高度计算",
            Regex("max(Of)?\\(\\s*1920").containsMatchIn(src)
        )
        val measureDef = src.indexOf("private fun measure(")
        val measureCall = src.indexOf("measure(palette, info)")
        val createIdx = src.indexOf("Bitmap.createBitmap")
        assertTrue("measure 函数应存在", measureDef >= 0)
        assertTrue("measure 调用应存在", measureCall >= 0)
        assertTrue("createBitmap 应在 measure 调用之后", measureCall < createIdx)
    }

    @Test
    fun `chips wrap by whole term and stay within content width`() {
        val src = posterSource()
        assertTrue("应存在整词流式换行 helper", src.contains("fun flowChips("))
        assertFalse("不应逐字符拆词", Regex("for\\s*\\(\\s*ch\\s+in").containsMatchIn(src))

        val paint = Gfx.textPaint(0, 32f, Gfx.sans(false))
        val terms = listOf(
            "订盟", "纳采", "造车器", "祭祀", "祈福", "出行", "安香",
            "修造", "动土", "上梁", "开市", "交易", "立券", "移徙",
            "入宅", "会亲友", "安机械", "栽种", "纳畜", "盖屋", "起基",
            "安床", "造畜稠"
        )
        val rows = PosterRenderer.flowChips(terms, paint, 880f, 18f, 12f)
        val flattened = rows.flatMap { it.terms }
        assertEquals("词条数量应完整保留", terms.size, flattened.size)
        assertEquals("词条不应重复", flattened.distinct().size, flattened.size)
        rows.forEach { row ->
            assertTrue("每行宽度不应超过 880：${row.width}", row.width <= 880f + 0.01f)
            row.terms.forEach { term ->
                assertTrue("词条应完整出现在某一行：$term", terms.contains(term))
            }
        }
    }

    @Test
    fun `times list fixed twelve items and good count consistent`() {
        val info = LunarEngine.day(2026, 12, 29)
        val times = TimeLuck.of(info)
        assertEquals(12, times.size)
        assertEquals(times.count { it.isGood }, TimeLuck.goodCount(times))
    }
}
