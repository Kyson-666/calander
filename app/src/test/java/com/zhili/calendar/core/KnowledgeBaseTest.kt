package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeBaseTest {

    @Test
    fun articlesTotalTwentyOrdered() {
        assertEquals(20, KnowledgeBase.ARTICLES.size)
        val mer = KnowledgeBase.ARTICLES.filter { it.cat == "十二经络" }
        assertEquals(12, mer.size)
        assertEquals((0..11).toList(), mer.map { it.order })
        val topics = KnowledgeBase.ARTICLES.filter { it.cat != "十二经络" }
        assertEquals(8, topics.size)
        assertEquals((20..27).toList(), topics.map { it.order })
        // 经络条目携带 mer 用于时辰跳转，专题文章不携带
        assertTrue(mer.all { !it.mer.isNullOrEmpty() })
        assertTrue(topics.all { it.mer == null })
    }

    @Test
    fun categoriesAndSuggestKeywords() {
        assertEquals(
            listOf("全部", "十二经络", "当令养生", "作息节律", "饮食建议", "穴位小贴士"),
            KnowledgeBase.KNOW_CATS
        )
        assertEquals(listOf("心经", "午睡", "饮水", "食疗"), KnowledgeBase.SUGGEST_KEYWORDS)
    }

    @Test
    fun searchHitsAllFieldsCaseInsensitive() {
        // 标题 / 标签命中：心经
        assertTrue(KnowledgeBase.search("心经").any { it.id == "sc6" })
        // 标签命中：膀胱经
        assertTrue(KnowledgeBase.search("膀胱经").any { it.id == "sc8" })
        // 正文命中：足三里
        assertTrue(KnowledgeBase.search("足三里").any { it.id == "t7" })
        // 分类命中：穴位小贴士
        assertTrue(KnowledgeBase.search("穴位小贴士").any { it.id == "t7" })
    }

    @Test
    fun searchTokensAndLogic() {
        // 两词同时命中才返回
        val res = KnowledgeBase.search("午睡 养心")
        assertTrue(res.any { it.id == "sc6" || it.id == "t6" })
        res.forEach { a ->
            val hit = a.title.contains("午睡") || a.summary.contains("午睡") ||
                a.tags.contains("午睡") || a.body.any { p -> p.contains("午睡") }
            assertTrue(hit)
        }
        // 互不相关的词 → 空结果
        assertTrue(KnowledgeBase.search("心经 瑜伽").isEmpty())
        assertTrue(KnowledgeBase.search("不存在的关键词 xyzzy").isEmpty())
    }

    @Test
    fun categoryFilter() {
        assertEquals(20, KnowledgeBase.search("", "全部").size)
        assertEquals(12, KnowledgeBase.search("", "十二经络").size)
        assertEquals(2, KnowledgeBase.search("", "饮食建议").size)
        assertEquals(2, KnowledgeBase.search("", "作息节律").size)
        assertEquals(3, KnowledgeBase.search("", "当令养生").size)
        assertEquals(1, KnowledgeBase.search("", "穴位小贴士").size)
        // 分类 + 关键词叠加
        val filtered = KnowledgeBase.search("胃经", "十二经络")
        assertEquals(1, filtered.size)
        assertEquals("sc4", filtered.first().id)
    }

    @Test
    fun emptyQueryReturnsAllSorted() {
        val res = KnowledgeBase.search("")
        assertEquals(20, res.size)
        assertEquals(res.map { it.order }, res.sortedBy { it.order }.map { it.order })
    }

    @Test
    fun byIdAndMeridianLookup() {
        assertNotNull(KnowledgeBase.articleById("t1"))
        assertNotNull(KnowledgeBase.articleById("sc0"))
        assertNull(KnowledgeBase.articleById("nope"))
        val related = KnowledgeBase.byMeridian("心经")
        assertEquals(1, related.size)
        assertEquals("sc6", related.first().id)
        assertTrue(KnowledgeBase.byMeridian("不存在经络").isEmpty())
    }
}
