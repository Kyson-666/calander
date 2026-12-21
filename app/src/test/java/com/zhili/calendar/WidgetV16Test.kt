package com.zhili.calendar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.zhili.calendar.core.Anniversary
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.widget.AnniversaryWidgetProvider
import com.zhili.calendar.widget.TermWidgetProvider
import com.zhili.calendar.widget.WeekWidgetProvider
import com.zhili.calendar.widget.WidgetRenderer
import com.zhili.calendar.widget.WidgetUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDateTime

/**
 * v1.6 新增三款桌面组件（纪念日 2×2 / 周历 4×2 / 节气 4×2）的 Android 层测试：
 * 渲染非空、尺寸限幅、点击 PendingIntent 目标 Tab / 子页、偏好持久化与旧 JSON 兼容。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetV16Test {
    private lateinit var ctx: Context
    private lateinit var prefs: AppPrefs

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        prefs = AppPrefs(ctx)
    }

    private fun assertOpaque(bmp: Bitmap, w: Int, h: Int) {
        assertEquals(w, bmp.width)
        assertEquals(h, bmp.height)
        assertEquals(255, Color.alpha(bmp.getPixel(w / 2, h / 2)))
        assertEquals("圆角外应为透明", 0, Color.alpha(bmp.getPixel(0, 0)))
    }

    @Test
    fun anniversaryRenderer_allModesProduceOpaqueBitmaps() {
        // 空态
        prefs.saveAnniversaries(emptyList())
        prefs.pinnedAnnivId = ""
        val empty = WidgetRenderer.renderAnniversary(ctx, prefs, 150, 150, 2f, LocalDateTime.of(2026, 12, 21, 10, 0))
        assertOpaque(empty, 300, 300)
        empty.recycle()

        // 倒数：2026-12-21 → 2027-01-02，还有 12 天
        prefs.saveAnniversaries(listOf(Anniversary("a", "结婚纪念日", "solar", 1, 2)))
        prefs.pinnedAnnivId = "a"
        val countdown = WidgetRenderer.renderAnniversary(ctx, prefs, 150, 150, 2f, LocalDateTime.of(2026, 12, 21, 10, 0))
        assertOpaque(countdown, 300, 300)
        countdown.recycle()

        // 当天
        prefs.saveAnniversaries(listOf(Anniversary("b", "生日", "solar", 12, 21)))
        val today = WidgetRenderer.renderAnniversary(ctx, prefs, 150, 150, 2f, LocalDateTime.of(2026, 12, 21, 10, 0))
        assertOpaque(today, 300, 300)
        today.recycle()

        // 单次已过：2025-12-21 → 2026-12-21，已 365 天
        prefs.saveAnniversaries(listOf(Anniversary("c", "入职纪念日", "solar", 12, 21, year = 2025)))
        val elapsed = WidgetRenderer.renderAnniversary(ctx, prefs, 150, 150, 2f, LocalDateTime.of(2026, 12, 21, 10, 0))
        assertOpaque(elapsed, 300, 300)
        elapsed.recycle()
    }

    @Test
    fun anniversaryRenderer_sizeClamping_tinyAndOversized() {
        prefs.saveAnniversaries(listOf(Anniversary("a", "生日", "solar", 12, 21)))
        // 极小尺寸：位图边长下限 60
        val tiny = WidgetRenderer.renderAnniversary(ctx, prefs, 40, 40, 1f, LocalDateTime.of(2026, 12, 21, 10, 0))
        assertEquals(60, tiny.width)
        assertEquals(60, tiny.height)
        tiny.recycle()
        // 极大尺寸：按请求尺寸出图，不崩溃
        val huge = WidgetRenderer.renderAnniversary(ctx, prefs, 600, 300, 1f, LocalDateTime.of(2026, 12, 21, 10, 0))
        assertEquals(600, huge.width)
        assertEquals(300, huge.height)
        assertEquals(255, Color.alpha(huge.getPixel(300, 150)))
        huge.recycle()
    }

    @Test
    fun weekRenderer_weekStartOrdersAndBadgeFlags_doNotCrash() {
        val now = LocalDateTime.of(2026, 12, 21, 10, 0)
        for (weekStart in listOf(0, 1)) {
            prefs.weekStart = weekStart
            val bmp = WidgetRenderer.renderWeek(ctx, prefs, 250, 125, 2f, now)
            assertEquals(500, bmp.width)
            assertEquals(250, bmp.height)
            assertEquals(255, Color.alpha(bmp.getPixel(250, 125)))
            bmp.recycle()
        }
        // 关闭农历 / 角标
        prefs.weekStart = 1
        prefs.showLunar = false
        prefs.showBadge = false
        val bare = WidgetRenderer.renderWeek(ctx, prefs, 250, 125, 2f, now)
        assertTrue(bare.width > 0)
        bare.recycle()
        prefs.showLunar = true
        prefs.showBadge = true

        // 含法定假日的一周（2027-01-01 元旦）
        val holidayWeek = WidgetRenderer.renderWeek(ctx, prefs, 250, 125, 2f, LocalDateTime.of(2027, 1, 1, 10, 0))
        assertEquals(500, holidayWeek.width)
        assertEquals(255, Color.alpha(holidayWeek.getPixel(250, 125)))
        holidayWeek.recycle()
    }

    @Test
    fun termRenderer_nextAndTodayTerm() {
        // 2026-12-21 的下一节气为冬至
        val nextInfo = LunarEngine.day("2026-12-21")
        assertEquals("冬至", nextInfo.nextTerm.name)
        val next = WidgetRenderer.renderTerm(ctx, prefs, 300, 150, 2f, LocalDateTime.of(2026, 12, 21, 10, 0))
        assertEquals(600, next.width)
        assertEquals(300, next.height)
        assertEquals(255, Color.alpha(next.getPixel(300, 150)))
        next.recycle()

        // 交节当天：显示今日节气
        val todayTerm = WidgetRenderer.renderTerm(ctx, prefs, 300, 150, 2f, LocalDateTime.of(2026, 12, 22, 10, 0))
        assertEquals(600, todayTerm.width)
        assertEquals(255, Color.alpha(todayTerm.getPixel(300, 150)))
        todayTerm.recycle()
    }

    @Test
    fun providers_declareClickTabAndSub() {
        val anniv = AnniversaryWidgetProvider()
        assertEquals("mine", anniv.clickTab)
        assertEquals("anniversary", anniv.clickSub)

        val week = WeekWidgetProvider()
        assertEquals("calendar", week.clickTab)
        assertEquals("", week.clickSub)

        val term = TermWidgetProvider()
        assertEquals("holiday", term.clickTab)
        assertEquals("", term.clickSub)
    }

    @Test
    fun launchIntent_pendingIntentCarriesTabAndSub() {
        val pi = MainActivity.launchIntent(ctx, "mine", "anniversary")
        assertNotNull(pi)
        val saved = shadowOf(pi).getSavedIntent()
        assertEquals("mine", saved.getStringExtra("tab"))
        assertEquals("anniversary", saved.getStringExtra("sub"))

        // 旧两参签名：sub 为空
        val legacy = MainActivity.launchIntent(ctx, "calendar")
        val legacySaved = shadowOf(legacy).getSavedIntent()
        assertEquals("calendar", legacySaved.getStringExtra("tab"))
        assertTrue(legacySaved.getStringExtra("sub").isNullOrEmpty())
    }

    @Test
    fun prefs_pinnedAnnivPersists_andLegacyJsonCompatible() {
        assertEquals("", prefs.pinnedAnnivId)
        prefs.pinnedAnnivId = "id-9"
        val again = AppPrefs(ctx)
        assertEquals("id-9", again.pinnedAnnivId)

        // 旧版 JSON（无 onWidget 字段）可正常解析，缺省为 false
        val legacyJson = """
            [{"id":"old-1","title":"母亲生日","kind":"lunar","month":11,"day":8,"leap":false,"remind":true}]
        """.trimIndent()
        prefs.anniversariesJson = legacyJson
        val loaded = prefs.loadAnniversaries()
        assertEquals(1, loaded.size)
        assertEquals("old-1", loaded[0].id)
        assertFalse(loaded[0].onWidget)
        assertEquals("母亲生日", loaded[0].title)

        // 新字段往返保留
        prefs.saveAnniversaries(listOf(Anniversary("n-1", "结婚纪念", "solar", 5, 20, year = 2020, onWidget = true)))
        val round = AppPrefs(ctx).loadAnniversaries()
        assertEquals(1, round.size)
        assertTrue(round[0].onWidget)
    }

    @Test
    fun widgetUpdater_refreshesAllSixProvidersWithoutCrash() {
        WidgetUpdater.updateAll(ctx)
    }
}
