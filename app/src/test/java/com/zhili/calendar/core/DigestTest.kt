package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class DigestTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    @Test
    fun defaultOffAndPrefKeysIndependent() {
        assertFalse(Digest.DEFAULT_ON)
        assertEquals("digest_on", Digest.PREF_ON)
        assertEquals("com.zhili.calendar.action.DIGEST", Digest.ACTION_DIGEST)
        assertEquals(8, Digest.HOUR)
        assertEquals(0, Digest.MINUTE)
    }

    @Test
    fun sameDayBeforeEightUsesToday() {
        val now = LocalDateTime.of(2026, 12, 21, 7, 30)
        assertEquals(LocalDateTime.of(2026, 12, 21, 8, 0), Digest.nextTriggerLocal(now, zone))
    }

    @Test
    fun sameDayAfterEightUsesNextDay() {
        val onHour = LocalDateTime.of(2026, 12, 21, 8, 0)
        assertEquals(LocalDateTime.of(2026, 12, 22, 8, 0), Digest.nextTriggerLocal(onHour, zone))
        val after = LocalDateTime.of(2026, 12, 21, 9, 15)
        assertEquals(LocalDateTime.of(2026, 12, 22, 8, 0), Digest.nextTriggerLocal(after, zone))
    }

    @Test
    fun crossDayAndTimezoneConversion() {
        // 23:59 → 次日 08:00
        val late = LocalDateTime.of(2026, 12, 21, 23, 59)
        assertEquals(LocalDateTime.of(2026, 12, 22, 8, 0), Digest.nextTriggerLocal(late, zone))
        // Instant 按时区换算：UTC 2026-12-21 23:00 = 上海 12-22 07:00 → 当天 08:00
        val instant = Instant.parse("2026-12-21T23:00:00Z")
        val next = Digest.nextTrigger(instant, zone)
        assertEquals(LocalDateTime.of(2026, 12, 22, 8, 0), next.toLocalDateTime())
        // 另一时区：UTC 2026-12-21 00:30 = 上海 08:30（已过 08:00）→ 次日 08:00
        val instant2 = Instant.parse("2026-12-21T00:30:00Z")
        val next2 = Digest.nextTrigger(instant2, zone)
        assertEquals(LocalDateTime.of(2026, 12, 22, 8, 0), next2.toLocalDateTime())
    }

    @Test
    fun notificationTitleAndBodyFromDayInfo() {
        val day = LunarEngine.day(2026, 12, 21)
        assertTrue(Digest.title(day).contains("知历"))
        val body = Digest.body(day)
        val lines = body.lines()
        assertTrue(lines[0].contains("12月21日"))
        assertTrue(lines[0].contains("冬月"))
        assertTrue(lines[1].startsWith("宜："))
        assertTrue(lines[2].startsWith("忌："))
        assertEquals(day.yi.joinToString(" · "), Digest.yiText(day))
        assertEquals(day.ji.joinToString(" · "), Digest.jiText(day))
        assertTrue(lines[1].contains(day.yi.first()))
        assertTrue(lines[2].contains(day.ji.first()))
    }
}
