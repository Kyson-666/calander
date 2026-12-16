package com.zhili.calendar.gfx

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.zhili.calendar.core.Palette
import com.zhili.calendar.core.ShichenData
import kotlin.math.cos
import kotlin.math.sin

/** 供小组件、日签、动态壁纸共用的 android.graphics 绘制工具（与 Compose 界面同一套配色与几何）。 */
object Gfx {
    fun color(hex: String, alpha: Int = 255): Int {
        val h = hex.trimStart('#')
        val rgb = h.toLong(16).toInt()
        return Color.argb(alpha, (rgb shr 16) and 0xFF, (rgb shr 8) and 0xFF, rgb and 0xFF)
    }

    fun serif(bold: Boolean): Typeface = Typeface.create(Typeface.SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    fun sans(bold: Boolean): Typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)

    fun textPaint(color: Int, size: Float, typeface: Typeface, align: Paint.Align = Paint.Align.LEFT): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            this.typeface = typeface
            textAlign = align
        }

    fun stroke(color: Int, width: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun fill(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    fun bgGradient(canvas: Canvas, w: Float, h: Float, palette: Palette) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(color(palette.bgTop), color(palette.bgMid), color(palette.bgBottom)),
            floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, p)
    }

    fun roundRect(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, radius: Float, fillColor: Int?, strokeColor: Int?, strokeW: Float = 2f) {
        val rect = RectF(l, t, r, b)
        if (fillColor != null) canvas.drawRoundRect(rect, radius, radius, fill(fillColor))
        if (strokeColor != null) canvas.drawRoundRect(rect, radius, radius, stroke(strokeColor, strokeW))
    }

    fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = ArrayList<String>()
        for (para in text.split("\n")) {
            val line = StringBuilder()
            for (ch in para) {
                if (line.isNotEmpty() && paint.measureText(line.toString() + ch) > maxWidth) {
                    out.add(line.toString())
                    line.setLength(0)
                }
                line.append(ch)
            }
            out.add(line.toString())
        }
        return out
    }

    /** 居中基线 y：使文字在 y 处垂直居中 */
    fun centerBaseY(paint: Paint, y: Float): Float {
        val fm = paint.fontMetrics
        return y - (fm.ascent + fm.descent) / 2f
    }

    /** 画一枚胶囊标签，返回其宽度；右上角为偏移基准（left, top） */
    fun pill(canvas: Canvas, left: Float, top: Float, text: String, paint: Paint, bg: Int, strokeColor: Int = 0, paddingH: Float = 14f, paddingV: Float = 7f): Float {
        val w = paint.measureText(text) + paddingH * 2
        val h = (paint.descent() - paint.ascent()) + paddingV * 2
        val rect = RectF(left, top, left + w, top + h)
        canvas.drawRoundRect(rect, h / 2f, h / 2f, fill(bg))
        if (strokeColor != 0) canvas.drawRoundRect(rect, h / 2f, h / 2f, stroke(strokeColor, 2f))
        val baseY = top + paddingV - paint.fontMetrics.ascent
        canvas.drawText(text, left + paddingH, baseY, paint)
        return w
    }

    private fun sector(path: Path, cx: Float, cy: Float, rOuter: Float, rInner: Float, startDeg: Float, sweepDeg: Float) {
        path.reset()
        val ro = RectF(cx - rOuter, cy - rOuter, cx + rOuter, cy + rOuter)
        val ri = RectF(cx - rInner, cy - rInner, cx + rInner, cy + rInner)
        path.arcTo(ro, startDeg, sweepDeg, true)
        path.arcTo(ri, startDeg + sweepDeg, -sweepDeg, false)
        path.close()
    }

    /**
     * 十二时辰圆盘（与 App 内的 Compose 表盘同一几何比例）。
     * R 为表盘外半径；curIdx 当前时辰；selIdx 选中时辰（-1 无）；progress 当前时辰进度 0..1。
     */
    fun drawDial(canvas: Canvas, cx: Float, cy: Float, R: Float, palette: Palette, curIdx: Int, selIdx: Int, progress: Float, withLabels: Boolean = true) {
        val u = R / 170f
        val accent = color(palette.accent)
        val accentLine = color(palette.accent, 120)
        val accentFill = color(palette.accent, 36)
        val selFill = color(palette.accent, 20)
        val hair = color(palette.text, 30)
        val line = color(palette.text, 52)
        val mute = color(palette.muted, 210)

        canvas.drawCircle(cx, cy, 164f * u, stroke(hair, 1.4f * u))

        // 24 刻度
        for (i in 0 until 24) {
            val rad = Math.toRadians((i * 15.0) - 90.0)
            val major = i % 2 == 0
            val r1 = 160f * u
            val r2 = (if (major) 150f else 155f) * u
            val p = stroke(if (major) mute else hair, (if (major) 1.8f else 1.3f) * u)
            canvas.drawLine(cx + (r1 * cos(rad)).toFloat(), cy + (r1 * sin(rad)).toFloat(), cx + (r2 * cos(rad)).toFloat(), cy + (r2 * sin(rad)).toFloat(), p)
        }

        // 12 扇区
        val path = Path()
        for (j in 0 until 12) {
            sector(path, cx, cy, 146f * u, 106f * u, j * 30f - 15f - 90f, 30f)
            when {
                j == curIdx -> {
                    canvas.drawPath(path, fill(accentFill))
                    canvas.drawPath(path, stroke(accent, 2.2f * u))
                }
                j == selIdx -> {
                    canvas.drawPath(path, fill(selFill))
                    canvas.drawPath(path, stroke(accentLine, 1.8f * u))
                }
                else -> canvas.drawPath(path, stroke(line, 1.4f * u))
            }
        }

        // 当前时辰进度弧
        if (curIdx in 0..11 && progress > 0.001f) {
            val rect = RectF(cx - 95f * u, cy - 95f * u, cx + 95f * u, cy + 95f * u)
            canvas.drawArc(rect, curIdx * 30f - 15f - 90f, 360f * progress.coerceIn(0f, 1f), false, stroke(accent, 3.4f * u))
        }

        // 中央表盘
        canvas.drawCircle(cx, cy, 101f * u, fill(color(palette.panel, 235)))
        canvas.drawCircle(cx, cy, 101f * u, stroke(hair, 1.4f * u))

        if (withLabels) {
            val pb = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 19f * u; typeface = serif(true) }
            val pm = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 9.5f * u; typeface = sans(false) }
            for (j in 0 until 12) {
                val sc = ShichenData.LIST[j]
                // 与 App 内表盘一致：沿扇区中线旋转，下半圈翻转 180° 保持文字正向
                val theta = j * 30f
                val flip = theta > 90f && theta <= 270f
                val rot = if (flip) theta + 180f else theta
                val radialSign = if (flip) 1f else -1f
                canvas.save()
                canvas.rotate(rot, cx, cy)
                pb.color = if (j == curIdx) accent else (if (j == selIdx) color(palette.accentB) else color(palette.text, 235))
                val by = cy + radialSign * 132f * u
                canvas.drawText(sc.branch, cx, centerBaseY(pb, by), pb)
                if (u >= 0.45f) {
                    pm.color = if (j == curIdx) accent else mute
                    val my = cy + radialSign * 114.5f * u
                    canvas.drawText(sc.meridian, cx, centerBaseY(pm, my), pm)
                }
                canvas.restore()
            }
        }
    }
}