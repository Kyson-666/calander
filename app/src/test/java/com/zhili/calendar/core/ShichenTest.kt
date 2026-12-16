package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShichenTest {
    @Test
    fun indexOfHour_boundaries() {
        assertEquals(0, ShichenData.indexOf(23))
        assertEquals(0, ShichenData.indexOf(0))
        assertEquals(1, ShichenData.indexOf(1))
        assertEquals(1, ShichenData.indexOf(2))
        assertEquals(5, ShichenData.indexOf(10))
        assertEquals(6, ShichenData.indexOf(11))
        assertEquals(6, ShichenData.indexOf(12))
        assertEquals(7, ShichenData.indexOf(13))
        assertEquals(11, ShichenData.indexOf(22))
        for (h in 0..23) assertTrue(ShichenData.indexOf(h) in 0..11)
        // 每个小时恰好映射到一个时辰，且 12 个时辰各覆盖 2 小时
        val counts = IntArray(12)
        for (h in 0..23) counts[ShichenData.indexOf(h)]++
        counts.forEach { assertEquals(2, it) }
    }

    @Test
    fun ofAndNext_wrapAround() {
        assertEquals("子", ShichenData.of(0).branch)
        assertEquals("子", ShichenData.of(12).branch)
        assertEquals("亥", ShichenData.of(-1).branch)
        assertEquals("亥", ShichenData.of(11).branch)
        assertEquals("午", ShichenData.of(6).branch)
        for (i in 0..11) {
            assertEquals(ShichenData.LIST[i].branch, ShichenData.of(i).branch)
            assertEquals((i + 1) % 12, ShichenData.nextIndex(i))
        }
        assertEquals(0, ShichenData.nextIndex(11))
    }

    @Test
    fun listContent_matchesDesign() {
        assertEquals(12, ShichenData.LIST.size)
        val branches = "子丑寅卯辰巳午未申酉戌亥".map { it.toString() }
        assertEquals(branches, ShichenData.LIST.map { it.branch })
        val meridians = listOf("胆经", "肝经", "肺经", "大肠经", "胃经", "脾经", "心经", "小肠经", "膀胱经", "肾经", "心包经", "三焦经")
        assertEquals(meridians, ShichenData.LIST.map { it.meridian })
        val organs = listOf("胆", "肝", "肺", "大肠", "胃", "脾", "心", "小肠", "膀胱", "肾", "心包", "三焦")
        assertEquals(organs, ShichenData.LIST.map { it.organ })
        val startHours = listOf(23, 1, 3, 5, 7, 9, 11, 13, 15, 17, 19, 21)
        assertEquals(startHours, ShichenData.LIST.map { it.startHour })
        val ranges = listOf(
            "23:00 – 01:00", "01:00 – 03:00", "03:00 – 05:00", "05:00 – 07:00",
            "07:00 – 09:00", "09:00 – 11:00", "11:00 – 13:00", "13:00 – 15:00",
            "15:00 – 17:00", "17:00 – 19:00", "19:00 – 21:00", "21:00 – 23:00"
        )
        assertEquals(ranges, ShichenData.LIST.map { it.range })
        ShichenData.LIST.forEachIndexed { i, sc ->
            assertEquals(i, sc.index)
            assertEquals(3, sc.points.size)
            assertTrue(sc.intro.isNotBlank())
            assertTrue(sc.phrase.isNotBlank())
            assertTrue(sc.yi.isNotBlank())
            assertTrue(sc.ji.isNotBlank())
        }
        assertEquals("午", ShichenData.LIST[6].branch)
        assertEquals("心经", ShichenData.LIST[6].meridian)
        assertEquals("小憩养心，忌剧烈运动", ShichenData.LIST[6].phrase)
        assertEquals("宜安卧养胆，忌熬夜与宵夜", ShichenData.LIST[0].phrase)
    }

    @Test
    fun elapsedSeconds_boundaries() {
        assertEquals(0, ShichenData.elapsedSeconds(23, 0, 0))
        assertEquals(1800, ShichenData.elapsedSeconds(23, 30, 0))
        assertEquals(3599, ShichenData.elapsedSeconds(23, 59, 59))
        assertEquals(3600, ShichenData.elapsedSeconds(0, 0, 0))
        assertEquals(7199, ShichenData.elapsedSeconds(0, 59, 59))
        assertEquals(0, ShichenData.elapsedSeconds(1, 0, 0))
        assertEquals(1800, ShichenData.elapsedSeconds(11, 30, 0))
        assertEquals(7199, ShichenData.elapsedSeconds(12, 59, 59))
        assertEquals(0, ShichenData.elapsedSeconds(13, 0, 0))
        assertEquals(7199, ShichenData.elapsedSeconds(22, 59, 59))
        // 任意时间点结果都在 0..7199
        for (h in 0..23) for (m in 0..59) for (s in listOf(0, 30, 59)) {
            val e = ShichenData.elapsedSeconds(h, m, s)
            assertTrue(e in 0..7199)
        }
    }

    @Test
    fun remainingAndFormat() {
        assertEquals(7200, ShichenData.remainingSeconds(23, 0, 0))
        assertEquals(1, ShichenData.remainingSeconds(0, 59, 59))
        assertEquals(5400, ShichenData.remainingSeconds(23, 30, 0))
        assertEquals("00:00:00", ShichenData.fmtCountdown(0))
        assertEquals("01:01:01", ShichenData.fmtCountdown(3661))
        assertEquals("01:59:59", ShichenData.fmtCountdown(7199))
        assertEquals("02:00:00", ShichenData.fmtCountdown(7200))
        assertEquals("00:00:00", ShichenData.fmtCountdown(-5))
        // 已过 + 剩余 = 7200
        assertEquals(7200, ShichenData.elapsedSeconds(11, 33, 20) + ShichenData.remainingSeconds(11, 33, 20))
    }

    @Test
    fun shichenAt1133_isWuwu_heartMeridian() {
        val idx = ShichenData.indexOf(11)
        assertEquals(6, idx)
        assertNotEquals(0, idx)
        val sc = ShichenData.of(idx)
        assertEquals("午时 · 心经", "${sc.branch}时 · ${sc.meridian}")
        assertEquals(ShichenData.elapsedSeconds(11, 33, 0), 1980)
    }
}