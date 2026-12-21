package com.zhili.calendar.core

import com.nlf.calendar.Solar
import java.time.LocalDate

/**
 * 单个十二时辰的吉凶信息。
 *
 * @param zhi 时辰地支，如「子」
 * @param branchIndex 地支序号，0 = 子，1 = 丑 …… 11 = 亥
 * @param range 时间段文案，如「23:00–00:59」
 * @param isGood 是否吉时
 * @param luckLabel 「吉」/「凶」
 * @param god 值神，如「青龙」
 * @param godType 黄道 / 黑道
 * @param chong 冲（生肖）
 * @param sha 煞（方位）
 * @param chongSha 冲煞合并文案
 * @param yi 时辰所宜（已过滤空值与「无」）
 * @param ji 时辰所忌（已过滤空值与「无」）
 */
data class TimeLuckItem(
    val zhi: String,
    val branchIndex: Int,
    val range: String,
    val isGood: Boolean,
    val luckLabel: String,
    val god: String,
    val godType: String,
    val chong: String,
    val sha: String,
    val chongSha: String,
    val yi: List<String>,
    val ji: List<String>
)

/**
 * 十二时辰吉凶（对应原型 timesOf）。
 *
 * 数据口径：`Lunar.getTimes()` 返回 13 条（含 23:00 子时重复），
 * 按地支去重保留首次（子时取 00:00 起），固定为 12 时辰；
 * 时间段映射遵循规范 3.2 与原型 TIMES_RANGE。
 */
object TimeLuck {

    /** 十二地支，顺序即 branchIndex */
    val BRANCHES: List<String> = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")

    /** 固定吉神（黄道）列表，库内吉凶缺失时据此判定 */
    private val GOOD_GODS: Set<String> = setOf("青龙", "明堂", "金匮", "天德", "玉堂", "司命")

    /** 地支 → 时间段（起, 止），与原型 TIMES_RANGE 一致 */
    private val RANGES: Map<String, Pair<String, String>> = linkedMapOf(
        "子" to ("23:00" to "00:59"),
        "丑" to ("01:00" to "02:59"),
        "寅" to ("03:00" to "04:59"),
        "卯" to ("05:00" to "06:59"),
        "辰" to ("07:00" to "08:59"),
        "巳" to ("09:00" to "10:59"),
        "午" to ("11:00" to "12:59"),
        "未" to ("13:00" to "14:59"),
        "申" to ("15:00" to "16:59"),
        "酉" to ("17:00" to "18:59"),
        "戌" to ("19:00" to "20:59"),
        "亥" to ("21:00" to "22:59")
    )

    /** 计算某日的十二时辰吉凶，固定返回 12 条，按地支顺序排列 */
    fun of(date: LocalDate): List<TimeLuckItem> {
        val solar = Solar.fromYmd(date.year, date.monthValue, date.dayOfMonth)
        val times = solar.lunar.times
        val seen = LinkedHashSet<String>()
        val raw = ArrayList<com.nlf.calendar.LunarTime>()
        for (t in times) {
            if (seen.add(t.zhi)) raw.add(t)
        }
        return BRANCHES.mapIndexed { index, zhi ->
            val t = raw.firstOrNull { it.zhi == zhi }
            val (start, end) = RANGES.getValue(zhi)
            val god = t?.tianShen ?: ""
            val godType = t?.tianShenType ?: ""
            val luck = when (t?.tianShenLuck?.ifBlank { null }) {
                "吉", "凶" -> t.tianShenLuck
                else -> if (god in GOOD_GODS) "吉" else "凶"
            }
            val chong = t?.chongDesc ?: ""
            val sha = t?.sha ?: ""
            val yi = clean(t?.yi)
            val ji = clean(t?.ji)
            TimeLuckItem(
                zhi = zhi,
                branchIndex = index,
                range = "$start–$end",
                isGood = luck == "吉",
                luckLabel = luck,
                god = god,
                godType = godType,
                chong = chong,
                sha = sha,
                chongSha = listOf(chong, sha).filter { it.isNotBlank() }.joinToString(" "),
                yi = yi,
                ji = ji
            )
        }
    }

    /** 基于已缓存的 DayInfo 计算十二时辰吉凶，避免重复历法推算 */
    fun of(day: DayInfo): List<TimeLuckItem> = of(Dates.parse(day.key))

    /** 统计吉时数量 */
    fun goodCount(items: List<TimeLuckItem>): Int = items.count { it.isGood }

    private fun clean(list: List<String>?): List<String> =
        list?.filter { it.isNotBlank() && it != "无" } ?: emptyList()
}
