package com.zhili.calendar.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.DayInfo
import com.zhili.calendar.core.Palette
import com.zhili.calendar.core.Palettes
import com.zhili.calendar.core.ShichenData
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.gfx.Gfx
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalDateTime

/** 日签：在本地用 Canvas 渲染 1080×1920 长图并调起系统分享。 */
object PosterRenderer {
    private const val W = 1080
    private const val H = 1920

    fun buildPoster(ctx: Context, prefs: AppPrefs, info: DayInfo, date: LocalDate, now: LocalDateTime): File {
        val palette = Palettes.forTheme(prefs.theme, now.hour + now.minute / 60.0 + now.second / 3600.0)
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawPoster(canvas, palette, info, date, now)
        val dir = File(ctx.cacheDir, "posters").apply { mkdirs() }
        val out = File(dir, "zhili-${info.key}.png")
        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return out
    }

    private fun drawPoster(canvas: Canvas, p: Palette, info: DayInfo, date: LocalDate, now: LocalDateTime) {
        val w = W.toFloat()
        val h = H.toFloat()
        Gfx.bgGradient(canvas, w, h, p)
        val accent = Gfx.color(p.accent)
        val text = Gfx.color(p.text)
        val text2 = Gfx.color(p.text2)
        val muted = Gfx.color(p.muted)
        val hair = Gfx.color(p.text, 34)
        val panel = Gfx.color(p.panel, 168)

        // 外框
        Gfx.roundRect(canvas, 44f, 44f, w - 44f, h - 44f, 52f, null, Gfx.color(p.accent, 110), 3f)

        val cx = w / 2f
        var y = 190f
        canvas.drawText("知历 · 日签", cx, y, Gfx.textPaint(muted, 36f, Gfx.sans(false), Paint.Align.CENTER))
        y += 92f
        canvas.drawText(
            "${date.year}年${date.monthValue}月${date.dayOfMonth}日 · 星期${Dates.weekdayCN(date)}",
            cx, y, Gfx.textPaint(text, 54f, Gfx.serif(true), Paint.Align.CENTER)
        )

        // 标签胶囊（居中）
        val badge = when {
            info.jieQi.isNotEmpty() -> "节气 · ${info.jieQi}"
            info.festivals.isNotEmpty() -> info.festivals.joinToString(" · ")
            else -> "万年历"
        }
        val pBadge = Gfx.textPaint(accent, 38f, Gfx.sans(true))
        y += 46f
        val pillW = pBadge.measureText(badge) + 60f
        Gfx.pill(canvas, cx - pillW / 2f, y, badge, pBadge, Gfx.color(p.accent, 34), Gfx.color(p.accent, 130), 30f, 16f)

        // 农历大字
        y += 240f
        canvas.drawText("${info.lunarMonthCn}${info.lunarDayCn}", cx, y, Gfx.textPaint(text, 160f, Gfx.serif(true), Paint.Align.CENTER))

        y += 86f
        canvas.drawText("${info.yearGz}年 · ${info.monthGz}月 · ${info.dayGz}日 · 属${info.zodiac}", cx, y, Gfx.textPaint(text2, 42f, Gfx.sans(false), Paint.Align.CENTER))
        y += 70f
        canvas.drawText(
            "值神 ${info.tianShen} · ${info.tianShenType}日 · ${info.zhiXing}日",
            cx, y, Gfx.textPaint(accent, 40f, Gfx.sans(true), Paint.Align.CENTER)
        )

        // 宜 / 忌 卡片
        y += 44f
        val pYi = Gfx.textPaint(accent, 46f, Gfx.serif(true))
        val pJi = Gfx.textPaint(Gfx.color(if (p.light) "C0392B" else "E2604A"), 46f, Gfx.serif(true))
        val pBody = Gfx.textPaint(text, 44f, Gfx.sans(false))
        pBody.textSize = 44f
        val colW = 390f
        val yiLines = Gfx.wrap(info.yi.joinToString("  "), pBody, colW)
        val jiLines = Gfx.wrap(info.ji.joinToString("  "), pBody, colW)
        val maxLines = maxOf(yiLines.size, jiLines.size)
        val cardTop = y
        val cardH = 116f + maxLines * 64f + 36f
        Gfx.roundRect(canvas, 84f, cardTop, w - 84f, cardTop + cardH, 36f, panel, hair, 3f)
        canvas.drawLine(cx, cardTop + 36f, cx, cardTop + cardH - 36f, Gfx.stroke(hair, 2f))
        // 宜
        val lx = 128f
        canvas.drawCircle(lx + 34f, cardTop + 74f, 34f, Gfx.fill(Gfx.color(p.accent, 40)))
        canvas.drawCircle(lx + 34f, cardTop + 74f, 34f, Gfx.stroke(accent, 3f))
        canvas.drawText("宜", lx + 34f, Gfx.centerBaseY(pYi, cardTop + 74f), Gfx.textPaint(accent, 44f, Gfx.serif(true), Paint.Align.CENTER))
        var ty = cardTop + 150f
        for (line in yiLines) {
            canvas.drawText(line, lx, ty, pBody)
            ty += 64f
        }
        // 忌
        val rx = cx + 44f
        val jiColor = Gfx.color(if (p.light) "C0392B" else "E2604A")
        canvas.drawCircle(rx + 34f, cardTop + 74f, 34f, Gfx.fill(Gfx.color(if (p.light) "C0392B" else "E2604A", 40)))
        canvas.drawCircle(rx + 34f, cardTop + 74f, 34f, Gfx.stroke(jiColor, 3f))
        canvas.drawText("忌", rx + 34f, Gfx.centerBaseY(pJi, cardTop + 74f), Gfx.textPaint(jiColor, 44f, Gfx.serif(true), Paint.Align.CENTER))
        ty = cardTop + 150f
        for (line in jiLines) {
            canvas.drawText(line, rx, ty, pBody)
            ty += 64f
        }

        // 黄历信息卡片
        y = cardTop + cardH + 34f
        val items = listOf(
            "值神" to "${info.tianShen} · ${info.tianShenLuck}",
            "十二建星" to "${info.zhiXing}日",
            "冲煞" to "${info.chong} · 煞${info.sha}",
            "星宿" to "${info.xiu} · ${info.xiuLuck}",
            "胎神占方" to info.tai,
            "纳音" to info.naYin
        )
        val gTop = y
        val rowH = 128f
        val gH = rowH * 3 + 36f
        Gfx.roundRect(canvas, 84f, gTop, w - 84f, gTop + gH, 36f, panel, hair, 3f)
        val pLabel = Gfx.textPaint(muted, 34f, Gfx.sans(false))
        val pValue = Gfx.textPaint(text, 42f, Gfx.sans(true))
        items.forEachIndexed { i, (k, v) ->
            val col = i % 2
            val row = i / 2
            val x0 = if (col == 0) 128f else cx + 44f
            val yy = gTop + 30f + row * rowH
            canvas.drawText(k, x0, yy + 40f, pLabel)
            canvas.drawText(v, x0, yy + 94f, pValue)
        }

        // 彭祖百忌
        y = gTop + gH + 66f
        val pZu = Gfx.textPaint(text2, 38f, Gfx.sans(false), Paint.Align.CENTER)
        canvas.drawText("彭祖百忌：${info.pengZuGan}　${info.pengZuZhi}", cx, y, pZu)
        y += 60f
        // 此刻时辰
        val scIdx = ShichenData.indexOf(now.hour)
        val sc = ShichenData.of(scIdx)
        canvas.drawText("${sc.branch}时 · ${sc.meridian}当令 · ${sc.phrase}", cx, y, Gfx.textPaint(accent, 38f, Gfx.sans(true), Paint.Align.CENTER))

        // 页脚
        canvas.drawLine(300f, h - 170f, w - 300f, h - 170f, Gfx.stroke(hair, 2f))
        canvas.drawText("知历 · 安卓无广告日历 · 本地离线生成", cx, h - 118f, Gfx.textPaint(muted, 32f, Gfx.sans(false), Paint.Align.CENTER))
        canvas.drawText("传统历法文化展示，仅供参考", cx, h - 74f, Gfx.textPaint(muted, 28f, Gfx.sans(false), Paint.Align.CENTER))
    }

    /** 调起系统分享（FileProvider 授权临时读取） */
    fun shareFile(ctx: Context, file: File, mime: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("zhili", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        Handler(Looper.getMainLooper()).post {
            try {
                ctx.startActivity(chooser)
            } catch (_: Exception) {
            }
        }
    }
}