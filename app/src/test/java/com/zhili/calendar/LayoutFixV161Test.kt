package com.zhili.calendar

import com.zhili.calendar.core.TermGlossary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v1.6.1 展示完整性修订回归测试。
 *
 * 覆盖：
 * - DayDetail 宜忌卡不再使用 IntrinsicSize、标签组使用 FlowRow、含「今日所宜 / 今日所忌 / 点词条看释义」，
 *   解释面板文本不设 maxLines；十二时辰格子不再展示时间段，但详解仍保留「X时 · 时间段」。
 * - AuspiciousScreen 结果卡不再展示「宜 X / 避 X」标签，页面不出现筛选/排序口径字样。
 * - 长释义数据（会亲友 / 嫁娶）完整非空。
 *
 * 说明：当前测试工程未引入 Compose UI 测试依赖（androidx.compose.ui:ui-test-junit4），
 * 1.0× / 1.4× 下的组合不崩溃用例无法在纯 JVM 侧落地；对应布局以源码静态断言 + 构建编译 + 真机复核兜底。
 */
class LayoutFixV161Test {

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
        return candidates.firstOrNull { it.isFile }
            ?: error("找不到源码文件：$rel（user.dir=$dir）")
    }

    private fun readSource(rel: String): String = locateSource(rel).readText(Charsets.UTF_8)

    // ===== DayDetail.kt =====

    @Test
    fun dayDetail_noIntrinsicSizeConstraint() {
        val src = readSource("app/src/main/java/com/zhili/calendar/ui/DayDetail.kt")
        assertFalse("源码不应再包含 IntrinsicSize（含 import）", src.contains("IntrinsicSize"))
    }

    @Test
    fun dayDetail_termCardsUseFlowRowAndTitles() {
        val src = readSource("app/src/main/java/com/zhili/calendar/ui/DayDetail.kt")
        // 顶部 Pill 行 + 宜词条组 + 忌词条组，至少使用 FlowRow
        assertTrue("宜忌卡/顶部 Pill 应使用 FlowRow", src.contains("FlowRow"))
        assertTrue(src.contains("今日所宜"))
        assertTrue(src.contains("今日所忌"))
        assertTrue(src.contains("点词条看释义"))
    }

    @Test
    fun dayDetail_explainPanelTextHasNoMaxLines() {
        val src = readSource("app/src/main/java/com/zhili/calendar/ui/DayDetail.kt")
        val start = src.indexOf("private fun ExplainPanel")
        assertTrue("应存在 ExplainPanel 面板", start >= 0)
        val nextComposable = src.indexOf("@Composable", start + 1)
        val body = if (nextComposable >= 0) src.substring(start, nextComposable) else src.substring(start)
        assertFalse("解释面板文本不得设置 maxLines", body.contains("maxLines"))
    }

    @Test
    fun dayDetail_timeCellDropsRangeButDetailKeepsIt() {
        val src = readSource("app/src/main/java/com/zhili/calendar/ui/DayDetail.kt")
        // 格子内独立的时间段 Text 行应已删除
        assertFalse("时辰格不应再渲染 t.range 时间段行", src.contains("Text(t.range,"))
        // 展开详解仍保留「X时 · 时间段」
        assertTrue("详解应保留时间段", Regex("· \\$\\{t\\.range\\}").containsMatchIn(src))
    }

    @Test
    fun dayDetail_topPillsWrapWithoutSingleLineLimit() {
        val src = readSource("app/src/main/java/com/zhili/calendar/ui/DayDetail.kt")
        val start = src.indexOf("private fun DetailPill")
        assertTrue("应存在 DetailPill 头部胶囊", start >= 0)
        val nextComposable = src.indexOf("@Composable", start + 1)
        val body = if (nextComposable >= 0) src.substring(start, nextComposable) else src.substring(start)
        assertFalse("头部长文本胶囊不应强制 maxLines=1", body.contains("maxLines"))
    }

    // ===== AuspiciousScreen.kt =====

    @Test
    fun auspiciousCard_noYiJiPillLabels() {
        val src = readSource("app/src/main/java/com/zhili/calendar/ui/AuspiciousScreen.kt")
        assertTrue("结果卡/统计行应使用 FlowRow 换行", src.contains("FlowRow"))
        assertFalse("结果卡不应再引用 matchedYi", src.contains("matchedYi"))
        assertFalse("结果卡不应再有「避 X」标签", Regex("避\\s*\\$").containsMatchIn(src))
        assertFalse("结果卡不应再有「宜 X」标签", Regex("宜\\s*\\$").containsMatchIn(src))
    }

    @Test
    fun auspiciousPage_noRuleWording() {
        val src = readSource("app/src/main/java/com/zhili/calendar/ui/AuspiciousScreen.kt")
        assertFalse(src.contains("按匹配度排序"))
        assertFalse(src.contains("挑选吉日"))
    }

    // ===== 长释义数据 =====

    @Test
    fun glossary_longTermsExplainComplete() {
        val hui = TermGlossary.explain("yi", "会亲友")
        assertTrue("会亲友释义为空", hui.explain.isNotBlank())
        assertEquals("走亲访友、聚会叙旧，联络感情。", hui.explain)
        assertTrue("会亲友今日提示为空", hui.tip.isNotBlank())

        val jia = TermGlossary.explain("yi", "嫁娶")
        assertTrue("嫁娶释义为空", jia.explain.isNotBlank())
        assertTrue(jia.known)
        assertTrue("嫁娶今日提示为空", jia.tip.isNotBlank())
    }
}
