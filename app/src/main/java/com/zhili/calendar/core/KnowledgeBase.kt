package com.zhili.calendar.core

/**
 * 知识库文章条目。[mer] 仅十二经络条目携带，用于相关时辰跳转；专题文章为 null。
 */
data class Article(
    val id: String,
    val cat: String,
    val order: Int,
    val title: String,
    val summary: String,
    val tags: List<String>,
    val body: List<String>,
    val mer: String? = null
)

/**
 * 十二时辰经络养生知识库。
 * 12 条经络条目由 [ShichenData] 生成；8 篇专题取自 v1.6 原型 KNOW_TOPICS（文案一字不改）。
 * 全部内容为传统养生文化与日常健康常识展示，仅供文化参考，不构成医疗建议。
 * 数据不可变、线程安全；搜索为纯函数，可独立单测。
 */
object KnowledgeBase {

    /** 分类列表（与原型 KNOW_CATS 一致）。 */
    val KNOW_CATS: List<String> = listOf(
        "全部", "十二经络", "当令养生", "作息节律", "饮食建议", "穴位小贴士"
    )

    /** 空态建议关键词（与原型知识库空态一致）。 */
    val SUGGEST_KEYWORDS: List<String> = listOf("心经", "午睡", "饮水", "食疗")

    /** 经络名 → 全称（原型 SHICHEN 的 full 字段）。 */
    private val FULL_MERIDIAN: Map<String, String> = mapOf(
        "胆经" to "足少阳胆经",
        "肝经" to "足厥阴肝经",
        "肺经" to "手太阴肺经",
        "大肠经" to "手阳明大肠经",
        "胃经" to "足阳明胃经",
        "脾经" to "足太阴脾经",
        "心经" to "手少阴心经",
        "小肠经" to "手太阳小肠经",
        "膀胱经" to "足太阳膀胱经",
        "肾经" to "足少阴肾经",
        "心包经" to "手厥阴心包经",
        "三焦经" to "手少阳三焦经"
    )

    /** 12 条经络条目（由 ShichenData 生成，顺序与原型 KNOW_ARTICLES 的 sc0..sc11 一致）。 */
    private val meridianArticles: List<Article> = ShichenData.LIST.mapIndexed { i, sc ->
        val full = FULL_MERIDIAN[sc.meridian] ?: sc.meridian
        Article(
            id = "sc$i",
            cat = "十二经络",
            order = i,
            title = "${sc.branch}时 · ${sc.meridian}当令：${sc.phrase}",
            summary = "${sc.range} ${full}当令，宜 ${sc.yi}，忌 ${sc.ji}。",
            tags = listOf(sc.meridian, "${sc.branch}时", sc.phrase, sc.organ),
            body = listOf(
                "${sc.branch}时（${sc.range}）对应${full}，传统上称为“${sc.meridian}当令”。此时调养重点是「${sc.phrase}」。",
                sc.intro,
                *sc.points.toTypedArray()
            ),
            mer = sc.meridian
        )
    }

