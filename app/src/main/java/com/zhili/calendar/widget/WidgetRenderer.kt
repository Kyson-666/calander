package com.zhili.calendar.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.Holidays
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.core.Palette
import com.zhili.calendar.core.Palettes
import com.zhili.calendar.core.ShichenData
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.gfx.Gfx
import java.time.LocalDateTime
import java.time.YearMonth

/** 三款桌面小组件的位图渲染：今日 2×2、月历 4×5、表盘 2×2。 */
object WidgetRenderer {
    private fun fit(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var s = text
        while (s.length > 1 && paint.measureText("$s…") > maxWidth) s = s.dropLast(1)
        return "$s…"
    }

    private fun base(canvas: Canvas, w: Float, h: Float, density: Float, palette: Palette) {
        val rad = 20f * density
        val path = Path().apply { addRoundRect(RectF(0f, 0f, w, h), rad, rad, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)
        Gfx.bgGradient(canvas, w, h, palette)
        canvas.restore()
        canvas.drawRoundRect(
            RectF(0.75f * density, 0.75f * density, w - 0.75f * density, h - 0.75f * density),
            rad, rad, Gfx.stroke(Gfx.color(palette.text, 32), 1.3f * density)
        )
    }

    private fun onAccent(palette: Palette): Int = Gfx.color(if (palette.light) "FFF8EE" else "0A0D12")

    private fun currentPalette(prefs: AppPrefs, now: LocalDateTime): Palette =
        Palettes.forTheme(prefs.theme, now.hour + now.minute / 60.0 + now.second / 3600.0)

    fun renderToday(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap {
        val W = (wDp * density).toInt().coerceAtLeast(60)
        val H = (hDp * density).toInt().coerceAtLeast(60)
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val palette = currentPalette(prefs, now)
        val info = LunarEngine.day(Dates.key(today))
        val w = W.toFloat()
        val h = H.toFloat()
        base(canvas, w, h, density, palette)

        val u = minOf(w, h) / 180f
        val margin = 14f * u
        val accent = Gfx.color(palette.accent)
        val accentB = Gfx.color(palette.accentB)
        val text = Gfx.color(palette.text)
        val text2 = Gfx.color(palette.text2)
        val muted = Gfx.color(palette.muted)
        val jiColor = Gfx.color(if (palette.light) "C0392B" else "E2604A")

        canvas.drawText("知历", margin, 0.115f * h, Gfx.textPaint(muted, 10.5f * u, Gfx.sans(true)))
        canvas.drawText(
            "${now.monthValue}月${now.dayOfMonth}日 周${Dates.weekdayCN(today)}",
            w - margin, 0.115f * h, Gfx.textPaint(text2, 10.5f * u, Gfx.sans(false), Paint.Align.RIGHT)
        )

        val pBig = Gfx.textPaint(text, 31f * u, Gfx.serif(true))
        canvas.drawText("${info.lunarMonthCn}${info.lunarDayCn}", margin, Gfx.centerBaseY(pBig, 0.355f * h), pBig)

        if (info.jieQi.isNotEmpty() || info.festivals.isNotEmpty()) {
            val badge = if (info.jieQi.isNotEmpty()) info.jieQi else info.festivals[0]
            val pBadge = Gfx.textPaint(accent, 9.5f * u, Gfx.sans(true), Paint.Align.RIGHT)
            canvas.drawText(badge, w - margin, Gfx.centerBaseY(pBadge, 0.355f * h), pBadge)
        }
        val pGzLine = Gfx.textPaint(text2, 10.5f * u, Gfx.sans(false))
        canvas.drawText("${info.yearGz}年 · ${info.monthGz}月 · ${info.dayGz}日", margin, Gfx.centerBaseY(pGzLine, 0.535f * h), pGzLine)

        val pTag = Gfx.textPaint(accent, 10.5f * u, Gfx.sans(true))
        val pLine = Gfx.textPaint(text, 10f * u, Gfx.sans(false))
        val lineW = w - margin * 2 - 20f * u
        val y1 = 0.69f * h
        val y2 = 0.81f * h
        canvas.drawText("宜", margin, Gfx.centerBaseY(pTag, y1), pTag)
        canvas.drawText(fit(info.yi.joinToString(" "), pLine, lineW), margin + 20f * u, Gfx.centerBaseY(pLine, y1), pLine)
        canvas.drawText("忌", margin, Gfx.centerBaseY(pTag, y2), Gfx.textPaint(jiColor, 10.5f * u, Gfx.sans(true)))
        canvas.drawText(fit(info.ji.joinToString(" "), pLine, lineW), margin + 20f * u, Gfx.centerBaseY(pLine, y2), pLine)

        val sc = ShichenData.of(ShichenData.indexOf(now.hour))
        val pBottom = Gfx.textPaint(accentB, 9.5f * u, Gfx.sans(true))
        val bottom = "${sc.branch}时 · ${sc.meridian}当令" + if (prefs.showTips) " · ${sc.phrase}" else ""
        canvas.drawText(fit(bottom, pBottom, w - margin * 2), margin, 0.925f * h, pBottom)
        return bmp
    }

    fun renderMonth(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap {
        val W = (wDp * density).toInt().coerceAtLeast(80)
        val H = (hDp * density).toInt().coerceAtLeast(80)
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val todayKey = Dates.key(today)
        val palette = currentPalette(prefs, now)
        val info = LunarEngine.day(todayKey)
        val w = W.toFloat()
        val h = H.toFloat()
        base(canvas, w, h, density, palette)

        val accent = Gfx.color(palette.accent)
        val accentB = Gfx.color(palette.accentB)
        val text = Gfx.color(palette.text)
        val text2 = Gfx.color(palette.text2)
        val muted = Gfx.color(palette.muted)
        val u = minOf(w / 230f, h / 230f)
        val margin = 12f * u

        val pHead = Gfx.textPaint(text, 16f * u, Gfx.serif(true))
        canvas.drawText("${today.year}年${today.monthValue}月", margin, Gfx.centerBaseY(pHead, 0.085f * h), pHead)
        val pGz = Gfx.textPaint(muted, 9f * u, Gfx.sans(false), Paint.Align.RIGHT)
        canvas.drawText("${info.yearGz}年 · ${info.zodiac}", w - margin, Gfx.centerBaseY(pGz, 0.085f * h), pGz)

        val labels = Dates.weekdays(prefs.weekStart)
        val colW = (w - margin * 2) / 7f
        val pWeek = Gfx.textPaint(muted, 8.5f * u, Gfx.sans(false), Paint.Align.CENTER)
        for (i in 0..6) {
            canvas.drawText(labels[i], margin + colW * (i + 0.5f), 0.19f * h, pWeek)
        }

        val cells = Dates.monthCells(YearMonth.of(today.year, today.monthValue), prefs.weekStart)
        val marks = Holidays.marks(prefs.holidayYears().values)
        val gridTop = 0.235f * h
        val rowH = (h - gridTop - 6f * density) / 6f
        val pNum = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 10.5f * u; typeface = Gfx.serif(true) }
        val pNumOn = Paint(pNum).apply { color = onAccent(palette) }
        val pSub = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 6.6f * u; typeface = Gfx.sans(false) }
        val pTag = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 6f * u; typeface = Gfx.sans(true) }
        val holidayColor = Gfx.color(if (palette.light) "C0392B" else "E2604A")
        val workColor = Gfx.color(if (palette.light) "6B7280" else "8C93A3")

        cells.forEachIndexed { i, cell ->
            val col = i % 7
            val row = i / 7
            val cx = margin + colW * (col + 0.5f)
            val top = gridTop + rowH * row
            val isToday = cell.key == todayKey
            if (isToday) {
                canvas.drawCircle(cx, top + rowH * 0.36f, 0.40f * rowH, Gfx.fill(accent))
            }
            pNum.color = when {
                isToday -> onAccent(palette)
                !cell.inMonth -> Gfx.color(palette.muted, 110)
                else -> text
            }
            canvas.drawText("${cell.date.dayOfMonth}", cx, Gfx.centerBaseY(if (isToday) pNumOn else pNum, top + rowH * 0.36f), if (isToday) pNumOn else pNum)
            if (cell.inMonth) {
                val ci = LunarEngine.day(cell.key)
                val sub = when {
                    ci.kind == "fest" -> ci.sub
                    ci.kind == "term" -> if (prefs.showTerm) ci.sub else if (prefs.showLunar) ci.lunarDayCn else ""
                    else -> if (prefs.showLunar) ci.sub else ""
                }
                if (sub.isNotEmpty()) {
                    pSub.color = when {
                        ci.kind == "term" || ci.kind == "fest" -> accent
                        else -> muted
                    }
                    canvas.drawText(fit(sub, pSub, colW - 2f * u), cx, Gfx.centerBaseY(pSub, top + rowH * 0.74f), pSub)
                }
                if (prefs.showBadge) {
                    marks[cell.key]?.let { mk ->
                        pTag.color = if (mk.type == "rest") holidayColor else workColor
                        canvas.drawText(if (mk.type == "rest") "休" else "班", cx + colW * 0.30f, top + rowH * 0.16f, pTag)
                    }
                }
            }
        }
        return bmp
    }

