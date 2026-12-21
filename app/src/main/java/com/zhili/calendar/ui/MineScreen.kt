@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.zhili.calendar.ui

import android.Manifest
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhili.calendar.BuildConfig
import com.zhili.calendar.core.AnnivWidgetState
import com.zhili.calendar.core.Anniversaries
import com.zhili.calendar.core.Anniversary
import com.zhili.calendar.core.HolidayPack
import com.zhili.calendar.core.Holidays
import com.zhili.calendar.core.Palettes
import com.zhili.calendar.core.SeniorLevel
import com.zhili.calendar.core.Update
import com.zhili.calendar.core.UpdateInfo
import com.zhili.calendar.core.seniorSubtitle
import com.zhili.calendar.data.HolidayUpdater
import com.zhili.calendar.data.UpdateManager
import com.zhili.calendar.remind.DigestScheduler
import com.zhili.calendar.remind.Reminders
import com.zhili.calendar.share.PosterRenderer
import com.zhili.calendar.widget.AnniversaryWidgetProvider
import com.zhili.calendar.widget.DialWidgetProvider
import com.zhili.calendar.widget.MonthWidgetProvider
import com.zhili.calendar.widget.TermWidgetProvider
import com.zhili.calendar.widget.TodayWidgetProvider
import com.zhili.calendar.widget.WeekWidgetProvider
import com.zhili.calendar.widget.WidgetRenderer
import com.zhili.calendar.wallpaper.ShichenWallpaperService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

private fun themeOrbBrush(id: String): Brush {
    return if (id == "auto") {
        Brush.linearGradient(listOf(hexColor("1A2327"), hexColor("D8A86E"), hexColor("401E22"), hexColor("0D1426")))
    } else {
        val p = Palettes.ALL[id] ?: Palettes.ALL.getValue("ink")
        Brush.linearGradient(listOf(hexColor(p.bgMid), hexColor(p.bgBottom), hexColor(p.accent)))
    }
}

