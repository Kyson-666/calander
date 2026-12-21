package com.zhili.calendar.ui

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.activity.compose.BackHandler
import com.zhili.calendar.BuildConfig
import com.zhili.calendar.core.Anniversary
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.HolidayYear
import com.zhili.calendar.core.Palettes
import com.zhili.calendar.core.SeniorLevel
import com.zhili.calendar.core.ShichenData
import com.zhili.calendar.core.Update
import com.zhili.calendar.core.UpdateInfo
import com.zhili.calendar.core.codeFor
import com.zhili.calendar.core.fontScaleFor
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.data.HolidayUpdater
import com.zhili.calendar.data.UpdateManager
import com.zhili.calendar.remind.Chime
import com.zhili.calendar.remind.DigestScheduler
import com.zhili.calendar.remind.Reminders
import com.zhili.calendar.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

data class DisplayFlags(val lunar: Boolean, val term: Boolean, val badge: Boolean, val seconds: Boolean, val tips: Boolean)

/** 应用内存状态：集中管理选中的日期、外观、开关与弹层。所有偏好改动立即写入 SharedPreferences。 */
class AppState(val ctx: Context, val prefs: AppPrefs) {
    var tab by mutableStateOf("calendar")
    var viewYear by mutableIntStateOf(today().year)
    var viewMonth by mutableIntStateOf(today().monthValue)
    var selected by mutableStateOf(Dates.key(today()))
    var viewMode by mutableStateOf("month")
    var sheet by mutableStateOf("")
    var shichenSheetIdx by mutableIntStateOf(-1)
    var subPage by mutableStateOf("")
    // 节气 / 节日详情子页参数：cultureType = "term" | "fest"，cultureName 为节气 / 节日名
    var cultureType by mutableStateOf("term")
    var cultureName by mutableStateOf("")
    // 知识库子页内部状态（搜索词、分类、展开的文章）
    var knowledgeQuery by mutableStateOf("")
    var kCategory by mutableStateOf("全部")
    var articleId by mutableStateOf("")
    var theme by mutableStateOf(prefs.theme)
    var seniorLevel by mutableStateOf(SeniorLevel.fromCode(prefs.seniorLevelCode))
    var weekStart by mutableIntStateOf(prefs.weekStart)
    var flags by mutableStateOf(DisplayFlags(prefs.showLunar, prefs.showTerm, prefs.showBadge, prefs.showSeconds, prefs.showTips))
    var remindersOn by mutableStateOf(prefs.remindersOn)
    var remindWork by mutableStateOf(prefs.remindWork)
    var remindTerm by mutableStateOf(prefs.remindTerm)
    var remindAnniv by mutableStateOf(prefs.remindAnniversary)
    var digestOn by mutableStateOf(prefs.digestOn)
    var soundOn by mutableStateOf(prefs.soundOn)
    var holidayYears by mutableStateOf<Map<Int, HolidayYear>>(prefs.holidayYears())
    var holidayYear by mutableIntStateOf(today().year)
    var holidaySyncAt by mutableLongStateOf(prefs.lastSyncAt)
    var holidaySyncStatus by mutableStateOf(prefs.lastSyncStatus)
    var holidaySyncMsg by mutableStateOf(prefs.lastSyncMsg)
    var holidaySyncing by mutableStateOf(false)
    var holidayScrollBottom by mutableStateOf(false)
    var updateInfo by mutableStateOf<UpdateInfo?>(null)
    var updateChecking by mutableStateOf(false)
    var updateError by mutableStateOf("")
    var updateCheckedAt by mutableLongStateOf(prefs.lastUpdateCheckAt)
    var updateDownloading by mutableStateOf(false)
    var updateProgress by mutableFloatStateOf(0f)
    var updateDialogOpen by mutableStateOf(false)
    var anniversaries by mutableStateOf(prefs.loadAnniversaries())
    var editingAnniv by mutableStateOf<Anniversary?>(null)
    var annivDialogOpen by mutableStateOf(false)
    var toast by mutableStateOf("")
    var toastSeq by mutableIntStateOf(0)

    init {
        if (holidayYear !in holidayYears.keys) holidayYear = holidayYears.keys.lastOrNull() ?: today().year
    }

    fun say(msg: String) {
        toast = msg
        toastSeq++
    }

    fun selectedDate(): LocalDate = Dates.parse(selected)

    fun today(): LocalDate = LocalDate.now()

    fun select(d: LocalDate) {
        selected = Dates.key(d)
        viewYear = d.year
        viewMonth = d.monthValue
    }

    fun shiftMonth(delta: Int) {
        val ym = YearMonth.of(viewYear, viewMonth).plusMonths(delta.toLong())
        viewYear = ym.year
        viewMonth = ym.monthValue
    }