    fun renderDial(ctx: Context, prefs: AppPrefs, wDp: Int, hDp: Int, density: Float): Bitmap {
        val W = (wDp * density).toInt().coerceAtLeast(60)
        val H = (hDp * density).toInt().coerceAtLeast(60)
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val now = LocalDateTime.now()
        val palette = currentPalette(prefs, now)
        val w = W.toFloat()
        val h = H.toFloat()
        base(canvas, w, h, density, palette)

        val u = minOf(w, h) / 180f
        val cx = w / 2f
        val cy = h / 2f
        val R = minOf(w, h) * 0.455f
        val curIdx = ShichenData.indexOf(now.hour)
        val cur = ShichenData.of(curIdx)
        val elapsed = ShichenData.elapsedSeconds(now.hour, now.minute, now.second)
        Gfx.drawDial(canvas, cx, cy, R, palette, curIdx, -1, elapsed / 7200f, withLabels = true)

        val text = Gfx.color(palette.text)
        val accentB = Gfx.color(palette.accentB)
        val muted = Gfx.color(palette.muted)
        val timeText = String.format("%02d:%02d", now.hour, now.minute) + if (prefs.showSeconds) String.format(":%02d", now.second) else ""
        val pTime = Gfx.textPaint(text, 16.5f * u, Gfx.serif(true), Paint.Align.CENTER)
        canvas.drawText(timeText, cx, Gfx.centerBaseY(pTime, cy - 10f * u), pTime)
        val pSc = Gfx.textPaint(accentB, 8.5f * u, Gfx.sans(true), Paint.Align.CENTER)
        canvas.drawText("${cur.branch}时 · ${cur.meridian}", cx, Gfx.centerBaseY(pSc, cy + 4f * u), pSc)
        if (prefs.showTips) {
            val pTip = Gfx.textPaint(muted, 6.2f * u, Gfx.sans(false), Paint.Align.CENTER)
            canvas.drawText(fit(cur.phrase, pTip, R * 1.0f), cx, Gfx.centerBaseY(pTip, cy + 18f * u), pTip)
        }
        return bmp
    }
}