@Composable
fun MineScreen(state: AppState) {
    val c = LocalZh.current
    val ctx = LocalContext.current
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            state.applyRemindersOn(true)
            state.say("本地提醒已开启")
        } else {
            state.applyRemindersOn(false)
            state.say("未授予通知权限，提醒无法弹出通知")
        }
    }
    val digestPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            state.applyDigestOn(true)
            DigestScheduler.previewNow(ctx)
            state.say("每日宜忌早报已开启 · 每天 08:00")
        } else {
            state.applyDigestOn(false)
            state.say("未授予通知权限，早报无法弹出通知")
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("我的", fontFamily = Serif, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = c.text)
            Spacer(Modifier.width(8.dp))
            Text("知历 · 安静好用的日历", fontSize = 11.sp, color = c.text2, modifier = Modifier.padding(bottom = 3.dp))
        }

        SectionLabel("外观主题")
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Palettes.USER_THEMES.forEach { id ->
                    val on = state.theme == id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { state.applyTheme(id) }
                            .padding(vertical = 2.dp, horizontal = 4.dp)
                    ) {
                        Box(
                            Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(themeOrbBrush(id))
                                .border(if (on) 2.dp else 1.dp, if (on) c.accent else c.hairline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            val dot = if (id == "auto") hexColor("F4E2B4") else Palettes.ALL[id]?.let { hexColor(it.accent) } ?: c.accent
                            Box(Modifier.size(12.dp).clip(CircleShape).background(dot))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Palettes.THEME_NAMES[id] ?: id,
                            fontSize = 11.sp,
                            color = if (on) c.accentB else c.text2,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("长辈模式", fontSize = 14.sp, color = c.text, fontWeight = FontWeight.Medium)
                    Text(seniorSubtitle(state.seniorLevel), fontSize = 11.sp, color = c.muted, modifier = Modifier.padding(top = 1.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Segmented(
                listOf("标准", "大字", "特大"),
                when (state.seniorLevel) {
                    SeniorLevel.STANDARD -> 0
                    SeniorLevel.LARGE -> 1
                    SeniorLevel.XLARGE -> 2
                },
                Modifier.fillMaxWidth(),
                fillWidth = true
            ) { idx ->
                val level = SeniorLevel.entries[idx]
                state.applySenior(level)
                state.say("已切换为${level.label}字号")
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
            SettingRow("周起始日") {
                Segmented(listOf("周一", "周日"), if (state.weekStart == 1) 0 else 1) {
                    state.applyWeekStart(if (it == 0) 1 else 0)
                }
            }
        }

        SectionLabel("日历显示")
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            SettingRow("显示农历", "日期格第二行显示农历 / 节日") {
                ZhSwitch(state.flags.lunar) { state.applyFlags(state.flags.copy(lunar = it)) }
            }
            SettingRow("显示节气", "在节气当天显示节气名") {
                ZhSwitch(state.flags.term) { state.applyFlags(state.flags.copy(term = it)) }
            }
            SettingRow("显示休 / 班角标", "调休上班与放假日右上角标记") {
                ZhSwitch(state.flags.badge) { state.applyFlags(state.flags.copy(badge = it)) }
            }
        }

        SectionLabel("时辰")
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            SettingRow("表盘显示秒", "关闭后时间只显示到分钟") {
                ZhSwitch(state.flags.seconds) { state.applyFlags(state.flags.copy(seconds = it)) }
            }
            SettingRow("经络养生提示", "关闭后只显示时辰与时间范围") {
                ZhSwitch(state.flags.tips) { state.applyFlags(state.flags.copy(tips = it)) }
            }
            SettingRow("时辰提示音", "跨入新时辰时轻响一声，默认关闭") {
                ZhSwitch(state.soundOn) { state.applySoundOn(it) }
            }
        }

        SectionLabel("提醒与纪念日")
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            SettingRow("本地提醒", "节假日、节气与纪念日提醒") {
                ZhSwitch(state.remindersOn) { v ->
                    if (v) {
                        if (Reminders.canNotify(ctx)) {
                            state.applyRemindersOn(true)
                            state.say("本地提醒已开启")
                        } else {
                            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else {
                        state.applyRemindersOn(false)
                        state.say("本地提醒已关闭")
                    }
                }
            }
            if (state.remindersOn) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
                SettingRow("调休上班提醒", "放假前提醒周末补班") {
                    ZhSwitch(state.remindWork) { state.applyRemindWork(it) }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
                SettingRow("节气提醒", "交节当天提醒") {
                    ZhSwitch(state.remindTerm) { state.applyRemindTerm(it) }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
                SettingRow("纪念日提醒", "生日与纪念日当天提醒") {
                    ZhSwitch(state.remindAnniv) { state.applyRemindAnniv(it) }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
                SettingRow("每日宜忌早报", "每天 08:00 推送今日宜忌（默认关闭）") {
                    ZhSwitch(state.digestOn) { v ->
                        if (v) {
                            if (Reminders.canNotify(ctx)) {
                                state.applyDigestOn(true)
                                DigestScheduler.previewNow(ctx)
                                state.say("每日宜忌早报已开启 · 每天 08:00")
                            } else {
                                digestPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            state.applyDigestOn(false)
                            state.say("已关闭每日宜忌早报")
                        }
                    }
                }
            } else {
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { state.subPage = "anniversary" }.padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("农历生日与纪念日", fontSize = 14.sp, color = c.text, fontWeight = FontWeight.Medium)
                        Text(
                            if (state.anniversaries.isEmpty()) "开启本地提醒后可收到当日提醒" else "已添加 ${state.anniversaries.size} 个",
                            fontSize = 11.sp, color = c.muted, modifier = Modifier.padding(top = 1.dp)
                        )
                    }
                    Text("›", fontSize = 16.sp, color = c.muted)
                }
            }
        }
        if (state.remindersOn) {
            ZhCard(Modifier.fillMaxWidth().padding(top = 8.dp), padding = 4.dp) {
                MoreRow("农历生日与纪念日", "已添加 ${state.anniversaries.size} 个 · 可设为桌面组件") {
                    state.subPage = "anniversary"
                }
            }
        }

        SectionLabel("工具")
        ZhCard(Modifier.fillMaxWidth(), padding = 4.dp) {
            MoreRow("择吉日", "按事项筛选未来 30 / 90 / 180 天吉日") { state.subPage = "auspicious" }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
            MoreRow("日期工具", "公农历互转 · 日期间隔 · 日期推算 · 节气倒数") { state.subPage = "tools" }
        }

        SectionLabel("桌面小组件", "点击卡片发起添加")
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetCard(Modifier.weight(1f), "今日", "2×2", "农历、当前时辰与当令经络养生宜忌") {
                    pinWidget(ctx, TodayWidgetProvider::class.java, state)
                }
                WidgetCard(Modifier.weight(1f), "月历", "4×5", "整月农历、节气与休班标记") {
                    pinWidget(ctx, MonthWidgetProvider::class.java, state)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetCard(Modifier.weight(1f), "时辰", "2×2", "大字时间与当令经络养生") {
                    pinWidget(ctx, DialWidgetProvider::class.java, state)
                }
                WidgetCard(Modifier.weight(1f), "纪念日", "2×2", "倒数 / 正计时 / 今天") {
                    pinWidget(ctx, AnniversaryWidgetProvider::class.java, state)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetCard(Modifier.weight(1f), "周历", "4×2", "一周七天农历、节气与假日倒数") {
                    pinWidget(ctx, WeekWidgetProvider::class.java, state)
                }
                WidgetCard(Modifier.weight(1f), "节气", "4×2", "下一节气倒数与三候") {
                    pinWidget(ctx, TermWidgetProvider::class.java, state)
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.CenterEnd) {
            Text(
                "全部组件与 HyperOS 添加方法 ›",
                fontSize = 11.sp,
                color = c.accentB,
                modifier = Modifier.clickable { state.subPage = "widgets" }
            )
        }

        SectionLabel("更多")
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            MoreRow("桌面小组件", "今日 / 月历 / 时辰 / 纪念日 / 周历 / 节气 6 款组件") { state.subPage = "widgets" }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
            MoreRow("节假日数据", "自动更新 · ${holidayYearsLabel(state.holidayYears.keys)}") { state.subPage = "datapack" }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
            MoreRow("时辰表盘动态壁纸", "十二时辰圆盘随真实时间转动") {
                try {
                    ctx.startActivity(
                        Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                            .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(ctx, ShichenWallpaperService::class.java))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                    try {
                        ctx.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e2: Exception) {
                        state.say("当前系统不支持动态壁纸")
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
            MoreRow(
                "检查更新",
                when {
                    state.updateInfo != null -> "发现新版本 v${state.updateInfo!!.version}"
                    state.updateError.isNotEmpty() -> "上次检查失败 · 点按重试"
                    else -> "当前版本 ${BuildConfig.VERSION_NAME}"
                }
            ) { state.subPage = "update" }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
            MoreRow("隐私与权限", "无广告 · 仅联网更新节假日与检查版本 · 不上传数据") { state.subPage = "privacy" }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
            MoreRow("关于知历", "版本 ${BuildConfig.VERSION_NAME}") { state.subPage = "about" }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun holidayYearsLabel(keys: Collection<Int>): String {
    val ys = keys.sorted()
    return when {
        ys.isEmpty() -> "暂无数据"
        ys.size == 1 -> "${ys[0]} 年"
        else -> "${ys.first()}–${ys.last()} 年（${ys.size} 年）"
    }
}

@Composable
private fun WidgetCard(modifier: Modifier, name: String, size: String, desc: String, onClick: () -> Unit) {
    val c = LocalZh.current
    ZhCard(modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick), padding = 10.dp, radius = 16.dp) {
        Text(name, fontFamily = Serif, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.text)
        Text(size, fontSize = 10.5.sp, color = c.accentB, modifier = Modifier.padding(top = 1.dp))
        Text(desc, fontSize = 9.5.sp, color = c.muted, modifier = Modifier.padding(top = 3.dp), lineHeight = 13.sp)
        Text("＋ 桌面", fontSize = 9.5.sp, color = c.accentB, modifier = Modifier.padding(top = 4.dp))
    }
}

/** 请求桌面固定小组件；HyperOS / MIUI 等桌面不支持或未响应时给出系统路径指引 */
private fun pinWidget(ctx: android.content.Context, provider: Class<*>, state: AppState) {
    val tip = "当前桌面未响应一键添加：请长按桌面空白处（或双指捏合）→ 小部件 → 全部 / 安卓小部件 → 知历 中添加"
    try {
        val mgr = AppWidgetManager.getInstance(ctx)
        if (mgr.isRequestPinAppWidgetSupported) {
            val ok = mgr.requestPinAppWidget(ComponentName(ctx, provider), null, null)
            state.say(if (ok) "请按桌面弹出的提示添加到桌面" else tip)
        } else {
            state.say(tip)
        }
    } catch (e: Exception) {
        state.say(tip)
    }
}

@Composable
private fun MoreRow(title: String, sub: String, onClick: () -> Unit) {
    val c = LocalZh.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = c.text, fontWeight = FontWeight.Medium)
            Text(sub, fontSize = 11.sp, color = c.muted, modifier = Modifier.padding(top = 1.dp))
        }
        Text("›", fontSize = 16.sp, color = c.muted)
    }
}

@Composable
fun SubPageHost(state: AppState, now: LocalDateTime) {
    val c = LocalZh.current
    val title = when (state.subPage) {
        "anniversary" -> "农历生日与纪念日"
        "widgets" -> "桌面小组件"
        "update" -> "检查更新"
        "datapack" -> "节假日数据"
        "privacy" -> "隐私与权限"
        "about" -> "关于知历"
        "auspicious" -> "择吉日"
        "tools" -> "日期工具"
        "term" -> "节气详情"
        "festival" -> "节日详情"
        "knowledge" -> "时辰养生知识库"
        else -> ""
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.clip(RoundedCornerShape(50)).clickable { state.subPage = "" }.padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text("‹ 返回", fontSize = 14.sp, color = c.accentB, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.weight(1f))
            Text(title, fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.text)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(52.dp))
        }
        when (state.subPage) {
            "anniversary" -> AnniversaryPage(state, now)
            "widgets" -> WidgetsPage(state)
            "update" -> UpdatePage(state)
            "datapack" -> DataPackPage(state)
            "privacy" -> PrivacyPage()
            "about" -> AboutPage()
            "auspicious" -> AuspiciousScreen(state)
            "tools" -> DateToolsScreen(state)
            "term" -> TermDetailScreen(state)
            "festival" -> FestivalDetailScreen(state)
            "knowledge" -> KnowledgeScreen(state)
        }
    }
}

@Composable
private fun AnniversaryPage(state: AppState, now: LocalDateTime) {
    val c = LocalZh.current
    val ctx = LocalContext.current
    val today = now.toLocalDate()
    val density = ctx.resources.displayMetrics.density
    val preview = remember(state.anniversaries, state.prefs.pinnedAnnivId, now) {
        WidgetRenderer.renderAnniversary(ctx, state.prefs, 150, 150, density, now)
    }
    val pinned = state.anniversaries.firstOrNull { it.id == state.prefs.pinnedAnnivId }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(4.dp))
        // 顶部 2×2 桌面组件预览（与桌面组件同一渲染管线）
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp, borderColor = c.accentLine) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("桌面组件预览 · 2×2", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.text)
                    Text("同一时间只展示 1 个纪念日", fontSize = 10.sp, color = c.muted, modifier = Modifier.padding(top = 2.dp))
                }
                Pill(pinned?.title ?: "未选择", c.accent, filled = true)
            }
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                Image(preview.asImageBitmap(), contentDescription = "纪念日组件预览", modifier = Modifier.size(168.dp))
            }
            Text(
                "倒数：距离下一次还有 N 天 · 正计时：单次纪念日已过去 N 天 · 今天：就是今天",
                fontSize = 10.sp, color = c.muted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                lineHeight = 15.sp
            )
        }

        SectionLabel("我的纪念日", "已添加 ${state.anniversaries.size} 个")
        if (state.anniversaries.isEmpty()) {
            ZhCard(Modifier.fillMaxWidth(), padding = 18.dp) {
                Text("还没有农历生日或纪念日", fontFamily = Serif, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                Spacer(Modifier.height(6.dp))
                Text(
                    "添加后会在组件中显示倒数 / 正计时；开启本地提醒后，当天 09:00 会收到通知。支持农历（含闰月）与公历每年重复；农历三十在小月自动顺延到廿九，闰月生日在无该闰月的年份按平月同日。",
                    fontSize = 12.5.sp, color = c.text2, lineHeight = 20.sp
                )
            }
        } else {
            state.anniversaries.forEach { a ->
                val st = Anniversaries.stateFor(a, today)
                val statusText = when (st.mode) {
                    AnnivWidgetState.Mode.TODAY -> "就是今天"
                    AnnivWidgetState.Mode.COUNTDOWN -> "还有 ${st.days} 天"
                    AnnivWidgetState.Mode.ELAPSED -> "已 ${st.days} 天"
                    AnnivWidgetState.Mode.EMPTY -> ""
                }
                val on = state.prefs.pinnedAnnivId == a.id
                val kindText = if (a.kind == "lunar") "农历" + (if (a.leap) "闰月" else "") else "公历"
                ZhCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { state.openAnnivEditor(a) }, padding = 13.dp, radius = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(a.title, fontFamily = Serif, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                                Pill(kindText, c.accent)
                                if (statusText.isNotEmpty()) {
                                    Pill(statusText, if (st.mode == AnnivWidgetState.Mode.TODAY) c.accent else c.accent2)
                                }
                                if (a.remind) {
                                    Pill("提醒", c.accent2)
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "${if (a.kind == "lunar") "农历" else "公历"}每年 ${a.month} 月 ${a.day} 日 · ${st.dateLabel}",
                                fontSize = 11.sp, color = c.text2
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Pill(
                            if (on) "桌面展示中" else "设为桌面",
                            if (on) c.accent else c.muted,
                            filled = on,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    state.pinAnniversary(a.id)
                                    state.say("已设为纪念日组件内容：${a.title}")
                                }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        ZhButton("＋ 添加纪念日", Modifier.fillMaxWidth()) { state.openAnnivEditor(null) }

        Spacer(Modifier.height(12.dp))
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            Text("桌面展示规则", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.text)
            WidgetStep("在纪念日编辑弹窗中开启「设为桌面组件」，即可指定该纪念日显示在 2×2 组件上。")
            WidgetStep("若没有指定，组件自动展示最近一个即将到来的纪念日；没有任何纪念日时显示「点击添加」空态。")
            WidgetStep("组件每 30 分钟自动刷新；修改或删除纪念日后立即刷新。")
        }
        Spacer(Modifier.height(8.dp))
        Text("农历纪念日按农历月日匹配每年对应公历日期；传统历法换算均在本地完成。", fontSize = 10.5.sp, color = c.muted, lineHeight = 16.sp)
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun ZhInput(value: String, placeholder: String, modifier: Modifier = Modifier, number: Boolean = false, onChange: (String) -> Unit) {
    val c = LocalZh.current
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        singleLine = true,
        textStyle = TextStyle(color = c.text, fontSize = 14.sp, fontFamily = Sans),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.text.copy(alpha = 0.05f))
                    .border(1.dp, c.hairline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                if (value.isEmpty()) Text(placeholder, color = c.muted, fontSize = 13.sp)
                inner()
            }
        }
    )
}

@Composable
fun AnnivEditorDialog(state: AppState) {
    val c = LocalZh.current
    val editing = state.editingAnniv
    var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
    var lunar by remember(editing) { mutableStateOf(editing?.kind == "lunar") }
    var monthText by remember(editing) { mutableStateOf((editing?.month ?: 1).toString()) }
    var dayText by remember(editing) { mutableStateOf((editing?.day ?: 1).toString()) }
    var leap by remember(editing) { mutableStateOf(editing?.leap ?: false) }
    var remind by remember(editing) { mutableStateOf(editing?.remind ?: true) }
    var onWidget by remember(editing) { mutableStateOf(editing?.onWidget ?: false) }
    var error by remember(editing) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { state.annivDialogOpen = false },
        containerColor = c.bgMid,
        titleContentColor = c.text,
        textContentColor = c.text,
        title = { Text(if (editing == null) "添加纪念日" else "编辑纪念日", fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Segmented(listOf("公历", "农历"), if (lunar) 1 else 0, fillWidth = true) { lunar = it == 1 }
                Spacer(Modifier.height(10.dp))
                ZhInput(title, "名称，如：母亲生日 / 结婚纪念日") { title = it }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth()) {
                    ZhInput(monthText, "月", Modifier.weight(1f), number = true) { monthText = it.filter { ch -> ch.isDigit() }.take(2) }
                    Spacer(Modifier.width(8.dp))
                    ZhInput(dayText, "日", Modifier.weight(1f), number = true) { dayText = it.filter { ch -> ch.isDigit() }.take(2) }
                }
                Spacer(Modifier.height(4.dp))
                Text(if (lunar) "农历月份 / 日期（1–30，三十在小月自动顺延）" else "公历月份 / 日期（2 月 29 日在平年按 2 月 28 日）", fontSize = 10.5.sp, color = c.muted)
                SettingRow("闰月", if (lunar) "勾选后仅在当年存在该闰月时按闰月计算" else "公历纪念日不适用", ) {
                    ZhSwitch(leap && lunar, enabled = lunar) { leap = it }
                }
                SettingRow("当天提醒", "开启本地提醒后 09:00 通知") {
                    ZhSwitch(remind) { remind = it }
                }
                SettingRow("设为桌面组件", "开启后该纪念日显示在 2×2 桌面组件上") {
                    ZhSwitch(onWidget) { onWidget = it }
                }
                if (error.isNotEmpty()) {
                    Text(error, color = c.holiday, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
                if (editing != null) {
                    Spacer(Modifier.height(8.dp))
                    ZhButton("删除这个纪念日", Modifier.fillMaxWidth(), filled = false) {
                        state.saveAnniv(state.anniversaries.filter { it.id != editing.id })
                        state.annivDialogOpen = false
                        state.say("已删除「${editing.title}」")
                    }
                }
            }
        },
        confirmButton = {
            ZhButton("保存") {
                val t = title.trim()
                val m = monthText.toIntOrNull() ?: 0
                val d = dayText.toIntOrNull() ?: 0
                val maxDay = if (lunar) 30 else 31
                when {
                    t.isEmpty() -> error = "请填写名称"
                    m !in 1..12 -> error = "月份需在 1–12 之间"
                    d !in 1..maxDay -> error = if (lunar) "农历日期需在 1–30 之间" else "日期需在 1–31 之间"
                    else -> {
                        val item = Anniversary(
                            id = editing?.id ?: UUID.randomUUID().toString(),
                            title = t, kind = if (lunar) "lunar" else "solar", month = m, day = d,
                            year = editing?.year, leap = lunar && leap, remind = remind,
                            onWidget = onWidget
                        )
                        val list = if (editing == null) state.anniversaries + item else state.anniversaries.map { if (it.id == editing.id) item else it }
                        state.saveAnniv(list)
                        if (onWidget) {
                            state.pinAnniversary(item.id)
                        } else if (editing != null && state.prefs.pinnedAnnivId == editing.id) {
                            state.prefs.pinnedAnnivId = ""
                        }
                        state.annivDialogOpen = false
                        state.say("已保存「$t」")
                    }
                }
            }
        },
        dismissButton = {
            ZhButton("取消", filled = false) { state.annivDialogOpen = false }
        }
    )
}

@Composable
private fun DataPackPage(state: AppState) {
    val c = LocalZh.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    try {
                        val stream = ctx.contentResolver.openInputStream(uri)
                        if (stream == null) {
                            "err:无法读取所选文件"
                        } else {
                            val text = stream.use { it.readBytes().toString(Charsets.UTF_8) }
                            val pack = Holidays.parsePack(text)
                            state.prefs.saveCustomPack(Holidays.packToJson(pack))
                            "ok:${pack.years.keys.sorted().joinToString("、")}（版本 ${pack.version}）"
                        }
                    } catch (e: IllegalArgumentException) {
                        "err:${e.message ?: "数据包内容无效"}"
                    } catch (e: Exception) {
                        "err:读取失败：${e.message ?: "未知错误"}"
                    }
                }
                if (res.startsWith("ok:")) {
                    state.reloadHolidayYears()
                    state.say("已导入 ${res.removePrefix("ok:")}")
                } else {
                    state.say(res.removePrefix("err:"))
                }
            }
        }
    }

    val custom = remember(state.holidayYears) { state.prefs.customPack() }
    val auto = remember(state.holidayYears) { state.prefs.autoPack() }
    val years = state.holidayYears.keys.sorted()
    val nowYear = LocalDateTime.now().year
    val syncFmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm") }
    val lastSyncText = if (state.holidaySyncAt > 0) {
        LocalDateTime.ofInstant(Instant.ofEpochMilli(state.holidaySyncAt), ZoneId.systemDefault()).format(syncFmt)
    } else "尚未完成首次更新"

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(4.dp))
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp, borderColor = c.accentLine) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("节假日自动更新", fontSize = 11.sp, color = c.muted)
                    Spacer(Modifier.height(3.dp))
                    Text("已开启 · 自动同步", fontFamily = Serif, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                }
                Pill("自动", c.accent, filled = true, fontSize = 9.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "应用启动时以及后台每 12 小时自动检查 ${nowYear}、${nowYear + 1} 年的放假安排；新一年安排发布后会自动写入本地，并刷新日历、假日页、提醒与小组件，不需要手动操作。",
                fontSize = 11.5.sp, color = c.text2, lineHeight = 18.sp
            )
            Spacer(Modifier.height(6.dp))
            Text("上次成功更新：$lastSyncText", fontSize = 11.sp, color = c.muted)
            if (state.holidaySyncing) {
                Text("正在检查更新…", fontSize = 11.5.sp, color = c.accentB, modifier = Modifier.padding(top = 2.dp))
            } else if (state.holidaySyncMsg.isNotBlank()) {
                Text(
                    "状态：${state.holidaySyncMsg}",
                    fontSize = 11.5.sp,
                    color = if (state.holidaySyncStatus == "fail") c.workday else c.accentB,
                    modifier = Modifier.padding(top = 2.dp), lineHeight = 17.sp
                )
            }
            if (auto != null) {
                Text("自动更新数据：${auto.years.keys.sorted().joinToString("、")} 年", fontSize = 11.sp, color = c.text2, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        ZhButton(if (state.holidaySyncing) "正在检查更新…" else "立即检查更新", Modifier.fillMaxWidth()) {
            if (!state.holidaySyncing) {
                state.holidaySyncing = true
                scope.launch {
                    val res = withContext(Dispatchers.IO) {
                        try {
                            HolidayUpdater.syncBlocking(ctx.applicationContext, force = true)
                        } catch (e: Exception) {
                            HolidayUpdater.SyncResult(false, false, "更新失败：${e.message ?: "未知错误"}", emptyList(), emptyList())
                        }
                    }
                    state.holidaySyncing = false
                    if (res.changed) state.reloadHolidayYears() else state.refreshHolidaySync()
                    state.say(res.message)
                }
            }
        }
        Text("通常无需点击：应用会在启动时与后台自动完成检查。", fontSize = 10.5.sp, color = c.muted, modifier = Modifier.padding(start = 4.dp, top = 6.dp), lineHeight = 16.sp)

        Spacer(Modifier.height(14.dp))
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            Text("当前生效数据", fontSize = 11.sp, color = c.muted)
            Spacer(Modifier.height(4.dp))
            years.forEach { y ->
                val hy = state.holidayYears[y] ?: return@forEach
                val src = when {
                    custom?.years?.containsKey(y) == true -> "手动"
                    auto?.years?.containsKey(y) == true -> "自动更新"
                    else -> "内置"
                }
                val meta = if (hy.pub.isNotBlank()) "${hy.doc} · ${hy.pub} 发布" else hy.doc
                Text("$y 年 · ${hy.items.size} 个假期 · $src（$meta）", fontSize = 11.5.sp, color = c.text2, modifier = Modifier.padding(top = 2.dp), lineHeight = 17.sp)
            }
            if (custom != null) {
                Spacer(Modifier.height(6.dp))
                Text("手动导入数据包：版本 ${custom.version}，覆盖年份 ${custom.years.keys.sorted().joinToString("、")}（优先于内置与自动更新数据）", fontSize = 11.sp, color = c.accentB, lineHeight = 17.sp)
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("手动导入 / 导出（备用，一般无需使用）", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
        Spacer(Modifier.height(8.dp))
        ZhButton("导入数据文件（JSON）", Modifier.fillMaxWidth()) {
            openDoc.launch(arrayOf("*/*"))
        }
        Spacer(Modifier.height(8.dp))
        ZhButton("导出手动数据文件（JSON）", Modifier.fillMaxWidth(), filled = false) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val pack = HolidayPack(state.prefs.packVersion(), state.holidayYears.toSortedMap())
                        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                        val f = File(dir, "zhili-holidays.json")
                        f.writeText(Holidays.packToJson(pack), Charsets.UTF_8)
                        PosterRenderer.shareFile(ctx, f, "application/json", "导出知历节假日数据")
                        true
                    } catch (e: Exception) {
                        false
                    }
                }
                state.say(if (ok) "已生成数据包文件" else "导出失败")
            }
        }
        if (custom != null) {
            Spacer(Modifier.height(8.dp))
            ZhButton("移除手动导入的数据包", Modifier.fillMaxWidth(), filled = false) {
                state.prefs.clearCustomPack()
                state.reloadHolidayYears()
                state.say("已移除手动导入的数据包")
            }
        }
        Spacer(Modifier.height(14.dp))
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            Text("数据文件格式（schema 1）", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
            Spacer(Modifier.height(6.dp))
            Text(
                "{\n  \"schema\": 1,\n  \"version\": \"2028.01\",\n  \"years\": {\n    \"2028\": {\n      \"doc\": \"国办发明电〔2027〕X号\",\n      \"pub\": \"2027-11-XX\",\n      \"items\": [\n        { \"name\": \"元旦\", \"start\": \"2028-01-01\", \"end\": \"2028-01-03\", \"work\": [] }\n      ]\n    }\n  }\n}",
                fontSize = 10.5.sp, color = c.text2, fontFamily = FontFamily.Monospace, lineHeight = 15.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "说明：start / end 为放假起止日期（YYYY-MM-DD），work 为调休上班日期数组，天数由程序自动计算。导入时会校验 JSON 结构、年份范围、日期合法性与起止先后，任何一项不合法都会拒绝并提示原因。数据包只读取你通过系统文件选择器选中的那一个文件，不申请存储权限。",
                fontSize = 10.5.sp, color = c.muted, lineHeight = 16.sp
            )
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun InfoBlock(title: String, body: String) {
    val c = LocalZh.current
    ZhCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), padding = 14.dp) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.text)
        Spacer(Modifier.height(5.dp))
        Text(body, fontSize = 12.sp, color = c.text2, lineHeight = 19.sp)
    }
}

