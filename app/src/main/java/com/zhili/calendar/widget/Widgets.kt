package com.zhili.calendar.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.zhili.calendar.MainActivity
import com.zhili.calendar.R
import com.zhili.calendar.core.Palettes
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.gfx.Gfx
import java.time.LocalDateTime
import kotlin.math.max

/** 小组件基类：读取选项尺寸 → 本地 Canvas 渲染位图 → RemoteViews 更新。 */
abstract class BaseWidgetProvider : AppWidgetProvider() {
    abstract val clickTab: String
    /** 点击后直达的子页标识；空串表示仅 Tab（如纪念日组件传 "anniversary"） */
    open val clickSub: String get() = ""
    open val layoutRes: Int get() = R.layout.widget_frame
    abstract fun render(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap

    /** 实际下发到桌面的位图渲染入口；时辰组件会关闭位图中的静态时间，改由原生 TextClock 实时走时 */
    open fun renderForWidget(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap =
        render(ctx, prefs, wDp, hDp, density)

    /** 额外绑定动态视图（字号、颜色、位置等） */
    open fun bindExtra(context: Context, prefs: AppPrefs, views: RemoteViews, wDp: Int, hDp: Int, baseDensity: Float) {}

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = AppPrefs(context)
        val baseDensity = context.resources.displayMetrics.density
        for (id in appWidgetIds) {
            try {
                val opts = appWidgetManager.getAppWidgetOptions(id)
                val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                val maxW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
                val maxH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
                // 竖屏：宽取 minWidth、高取 maxHeight；缺失时回退到上限/下限
                val wDp = (if (minW > 0) minW else if (maxW > 0) maxW else 140).coerceIn(70, 640)
                val hDp = (if (maxH > 0) maxH else if (minH > 0) minH else 140).coerceIn(70, 800)
                // 限制最大位图边长，避免 RemoteViews 跨进程传输超出 Binder 大小
                val scale = minOf(baseDensity, 440f / max(wDp, hDp))
                val views = RemoteViews(context.packageName, layoutRes)
                views.setImageViewBitmap(R.id.widget_image, renderForWidget(context, prefs, wDp, hDp, scale))
                views.setOnClickPendingIntent(R.id.widget_image, MainActivity.launchIntent(context, clickTab, clickSub))
                bindExtra(context, prefs, views, wDp, hDp, baseDensity)
                appWidgetManager.updateAppWidget(id, views)
            } catch (e: Exception) {
                // 单个实例失败不影响其它小组件
            }
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
    }
}

class TodayWidgetProvider : BaseWidgetProvider() {
    override val clickTab: String = "calendar"
    override fun render(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap =
        WidgetRenderer.renderToday(ctx, prefs, wDp, hDp, density)
}

class MonthWidgetProvider : BaseWidgetProvider() {
    override val clickTab: String = "calendar"
    override fun render(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap =
        WidgetRenderer.renderMonth(ctx, prefs, wDp, hDp, density)
}

class DialWidgetProvider : BaseWidgetProvider() {
    override val clickTab: String = "shichen"
    override val layoutRes: Int get() = R.layout.widget_shichen_live

    override fun render(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap =
        WidgetRenderer.renderDial(ctx, prefs, wDp, hDp, density)

    override fun renderForWidget(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap =
        WidgetRenderer.renderDial(ctx, prefs, wDp, hDp, density, drawTime = false)

    override fun bindExtra(context: Context, prefs: AppPrefs, views: RemoteViews, wDp: Int, hDp: Int, baseDensity: Float) {
        val now = LocalDateTime.now()
        val hour = now.hour + now.minute / 60.0 + now.second / 3600.0
        val palette = Palettes.forTheme(prefs.theme, hour)
        val actualW = wDp * baseDensity
        val actualH = hDp * baseDensity
        val u = minOf(actualW, actualH) / 180f
        val showSec = prefs.showSeconds
        val mainSize = (if (showSec) 38f else 47f) * u
        val secSize = 16f * u
        views.setTextViewTextSize(R.id.widget_time_hm, TypedValue.COMPLEX_UNIT_PX, mainSize)
        views.setTextColor(R.id.widget_time_hm, Gfx.color(palette.text))
        views.setTextViewTextSize(R.id.widget_time_sec, TypedValue.COMPLEX_UNIT_PX, secSize)
        views.setTextColor(R.id.widget_time_sec, Gfx.color(palette.muted))
        views.setViewVisibility(R.id.widget_time_sec, if (showSec) View.VISIBLE else View.GONE)
        // 与位图坐标保持一致：时间中心位于组件高度 27% 处
        val fm = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = mainSize
            typeface = Gfx.serif(true)
        }.fontMetrics
        val targetY = 0.27f * actualH
        val topPad = (targetY + (fm.ascent - fm.descent) / 2f).coerceAtLeast(0f).toInt()
        views.setViewPadding(R.id.widget_time_row, (4f * u).toInt(), topPad, (4f * u).toInt(), 0)
        if (showSec) views.setViewPadding(R.id.widget_time_sec, (3f * u).toInt(), 0, 0, 0)
        views.setOnClickPendingIntent(R.id.widget_root, MainActivity.launchIntent(context, clickTab))
    }
}

/** 纪念日 2×2：点击直达「我的 → 农历生日与纪念日」子页（sub="anniversary"）。 */
class AnniversaryWidgetProvider : BaseWidgetProvider() {
    override val clickTab: String = "mine"
    override val clickSub: String = "anniversary"
    override val layoutRes: Int get() = R.layout.widget_anniv
    override fun render(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap =
        WidgetRenderer.renderAnniversary(ctx, prefs, wDp, hDp, density)
}

/** 周历 4×2：点击进日历 Tab。 */
class WeekWidgetProvider : BaseWidgetProvider() {
    override val clickTab: String = "calendar"
    override val layoutRes: Int get() = R.layout.widget_week
    override fun render(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap =
        WidgetRenderer.renderWeek(ctx, prefs, wDp, hDp, density)
}

/** 节气 4×2：点击进假日 Tab。 */
class TermWidgetProvider : BaseWidgetProvider() {
    override val clickTab: String = "holiday"
    override val layoutRes: Int get() = R.layout.widget_term
    override fun render(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap =
        WidgetRenderer.renderTerm(ctx, prefs, wDp, hDp, density)
}

/** 偏好改变后刷新所有已添加到桌面的知历小组件（共 6 款） */
object WidgetUpdater {
    fun updateAll(context: Context) {
        val app = context.applicationContext
        val am = try { AppWidgetManager.getInstance(app) } catch (e: Exception) { null } ?: return
        val providers = listOf(
            TodayWidgetProvider::class.java,
            MonthWidgetProvider::class.java,
            DialWidgetProvider::class.java,
            AnniversaryWidgetProvider::class.java,
            WeekWidgetProvider::class.java,
            TermWidgetProvider::class.java
        )
        for (provider in providers) {
            try {
                val ids = am.getAppWidgetIds(ComponentName(app, provider))
                if (ids != null && ids.isNotEmpty()) {
                    val i = Intent(app, provider).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    app.sendBroadcast(i)
                }
            } catch (e: Exception) {
            }
        }
    }
}