    /** 8 篇专题文章（原型 t1–t8，文案一字不改；order 20..27）。 */
    private val topicArticles: List<Article> = listOf(
        Article(
            id = "t1", cat = "当令养生", order = 20,
            title = "子午流注是什么？一图读懂十二时辰养生",
            summary = "按时辰对应经络的传统观念，安排一天的作息与饮食节奏。",
            tags = listOf("子午流注", "入门", "十二经络"),
            body = listOf(
                "子午流注是传统中医关于气血按时辰流注经络的一种理论，把一天分为十二时辰，分别对应十二经脉。",
                "传统养生并不主张机械照搬，而是借助“什么时候该休息、什么时候该活动”的节律，提醒自己规律作息。",
                "阅读时辰知识时，可结合自己的作息与身体感受，不必因为错过某个时辰而焦虑。"
            )
        ),
        Article(
            id = "t2", cat = "作息节律", order = 21,
            title = "经常熬夜后，如何温和调整作息？",
            summary = "先固定起床时间，再逐步提前入睡，比周末一次性补觉更稳。",
            tags = listOf("熬夜", "作息", "失眠"),
            body = listOf(
                "调整作息的第一步不是强迫自己早睡，而是尽量固定每天起床时间，让生物钟有稳定的锚点。",
                "下午尽量少喝浓茶咖啡，睡前 1 小时调暗灯光、放下手机，用泡脚、拉伸、轻音乐代替刷屏。",
                "午间可以小憩 15–30 分钟，但不要太晚或太久，以免影响夜间睡意。",
                "若长期严重失眠或伴随其他不适，应及时咨询专业医生。"
            )
        ),
        Article(
            id = "t3", cat = "饮食建议", order = 22,
            title = "晨起第一杯水，怎么喝更舒服？",
            summary = "温水、小口慢饮即可，不必追求冰水或淡盐水。",
            tags = listOf("饮水", "辰时", "胃经", "早餐"),
            body = listOf(
                "经过一夜睡眠，晨起适量喝一杯温水，有助于补充水分、唤醒肠胃。",
                "一般以 150–200 毫升、小口慢饮为宜，水温接近体温最舒服；胃肠敏感者避免空腹喝冰水。",
                "随后按时吃一顿温热均衡的早餐，比单纯喝某种“养生水”更重要。"
            )
        ),
        Article(
            id = "t4", cat = "当令养生", order = 23,
            title = "久坐族的申时运动清单",
            summary = "申时对应膀胱经，最适合起身走动、补水、别憋尿。",
            tags = listOf("申时", "膀胱经", "久坐", "运动", "饮水"),
            body = listOf(
                "下午三到五点常是久坐族最容易犯困、腰背发紧的时段。传统上把申时与膀胱经对应，提醒人们多喝水、及时排尿、活动身体。",
                "可做 5 分钟起身走动：扩胸、转肩、踮脚、靠墙站立，让肩颈和腰背舒展开。",
                "如果环境允许，走到户外晒晒太阳、快走十分钟，比继续灌咖啡更让大脑清醒。",
                "有尿意及时去洗手间，长期憋尿并不是“专注工作”的好习惯。"
            )
        ),
        Article(
            id = "t5", cat = "当令养生", order = 24,
            title = "睡前收心仪式：把戌时还给放松",
            summary = "散步、聊天、泡脚、关掉强光屏幕，让情绪慢慢落地。",
            tags = listOf("戌时", "心包经", "亥时", "三焦经", "睡前", "放松"),
            body = listOf(
                "传统上戌时对应心包经、亥时对应三焦经，都是提醒人们从白天的忙碌切换到夜间休息的时段。",
                "晚饭后散步 20 分钟，或与家人轻松聊天，都有助于把紧绷的情绪慢慢放下。",
                "睡前用温水泡脚 10–15 分钟，随后关掉强光与工作消息，给大脑一个“可以休息了”的信号。"
            )
        ),
        Article(
            id = "t6", cat = "作息节律", order = 25,
            title = "午时小憩：20 分钟为什么刚刚好？",
            summary = "午饭后闭目养神或短睡片刻，别超过一小时，醒来更清爽。",
            tags = listOf("午时", "心经", "午睡", "小憩", "养心"),
            body = listOf(
                "午时对应心经，传统养生常说“小憩养心”。午餐七八分饱，饭后静坐或小睡一会儿，是很多人的午后充电方式。",
                "午睡以 15–30 分钟为宜，尽量不超过一小时；睡太久容易昏沉，也会影响晚上入睡。",
                "条件不允许躺下时，闭目养神、做几次缓慢深呼吸，同样能让身心短暂歇一歇。"
            )
        ),
        Article(
            id = "t7", cat = "穴位小贴士", order = 26,
            title = "三个日常可用的舒缓小动作",
            summary = "按揉合谷、内关、足三里，力度轻柔，时间不宜过长。",
            tags = listOf("穴位", "合谷", "内关", "足三里", "舒缓"),
            body = listOf(
                "合谷穴位于手背虎口处，传统上常用于缓解头面部不适；按压时以轻微酸胀为度。",
                "内关穴在手腕横纹上约三横指、两条筋之间，晕车或紧张时可按揉片刻。",
                "足三里位于小腿外侧膝眼下约四横指处，是传统保健常用穴。",
                "穴位按揉仅为日常舒缓，皮肤破损、孕期或身体不适时请先咨询专业人员，不可替代治疗。"
            )
        ),
        Article(
            id = "t8", cat = "饮食建议", order = 27,
            title = "按时吃饭：从辰时早餐到酉时晚餐",
            summary = "早餐温热有蛋白，午餐七八分饱，晚餐清淡不过晚。",
            tags = listOf("辰时", "胃经", "巳时", "脾经", "酉时", "肾经", "饮食"),
            body = listOf(
                "辰时对应胃经，传统上强调按时吃早餐；选择谷物、鸡蛋、牛奶或豆浆，再搭配少量蔬果，比只喝甜饮料更耐饿。",
                "午餐可以丰富一些，但以七八分饱为宜，饭后慢走几分钟，不必马上伏案午睡。",
                "酉时对应肾经，晚餐宜清淡、少油少盐，尽量在睡前 3 小时完成进食。"
            )
        )
    )

    /** 全部 20 篇文章（12 经络 + 8 专题），顺序与原型一致。 */
    val ARTICLES: List<Article> = meridianArticles + topicArticles

    /** 按 id 取文章；不存在返回 null。 */
    fun articleById(id: String): Article? = ARTICLES.firstOrNull { it.id == id }

    /** 按经络名取相关文章（用于时辰详情「查看相关养生知识」跳转）。 */
    fun byMeridian(mer: String): List<Article> = ARTICLES.filter { it.mer == mer }

    /**
     * 纯函数搜索：
     * - 输入即筛；空白分词，多词 AND（每个词都需命中）；
     * - 匹配标题、摘要、标签、正文、分类；不区分大小写；
     * - [category] 为 "全部" 时不过滤，否则按分类精确匹配；
     * - 结果按 order 升序。
     */
    fun search(query: String, category: String = "全部"): List<Article> {
        val tokens = query.trim().lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
        return ARTICLES.filter { a ->
            (category == "全部" || a.cat == category) &&
                (tokens.isEmpty() || tokens.all { haystack(a).contains(it) })
        }.sortedBy { it.order }
    }

    private fun haystack(a: Article): String = buildString {
        append(a.title).append(' ')
        append(a.summary).append(' ')
        append(a.cat).append(' ')
        append(a.tags.joinToString(" ")).append(' ')
        append(a.body.joinToString(" "))
    }.lowercase()
}