@Composable
private fun PrivacyPage() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(4.dp))
        InfoBlock(
            "无广告 · 无统计 SDK · 不上传个人数据",
            "知历不集成广告、资讯流、统计或推送 SDK，应用内没有账号、会员内购与云同步。应用仅通过 HTTPS 下载公开的法定节假日安排 JSON、检查 GitHub Release 版本信息与下载新版本安装包，不会读取、上传或共享你的个人信息、纪念日与使用记录。"
        )
        InfoBlock(
            "声明的权限（四项）",
            "· INTERNET：用于自动下载公开的法定节假日安排、检查版本更新与下载新版本安装包，不访问其他无关网络地址，不上传任何数据。\n· REQUEST_INSTALL_PACKAGES：仅在你点击「下载并安装」新版本时，调起系统安装器安装更新包；需要你手动允许「安装未知应用」。\n· POST_NOTIFICATIONS（Android 13+）：仅用于「本地提醒」弹通知，开启提醒开关时才会向你申请。\n· RECEIVE_BOOT_COMPLETED：开机后重新安排已开启的本地提醒。\n\n不申请：定位、通讯录、存储、相机、麦克风、日历读写等任何其他权限。"
        )
        InfoBlock(
            "无需额外权限的系统能力",
            "· 导入 / 导出数据包：使用系统文件选择器（SAF），只接触你选中的那一个文件。\n· 分享日签与数据包：通过 FileProvider 临时授权给接收应用。\n· 桌面小组件、动态壁纸：均为系统本地组件，本身不访问网络。"
        )
        InfoBlock(
            "数据保存在哪里",
            "所有设置、纪念日、手动导入的数据包与自动更新的节假日数据仅保存在本机应用私有目录（SharedPreferences）。卸载应用即全部清除，不会同步到任何服务器。"
        )
        InfoBlock(
            "第三方组件与数据来源",
            "lunar-java 1.7.9（6tail，MIT 许可）：纯本地农历 / 节气 / 干支 / 黄历计算库，不包含网络与广告代码。\n法定节假日数据：holiday-cn（MIT 许可，依据国务院办公厅公开通知整理）。"
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun UpdatePage(state: AppState) {
    val c = LocalZh.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val info: UpdateInfo? = state.updateInfo

    fun runCheck(force: Boolean) {
        if (state.updateChecking) return
        state.updateChecking = true
        state.updateError = ""
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                try {
                    UpdateManager.checkBlocking(ctx.applicationContext, BuildConfig.VERSION_NAME, force)
                } catch (e: Exception) {
                    UpdateManager.CheckResult(false, null, "检查失败：${e.message ?: "网络不可用"}", 0L)
                }
            }
            state.updateChecking = false
            applyUpdateResult(state, res, promptOnNew = false)
            if (res.ok) state.say(if (res.info != null) "发现新版本 ${res.info.version}" else "已是最新版本")
            else state.say("检查更新失败，请检查网络后重试")
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(4.dp))
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("知历", fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.text)
                    Text("当前版本 ${BuildConfig.VERSION_NAME}", fontSize = 12.sp, color = c.text2, modifier = Modifier.padding(top = 2.dp))
                    Text(
                        if (state.updateCheckedAt > 0) "上次检查：${formatUpdateTime(state.updateCheckedAt)}" else "尚未检查过更新",
                        fontSize = 10.5.sp, color = c.muted, modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                ZhButton(if (state.updateChecking) "检查中…" else "检查更新", enabled = !state.updateChecking) { runCheck(true) }
            }
        }

        if (info != null) {
            Spacer(Modifier.height(6.dp))
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Text("发现新版本 v${info.version}", fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.accentB)
                if (info.title.isNotBlank() && info.title != "v${info.version}") {
                    Text(info.title, fontSize = 11.sp, color = c.muted, modifier = Modifier.padding(top = 2.dp))
                }
                if (info.apkSize > 0) {
                    Text("安装包大小：${Update.formatSize(info.apkSize)}", fontSize = 11.sp, color = c.text2, modifier = Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text("版本特性", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                Spacer(Modifier.height(4.dp))
                val notes = Update.cleanNotes(info.notes)
                Text(
                    if (notes.isNotBlank()) notes else "该版本没有填写更新说明，可前往 GitHub 发布页查看。",
                    fontSize = 12.5.sp, color = c.text2, lineHeight = 20.sp
                )

                Spacer(Modifier.height(12.dp))
                if (state.updateDownloading) {
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(c.hairline)) {
                        Box(Modifier.fillMaxWidth(state.updateProgress.coerceIn(0f, 1f)).height(6.dp).background(c.accent))
                    }
                    Text("正在下载… ${(state.updateProgress * 100).toInt()}%", fontSize = 11.sp, color = c.muted, modifier = Modifier.padding(top = 6.dp))
                } else {
                    ZhButton("下载并安装", Modifier.fillMaxWidth()) {
                        state.updateDownloading = true
                        state.updateProgress = 0f
                        state.updateError = ""
                        scope.launch {
                            val handler = Handler(Looper.getMainLooper())
                            val result = withContext(Dispatchers.IO) {
                                try {
                                    Result.success(UpdateManager.downloadApk(ctx.applicationContext, info) { p ->
                                        handler.post { state.updateProgress = p }
                                    })
                                } catch (e: Exception) {
                                    Result.failure(e)
                                }
                            }
                            state.updateDownloading = false
                            val file = result.getOrNull()
                            if (file == null) {
                                val msg = result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() } ?: "未知错误"
                                state.updateError = "下载失败：$msg"
                                val networkLike = listOf("host", "connect", "timeout", "timed out", "network", "ssl", "http 5")
                                    .any { msg.contains(it, ignoreCase = true) }
                                state.say(if (networkLike) "下载失败，请检查网络后重试" else "下载失败：$msg")
                            } else {
                                state.updateProgress = 1f
                                state.updateError = ""
                                if (!UpdateManager.canInstall(ctx)) {
                                    UpdateManager.openInstallPermission(ctx)
                                    state.updateError = "需要开启「安装未知应用」权限：授权后返回，再次点击「下载并安装」即可继续安装（无需重新下载）。"
                                    state.say("请允许「知历」安装未知应用，返回后再次点击下载并安装")
                                } else if (UpdateManager.installApk(ctx, file)) {
                                    state.say("已调起系统安装器")
                                } else {
                                    state.updateError = "无法调起系统安装器，请稍后重试或前往 GitHub 发布页手动下载安装。"
                                    state.say("无法调起系统安装器")
                                }
                            }
                        }
                    }
                }
                if (state.updateError.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        state.updateError,
                        fontSize = 11.5.sp,
                        color = if (state.updateError.startsWith("需要开启")) c.accentB else c.holiday,
                        lineHeight = 17.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "查看 GitHub 发布页 ›",
                    fontSize = 11.5.sp, color = c.accentB,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            try {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } catch (e: Exception) {
                                state.say("无法打开浏览器")
                            }
                        }
                        .padding(vertical = 4.dp)
                )
            }
        } else if (state.updateError.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Text("检查更新失败", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                Text(state.updateError, fontSize = 12.sp, color = c.text2, modifier = Modifier.padding(top = 4.dp), lineHeight = 18.sp)
                Text("请确认网络连接后点击右上角「检查更新」重试。", fontSize = 11.sp, color = c.muted, modifier = Modifier.padding(top = 4.dp), lineHeight = 17.sp)
            }
        } else if (!state.updateChecking) {
            Spacer(Modifier.height(6.dp))
            ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Text("已是最新版本", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                Text("当前版本 ${BuildConfig.VERSION_NAME} 已是最新，有新版本时会在这里提示。", fontSize = 11.5.sp, color = c.text2, modifier = Modifier.padding(top = 4.dp), lineHeight = 18.sp)
            }
        }

        InfoBlock(
            "关于版本更新",
            "知历通过 GitHub Release 发布完整安装包（非静默热更新）：应用启动时会在后台检查一次最新版本，发现更新且 12 小时内未提示过同版本时会弹窗提醒；也可随时在本页手动检查。\n\n点击「下载并安装」后，安装包会从 GitHub Release 通过 HTTPS 下载到应用私有目录，校验大小 / 摘要 / 文件头后交由系统安装器安装，需要你确认并为知历开启「安装未知应用」权限。更新不会清除你的设置、纪念日等本地数据。"
        )
        Spacer(Modifier.height(14.dp))
    }
}

