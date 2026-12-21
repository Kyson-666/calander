package com.zhili.calendar.core

import com.nlf.calendar.Solar
import java.util.concurrent.ConcurrentHashMap

data class Term(val name: String, val date: String, val time: String)

data class DayInfo(
    val key: String,
    val lunarMonthCn: String,
    val lunarDayCn: String,
    val lunarMonthNum: Int,
    val lunarDayNum: Int,
    val yearGz: String,
    val monthGz: String,
    val dayGz: String,
    val zodiac: String,
    val jieQi: String,
    val festivals: List<String>,
    val sub: String,
    val kind: String,
    val yi: List<String>,
    val ji: List<String>,
    val tianShen: String,
    val tianShenType: String,
    val tianShenLuck: String,
    val zhiXing: String,
    val chong: String,
    val sha: String,
    val xiu: String,
    val xiuLuck: String,
    val tai: String,
    val naYin: String,
    val pengZuGan: String,
    val pengZuZhi: String,
    val jiShen: List<String>,
    val xiongSha: List<String>,
    val xiShen: String,
    val caiShen: String,
    val fuShen: String,
    val yangGui: String,
    val yinGui: String,
    val dayLu: String,
    val xunKong: String,
    val yueXiang: String,
    val wuHou: String,
    val nineStar: String,
    val nineStarLuck: String,
    val nineStarDir: String,
    val prevTerm: Term,
    val nextTerm: Term
)

/**
 * 万年历内核，本地完成农历、节气、干支与黄历计算。
 * 口径：
 *  - 年柱、生肖按立春当日切换（getYearInGanZhiByLiChun）
 *  - 月柱按节气（节）当日切换（getMonthInGanZhi）
 *  - 日柱 00:00 换日（getDayInGanZhi）
 *  - 节气时刻为库内计算的北京时间（UTC+8）
 */
object LunarEngine {
    private val FEST_SHORT = mapOf(
        "元旦节" to "元旦", "国庆节" to "国庆", "元宵节" to "元宵", "端午节" to "端午",
        "七夕节" to "七夕", "中秋节" to "中秋", "重阳节" to "重阳", "腊八节" to "腊八",
        "龙头节" to "龙抬头", "平安夜" to "平安夜", "圣诞节" to "圣诞", "劳动节" to "劳动节"
    )
    private val CN_KEY = Regex("^[\\u4e00-\\u9fa5]+$")
    private val WS = Regex("\\s+")
    private val dayCache = ConcurrentHashMap<String, DayInfo>()
    private val termCache = ConcurrentHashMap<Int, List<Term>>()

    fun day(y: Int, m: Int, d: Int): DayInfo = day(Dates.key(y, m, d))

    fun day(key: String): DayInfo {
        dayCache[key]?.let { return it }
        synchronized(this) {
            dayCache[key]?.let { return it }
            val info = build(key)
            dayCache[key] = info
            return info
        }
    }

    private fun build(key: String): DayInfo {
        val dt = Dates.parse(key)
        val s = Solar.fromYmd(dt.year, dt.monthValue, dt.dayOfMonth)
        val l = s.lunar
        val jq = l.jieQi ?: ""
        val fests = ArrayList<String>()
        l.festivals.forEach { fests.add(FEST_SHORT[it] ?: it) }
        s.festivals.forEach { fests.add(FEST_SHORT[it] ?: it) }

        val monthCn = l.monthInChinese
        val dayCn = l.dayInChinese
        val lunarMonthCn = (if (l.month < 0) "闰" else "") + monthCn + "月"
        var sub: String
        var kind: String
        if (fests.isNotEmpty()) {
            sub = fests[0]; kind = "fest"
        } else if (jq.isNotEmpty()) {
            sub = jq; kind = "term"
        } else if (l.day == 1) {
            sub = lunarMonthCn; kind = "lunar"
        } else {
            sub = dayCn; kind = "lunar"
        }
        val (prev, next) = termAround(key)
        val nine = l.dayNineStar
        return DayInfo(
            key = key,
            lunarMonthCn = lunarMonthCn,
            lunarDayCn = dayCn,
            lunarMonthNum = l.month,
            lunarDayNum = l.day,
            yearGz = l.yearInGanZhiByLiChun,
            monthGz = l.monthInGanZhi,
            dayGz = l.dayInGanZhi,
            zodiac = l.yearShengXiaoByLiChun,
            jieQi = jq,
            festivals = fests,
            sub = sub,
            kind = kind,
            yi = l.dayYi,
            ji = l.dayJi,
            tianShen = l.dayTianShen,
            tianShenType = l.dayTianShenType,
            tianShenLuck = l.dayTianShenLuck,
            zhiXing = l.zhiXing,
            chong = l.dayChongDesc,
            sha = l.daySha,
            xiu = l.xiu,
            xiuLuck = l.xiuLuck,
            tai = l.dayPositionTai.replace(WS, ""),
            naYin = l.dayNaYin,
            pengZuGan = l.pengZuGan,
            pengZuZhi = l.pengZuZhi,
            jiShen = l.dayJiShen.toList(),
            xiongSha = l.dayXiongSha.toList(),
            xiShen = l.dayPositionXiDesc,
            caiShen = l.dayPositionCaiDesc,
            fuShen = l.dayPositionFuDesc,
            yangGui = l.dayPositionYangGuiDesc,
            yinGui = l.dayPositionYinGuiDesc,
            dayLu = l.dayLu.replace(",", "、"),
            xunKong = l.dayXunKong,
            yueXiang = l.yueXiang,
            wuHou = l.wuHou,
            nineStar = "${nine.number}${nine.color}${nine.wuXing} · ${nine.nameInXuanKong}",
            nineStarLuck = nine.luckInXuanKong,
            nineStarDir = nine.positionDesc,
            prevTerm = prev,
            nextTerm = next
        )
    }

    /** 某公历年的 24 节气（按日期升序） */
    fun termsOfYear(year: Int): List<Term> = termCache.getOrPut(year) {
        synchronized(this) {
            termCache[year] ?: buildYearTerms(year).also { termCache[year] = it }
        }
    }

    private fun buildYearTerms(year: Int): List<Term> {
        val map = LinkedHashMap<String, Term>()
        for (base in listOf(Solar.fromYmd(year, 6, 1), Solar.fromYmd(year + 1, 6, 1))) {
            val table = base.lunar.jieQiTable
            for ((k, v) in table) {
                if (!CN_KEY.matches(k)) continue
                if (v.year != year) continue
                val ymdhms = v.toYmdHms()
                map.putIfAbsent(k, Term(k, v.toYmd(), ymdhms.substring(11, 16)))
            }
        }
        return map.values.sortedBy { it.date }
    }

    /** 返回（不晚于 key 的最近节气, 晚于 key 的下一节气） */
    fun termAround(key: String): Pair<Term, Term> {
        val y = Dates.parse(key).year
        val all = ArrayList<Term>()
        for (yy in intArrayOf(y - 1, y, y + 1)) all.addAll(termsOfYear(yy))
        var prev: Term? = null
        var next: Term? = null
        for (t in all) {
            if (t.date <= key) prev = t else if (next == null) { next = t; break }
        }
        return (prev ?: all.first()) to (next ?: all.last())
    }
}