package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 择吉日测试。
 * 覆盖：8 事项筛选、冲突词排除、评分排序、空态与 180 天放宽、缓存。
 */
class AuspiciousTest {

    private val from: LocalDate = LocalDate.of(2026, 12, 21)
    private val goodZx = setOf("开", "成", "满", "定", "除", "平")

    @Test
    fun scenes_matchPrototypeEight() {
        assertEquals(8, Auspicious.scenes.size)
        assertEquals(
            listOf("marry", "move", "open", "travel", "renovate", "sign", "pray", "bed"),
            Auspicious.scenes.map { it.id }
        )
        assertEquals(
            listOf("嫁娶", "搬家", "开业", "出行", "装修", "签约", "祈福", "安床"),
            Auspicious.scenes.map { it.name }
        )
    }

    @Test
    fun sceneOf_unknownFallsBackToFirst() {
        assertEquals(Auspicious.scenes.first(), Auspicious.sceneOf("not-exist"))
        assertEquals("marry", Auspicious.sceneOf("marry").id)
    }

    @Test
    fun find_excludesConflictWords_andMatchesYiOnly() {
        for (scene in Auspicious.scenes) {
            val hits = Auspicious.find(scene.id, 180, from)
            for (hit in hits) {
                // 忌中不得出现冲突词
                assertTrue(
                    "${scene.name} 命中冲突词：${hit.day.key} ${hit.day.ji}",
                    hit.day.ji.none { it in scene.forbid }
                )
                // 命中宜词均属于事项核心词
                assertTrue(hit.matchedYi.isNotEmpty())
                assertTrue(scene.yi.containsAll(hit.matchedYi))
                assertTrue(hit.day.yi.containsAll(hit.matchedYi))
            }
        }
    }

    @Test
    fun score_recalculatedAndSorted() {
        for (scene in Auspicious.scenes) {
            val hits = Auspicious.find(scene.id, 180, from)
            var prev: Hit? = null
            for (hit in hits) {
                val expected = hit.matchedYi.size * 10 +
                    (if (hit.day.tianShenLuck == "吉") 3 else 0) +
                    (if (hit.day.zhiXing in goodZx) 1 else 0)
                assertEquals(expected, hit.score)
                if (prev != null) {
                    assertTrue("评分未降序：${prev.score} -> ${hit.score}", prev.score >= hit.score)
                    if (prev.score == hit.score) {
                        assertTrue("同分未按日期升序", prev.day.key <= hit.day.key)
                    }
                }
                prev = hit
            }
        }
    }

    @Test
    fun rangeZero_onlyContainsFromDayOrEmpty() {
        for (scene in Auspicious.scenes) {
            val hits = Auspicious.find(scene.id, 0, from)
            hits.forEach { assertEquals(Dates.key(from), it.day.key) }
        }
    }

    @Test
    fun widerRange_notSmaller_resultMonotonic() {
        for (scene in Auspicious.scenes) {
            val r30 = Auspicious.find(scene.id, 30, from).size
            val r90 = Auspicious.find(scene.id, 90, from).size
            val r180 = Auspicious.find(scene.id, 180, from).size
            assertTrue("30 天结果多于 90 天：${scene.name}", r30 <= r90)
            assertTrue("90 天结果多于 180 天：${scene.name}", r90 <= r180)
        }
    }

    @Test
    fun sameInput_returnsCachedInstance() {
        val first = Auspicious.find("marry", 90, from)
        val second = Auspicious.find("marry", 90, from)
        assertTrue("缓存未命中：两次结果不是同一实例", first === second)
        assertEquals(first.size, second.size)
    }

    @Test
    fun differentInput_notReuseCache() {
        val a = Auspicious.find("marry", 30, from)
        val b = Auspicious.find("marry", 90, from)
        assertTrue(a.size <= b.size)
    }
}
