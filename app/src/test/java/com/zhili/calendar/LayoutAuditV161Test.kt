package com.zhili.calendar

import com.zhili.calendar.core.SeniorLevel
import com.zhili.calendar.core.fontScaleFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v1.6.1 修复 B：布局完整性静态校验（源码断言为主）。
 * 覆盖范围：除 DayDetail.kt / AuspiciousScreen.kt 之外的 ui 页面与共享组件。
 * 说明：工程未引入 Compose UI 测试依赖，1.4× 组合不崩溃以源码静态约束 + 构建编译通过作为保障，
 * 真机三档（1.0× / 1.2× / 1.4×）目检列入交付报告的待复核项。
 */
class LayoutAuditV161Test {

    /** 本次修复 B 负责的源码文件（DayDetail.kt / AuspiciousScreen.kt 由并行子代理负责，不在断言范围）。 */
    private val scopeFiles = listOf(
        "Widgets.kt", "KnowledgeScreen.kt", "DateToolsScreen.kt", "HolidayScreen.kt",
        "ShichenScreen.kt", "CalendarScreen.kt", "TermDetailScreen.kt",
        "FestivalDetailScreen.kt", "MineScreen.kt", "App.kt"
    )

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
    fun `scope files exist and are non-empty`() {
        scopeFiles.forEach { name ->
            assertTrue("源码为空：$name", source(name).isNotBlank())
        }
    }

    @Test
    fun `knowledge article tag row uses FlowRow`() {
        val src = source("KnowledgeScreen.kt")
        assertTrue("知识库页面应使用 FlowRow", src.contains("FlowRow"))
        val cardStart = src.indexOf("private fun ArticleCard")
        assertTrue("未找到 ArticleCard", cardStart >= 0)
        val cardBody = src.substring(cardStart)
        assertFalse(
            "ArticleCard 标签行仍为裸 Row 横向堆叠分类/标签",
            cardBody.contains("Row(horizontalArrangement = Arrangement.spacedBy(6.dp))")
        )
    }

    @Test
    fun `no IntrinsicSize in scope files`() {
        scopeFiles.forEach { name ->
            assertFalse("$name 仍含 IntrinsicSize 内禀高度约束", source(name).contains("IntrinsicSize"))
        }
    }

    @Test
    fun `shichen dial phrase and list description wrap without forced single line`() {
        val src = source("ShichenScreen.kt")
        assertFalse("时辰表盘短句不应再 maxLines=1", src.contains("maxLines = 1"))
        assertFalse("时辰列表描述不应再 ellipsis 截断", src.contains("TextOverflow.Ellipsis"))
    }

    @Test
    fun `calendar mini cards wrap and time strip removed`() {
        val src = source("CalendarScreen.kt")
        // 时间卡片 / 时辰进度条 / 下一时辰倒计时已从日历页移除
        assertFalse("日历页不应再出现 ShichenStrip", src.contains("ShichenStrip"))
        assertFalse("日历页不应再引用 sc.phrase", src.contains("sc.phrase"))
        assertFalse("日历页不应再引用 ShichenData", src.contains("ShichenData"))
        assertFalse("日历页不应再引用 fmtCountdown", src.contains("fmtCountdown"))
        assertFalse("日历页不应再使用 Brush.horizontalGradient", src.contains("Brush.horizontalGradient"))
        // 节气 / 最近假日小卡标题与副文允许换行（不再写死 maxLines=1）
        val miniBlock = src.substring(src.indexOf("private fun TermMiniCard"))
        assertFalse("节气小卡标题不应 maxLines=1", miniBlock.contains("maxLines = 1"))
        val holidayBlock = src.substring(src.indexOf("private fun HolidayMiniCard"))
        assertFalse("假日小卡标题不应 maxLines=1", holidayBlock.contains("maxLines = 1"))
    }

    @Test
    fun `holiday cards and festival sub allow wrapping`() {
        val src = source("HolidayScreen.kt")
        assertFalse("节日横滑卡副标题不应 maxLines=1", src.contains("maxLines = 1"))
        assertTrue("年份胶囊组应使用 FlowRow", src.contains("FlowRow"))
    }

    @Test
    fun `flow rows used in converted pill groups`() {
        assertTrue("日期工具快捷 chips 应使用 FlowRow", source("DateToolsScreen.kt").contains("FlowRow"))
        assertTrue("日历摘要头胶囊应使用 FlowRow", source("CalendarScreen.kt").contains("FlowRow"))
        assertTrue("纪念日卡片胶囊应使用 FlowRow", source("MineScreen.kt").contains("FlowRow"))
    }

    @Test
    fun `shared component signatures preserved`() {
        val src = source("Widgets.kt")
        assertTrue("Segmented 声明被破坏", src.contains("fun Segmented("))
        assertTrue("Segmented 应提供 fillWidth 默认值 false", src.contains("fillWidth: Boolean = false"))
        assertTrue("onSelect 必须仍是最后一个参数", src.indexOf("fillWidth: Boolean = false") < src.indexOf("onSelect: (Int) -> Unit"))
        assertTrue(
            "Pill 签名被破坏",
            src.contains("fun Pill(text: String, color: Color, modifier: Modifier = Modifier, filled: Boolean = false, fontSize: TextUnit = 10.5.sp)")
        )
        assertTrue(
            "SettingRow 签名被破坏",
            src.contains("fun SettingRow(title: String, sub: String? = null, trailing: @Composable () -> Unit)")
        )
        assertTrue("ZhButton 声明被破坏", src.contains("fun ZhButton("))
        // Pill 长文本允许自然换行，不再强制 maxLines=1
        val pillBody = src.substring(src.indexOf("fun Pill("), src.indexOf("fun ZhSwitch("))
        assertFalse("Pill 文本不应再强制 maxLines=1", pillBody.contains("maxLines = 1"))
    }

    @Test
    fun `segmented fillWidth call sites match layout intent`() {
        // 通栏等宽：日期工具顶部 4 分段、公农历方向分段（共 2 处）
        val tools = source("DateToolsScreen.kt")
        assertEquals(2, tools.lines().count { it.contains("fillWidth = true") })
        // 通栏等宽：长辈模式三档、纪念日编辑弹窗公农历分段（共 2 处）；周起始日 trailing 保持紧凑
        val mine = source("MineScreen.kt")
        assertEquals(2, mine.lines().count { it.contains("fillWidth = true") })
        // 紧凑内联：日历页「月 / 周」分段位于「择吉 ›」右侧，不传 fillWidth
        val calendar = source("CalendarScreen.kt")
        assertFalse("日历页分段应为紧凑模式", calendar.contains("fillWidth"))
    }

    @Test
    fun `xlarge senior font scale maps to 1_4`() {
        assertEquals(1.0, fontScaleFor(SeniorLevel.STANDARD), 1e-9)
        assertEquals(1.2, fontScaleFor(SeniorLevel.LARGE), 1e-9)
        assertEquals(1.4, fontScaleFor(SeniorLevel.XLARGE), 1e-9)
    }
}
