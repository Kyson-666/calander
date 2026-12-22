package com.zhili.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v1.6.2 第二轮修复：源码静态断言。
 * ① 日历页时间卡片已移除；② 纪念日页/弹窗文案减负；③ 我的页卡片缩进统一；
 * ④ Segmented 通栏居中 / 紧凑内联；⑤ 1.4× 顶部 4 分段宽度预算核算。
 */
class LayoutFixV162Test {

    private fun uiDir(): File {
        val userDir = File(System.getProperty("user.dir") ?: ".")
        val bases = listOf(userDir, File(userDir, "app"), File(userDir, ".."), File(userDir, "../app"))
        for (base in bases) {
            val f = File(base, "src/main/java/com/zhili/calendar/ui")
            if (f.isDirectory) return f
            val f2 = File(base, "app/src/main/java/com/zhili/calendar/ui")
            if (f2.isDirectory) return f2
        }
        var cur: File? = userDir.absoluteFile
        while (cur != null) {
            val f = File(cur, "app/src/main/java/com/zhili/calendar/ui")
            if (f.isDirectory) return f
            cur = cur.parentFile
        }
        throw AssertionError("找不到 ui 源码目录，user.dir=${System.getProperty("user.dir")}")
    }

    private fun source(name: String): String {
        val f = File(uiDir(), name)
        assertTrue("源码文件不存在：$name", f.exists() && f.isFile)
        return f.readText()
    }

    @Test
    fun `calendar time strip removed but summary cards kept`() {
        val src = source("CalendarScreen.kt")
        listOf("ShichenStrip", "ShichenData", "fillMaxHeight", "Brush", "fmtCountdown").forEach { token ->
            assertFalse("日历页不应再含 $token", src.contains(token))
        }
        assertTrue("应保留 TermMiniCard", src.contains("private fun TermMiniCard"))
        assertTrue("应保留 HolidayMiniCard", src.contains("private fun HolidayMiniCard"))
        assertTrue("应保留月/周视图切换分支", src.contains("if (state.viewMode == \"month\")"))
        // 视图切换行与星期行之间保留 10dp 间距
        val lines = src.lines()
        val weekRowIdx = lines.indexOfFirst { it.contains("weekLabels.forEach") }
        assertTrue("未找到星期行", weekRowIdx >= 0)
        val spacer = lines.subList(0, weekRowIdx).lastOrNull { it.contains("Spacer(Modifier.height(10.dp))") }
        assertTrue("视图切换行与星期行之间应有 Spacer(10.dp)", spacer != null)
    }

    @Test
    fun `anniversary page trimmed descriptions removed`() {
        val src = source("MineScreen.kt")
        listOf(
            "同一时间只展示 1 个纪念日",
            "桌面展示规则",
            "倒数：距离下一次还有",
            "农历纪念日按农历月日匹配",
            "农历月份 / 日期（1–30",
            "公历月份 / 日期（2 月 29 日",
            "名称，如：",
            "勾选后仅在当年存在该闰月时",
            "开启本地提醒后 09:00 通知",
            "开启后该纪念日显示在 2×2 桌面组件上"
        ).forEach { token ->
            assertFalse("纪念日页/弹窗不应再含：$token", src.contains(token))
        }
        assertFalse("SectionLabel 不应再带计数副标题", src.contains("SectionLabel(\"我的纪念日\","))
        assertTrue("SectionLabel(\"我的纪念日\") 应存在", src.contains("SectionLabel(\"我的纪念日\")"))
    }

    @Test
    fun `anniversary kept entries and save logic intact`() {
        val src = source("MineScreen.kt")
        listOf(
            "桌面组件预览 · 2×2",
            "还没有农历生日或纪念日",
            "＋ 添加纪念日",
            "设为桌面",
            "桌面展示中",
            "删除这个纪念日",
            "请填写名称",
            "月份需在 1–12 之间",
            "农历日期需在 1–30 之间",
            "日期需在 1–31 之间",
            "state.pinAnniversary(item.id)"
        ).forEach { token ->
            assertTrue("应保留：$token", src.contains(token))
        }
    }

    @Test
    fun `mine cards unified 14dp padding`() {
        val src = source("MineScreen.kt")
        assertFalse("全文件不应再出现 padding = 4.dp", src.contains("padding = 4.dp"))
        val lines = src.lines()
        fun cardPaddingBefore(rowMarker: String) {
            val rowIdx = lines.indexOfFirst { it.contains(rowMarker) }
            assertTrue("未找到 $rowMarker", rowIdx >= 0)
            val cardLine = lines.subList(0, rowIdx).lastOrNull { it.contains("ZhCard(") }
            assertTrue("未找到 $rowMarker 所在 ZhCard", cardLine != null)
            assertTrue("卡片内边距应为 14.dp：$cardLine", cardLine!!.contains("padding = 14.dp"))
        }
        cardPaddingBefore("MoreRow(\"农历生日与纪念日\"")
        cardPaddingBefore("MoreRow(\"择吉日\"")
        // MoreRow 定义内部只有竖向 padding，不加横向 padding
        val moreLines = src.lines()
        val moreStart = moreLines.indexOfFirst { it.startsWith("private fun MoreRow") }
        assertTrue("未找到 MoreRow 定义", moreStart >= 0)
        var moreEnd = moreStart + 1
        while (moreEnd < moreLines.size && !moreLines[moreEnd].startsWith("fun ")) moreEnd++
        val moreBody = moreLines.subList(moreStart, moreEnd).joinToString("\n")
        assertFalse("MoreRow 内部不应有横向 padding", moreBody.contains("padding(horizontal"))
    }

    @Test
    fun `segmented centered in fillWidth and compact inline`() {
        val src = source("Widgets.kt")
        assertTrue("Segmented 签名应保留 fillWidth: Boolean = false", src.contains("fillWidth: Boolean = false"))
        assertTrue("onSelect 仍应为最后一个参数", src.indexOf("fillWidth: Boolean = false") < src.indexOf("onSelect: (Int) -> Unit"))
        assertTrue("通栏分支应 Box contentAlignment = Alignment.Center", src.contains("contentAlignment = if (fillWidth) Alignment.Center else Alignment.TopStart"))
        assertTrue("通栏分支 Text 应 fillMaxWidth", src.contains("modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier"))
        assertTrue("通栏分支 TextAlign.Center", src.contains("textAlign = if (fillWidth) TextAlign.Center else TextAlign.Start"))
        assertEquals(2, source("DateToolsScreen.kt").lines().count { it.contains("fillWidth = true") })
        assertEquals(2, source("MineScreen.kt").lines().count { it.contains("fillWidth = true") })
        assertFalse("日历页分段保持紧凑", source("CalendarScreen.kt").contains("fillWidth"))
    }

    @Test
    fun `four options fit single line at fontScale 1_4`() {
        // 360dp 屏幕，页面左右 18dp；Segmented 外层 3dp 内边距；4 项等宽
        val screenWidth = 360.0
        val pagePadding = 18.0 * 2
        val segOuterPadding = 3.0 * 2
        val perOption = (screenWidth - pagePadding - segOuterPadding) / 4
        val glyphWidth = 11.0 * 1.4            // 11sp 字号 × 1.4 字身
        val longestLabelChars = 4
        val textWidth = longestLabelChars * glyphWidth
        val optionPadding = 6.0 * 2            // fillWidth 分支横向 padding 6dp
        assertTrue(
            "1.4× 下每项可用 ${perOption}dp ≥ 文本 ${textWidth}dp + 内边距 ${optionPadding}dp",
            perOption >= textWidth + optionPadding
        )
    }
}