private fun formatUpdateTime(ms: Long): String {
    return try {
        val ldt = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault())
        "${ldt.monthValue}月${ldt.dayOfMonth}日 ${String.format("%02d:%02d", ldt.hour, ldt.minute)}"
    } catch (e: Exception) {
        ""
    }
}

@Composable
private fun WidgetsPage(state: AppState) {
    val c = LocalZh.current
    val ctx = LocalContext.current
    val pinnedName = state.anniversaries.firstOrNull { it.id == state.prefs.pinnedAnnivId }?.title ?: "未选择"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(4.dp))
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            Text(
                "6 款小组件均可直接添加到桌面，跟随应用主题与显示设置；数据全部本地生成，无需联网。",
                fontSize = 12.sp, color = c.text2, lineHeight = 19.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetCard(Modifier.weight(1f), "今日", "2×2", "农历日期、当前时辰与当令经络养生宜忌") {
                    pinWidget(ctx, TodayWidgetProvider::class.java, state)
                }
                WidgetCard(Modifier.weight(1f), "月历", "4×5", "整月日历，标注农历、节气与休班") {
                    pinWidget(ctx, MonthWidgetProvider::class.java, state)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetCard(Modifier.weight(1f), "时辰", "2×2", "原生大字时间，实时走时，配当令经络宜忌") {
                    pinWidget(ctx, DialWidgetProvider::class.java, state)
                }
                WidgetCard(Modifier.weight(1f), "纪念日", "2×2", "倒数 / 正计时 / 今天三种状态，点按直达纪念日") {
                    pinWidget(ctx, AnniversaryWidgetProvider::class.java, state)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetCard(Modifier.weight(1f), "周历", "4×2", "一周七天，今天高亮，底部显示下一假期倒数") {
                    pinWidget(ctx, WeekWidgetProvider::class.java, state)
                }
                WidgetCard(Modifier.weight(1f), "节气", "4×2", "下一节气与倒计时，底部展示三候") {
                    pinWidget(ctx, TermWidgetProvider::class.java, state)
                }
            }
        }

        SectionLabel("纪念日组件内容")
        ZhCard(
            Modifier.fillMaxWidth().clickable { state.subPage = "anniversary" },
            padding = 14.dp
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("当前展示：$pinnedName", fontSize = 12.sp, color = c.text, fontWeight = FontWeight.Medium)
                    Text(
                        "可在纪念日子页切换，或设为正计时 / 今天状态",
                        fontSize = 10.sp, color = c.muted, modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Text("›", fontSize = 16.sp, color = c.muted)
            }
        }

        SectionLabel("HyperOS / 小米手机添加方法")
        ZhCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            WidgetStep("在桌面空白处双指捏合，或长按桌面空白处")
            WidgetStep("点击底部「添加小部件」→ 搜索或找到「知历」")
            WidgetStep("选择尺寸后拖到桌面；若列表没有，先在「我的 → 桌面小组件」点一次对应卡片")
            WidgetStep("部分 HyperOS 版本需在桌面设置中开启「小部件推荐」")
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "小组件每 30 分钟自动刷新，跨天或修改纪念日/主题后打开知历会立即刷新。",
            fontSize = 10.5.sp, color = c.muted, lineHeight = 16.sp
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun WidgetStep(text: String) {
    val c = LocalZh.current
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Text("·", fontSize = 13.sp, color = c.accent, modifier = Modifier.padding(end = 6.dp))
        Text(text, fontSize = 11.5.sp, color = c.text2, lineHeight = 18.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AboutPage() {
    val c = LocalZh.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(4.dp))
        ZhCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), padding = 18.dp) {
            Text("知历", fontFamily = Serif, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = c.text)
            Text("安卓无广告万年历 · 版本 ${BuildConfig.VERSION_NAME}", fontSize = 12.sp, color = c.text2, modifier = Modifier.padding(top = 3.dp))
            Spacer(Modifier.height(8.dp))
            Text("安静、无广告的日历：万年历黄历、中国法定节假日与调休（自动更新）、十二时辰知识。", fontSize = 12.5.sp, color = c.text2, lineHeight = 20.sp)
        }
        InfoBlock(
            "功能一览",
            "V1.0：月 / 周视图、农历节气节日、休班角标、日期详情（宜忌、值神、建星、冲煞、星宿、胎神、纳音、彭祖百忌、节气交节时刻）、假日页（倒计时、2026/2027 安排、24 节气）、时辰页（12 等分圆盘、当前高亮与进度弧、下一时辰倒计时、十二时辰知识卡）、五套主题（自动 / 墨夜 / 青瓷 / 朱砂 / 素笺）、长辈模式。\n\nV1.1：三款桌面小组件（今日 2×2、月历 4×5、时辰 2×2）、本地提醒（调休上班 / 节气 / 纪念日）、日签长图分享、周起始日切换、显示开关（农历 / 节气 / 角标 / 秒 / 养生提示）。\n\nV1.2：时辰表盘动态壁纸、节假日数据包导入更新、农历生日与纪念日、时辰提示音（默认关闭）。\n\nV1.3：法定节假日自动更新（启动时与后台自动检查，新一年安排发布后自动生效，无需手动导入）。\n\nV1.3.1：桌面小组件新增预览图，并在「我的 → 桌面小组件」提供一键添加到桌面与 HyperOS / MIUI 入口指引。\n\nV1.4：版本更新检测（启动时静默检查 GitHub Release 并弹窗提示），「我的 → 检查更新」可查看新版本特性、下载并安装新版本 APK（非静默热更新）。\n\nV1.5：2×2 时辰小组件精简为实时大字时间、当前时辰与当令经络、当令养生宜忌；移除无法独立闭环的日程入口，日期详情底部仅保留日签分享；万年历黄历新增吉神宜趋、凶煞宜忌、诸神方位、日九星、日禄、旬空、月相与物候。\n\nV1.5.1：桌面小组件宜忌改为当前时辰当令经络的养生建议（如午时心经当令「宜小憩养心、忌剧烈运动」）；修复 APK 文件头校验错误导致下载完成后误报失败、无法调起系统安装器的问题，完善下载失败原因提示与安装 URI 授权传递。\n\nV1.6：宜忌词条白话释义与十二时辰吉凶；新增择吉日、日期工具（公农历互转 / 日期间隔 / 日期推算 / 节气倒数）；24 节气与 11 个传统节日内容扩展、十二时辰养生知识库、每日宜忌早报（默认关闭）；长辈模式升级标准 / 大字 / 特大三档；新增纪念日 2×2、周历 4×2、节气 4×2 三款桌面组件。\n\nV1.6.1：宜忌释义改为通栏整卡宽展开，修复长释义被裁切遮挡；十二时辰吉凶格仅显示时辰与吉凶，详解保留时间段；择吉日列表卡不再展示宜忌、修复遮挡；全应用卡片与胶囊组防遮挡排查，分段控件区分紧凑与通栏等宽。"
        )
        InfoBlock(
            "数据来源",
            "· 放假安排：内置 2026 年 国办发明电〔2025〕7 号（2025-11-04 发布）、2027 年 国办发明电〔2026〕10 号（2026-11-05 发布）；后续年份由应用自动联网更新（数据源 holiday-cn，依据国务院办公厅公开通知整理）。\n· 农历、节气、干支、宜忌：本地计算，节气时刻为北京时间（UTC+8）。\n· 十二时辰经络与养生提示：传统中医养生文化展示。"
        )
        InfoBlock(
            "免责声明",
            "黄历宜忌、值神、胎神、彭祖百忌等属传统民俗文化展示；十二时辰养生内容属传统中医养生文化展示，均不构成医疗、择日或其他专业建议。身体不适请及时就医。"
        )
        Spacer(Modifier.height(14.dp))
    }
}