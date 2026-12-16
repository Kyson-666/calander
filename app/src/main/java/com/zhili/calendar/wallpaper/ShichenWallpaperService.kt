package com.zhili.calendar.wallpaper

import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.core.Palettes
import com.zhili.calendar.core.ShichenData
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.gfx.Gfx
import java.time.LocalDateTime

/** 时辰表盘动态壁纸：十二时辰圆盘随真实时间转动，可见时每秒重绘。 */
class ShichenWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = ShichenEngine()

    inner class ShichenEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val prefs: AppPrefs by lazy { AppPrefs(applicationContext) }
        private var holder: SurfaceHolder? = null
        private var width = 0
        private var height = 0
        private val tick = object : Runnable {
            override fun run() {
                drawFrame()
                handler.postDelayed(this, 1000)
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(false)
        }

        override fun onSurfaceCreated(h: SurfaceHolder) {
            super.onSurfaceCreated(h)
            holder = h
            drawFrame()
        }

        override fun onSurfaceChanged(h: SurfaceHolder, format: Int, w: Int, hgt: Int) {
            super.onSurfaceChanged(h, format, w, hgt)
            holder = h
            width = w
            height = hgt
            drawFrame()
        }

        override fun onSurfaceDestroyed(h: SurfaceHolder) {
            holder = null
            super.onSurfaceDestroyed(h)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            handler.removeCallbacks(tick)
            if (visible) {
                drawFrame()
                handler.postDelayed(tick, 1000)
            }
        }

        override fun onDestroy() {
            handler.removeCallbacks(tick)
            super.onDestroy()
        }

        private fun drawFrame() {
            val h = holder ?: return
            if (width <= 0 || height <= 0) return
            var c: Canvas? = null
            try {
                c = h.lockCanvas()
                if (c != null) drawWallpaper(c, width.toFloat(), height.toFloat())
            } catch (e: Exception) {
                // 忽略偶发绘制失败
            } finally {
                if (c != null) {
                    try {
                        h.unlockCanvasAndPost(c)
                    } catch (e: Exception) {
                    }
                }
            }
        }

        private fun drawWallpaper(canvas: Canvas, w: Float, h: Float) {
            val now = LocalDateTime.now()
            val hours = now.hour + now.minute / 60.0 + now.second / 3600.0
            val palette = Palettes.forTheme(prefs.theme, hours)
            Gfx.bgGradient(canvas, w, h, palette)

            val s = minOf(w / 1080f, h / 2400f)
            val cx = w / 2f
            val cy = h * 0.40f
            val R = minOf(w * 0.46f, 460f * s)
            val u = R / 170f
            val curIdx = ShichenData.indexOf(now.hour)
            val cur = ShichenData.of(curIdx)
            val elapsed = ShichenData.elapsedSeconds(now.hour, now.minute, now.second)
            Gfx.drawDial(canvas, cx, cy, R, palette, curIdx, -1, elapsed / 7200f, withLabels = true)

            val accent = Gfx.color(palette.accent)
            val accentB = Gfx.color(palette.accentB)
            val text = Gfx.color(palette.text)
            val text2 = Gfx.color(palette.text2)
            val muted = Gfx.color(palette.muted)

            // 表盘中央：时间 / 时辰 / 短语
            val pTime = Gfx.textPaint(text, 31f * u, Gfx.serif(true), Paint.Align.CENTER)
            canvas.drawText(String.format("%02d:%02d", now.hour, now.minute), cx, Gfx.centerBaseY(pTime, cy - 17f * u), pTime)
            val pSc = Gfx.textPaint(accentB, 13f * u, Gfx.sans(true), Paint.Align.CENTER)
            canvas.drawText("${cur.branch}时 · ${cur.meridian}当令", cx, Gfx.centerBaseY(pSc, cy + 6f * u), pSc)
            if (prefs.showTips) {
                val pTip = Gfx.textPaint(muted, 10.5f * u, Gfx.sans(false), Paint.Align.CENTER)
                canvas.drawText(cur.phrase, cx, Gfx.centerBaseY(pTip, cy + 23f * u), pTip)
            }

            // 下方：日期 / 农历 / 干支 / 宜
            val today = now.toLocalDate()
            val info = LunarEngine.day(Dates.key(today))
            var y = cy + R + 150f * s
            val pDate = Gfx.textPaint(text, 58f * s, Gfx.serif(true), Paint.Align.CENTER)
            canvas.drawText("${today.year}年${today.monthValue}月${today.dayOfMonth}日 · 星期${Dates.weekdayCN(today)}", cx, y, pDate)
            y += 92f * s
            val pLunar = Gfx.textPaint(accent, 44f * s, Gfx.serif(true), Paint.Align.CENTER)
            canvas.drawText("${info.lunarMonthCn}${info.lunarDayCn}" + (if (info.jieQi.isNotEmpty()) " · ${info.jieQi}" else if (info.festivals.isNotEmpty()) " · ${info.festivals[0]}" else ""), cx, y, pLunar)
            y += 76f * s
            val pGz = Gfx.textPaint(text2, 38f * s, Gfx.sans(false), Paint.Align.CENTER)
            canvas.drawText("${info.yearGz}年 · ${info.monthGz}月 · ${info.dayGz}日 · 属${info.zodiac}", cx, y, pGz)
            y += 72f * s
            val pYi = Gfx.textPaint(muted, 34f * s, Gfx.sans(false), Paint.Align.CENTER)
            canvas.drawText("忌 ${info.ji.joinToString(" ")}", cx, y, pYi)
            y += 58f * s
            canvas.drawText("宜 ${info.yi.joinToString(" ")}", cx, y, pYi)

            // 顶部与底部签名
            canvas.drawText("知 历", w / 2f, h * 0.085f, Gfx.textPaint(muted, 30f * s, Gfx.sans(false), Paint.Align.CENTER))
            canvas.drawText("十二时辰 · 传统养生文化展示", cx, h - 92f * s, Gfx.textPaint(muted, 30f * s, Gfx.sans(false), Paint.Align.CENTER))
        }
    }
}