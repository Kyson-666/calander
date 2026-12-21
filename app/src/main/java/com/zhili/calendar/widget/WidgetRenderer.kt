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

/** 三款桌面小组件的位图渲染：今日 2×2、月历 4×5、时辰 2×2（极简时间卡片）。 */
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

    fun renderToday(
        ctx: Context,
        prefs: AppPrefs,
        wDp: Int,
        hDp: Int,
        density: Float,
        now: LocalDateTime = LocalDateTime.now()
    ): Bitmap {
        val W = (wDp * density).toInt().coerceAtLeast(60)
        val H = (hDp * density).toInt().coerceAtLeast(60)
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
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

        // 宜 / 忌展示当前时辰当令经络的养生建议，而非每日黄历宜忌
        val sc = ShichenData.of(ShichenData.indexOf(now.hour))
        val pTag = Gfx.textPaint(accent, 10.5f * u, Gfx.sans(true))
        val pLine = Gfx.textPaint(text, 10f * u, Gfx.sans(false))
        val lineW = w - margin * 2 - 20f * u
        val y1 = 0.69f * h
        val y2 = 0.81f * h
        canvas.drawText("宜", margin, Gfx.centerBaseY(pTag, y1), pTag)
        canvas.drawText(fit(sc.yi, pLine, lineW), margin + 20f * u, Gfx.centerBaseY(pLine, y1), pLine)
        canvas.drawText("忌", margin, Gfx.centerBaseY(pTag, y2), Gfx.textPaint(jiColor, 10.5f * u, Gfx.sans(true)))
        canvas.drawText(fit(sc.ji, pLine, lineW), margin + 20f * u, Gfx.centerBaseY(pLine, y2), pLine)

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

    /**
     * 2×2 时辰小组件：只保留大号时间、当前时辰与当令经络、今日宜忌。
     * 不再绘制十二时辰圆盘，避免在小尺寸下文字过小、影响直接读时。
     */
    fun renderDial(
        ctx: Context,
        prefs: AppPrefs,
        wDp: Int,
        hDp: Int,
        density: Float,
        now: LocalDateTime = LocalDateTime.now(),
        drawTime: Boolean = true
    ): Bitmap {
        val W = (wDp * density).toInt().coerceAtLeast(60)
        val H = (hDp * density).toInt().coerceAtLeast(60)
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val palette = currentPalette(prefs, now)
        val w = W.toFloat()
        val h = H.toFloat()
        base(canvas, w, h, density, palette)

        val u = minOf(w, h) / 180f
        val cx = w / 2f
        val margin = 14f * u
        val text = Gfx.color(palette.text)
        val muted = Gfx.color(palette.muted)
        val accent = Gfx.color(palette.accent)
        val accentB = Gfx.color(palette.accentB)
        val jiColor = Gfx.color(if (palette.light) "C0392B" else "E2604A")
        val hair = Gfx.color(palette.text, 26)

        // 大号时间：HH:mm 为主，秒数用小一号字跟在右侧（尊重「表盘显示秒」开关）
        // 桌面端实际由原生 TextClock 实时绘制，这里仅在预览 / 位图模式（drawTime=true）时绘制
        if (drawTime) {
            val hm = String.format("%02d:%02d", now.hour, now.minute)
            val showSec = prefs.showSeconds
            val pTime = Gfx.textPaint(text, (if (showSec) 38f else 47f) * u, Gfx.serif(true))
            val timeY = Gfx.centerBaseY(pTime, 0.27f * h)
            if (showSec) {
                val pSec = Gfx.textPaint(muted, 16f * u, Gfx.sans(true))
                val sec = String.format(":%02d", now.second)
                val gap = 3f * u
                val total = pTime.measureText(hm) + gap + pSec.measureText(sec)
                val x0 = cx - total / 2f
                canvas.drawText(hm, x0, timeY, pTime)
                canvas.drawText(sec, x0 + pTime.measureText(hm) + gap, timeY, pSec)
            } else {
                canvas.drawText(hm, cx, timeY, Gfx.textPaint(text, 47f * u, Gfx.serif(true), Paint.Align.CENTER))
            }
        }

        // 当前时辰与当令经络
        val cur = ShichenData.of(ShichenData.indexOf(now.hour))
        val pSc = Gfx.textPaint(accentB, 16f * u, Gfx.sans(true), Paint.Align.CENTER)
        val scLine = fit("${cur.branch}时 · ${cur.meridian}当令", pSc, w - margin * 2f)
        canvas.drawText(scLine, cx, Gfx.centerBaseY(pSc, 0.455f * h), pSc)

        // 宜 / 忌 收纳在轻量圆角面板中，保证小尺寸下也清晰可读
        val boxTop = 0.57f * h
        val boxBottom = 0.90f * h
        Gfx.roundRect(
            canvas, margin, boxTop, w - margin, boxBottom, 14f * u,
            Gfx.color(palette.text, 14), hair, 1.2f * u
        )
        val rowY1 = boxTop + (boxBottom - boxTop) * 0.29f
        val rowY2 = boxTop + (boxBottom - boxTop) * 0.71f
        canvas.drawLine(margin + 12f * u, boxTop + (boxBottom - boxTop) * 0.50f, w - margin - 12f * u, boxTop + (boxBottom - boxTop) * 0.50f, Gfx.stroke(hair, 1f * u))

        val pTag = Gfx.textPaint(accent, 14.5f * u, Gfx.sans(true))
        val pTagJi = Gfx.textPaint(jiColor, 14.5f * u, Gfx.sans(true))
        val pLine = Gfx.textPaint(text, 12f * u, Gfx.sans(false))
        val tagX = margin + 12f * u
        val lineX = tagX + 20f * u
        val lineW = w - margin - 12f * u - lineX
        // 宜 / 忌取自当前时辰当令经络的养生宜忌（如午时心经当令：宜小憩养心、忌剧烈运动）
        canvas.drawText("宜", tagX, Gfx.centerBaseY(pTag, rowY1), pTag)
        canvas.drawText(fit(cur.yi, pLine, lineW), lineX, Gfx.centerBaseY(pLine, rowY1), pLine)
        canvas.drawText("忌", tagX, Gfx.centerBaseY(pTagJi, rowY2), pTagJi)
        canvas.drawText(fit(cur.ji, pLine, lineW), lineX, Gfx.centerBaseY(pLine, rowY2), pLine)
        return bmp
    }
}