    fun shiftWeek(delta: Int) {
        select(selectedDate().plusDays(delta * 7L))
    }

    fun shift(delta: Int) {
        if (viewMode == "week") shiftWeek(delta) else shiftMonth(delta)
    }

    fun goToday() = select(LocalDate.now())

    /** 打开某日详情抽屉（切回日历 Tab），清空子页 */
    fun openDayDetail(key: String) {
        select(Dates.parse(key))
        tab = "calendar"
        subPage = ""
        sheet = "detail"
    }

    /** 进入节气 / 节日详情子页；保留原详情抽屉状态（返回时回到原抽屉） */
    fun openCulture(type: String, name: String) {
        cultureType = type
        cultureName = name
        subPage = if (type == "term") "term" else "festival"
    }

    /** 子页返回：清空子页，抽屉保持原状 */
    fun backFromSub() {
        subPage = ""
    }

    /** 进入知识库子页，可携带经络关键词自动搜索 */
    fun openKnowledge(query: String) {
        knowledgeQuery = query
        kCategory = "全部"
        articleId = ""
        sheet = ""
        subPage = "knowledge"
    }

    /** 从知识库文章跳回对应时辰：关闭子页并打开时辰详情抽屉 */
    fun openShichenForMeridian(meridian: String) {
        val idx = ShichenData.LIST.indexOfFirst { it.meridian == meridian }
        shichenSheetIdx = if (idx >= 0) idx else 0
        tab = "shichen"
        subPage = ""
        sheet = "shichen"
    }

    fun applyViewMode(m: String) {
        viewMode = m
        if (m == "week") {
            val d = selectedDate()
            viewYear = d.year
            viewMonth = d.monthValue
        }
    }

    fun applyTheme(id: String) {
        theme = id
        prefs.theme = id
        WidgetUpdater.updateAll(ctx)
    }

    /** 切换长辈模式档位（标准 / 大字 / 特大），立即落盘并刷新全部桌面组件。 */
    fun applySenior(level: SeniorLevel) {
        seniorLevel = level
        prefs.seniorLevelCode = codeFor(level)
        WidgetUpdater.updateAll(ctx)
    }

    /** 每日宜忌早报开关：开启落盘并排 08:00 闹钟，关闭取消闹钟并落盘 false。 */
    fun applyDigestOn(v: Boolean) {
        digestOn = v
        if (v) DigestScheduler.enable(ctx) else DigestScheduler.disable(ctx)
    }

    fun applyWeekStart(v: Int) {
        weekStart = v
        prefs.weekStart = v
    }

    fun applyFlags(f: DisplayFlags) {
        flags = f
        prefs.showLunar = f.lunar
        prefs.showTerm = f.term
        prefs.showBadge = f.badge
        prefs.showSeconds = f.seconds
        prefs.showTips = f.tips
        WidgetUpdater.updateAll(ctx)
    }

    fun applyRemindersOn(v: Boolean) {
        remindersOn = v
        prefs.remindersOn = v
        if (v) {
            Reminders.reschedule(ctx)
        } else {
            Reminders.cancelAll(ctx)
            // 本地提醒关闭时联动关闭每日宜忌早报，避免遗留 08:00 闹钟
            if (digestOn) applyDigestOn(false)
        }
    }

    fun applyRemindWork(v: Boolean) {
        remindWork = v
        prefs.remindWork = v
        if (remindersOn) Reminders.reschedule(ctx)
    }

    fun applyRemindTerm(v: Boolean) {
        remindTerm = v
        prefs.remindTerm = v
        if (remindersOn) Reminders.reschedule(ctx)
    }

    fun applyRemindAnniv(v: Boolean) {
        remindAnniv = v
        prefs.remindAnniversary = v
        if (remindersOn) Reminders.reschedule(ctx)
    }

    fun applySoundOn(v: Boolean) {
        soundOn = v
        prefs.soundOn = v
    }

    fun applyHolidayYear(y: Int) {
        holidayYear = y
    }

    fun saveAnniv(list: List<Anniversary>) {
        // 删除被 pinned 的纪念日时清空 pinnedAnnivId，避免指向失效项
        val removed = anniversaries.filter { old -> list.none { it.id == old.id } }
        if (removed.any { it.id == prefs.pinnedAnnivId }) prefs.pinnedAnnivId = ""
        anniversaries = list
        prefs.saveAnniversaries(list)
        if (remindersOn) Reminders.reschedule(ctx)
        WidgetUpdater.updateAll(ctx)
    }

