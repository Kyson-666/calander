package com.zhili.calendar

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.view.LayoutInflater
import android.widget.TextClock
import androidx.test.core.app.ApplicationProvider
import com.zhili.calendar.core.Anniversary
import com.zhili.calendar.core.HolidayItem
import com.zhili.calendar.core.HolidayPack
import com.zhili.calendar.core.HolidayYear
import com.zhili.calendar.core.Holidays
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.data.UpdateManager
import com.zhili.calendar.remind.Reminders
import com.zhili.calendar.share.PosterRenderer
import com.zhili.calendar.widget.WidgetRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Android 层（SharedPreferences、提醒计划、日签渲染、小组件渲染）的 JVM 测试，
 * 借助 Robolectric 在无真机 / 模拟器的环境下验证代码路径。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AndroidLayerTest {
    private lateinit var ctx: Context
    private lateinit var prefs: AppPrefs

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        prefs = AppPrefs(ctx)
    }

    @Test
    fun prefs_defaultsAndPersistence() {
        assertEquals("auto", prefs.theme)
        assertFalse(prefs.senior)
        assertEquals(1, prefs.weekStart)
        assertTrue(prefs.showLunar)
        assertTrue(prefs.showTerm)
        assertTrue(prefs.showBadge)
        assertTrue(prefs.showSeconds)
        assertTrue(prefs.showTips)
        assertFalse(prefs.remindersOn)
        assertTrue(prefs.remindWork)
        assertTrue(prefs.remindTerm)
        assertTrue(prefs.remindAnniversary)
        assertFalse(prefs.soundOn)
        assertEquals("", prefs.customPackJson)
        assertEquals("", prefs.anniversariesJson)
        assertEquals(emptyList<Anniversary>(), prefs.loadAnniversaries())
        assertNull(prefs.customPack())
        assertEquals(listOf(2026, 2027), prefs.holidayYears().keys.toList())
        assertEquals(Holidays.BUILTIN_VERSION, prefs.packVersion())

        prefs.theme = "jade"
        prefs.senior = true
        prefs.weekStart = 0
        prefs.showLunar = false
        prefs.showSeconds = false
        prefs.soundOn = true
        val again = AppPrefs(ctx)
        assertEquals("jade", again.theme)
        assertTrue(again.senior)
        assertEquals(0, again.weekStart)
        assertFalse(again.showLunar)
        assertFalse(again.showSeconds)
        assertTrue(again.soundOn)
        assertTrue(again.showTerm)
    }

    @Test
    fun anniversaries_roundTrip() {
        val list = listOf(
            Anniversary("id-1", "母亲生日", "lunar", 11, 8, null, false, true),
            Anniversary("id-2", "结婚纪念日", "solar", 5, 20, 2020, false, false),
            Anniversary("id-3", "闰月生日", "lunar", 6, 15, 1990, true, true)
        )
        prefs.saveAnniversaries(list)
        val loaded = AppPrefs(ctx).loadAnniversaries()
        assertEquals(3, loaded.size)
        assertEquals(list[0], loaded[0])
        assertEquals(list[1], loaded[1])
        assertEquals(2020, loaded[1].year)
        assertFalse(loaded[1].remind)
        assertEquals(list[2], loaded[2])
        assertTrue(loaded[2].leap)
        // 损坏数据不崩溃，返回空列表
        prefs.anniversariesJson = "{not-json"
        assertEquals(emptyList<Anniversary>(), prefs.loadAnniversaries())
    }

    @Test
    fun customPack_importOverrideAndClear() {
        val custom = """
            {"schema":1,"version":"2028.01","years":{"2028":{"doc":"测试文件","pub":"2027-11-01","items":[
              {"name":"元旦","start":"2028-01-01","end":"2028-01-03","work":[]},
              {"name":"春节","start":"2028-01-25","end":"2028-02-02","work":["2028-01-23","2028-02-05"]}
            ]},"2027":{"items":[{"name":"测试覆盖","start":"2027-01-01","end":"2027-01-02"}]}}}
        """.trimIndent()
        prefs.saveCustomPack(custom)
        val again = AppPrefs(ctx)
        assertNotNull(again.customPack())
        assertEquals(listOf(2026, 2027, 2028), again.holidayYears().keys.toList())
        // 2026 保持内置
        assertEquals(7, again.holidayYears().getValue(2026).items.size)
        // 2027 被自定义覆盖
        assertEquals(1, again.holidayYears().getValue(2027).items.size)
        assertEquals("测试覆盖", again.holidayYears().getValue(2027).items[0].name)
        // 2028 新增
        val y28 = again.holidayYears().getValue(2028)
        assertEquals("测试文件", y28.doc)
        assertEquals(2, y28.items.size)
        assertEquals(3, y28.items[0].days)
        assertEquals(listOf("2028-01-23", "2028-02-05"), y28.items[1].work)
        assertTrue(again.packVersion().contains("2028.01"))
        assertTrue(again.packVersion().contains(Holidays.BUILTIN_VERSION))
        // 标记与下一个假期生效
        val marks = Holidays.marks(again.holidayYears().values)
        assertEquals("rest", marks.getValue("2028-01-01").type)
        assertEquals("work", marks.getValue("2028-02-05").type)
        val occ = Holidays.next("2027-12-31", again.holidayYears().values)!!
        assertEquals("元旦", occ.item.name)
        assertEquals(2028, occ.holiday.year)
        // 移除后恢复内置
        again.clearCustomPack()
        assertEquals("", again.customPackJson)
        assertEquals(listOf(2026, 2027), again.holidayYears().keys.toList())
        assertEquals(7, again.holidayYears().getValue(2027).items.size)
        // 损坏的自定义数据包被忽略
        again.customPackJson = "garbage"
        assertNull(again.customPack())
        assertEquals(listOf(2026, 2027), again.holidayYears().keys.toList())
    }

    @Test
    fun reminderPlans_workTermAnniversary() {
        prefs.remindersOn = true
        prefs.saveAnniversaries(
            listOf(
                Anniversary("a", "圣诞纪念", "solar", 12, 25, null, false, true),
                Anniversary("b", "今天生日", "lunar", 11, 8, null, false, true),
                Anniversary("c", "不提醒", "solar", 12, 26, null, false, false)
            )
        )
        val now = LocalDateTime.of(2026, 12, 16, 12, 0)
        val plans = Reminders.buildPlans(prefs, now)
        // 节气 1 + 纪念日 1（今天 09:00 的农历生日已过，不再提醒） + 2027 年 5 个调休上班日 × 2
        assertEquals(1 + 1 + 5 * 2, plans.size)
        assertEquals(plans.sortedBy { it.at }, plans)
        // 第一条：冬至
        val first = plans.first()
        assertEquals(LocalDateTime.of(2026, 12, 22, 9, 0), first.at)
        assertEquals("冬至 · 节气", first.title)
        assertTrue("冬至" in first.text && "12月22日" in first.text && "04:50" in first.text)
        // 第二条：圣诞纪念日
        val second = plans[1]
        assertEquals(LocalDateTime.of(2026, 12, 25, 9, 0), second.at)
        assertEquals("圣诞纪念", second.title)
        // 不含「不提醒」的纪念日，也不含今天的农历生日
        assertTrue(plans.none { it.title == "不提醒" })
        assertTrue(plans.none { it.title == "今天生日" })
        // 调休上班：2027-01-31 前一天 20:00 与当天 07:30
        assertTrue(plans.any { it.title == "调休上班提醒" && it.at == LocalDateTime.of(2027, 1, 30, 20, 0) && "1月31日" in it.text })
        assertTrue(plans.any { it.title == "调休上班提醒" && it.at == LocalDateTime.of(2027, 1, 31, 7, 30) })
        assertTrue(plans.any { it.title == "调休上班提醒" && it.at == LocalDateTime.of(2027, 10, 8, 20, 0) && "10月9日" in it.text })
        // 不包含已过去的 2026 年调休日
        assertTrue(plans.none { it.at.year == 2026 && it.title == "调休上班提醒" })

        // 冬至当天 10:00 之后再算：节气顺延到小寒
        val plansAfter = Reminders.buildPlans(prefs, LocalDateTime.of(2026, 12, 22, 10, 0))
        val term = plansAfter.first { it.title.endsWith("· 节气") }
        assertEquals("小寒 · 节气", term.title)
        assertEquals(LocalDateTime.of(2027, 1, 5, 9, 0), term.at)
        assertTrue("01-05" != term.text && "1月5日" in term.text && "22:09" in term.text)

        // 子开关关闭
        prefs.remindWork = false
        val noWork = Reminders.buildPlans(prefs, now)
        assertTrue(noWork.none { it.title == "调休上班提醒" })
        assertEquals(2, noWork.size)
        prefs.remindWork = true
        prefs.remindTerm = false
        val noTerm = Reminders.buildPlans(prefs, now)
        assertTrue(noTerm.none { it.title.endsWith("· 节气") })
        assertEquals(1 + 5 * 2, noTerm.size)
        prefs.remindTerm = true
        prefs.remindAnniversary = false
        assertEquals(11, Reminders.buildPlans(prefs, now).size)
        prefs.remindAnniversary = true
        // 总开关关闭 → 无计划
        prefs.remindersOn = false
        assertTrue(Reminders.buildPlans(prefs, now).isEmpty())
    }

    @Test
    fun reminderPlans_capAt24() {
        prefs.remindersOn = true
        // 23 个纪念日 + 节气（+ 调休 10 条）→ 截断为 24 条且仍按时间排序
        val list = (1..23).map { Anniversary("id$it", "纪念日$it", "solar", (it % 12) + 1, (it % 27) + 1, null, false, true) }
        prefs.saveAnniversaries(list)
        val plans = Reminders.buildPlans(prefs, LocalDateTime.of(2026, 12, 16, 12, 0))
        assertEquals(24, plans.size)
        assertEquals(plans.sortedBy { it.at }, plans)
    }

    @Test
    fun posterRenderer_outputs1080DynamicPng() {
        val now = LocalDateTime.of(2026, 12, 16, 11, 33, 0)
        // 12/16 × ink / paper / jade 三套主题
        for (theme in listOf("ink", "paper", "jade")) {
            prefs.theme = theme
            val info = LunarEngine.day(2026, 12, 16)
            val f = PosterRenderer.buildPoster(ctx, prefs, info, LocalDate.of(2026, 12, 16), now)
            assertTrue("海报文件不存在", f.exists())
            assertTrue("海报太小：${f.length()}", f.length() > 15_000)
            assertTrue(f.name.endsWith(".png"))
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, opts)
            assertEquals(1080, opts.outWidth)
            assertTrue("高度应 ≥ 1920，实际 ${opts.outHeight}", opts.outHeight >= 1920)
            assertEquals("image/png", opts.outMimeType)
            val full = BitmapFactory.decodeFile(f.absolutePath)
            assertNotNull(full)
            // 背景渐变不透明（采样顶部 / 中部 / 底部多点）
            listOf(
                full.width / 2 to 20,
                full.width / 2 to full.height / 2,
                full.width / 2 to full.height - 20
            ).forEach { (px, py) ->
                assertEquals(255, Color.alpha(full.getPixel(px, py)))
            }
            // 非纯色：顶部与底部像素颜色不同（渐变与内容存在）
            assertFalse(
                "顶部与底部不应为纯色",
                full.getPixel(full.width / 2, 20) == full.getPixel(full.width / 2, full.height - 20)
            )
            full.recycle()
        }
        // 节气日 12/22（paper）与富内容日 12/29（ink）正常渲染
        val dzInfo = LunarEngine.day(2026, 12, 22)
        prefs.theme = "paper"
        val dz = PosterRenderer.buildPoster(ctx, prefs, dzInfo, LocalDate.of(2026, 12, 22), now)
        assertTrue(dz.length() > 15_000)
        val dzOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(dz.absolutePath, dzOpts)
        assertEquals(1080, dzOpts.outWidth)
        assertTrue("12/22 高度应 ≥ 1920，实际 ${dzOpts.outHeight}", dzOpts.outHeight >= 1920)

        val richInfo = LunarEngine.day(2026, 12, 29)
        prefs.theme = "ink"
        val rich = PosterRenderer.buildPoster(ctx, prefs, richInfo, LocalDate.of(2026, 12, 29), now)
        assertTrue(rich.length() > 15_000)
        val richOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(rich.absolutePath, richOpts)
        assertEquals(1080, richOpts.outWidth)
        assertTrue("12/29 高度应 ≥ 1920，实际 ${richOpts.outHeight}", richOpts.outHeight >= 1920)
    }

    @Test
    fun widgetRenderers_produceOpaqueBitmaps() {
        for (theme in listOf("auto", "ink", "paper")) {
            prefs.theme = theme
            val today = WidgetRenderer.renderToday(ctx, prefs, 150, 150, 2f)
            assertEquals(300, today.width)
            assertEquals(300, today.height)
            assertEquals(255, Color.alpha(today.getPixel(150, 150)))
            assertEquals("圆角外应为透明", 0, Color.alpha(today.getPixel(0, 0)))
            today.recycle()

            val month = WidgetRenderer.renderMonth(ctx, prefs, 250, 220, 2f)
            assertEquals(500, month.width)
            assertEquals(440, month.height)
            assertEquals(255, Color.alpha(month.getPixel(250, 220)))
            month.recycle()

            val dial = WidgetRenderer.renderDial(ctx, prefs, 150, 150, 2f)
            assertEquals(300, dial.width)
            assertEquals(300, dial.height)
            assertEquals(255, Color.alpha(dial.getPixel(150, 150)))
            dial.recycle()
        }
        // 关闭月份小组件的角标 / 农历开关不应崩溃
        prefs.showBadge = false
        prefs.showLunar = false
        prefs.showTips = false
        val month2 = WidgetRenderer.renderMonth(ctx, prefs, 250, 220, 1.5f)
        assertEquals(375, month2.width)
        assertNotEquals(0, month2.getPixel(100, 100))
        month2.recycle()
        // 极端小尺寸也能渲染
        val tiny = WidgetRenderer.renderDial(ctx, prefs, 40, 40, 1f)
        assertEquals(60, tiny.width)
        tiny.recycle()
        // 时辰 2×2 精简卡片：开关秒数、非正方形尺寸与固定时刻均能正常渲染
        prefs.theme = "ink"
        prefs.showSeconds = true
        val fixed = LocalDateTime.of(2026, 12, 16, 16, 29, 8)
        val withSec = WidgetRenderer.renderDial(ctx, prefs, 150, 150, 2f, fixed)
        assertEquals(255, Color.alpha(withSec.getPixel(150, 120)))
        withSec.recycle()
        prefs.showSeconds = false
        val wide = WidgetRenderer.renderDial(ctx, prefs, 220, 120, 2f, fixed)
        assertEquals(440, wide.width)
        assertEquals(240, wide.height)
        assertEquals(255, Color.alpha(wide.getPixel(220, 120)))
        assertEquals("圆角外应为透明", 0, Color.alpha(wide.getPixel(0, 0)))
        wide.recycle()
    }

    @Test
    fun shichenWidget_usesLiveClockLayout() {
        val root = LayoutInflater.from(ctx).inflate(R.layout.widget_shichen_live, null)
        val hm = root.findViewById<TextClock>(R.id.widget_time_hm)
        val sec = root.findViewById<TextClock>(R.id.widget_time_sec)
        assertNotNull(hm)
        assertNotNull(sec)
        assertEquals("HH:mm", hm.format24Hour)
        assertEquals(":ss", sec.format24Hour)
        // 关闭时间绘制的背景位图仍能正常渲染（实际桌面由 TextClock 叠加显示时间）
        prefs.theme = "ink"
        val bg = WidgetRenderer.renderDial(ctx, prefs, 150, 150, 2f, LocalDateTime.of(2026, 12, 16, 16, 29, 8), drawTime = false)
        assertEquals(300, bg.width)
        assertEquals(255, Color.alpha(bg.getPixel(150, 150)))
        bg.recycle()
    }

    @Test
    fun autoPack_mergesWithBuiltinAndManualPackTakesPrecedence() {
        // 默认只有内置 2026 / 2027
        assertEquals(listOf(2026, 2027), prefs.holidayYears().keys.toList())
        // 自动更新写入 2028 年数据，无需用户导入即可生效
        val autoYear = HolidayYear(
            2028, "国务院办公厅放假安排", "",
            listOf(HolidayItem("元旦", "2028-01-01", "2028-01-03", 3, emptyList()))
        )
        prefs.autoPackJson = Holidays.packToJson(HolidayPack("自动同步", mapOf(2028 to autoYear)))
        assertEquals(listOf(2026, 2027, 2028), prefs.holidayYears().keys.toList())
        assertEquals(autoYear, prefs.holidayYears()[2028])
        assertEquals(2028, Holidays.next("2027-12-20", prefs.holidayYears().values)!!.holiday.year)
        assertEquals("2028-01-01", Holidays.next("2027-12-20", prefs.holidayYears().values)!!.item.start)
        assertTrue(prefs.packVersion().contains("自动 2028"))

        // 手动手数据包同年份覆盖自动更新数据
        val manualYear = HolidayYear(
            2028, "手动覆盖", "2027-12-01",
            listOf(HolidayItem("元旦", "2028-01-02", "2028-01-04", 3, emptyList()))
        )
        prefs.saveCustomPack(Holidays.packToJson(HolidayPack("手动v1", mapOf(2028 to manualYear))))
        assertEquals("2028-01-02", prefs.holidayYears()[2028]!!.items[0].start)

        // 清除手动数据包后回落到自动更新数据；清除自动数据后回到内置
        prefs.clearCustomPack()
        assertEquals("2028-01-01", prefs.holidayYears()[2028]!!.items[0].start)
        prefs.clearAutoPack()
        assertEquals(listOf(2026, 2027), prefs.holidayYears().keys.toList())

        // 损坏的自动数据包被忽略
        prefs.autoPackJson = "garbage"
        assertNull(prefs.autoPack())
        assertEquals(listOf(2026, 2027), prefs.holidayYears().keys.toList())
    }

    @Test
    fun updateCheckPrefs_persistAcrossInstances() {
        assertEquals(0L, prefs.lastUpdateCheckAt)
        assertEquals("", prefs.updateCheckStatus)
        prefs.lastUpdateCheckAt = 1700000000000L
        prefs.updateCheckStatus = "ok"
        prefs.updateCheckMsg = "发现新版本 1.4.0"
        prefs.lastPromptedUpdateVersion = "1.4.0"
        val again = AppPrefs(ctx)
        assertEquals(1700000000000L, again.lastUpdateCheckAt)
        assertEquals("ok", again.updateCheckStatus)
        assertEquals("发现新版本 1.4.0", again.updateCheckMsg)
        assertEquals("1.4.0", again.lastPromptedUpdateVersion)
    }

    @Test
    fun updateManager_validatesApkHeaderAfterDownload() {
        val dir = File(ctx.filesDir, "updates").apply { mkdirs() }
        val good = File(dir, "good.apk")
        good.writeBytes(ByteArray(2048).also { it[0] = 0x50; it[1] = 0x4B })
        assertTrue("PK 开头的有效 APK 应通过校验", UpdateManager.hasValidApkHeader(good))

        // 回归：旧实现误把第二字节 0x4B 与 0x50 比较，导致下载完成后恒判失败
        val reversed = File(dir, "bad-header.apk")
        reversed.writeBytes(ByteArray(2048).also { it[0] = 0x4B; it[1] = 0x50 })
        assertFalse(UpdateManager.hasValidApkHeader(reversed))

        val tiny = File(dir, "tiny.apk")
        tiny.writeBytes(byteArrayOf(0x50, 0x4B))
        assertFalse("过小的文件不是有效 APK", UpdateManager.hasValidApkHeader(tiny))
        assertFalse("不存在的文件不是有效 APK", UpdateManager.hasValidApkHeader(File(dir, "missing.apk")))
        good.delete(); reversed.delete(); tiny.delete()
    }

    @Test
    fun updateManager_installIntentGrantsUriReadPermission() {
        val dir = File(ctx.filesDir, "updates").apply { mkdirs() }
        val apk = File(dir, "zhili-test.apk")
        apk.writeBytes(ByteArray(2048).also { it[0] = 0x50; it[1] = 0x4B })
        val ok = UpdateManager.installApk(ctx, apk)
        assertTrue("installApk 应成功调起安装器 Intent", ok)
        val app = ctx.applicationContext as Application
        val intent = shadowOf(app).nextStartedActivity
        assertNotNull("应发出安装 Intent", intent)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("application/vnd.android.package-archive", intent.type)
        assertEquals("${ctx.packageName}.fileprovider", intent.data?.authority)
        assertTrue("需要携带临时读取授权", intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertNotNull("ClipData 用于国产 ROM 传递 URI 授权", intent.clipData)
        apk.delete()
    }
}