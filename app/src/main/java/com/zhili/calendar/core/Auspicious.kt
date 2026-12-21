package com.zhili.calendar.core

import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/**
 * 择吉事项。
 *
 * @param id 事项标识
 * @param name 事项名称
 * @param yi 核心宜词：当日「宜」命中其中任一即进入候选
 * @param forbid 冲突词：当日「忌」含其中任一即排除
 */
data class Scene(
    val id: String,
    val name: String,
    val yi: List<String>,
    val forbid: List<String>
)

/**
 * 择吉命中结果。
 *
 * @param day 当日黄历信息（农历、节气、黄道、值神、建星、忌标签等均可从 [DayInfo] 取）
 * @param matchedYi 当日「宜」中命中的事项核心词
 * @param score 匹配度评分
 */
data class Hit(
    val day: DayInfo,
    val matchedYi: List<String>,
    val score: Int
)

/**
 * 择吉日（对应原型 SCENES / auspResults）。
 *
 * 筛选规则：当日「宜」命中事项核心词，且「忌」不含冲突词才入选；
 * 评分 `score = 命中宜词数×10 +（黄道吉日 +3）+（建星 开/成/满/定/除/平 +1）`；
 * 按 score 降序、日期升序。计算结果按输入（场景 + 范围 + 起始日）做线程安全缓存。
 */
object Auspicious {

    /** 8 个择吉事项，与原型 SCENES 完全一致 */
    val scenes: List<Scene> = listOf(
        Scene("marry", "嫁娶", listOf("嫁娶", "纳采", "订盟", "冠笄", "会亲友"), listOf("嫁娶", "纳采", "订盟")),
        Scene("move", "搬家", listOf("入宅", "移徙", "安床", "安香", "出火"), listOf("入宅", "移徙")),
        Scene("open", "开业", listOf("开市", "交易", "立券", "纳财", "开仓", "出货财"), listOf("开市", "交易", "立券")),
        Scene("travel", "出行", listOf("出行", "赴任", "会亲友"), listOf("出行")),
        Scene("renovate", "装修", listOf("修造", "动土", "拆卸", "上梁", "盖屋", "作灶", "安床"), listOf("修造", "动土", "拆卸", "上梁")),
        Scene("sign", "签约", listOf("立券", "交易", "纳财", "开市"), listOf("立券", "交易")),
        Scene("pray", "祈福", listOf("祭祀", "祈福", "求嗣", "斋醮", "开光"), listOf("祭祀", "祈福")),
        Scene("bed", "安床", listOf("安床", "入宅", "移徙"), listOf("安床"))
    )

    /** 加分建星：开 / 成 / 满 / 定 / 除 / 平 */
    private val GOOD_ZX: Set<String> = setOf("开", "成", "满", "定", "除", "平")

    private val cache = ConcurrentHashMap<String, List<Hit>>()

    /** 按 id 取事项；未知 id 回退到第一个事项 */
    fun sceneOf(id: String): Scene = scenes.firstOrNull { it.id == id } ?: scenes.first()

    /**
     * 在 [from, from + rangeDays]（含端点）范围内筛选匹配吉日。
     *
     * @param sceneId 事项 id，未知时回退第一个事项
     * @param rangeDays 范围天数（0 表示仅起始日）
     * @param from 起始公历日期
     */
    fun find(sceneId: String, rangeDays: Int, from: LocalDate): List<Hit> {
        val scene = sceneOf(sceneId)
        val days = rangeDays.coerceAtLeast(0)
        val key = "${scene.id}|$days|${Dates.key(from)}"
        cache[key]?.let { return it }

        val end = from.plusDays(days.toLong())
        val out = ArrayList<Hit>()
        var cursor = from
        while (!cursor.isAfter(end)) {
            val info = LunarEngine.day(Dates.key(cursor))
            val matchedYi = scene.yi.filter { info.yi.contains(it) }
            val badJi = scene.forbid.filter { info.ji.contains(it) }
            if (matchedYi.isNotEmpty() && badJi.isEmpty()) {
                val score = matchedYi.size * 10 +
                    (if (info.tianShenLuck == "吉") 3 else 0) +
                    (if (info.zhiXing in GOOD_ZX) 1 else 0)
                out.add(Hit(info, matchedYi, score))
            }
            cursor = cursor.plusDays(1)
        }
        out.sortWith(compareByDescending<Hit> { it.score }.thenBy { it.day.key })
        cache[key] = out
        return out
    }
}