    /** 将指定纪念日设为 2×2 桌面组件展示项；同一时间仅一个，其余 onWidget 标记同步清除。 */
    fun pinAnniversary(id: String) {
        prefs.pinnedAnnivId = id
        val list = anniversaries.map { it.copy(onWidget = it.id == id) }
        anniversaries = list
        prefs.saveAnniversaries(list)
        WidgetUpdater.updateAll(ctx)
    }

    fun refreshHolidaySync() {
        holidaySyncAt = prefs.lastSyncAt
        holidaySyncStatus = prefs.lastSyncStatus
        holidaySyncMsg = prefs.lastSyncMsg
    }

    fun reloadHolidayYears() {
        holidayYears = prefs.holidayYears()
        refreshHolidaySync()
        if (holidayYear !in holidayYears.keys) holidayYear = holidayYears.keys.lastOrNull() ?: today().year
        if (remindersOn) Reminders.reschedule(ctx)
        WidgetUpdater.updateAll(ctx)
    }

    fun openAnnivEditor(a: Anniversary?) {
        editingAnniv = a
        annivDialogOpen = true
    }
}

/** 把一次版本检查结果写入界面状态；发现新版本且需要弹窗时提示一次（同一版本只自动弹一次） */
fun applyUpdateResult(state: AppState, res: UpdateManager.CheckResult, promptOnNew: Boolean) {
    state.updateCheckedAt = res.checkedAtMs
    if (res.ok) {
        state.updateError = ""
        val info = res.info
        state.updateInfo = info
        if (info != null && promptOnNew && state.prefs.lastPromptedUpdateVersion != info.version) {
            state.prefs.lastPromptedUpdateVersion = info.version
            state.updateDialogOpen = true
        }
    } else {
        state.updateError = res.message
    }
}

@Composable
private fun UpdateAvailableDialog(state: AppState) {
    val info = state.updateInfo ?: return
    val c = LocalZh.current
    val notes = Update.cleanNotes(info.notes)
    AlertDialog(
        onDismissRequest = { state.updateDialogOpen = false },
        containerColor = c.bgMid,
        titleContentColor = c.text,
        textContentColor = c.text,
        title = {
            Text("发现新版本 v${info.version}", fontFamily = Serif, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = c.text)
        },
        text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                Text(
                    "当前版本 ${BuildConfig.VERSION_NAME} → 新版本 ${info.version}",
                    fontSize = 12.sp, color = c.accentB, fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (notes.isNotBlank()) notes else "该版本没有填写更新说明，可前往 GitHub 发布页查看详情。",
                    fontSize = 12.5.sp, color = c.text2, lineHeight = 20.sp
                )
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "稍后",
                    fontSize = 13.sp,
                    color = c.muted,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { state.updateDialogOpen = false }.padding(horizontal = 12.dp, vertical = 9.dp)
                )
                Spacer(Modifier.width(6.dp))
                ZhButton("查看并更新") {
                    state.updateDialogOpen = false
                    state.tab = "mine"
                    state.subPage = "update"
                }
            }
        }
    )
}

