package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarEngineTest {

    @Test
    fun day20261216_matchesAlmanac() {
        val d = LunarEngine.day(2026, 12, 16)
        assertEquals("2026-12-16", d.key)
        assertEquals("冬月", d.lunarMonthCn)
        assertEquals("初八", d.lunarDayCn)
        assertEquals(11, d.lunarMonthNum)
        assertEquals(8, d.lunarDayNum)
        assertEquals("丙午", d.yearGz)
        assertEquals("庚子", d.monthGz)
        assertEquals("甲子", d.dayGz)
        assertEquals("马", d.zodiac)
        assertEquals("", d.jieQi)
        assertEquals(emptyList<String>(), d.festivals)
        assertEquals("初八", d.sub)
        assertEquals("lunar", d.kind)
        assertEquals(
            listOf("交易", "进人口", "祭祀", "沐浴", "捕捉", "入殓", "除服", "成服", "安葬", "谢土", "启钻", "修坟"),
            d.yi
        )
        assertEquals(listOf("斋醮", "入宅", "修造", "动土", "破土"), d.ji)
        assertEquals("金匮", d.tianShen)
        assertEquals("黄道", d.tianShenType)
        assertEquals("吉", d.tianShenLuck)
        assertEquals("建", d.zhiXing)
        assertEquals("(戊午)马", d.chong)
        assertEquals("南", d.sha)
        assertEquals("箕", d.xiu)
        assertEquals("吉", d.xiuLuck)
        assertEquals("占门碓外东南", d.tai)
        assertEquals("海中金", d.naYin)
        assertEquals("甲不开仓财物耗散", d.pengZuGan)
        assertEquals("子不问卜自惹祸殃", d.pengZuZhi)
        assertEquals(listOf("天恩", "天赦", "月恩", "四相", "官日", "敬安", "金匮"), d.jiShen)
        assertEquals(listOf("月建", "小时", "土府", "月厌", "地火"), d.xiongSha)
        assertEquals("东北", d.xiShen)
        assertEquals("东北", d.caiShen)
        assertEquals("正北", d.fuShen)
        assertEquals("西南", d.yangGui)
        assertEquals("东北", d.yinGui)
        assertEquals("寅命互禄 癸命进禄", d.dayLu)
        assertEquals("戌亥", d.xunKong)
        assertEquals("上弦", d.yueXiang)
        assertEquals("虎始交", d.wuHou)
        assertEquals("一白水 · 贪狼", d.nineStar)
        assertEquals("吉", d.nineStarLuck)
        assertEquals("正北", d.nineStarDir)
        assertEquals(Term("大雪", "2026-12-07", "10:52"), d.prevTerm)
        assertEquals(Term("冬至", "2026-12-22", "04:50"), d.nextTerm)
    }

    @Test
    fun day20261221_almanacExtras() {
        val d = LunarEngine.day(2026, 12, 21)
        assertEquals(listOf("五富", "不将", "益后"), d.jiShen)
        assertEquals(listOf("劫煞", "小耗", "重日", "元武"), d.xiongSha)
        assertEquals("东北", d.xiShen)
        assertEquals("正北", d.caiShen)
        assertEquals("正北", d.fuShen)
        assertEquals("正北", d.yangGui)
        assertEquals("西南", d.yinGui)
        // 日禄中的半角逗号统一为顿号，便于阅读
        assertEquals("午命互禄 丙、戊命进禄", d.dayLu)
        assertEquals("戌亥", d.xunKong)
        assertEquals("渐盈凸", d.yueXiang)
        assertEquals("荔挺出", d.wuHou)
        assertEquals("六白金 · 武曲", d.nineStar)
        assertEquals("吉", d.nineStarLuck)
        assertEquals("西北", d.nineStarDir)
    }

    @Test
    fun day20261222_winterSolstice() {
        val d = LunarEngine.day(2026, 12, 22)
        assertEquals("冬月", d.lunarMonthCn)
        assertEquals("十四", d.lunarDayCn)
        assertEquals("冬至", d.jieQi)
        assertEquals("冬至", d.sub)
        assertEquals("term", d.kind)
        assertEquals("庚午", d.dayGz)
        assertEquals("庚子", d.monthGz)
        assertEquals(listOf("破屋", "坏垣", "治病", "馀事勿取"), d.yi)
        assertEquals(listOf("移徙", "入宅"), d.ji)
        assertEquals("司命", d.tianShen)
        assertEquals("黄道", d.tianShenType)
        assertEquals("吉", d.tianShenLuck)
        assertEquals("破", d.zhiXing)
        assertEquals("(甲子)鼠", d.chong)
        assertEquals("北", d.sha)
        assertEquals("室", d.xiu)
        assertEquals("路旁土", d.naYin)
        assertEquals("占碓磨外正南", d.tai)
        assertEquals("庚不经络织机虚张", d.pengZuGan)
        assertEquals("午不苫盖屋主更张", d.pengZuZhi)
        assertEquals("西北", d.xiShen)
        assertEquals("正东", d.caiShen)
        assertEquals("正西", d.nineStarDir)
        assertEquals("凶", d.nineStarLuck)
        assertEquals("七赤金 · 破军", d.nineStar)
        assertEquals("冬至", d.prevTerm.name)
        assertEquals(Term("小寒", "2027-01-05", "22:09"), d.nextTerm)
    }

    @Test
    fun festivalsAndSolarTerms_priorityAndShorts() {
        val newYear = LunarEngine.day(2027, 1, 1)
        assertEquals("元旦", newYear.sub)
        assertEquals("fest", newYear.kind)
        assertEquals("冬月", newYear.lunarMonthCn)
        assertEquals("廿四", newYear.lunarDayCn)
        assertTrue(newYear.festivals.contains("元旦"))

        val national = LunarEngine.day(2026, 10, 1)
        assertEquals("国庆", national.sub)
        assertEquals("八月", national.lunarMonthCn)
        assertEquals("廿一", national.lunarDayCn)

        val chuxi = LunarEngine.day(2026, 2, 16)
        assertEquals("腊月", chuxi.lunarMonthCn)
        assertEquals("廿九", chuxi.lunarDayCn)
        assertEquals("除夕", chuxi.sub)
        assertEquals("fest", chuxi.kind)

        // 2026-03-20 同时是春分与龙头节（二月初二）：节日优先于节气
        val dragon = LunarEngine.day(2026, 3, 20)
        assertEquals("春分", dragon.jieQi)
        assertEquals("龙抬头", dragon.sub)
        assertEquals("fest", dragon.kind)
    }

    @Test
    fun lunarMonthFirstDay_showsMonthName() {
        val d = LunarEngine.day(2026, 12, 9)
        assertEquals("初一", d.lunarDayCn)
        assertEquals("冬月", d.lunarMonthCn)
        assertEquals("冬月", d.sub)
        assertEquals("lunar", d.kind)
    }

    @Test
    fun ganZhiAndZodiac_switchOnLiChunDay() {
        val before = LunarEngine.day(2026, 2, 3)
        assertEquals("乙巳", before.yearGz)
        assertEquals("蛇", before.zodiac)
        val onDay = LunarEngine.day(2026, 2, 4)
        assertEquals("立春", onDay.jieQi)
        assertEquals("丙午", onDay.yearGz)
        assertEquals("马", onDay.zodiac)
        assertEquals("庚寅", onDay.monthGz)
        val after = LunarEngine.day(2026, 2, 16)
        assertEquals("丙午", after.yearGz)
        assertEquals("马", after.zodiac)
        assertEquals("庚寅", after.monthGz)
        assertEquals("辛酉", after.dayGz)
    }

    @Test
    fun monthPillar_switchesOnJieDay() {
        val d = LunarEngine.day(2026, 12, 7)
        assertEquals("大雪", d.jieQi)
        assertEquals("庚子", d.monthGz)
        val prev = LunarEngine.day(2026, 12, 6)
        assertEquals("己亥", prev.monthGz)
    }

    @Test
    fun termsOfYear_2026_has24SortedUnique() {
        val terms = LunarEngine.termsOfYear(2026)
        assertEquals(24, terms.size)
        assertEquals(24, terms.map { it.name }.toSet().size)
        assertEquals(terms.sortedBy { it.date }, terms)
        assertEquals("小寒", terms.first().name)
        assertEquals("2026-01-05", terms.first().date)
        assertEquals("冬至", terms.last().name)
        assertEquals("2026-12-22", terms.last().date)
        assertEquals("04:50", terms.last().time)
        val lichun = terms.first { it.name == "立春" }
        assertEquals("2026-02-04", lichun.date)
        val daxue = terms.first { it.name == "大雪" }
        assertEquals("2026-12-07", daxue.date)
        assertEquals("10:52", daxue.time)
        assertTrue(terms.any { it.name == "小雪" && it.date == "2026-11-22" })
        // 全部为纯中文节气名
        terms.forEach { assertTrue(it.name.matches(Regex("^[\\u4e00-\\u9fa5]{2}$"))) }
        // 每个节气时刻格式 HH:mm
        terms.forEach { assertTrue(it.time.matches(Regex("^\\d{2}:\\d{2}$"))) }
    }

    @Test
    fun termsOfYear_2027_has24SortedUnique() {
        val terms = LunarEngine.termsOfYear(2027)
        assertEquals(24, terms.size)
        assertEquals(terms.sortedBy { it.date }, terms)
        assertEquals("小寒", terms.first().name)
        assertEquals("2027-01-05", terms.first().date)
        assertEquals("22:09", terms.first().time)
        assertEquals("冬至", terms.last().name)
        assertEquals("2027-12-22", terms.last().date)
        val lichun = terms.first { it.name == "立春" }
        assertEquals("2027-02-04", lichun.date)
        assertEquals("09:46", lichun.time)
    }

    @Test
    fun termAround_boundaries() {
        val a = LunarEngine.termAround("2026-12-16")
        assertEquals("大雪", a.first.name)
        assertEquals("冬至", a.second.name)
        val b = LunarEngine.termAround("2026-12-22")
        assertEquals("冬至", b.first.name)
        assertEquals("小寒", b.second.name)
        assertEquals("2027-01-05", b.second.date)
        val c = LunarEngine.termAround("2026-12-07")
        assertEquals("大雪", c.first.name)
        assertEquals("冬至", c.second.name)
        val d = LunarEngine.termAround("2026-12-06")
        assertEquals("小雪", d.first.name)
        assertEquals("大雪", d.second.name)
    }

    @Test
    fun taiHasNoWhitespace_forWholeYear() {
        var d = java.time.LocalDate.of(2026, 1, 1)
        val end = java.time.LocalDate.of(2026, 12, 31)
        while (!d.isAfter(end)) {
            val info = LunarEngine.day(Dates.key(d))
            assertFalse("胎神含空白：${info.key}", info.tai.any { it.isWhitespace() })
            assertTrue("宜为空：${info.key}", info.yi.isNotEmpty())
            assertTrue("忌为空：${info.key}", info.ji.isNotEmpty())
            assertTrue("副标题为空：${info.key}", info.sub.isNotEmpty())
            assertTrue("值神为空：${info.key}", info.tianShen.isNotEmpty())
            assertTrue("吉神宜趋为空：${info.key}", info.jiShen.isNotEmpty())
            assertTrue("凶煞宜忌为空：${info.key}", info.xiongSha.isNotEmpty())
            assertTrue("诸神方位为空：${info.key}", listOf(info.xiShen, info.caiShen, info.fuShen, info.yangGui, info.yinGui).all { it.isNotEmpty() })
            assertTrue("日禄为空：${info.key}", info.dayLu.isNotEmpty())
            assertTrue("旬空为空：${info.key}", info.xunKong.isNotEmpty())
            assertTrue("月相为空：${info.key}", info.yueXiang.isNotEmpty())
            assertTrue("物候为空：${info.key}", info.wuHou.isNotEmpty())
            assertTrue("九星为空：${info.key}", info.nineStar.isNotEmpty() && info.nineStarLuck.isNotEmpty() && info.nineStarDir.isNotEmpty())
            d = d.plusDays(1)
        }
    }

    @Test
    fun cacheReturnsSameInstance() {
        val a = LunarEngine.day("2026-12-16")
        val b = LunarEngine.day(2026, 12, 16)
        assertTrue(a === b)
    }
}