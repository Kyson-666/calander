package com.zhili.calendar.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.RemoteViews
import com.zhili.calendar.MainActivity
import com.zhili.calendar.R
import com.zhili.calendar.data.AppPrefs
import kotlin.math.max

/** 小组件基类：读取选项尺寸 → 本地 Canvas 渲染位图 → RemoteViews 更新。 */
abstract class BaseWidgetProvider : AppWidgetProvider() {
    abstract val clickTab: String
    abstract fun render(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap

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
                val views = RemoteViews(context.packageName, R.layout.widget_frame)
                views.setImageViewBitmap(R.id.widget_image, render(context, prefs, wDp, hDp, scale))
                views.setOnClickPendingIntent(R.id.widget_image, MainActivity.launchIntent(context, clickTab))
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
    override fun render(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap =
        WidgetRenderer.renderDial(ctx, prefs, wDp, hDp, density)
}

/** 偏好改变后刷新所有已添加到桌面的知历小组件 */
object WidgetUpdater {
    fun updateAll(context: Context) {
        val app = context.applicationContext
        val am = try { AppWidgetManager.getInstance(app) } catch (e: Exception) { null } ?: return
        val providers = listOf(TodayWidgetProvider::class.java, MonthWidgetProvider::class.java, DialWidgetProvider::class.java)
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