@Composable
fun ZhiLiApp(prefs: AppPrefs, tabRequest: androidx.compose.runtime.State<String>? = null) {
    val ctx = LocalContext.current
    val state = remember { AppState(ctx, prefs) }
    val reqValue = tabRequest?.value ?: ""
    LaunchedEffect(reqValue) {
        // 编码格式 "$tab|$sub|$nonce"；sub 非空时进入对应子页；sub == "detail" 直达今日详情抽屉
        val parts = reqValue.split("|", limit = 3)
        val tab = parts.getOrElse(0) { "" }
        val sub = parts.getOrElse(1) { "" }
        if (tab.isEmpty()) return@LaunchedEffect
        if (sub == "detail") {
            state.tab = "calendar"
            state.subPage = ""
            state.sheet = ""
            state.select(LocalDate.now())
            state.sheet = "detail"
        } else {
            state.tab = tab
            state.sheet = ""
            state.subPage = sub
        }
    }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    // 节假日自动更新：启动时静默检查一次（距上次成功同步不足 12 小时则跳过）
    LaunchedEffect(Unit) {
        val res = withContext(Dispatchers.IO) {
            try { HolidayUpdater.syncBlocking(ctx.applicationContext, force = false) }
            catch (e: Exception) { null }
        }
        state.refreshHolidaySync()
        if (res?.changed == true) state.reloadHolidayYears()
    }
    // 版本更新检测（非热更新）：启动时静默检查 GitHub Release（12 小时内成功检查过则跳过），
    // 有新版本时弹窗提示，用户可查看版本特性并前往下载安装。
    LaunchedEffect(Unit) {
        val app = ctx.applicationContext
        state.updateChecking = true
        val res = withContext(Dispatchers.IO) {
            try { UpdateManager.checkBlocking(app, BuildConfig.VERSION_NAME, force = false) }
            catch (e: Exception) { UpdateManager.CheckResult(false, null, "检查失败：${e.message ?: "网络不可用"}", 0L) }
        }
        state.updateChecking = false
        applyUpdateResult(state, res, promptOnNew = true)
    }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            val ms = 1000 - (System.currentTimeMillis() % 1000)
            delay(if (ms in 50..1000) ms else 500)
        }
    }
    // 打开 App 时刷新全部 6 款桌面组件（纪念日 / 主题 / 显示设置可能已变化）
    LaunchedEffect(Unit) {
        WidgetUpdater.updateAll(ctx)
    }

    val minutesNow = now.hour * 60 + now.minute
    val palette = remember(state.theme, minutesNow) { Palettes.forTheme(state.theme, minutesNow / 60.0) }
    val colors = remember(palette) { paletteToColors(palette) }

    // 时辰提示音：跨入新时辰且开关打开时轻响一声（默认关闭）
    val curSc = ShichenData.indexOf(now.hour)
    var lastSc by remember { mutableStateOf(curSc) }
    LaunchedEffect(curSc) {
        if (curSc != lastSc) {
            lastSc = curSc
            if (state.soundOn) Chime.play(ctx)
        }
    }

    val view = LocalView.current
    val activity = ctx as? Activity
    if (activity != null) {
        androidx.compose.runtime.SideEffect {
            val w = activity.window
            if (w != null) {
                WindowCompat.getInsetsController(w, view).apply {
                    isAppearanceLightStatusBars = colors.light
                    isAppearanceLightNavigationBars = colors.light
                }
            }
        }
    }

    val baseDensity = LocalDensity.current
    val fontScale = fontScaleFor(state.seniorLevel).toFloat()
    CompositionLocalProvider(
        LocalZh provides colors,
        LocalDensity provides Density(baseDensity.density, baseDensity.fontScale * fontScale)
    ) {
        MaterialTheme(
            colorScheme = if (colors.light) lightColorScheme(primary = colors.accent, background = colors.bgMid, surface = colors.panel)
            else darkColorScheme(primary = colors.accent, background = colors.bgMid, surface = colors.panel)
        ) {
            BackHandler(enabled = state.sheet.isNotEmpty() || state.subPage.isNotEmpty() || state.tab != "calendar") {
                when {
                    // 子页优先：从详情抽屉进入节气/节日详情时，返回回到原抽屉状态
                    state.subPage.isNotEmpty() -> state.subPage = ""
                    state.sheet.isNotEmpty() -> state.sheet = ""
                    else -> state.tab = "calendar"
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(0f to colors.bgTop, 0.52f to colors.bgMid, 1f to colors.bgBottom))
            ) {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            state.subPage.isNotEmpty() -> SubPageHost(state, now)
                            state.tab == "calendar" -> CalendarScreen(state, now)
                            state.tab == "shichen" -> ShichenScreen(state, now)
                            state.tab == "holiday" -> HolidayScreen(state, now)
                            else -> MineScreen(state)
                        }
                    }
                    BottomBar(state)
                }
                ToastHost(state)
                if (state.sheet == "detail") DayDetailSheet(state, now)
                if (state.sheet == "shichen") ShichenSheet(state, now)
                if (state.annivDialogOpen) AnnivEditorDialog(state)
                if (state.updateDialogOpen && state.updateInfo != null) UpdateAvailableDialog(state)
            }
        }
    }
}

@Composable
private fun BottomBar(state: AppState) {
    val c = LocalZh.current
    Column(Modifier.fillMaxWidth().background(c.bgBottom.copy(alpha = 0.94f))) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
        Row(Modifier.fillMaxWidth().height(58.dp)) {
            val items = listOf("calendar" to "日历", "shichen" to "时辰", "holiday" to "假日", "mine" to "我的")
            items.forEach { (id, label) ->
                val on = state.tab == id && state.subPage.isEmpty()
                val tint = if (on) c.accent else c.muted
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            state.subPage = ""
                            state.sheet = ""
                            state.tab = id
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                ) {
                    TabIcon(id, tint)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        label,
                        fontSize = 10.5.sp,
                        color = if (on) c.accentB else c.muted,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.ToastHost(state: AppState) {
    val c = LocalZh.current
    val msg = state.toast
    val seq = state.toastSeq
    if (msg.isNotEmpty()) {
        LaunchedEffect(seq) {
            delay(2200)
            if (state.toastSeq == seq) state.toast = ""
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 24.dp, end = 24.dp, bottom = 92.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(c.panel.copy(alpha = 0.97f))
                .then(Modifier)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(msg, color = c.text, fontSize = 12.5.sp, textAlign = TextAlign.Center)
        }
    }
}