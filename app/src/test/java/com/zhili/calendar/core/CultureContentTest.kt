package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CultureContentTest {

    @Test
    fun termsCompleteAndOrdered() {
        assertEquals(24, CultureContent.TERM_ORDER.size)
        val expected = listOf(
            "立春", "雨水", "惊蛰", "春分", "清明", "谷雨", "立夏", "小满", "芒种", "夏至", "小暑", "大暑",
            "立秋", "处暑", "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至", "小寒", "大寒"
        )
        assertEquals(expected, CultureContent.TERM_ORDER)
        CultureContent.TERM_ORDER.forEachIndexed { idx, name ->
            val t = CultureContent.termByName(name) ?: error("缺节气 $name")
            assertEquals(idx + 1, t.order)
            assertTrue("短句为空：$name", t.quote.isNotBlank())
            assertTrue("简介为空：$name", t.intro.isNotBlank())
            assertTrue("养生提示为空：$name", t.health.isNotBlank())
            assertEquals("三候数量应为 3：$name", 3, t.hou.size)
            t.hou.forEach {
                assertTrue("候名为空：$name", it.name.isNotBlank())
                assertTrue("候注为空：$name", it.note.isNotBlank())
            }
            assertTrue("习俗不足 3 条：$name", t.customs.size >= 3)
            t.customs.forEach {
                assertTrue("习俗名称为空：$name", it.name.isNotBlank())
                assertTrue("习俗说明为空：$name", it.note.isNotBlank())
            }
            assertTrue("饮食不足 3 条：$name", t.foods.size >= 3)
            t.foods.forEach {
                assertTrue("饮食名称为空：$name", it.name.isNotBlank())
                assertTrue("饮食说明为空：$name", it.note.isNotBlank())
            }
        }
    }

    @Test
    fun festivalsCompleteAndQingmingHasHou() {
        val expected = listOf("春节", "元宵", "龙抬头", "清明", "端午", "七夕", "中秋", "重阳", "腊八", "除夕", "元旦")
        assertEquals(11, CultureContent.FEST_ORDER.size)
        assertEquals(expected, CultureContent.FEST_ORDER)
        expected.forEach { name ->
            val f = CultureContent.festivalByName(name) ?: error("缺节日 $name")
            assertTrue("短句为空：$name", f.quote.isNotBlank())
            assertTrue("日期说明为空：$name", f.sub.isNotBlank())
            assertTrue("简介为空：$name", f.intro.isNotBlank())
            assertTrue("健康小贴士为空：$name", f.health.isNotBlank())
            assertTrue("习俗不足 3 条：$name", f.customs.size >= 3)
            assertTrue("饮食不足 3 条：$name", f.foods.size >= 3)
            f.customs.forEach {
                assertTrue("习俗名称为空：$name", it.name.isNotBlank())
                assertTrue("习俗说明为空：$name", it.note.isNotBlank())
            }
            f.foods.forEach {
                assertTrue("饮食名称为空：$name", it.name.isNotBlank())
                assertTrue("饮食说明为空：$name", it.note.isNotBlank())
            }
        }
        val qing = CultureContent.festivalByName("清明")!!
        assertEquals(3, qing.hou.size)
        // 除清明外，其余节日不携带三候
        expected.filter { it != "清明" }.forEach {
            assertTrue("节日 $it 不应有三候", CultureContent.festivalByName(it)!!.hou.isEmpty())
        }
    }

    @Test
    fun termDateAndTimeWithAliasCompat() {
        assertEquals(LocalDate.of(2026, 2, 4), CultureContent.termDate("立春", 2026))
        assertEquals("04:02", CultureContent.termTime("立春", 2026))
        assertEquals(LocalDate.of(2026, 12, 22), CultureContent.termDate("冬至", 2026))
        assertEquals("04:50", CultureContent.termTime("冬至", 2026))
        assertEquals(LocalDate.of(2027, 1, 5), CultureContent.termDate("小寒", 2027))
        assertEquals("22:09", CultureContent.termTime("小寒", 2027))
        assertEquals(LocalDate.of(2027, 2, 4), CultureContent.termDate("立春", 2027))
        // 英文别名（lunar-java 键名）兼容
        assertEquals(LocalDate.of(2026, 12, 22), CultureContent.termDate("DONG_ZHI", 2026))
        assertEquals("04:02", CultureContent.termTime("LI_CHUN", 2026))
        assertEquals(LocalDate.of(2027, 1, 5), CultureContent.termDate("XIAO_HAN", 2027))
        // 无法识别的名称返回 null
        assertNull(CultureContent.termDate("NOT_A_TERM", 2026))
        assertNull(CultureContent.termTime("NOT_A_TERM", 2026))
    }

    @Test
    fun termOnRecognizesSolarTermDay() {
        assertEquals("冬至", CultureContent.termOn(LocalDate.of(2026, 12, 22)))
        assertEquals("立春", CultureContent.termOn(LocalDate.of(2026, 2, 4)))
        assertNull(CultureContent.termOn(LocalDate.of(2026, 12, 21)))
    }

    @Test
    fun termsOfYearSortedAscending() {
        val list = CultureContent.termsOfYear(2026)
        assertEquals(24, list.size)
        assertEquals(list.sortedBy { it.date }, list)
        assertEquals("小寒", list.first().name)
        assertEquals("冬至", list.last().name)
    }

    @Test
    fun nextFestivalDateCrossYearCorrect() {
        val from = LocalDate.of(2026, 12, 21)
        assertEquals(LocalDate.of(2027, 1, 1), CultureContent.nextFestivalDate("元旦", from))
        assertEquals(LocalDate.of(2027, 2, 6), CultureContent.nextFestivalDate("春节", from))
        assertEquals(LocalDate.of(2027, 2, 20), CultureContent.nextFestivalDate("元宵", from))
        assertEquals(LocalDate.of(2027, 3, 9), CultureContent.nextFestivalDate("龙抬头", from))
        assertEquals(LocalDate.of(2027, 4, 5), CultureContent.nextFestivalDate("清明", from))
        assertEquals(LocalDate.of(2027, 6, 9), CultureContent.nextFestivalDate("端午", from))
        assertEquals(LocalDate.of(2027, 8, 8), CultureContent.nextFestivalDate("七夕", from))
        assertEquals(LocalDate.of(2027, 9, 15), CultureContent.nextFestivalDate("中秋", from))
        assertEquals(LocalDate.of(2027, 10, 8), CultureContent.nextFestivalDate("重阳", from))
        assertEquals(LocalDate.of(2027, 1, 15), CultureContent.nextFestivalDate("腊八", from))
        assertEquals(LocalDate.of(2027, 2, 5), CultureContent.nextFestivalDate("除夕", from))
        // 跨年：12-31 的元旦为次年 1-1
        assertEquals(LocalDate.of(2027, 1, 1), CultureContent.nextFestivalDate("元旦", LocalDate.of(2026, 12, 31)))
        // 当天即节日：返回当天
        assertEquals(LocalDate.of(2027, 1, 1), CultureContent.nextFestivalDate("元旦", LocalDate.of(2027, 1, 1)))
        // 清明已过则取次年节气日
        val nextQing = CultureContent.nextFestivalDate("清明", LocalDate.of(2027, 4, 6))
        assertTrue(nextQing != null && nextQing.year == 2028 && nextQing.monthValue == 4)
        // 无法识别的节日返回 null
        assertNull(CultureContent.nextFestivalDate("国庆", from))
    }
}
