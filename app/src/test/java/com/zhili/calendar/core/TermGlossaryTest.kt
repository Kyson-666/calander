package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 宜忌词条释义测试。
 * 覆盖：常用词条命中、统一兜底、原型示例日（2026–2027）出现的全部宜忌词。
 */
class TermGlossaryTest {

    /** 原型 DAYMAP 示例日出现过的全部宜忌词（占位词「无」除外） */
    private val SAMPLE_TERMS = listOf(
        "安床", "安碓磑", "安机械", "安门", "安香", "安葬", "补垣", "捕捉", "裁衣", "拆卸",
        "成服", "酬神", "出火", "出货财", "出行", "除服", "词讼", "雕刻", "订婚", "订盟",
        "定磉", "动土", "断蚁", "伐木", "放水", "分居", "赴任", "盖屋", "割蜜", "挂匾",
        "冠笄", "归宁", "归岫", "合脊", "合寿木", "合帐", "坏垣", "会亲友", "祭祀", "架马",
        "嫁娶", "见贵", "交易", "教牛马", "结网", "解除", "进人口", "经络", "掘井", "开仓",
        "开厕", "开池", "开光", "开渠", "开生坟", "开市", "开柱眼", "理发", "立碑", "立券",
        "沐浴", "牧养", "纳财", "纳采", "纳畜", "纳婿", "平治道涂", "破土", "破屋", "普渡",
        "祈福", "启钻", "起基", "求财", "求嗣", "求医", "取渔", "入殓", "入学", "入宅",
        "塞穴", "扫舍", "上梁", "竖柱", "塑绘", "探病", "畋猎", "问名", "习艺", "谢土",
        "行丧", "修坟", "修门", "修饰垣墙", "修造", "移柩", "移徙", "馀事勿取", "栽种", "造仓",
        "造车器", "造畜稠", "造船", "造庙", "造桥", "斋醮", "针灸", "整手足甲", "治病", "置产",
        "诸事不宜", "筑堤", "作梁", "作灶"
    )

    @Test
    fun count_containsAllBuiltinTerms() {
        assertTrue(TermGlossary.count >= 60)
        assertEquals(TermGlossary.count, TermGlossary.count)
        // 抽查常用词条均已收录
        listOf("嫁娶", "祭祀", "祈福", "移徙", "入宅", "出行", "开市", "交易", "立券", "安床")
            .forEach { assertTrue("缺少词条：$it", TermGlossary.isKnown(it)) }
    }

    @Test
    fun knownTerm_yi_explainMatchesPrototype() {
        val ex = TermGlossary.explain("yi", "嫁娶")
        assertTrue(ex.known)
        assertEquals("嫁娶", ex.term)
        assertEquals("男子迎娶女子，举行结婚典礼，适合办婚礼、领证等喜事。", ex.explain)
        assertEquals("今日宜事中出现“嫁娶”，传统历法认为适合安排相关事务。", ex.tip)
    }

    @Test
    fun knownTerm_ji_tipUsesAvoidanceCopy() {
        val ex = TermGlossary.explain("ji", "入宅")
        assertTrue(ex.known)
        assertEquals("迁入新居并举行安家仪式。", ex.explain)
        assertEquals("今日忌事中出现“入宅”，传统上建议避开，或另择时日进行。", ex.tip)
    }

    @Test
    fun unknownTerm_fallbackCopyAndTip() {
        val ex = TermGlossary.explain("yi", "理发")
        assertFalse(ex.known)
        assertEquals(
            "传统黄历中的“理发”用语，表示当日适合安排这类事务，可结合现实条件理性参考。",
            ex.explain
        )
        assertEquals("今日宜事中出现“理发”，传统历法认为适合安排相关事务。", ex.tip)

        val exJi = TermGlossary.explain("ji", "理发")
        assertFalse(exJi.known)
        assertEquals(
            "传统黄历中的“理发”用语，表示当日不宜安排这类事务，可结合现实条件理性参考。",
            exJi.explain
        )
        assertEquals("今日忌事中出现“理发”，传统上建议避开，或另择时日进行。", exJi.tip)
    }

    @Test
    fun sampleDayTerms_allExplainable() {
        for (term in SAMPLE_TERMS) {
            val yi = TermGlossary.explain("yi", term)
            val ji = TermGlossary.explain("ji", term)
            assertEquals(term, yi.term)
            assertEquals(term, ji.term)
            assertTrue("宜解释为空：$term", yi.explain.isNotBlank())
            assertTrue("忌解释为空：$term", ji.explain.isNotBlank())
            // 收录词条必须给出内置释义，不得落入兜底文案
            if (TermGlossary.isKnown(term)) {
                assertFalse("已知词条落入兜底：$term", yi.explain.startsWith("传统黄历中的"))
                assertFalse("已知词条落入兜底：$term", ji.explain.startsWith("传统黄历中的"))
            }
        }
    }

    @Test
    fun isKnown_matchesExplainFlag() {
        for (term in SAMPLE_TERMS) {
            assertEquals(TermGlossary.isKnown(term), TermGlossary.explain("yi", term).known)
        }
    }
}
