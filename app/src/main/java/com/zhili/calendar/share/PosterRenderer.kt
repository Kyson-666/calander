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
import com.zhili.calendar.core.LuckColors
import com.zhili.calendar.core.Palette
import com.zhili.calendar.core.Palettes
import com.zhili.calendar.core.TimeLuck
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.gfx.Gfx
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 日签分享长图（1080 宽，高度动态计算）。
 * 两遍布局：先 [measure] 计算各卡片与文本/胶囊行高度并累计 y，得到最终 H 后再创建 Bitmap，
 * [draw] 复用同一套布局结果与常量，保证两遍一致、不重叠不裁切。
 */
object PosterRenderer {
    private const val W = 1080
    private const val CARD_X = 64f
    private const val CARD_W = 952f
    private const val CARD_PAD_X = 36f
    private const val CARD_PAD_Y = 32f
    private const val CONTENT_W = CARD_W - CARD_PAD_X * 2 // 880
    private const val BOTTOM_PAD = 58f

    /** 一行流式排列的宜忌词条（整词测量，不拆词）。 */
    internal data class ChipRow(val terms: List<String>, val width: Float)

    /** 按整词测量做流式换行；当前行剩余宽度不足则换到下一行。 */
    internal fun flowChips(
        terms: List<String>,
        paint: Paint,
        maxW: Float,
        padH: Float,
        gap: Float
    ): List<ChipRow> {
        val rows = ArrayList<ChipRow>()
        var cur = ArrayList<String>()
        var curW = 0f
        for (term in terms) {
            val w = paint.measureText(term) + padH * 2
            if (cur.isNotEmpty() && curW + gap + w > maxW) {
                rows.add(ChipRow(cur, curW))
                cur = ArrayList()
                curW = 0f
            }
            cur.add(term)
            curW = if (cur.size == 1) w else curW + gap + w
        }
        if (cur.isNotEmpty()) rows.add(ChipRow(cur, curW))
        return rows
    }

    private data class CardBox(val top: Float, val height: Float)

    private class Layout(
        val headerBottom: Float,
        val yiRows: List<ChipRow>,
        val jiRows: List<ChipRow>,
        val huangli: List<Pair<String, String>>,
        val huangliLuck: List<Boolean?>,
        val huangliValueSize: List<Float>,
        val pzLines: List<String>,
        val times: List<com.zhili.calendar.core.TimeLuckItem>,
        val lunarSize: Float,
        val card1: CardBox,
        val card2: CardBox,
        val card3: CardBox,
        val card4: CardBox,
        val footerTop: Float,
        val contentBottom: Float
    )

    fun buildPoster(ctx: Context, prefs: AppPrefs, info: DayInfo, date: LocalDate, now: LocalDateTime): File {
        val palette = Palettes.forTheme(prefs.theme, now.hour + now.minute / 60.0 + now.second / 3600.0)
        val layout = measure(palette, info)
        val h = maxOf(1920f, layout.contentBottom + BOTTOM_PAD)
        val bmp = Bitmap.createBitmap(W, h.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        draw(canvas, layout, palette, info, date)
        val dir = File(ctx.cacheDir, "posters").apply { mkdirs() }
        val out = File(dir, "zhili-${info.key}.png")
        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return out
    }

    // ---------------------------------------------------------------------
    // 测量：计算各行 / 卡片高度与 y 坐标
    // ---------------------------------------------------------------------
    private fun huangliItems(info: DayInfo): List<Pair<String, String>> = listOf(
        "值神" to "${info.tianShen} · ${info.tianShenType} · ${info.tianShenLuck}",
        "十二建星" to "${info.zhiXing}日",
        "冲煞" to "${info.chong} · 煞${info.sha}",
        "星宿" to "${info.xiu} · ${info.xiuLuck}",
        "胎神占方" to info.tai,
        "纳音" to info.naYin,
        "日禄" to info.dayLu,
        "旬空" to info.xunKong
    )

    /** 值文案超列宽时在 38→24 之间等比缩小，不裁切、不换行。 */
    private fun fitValue(paint: Paint, text: String, colW: Float): Float {
        var size = 38f
        paint.textSize = size
        while (size > 24f && paint.measureText(text) > colW) {
            size -= 1f
            paint.textSize = size
        }
        return size
    }

    private fun measure(p: Palette, info: DayInfo): Layout {
        val jiHex = if (p.light) "C0392B" else "E2604A"
        val yiPaint = Gfx.textPaint(Gfx.color(p.accent), 32f, Gfx.sans(false))
        val jiPaint = Gfx.textPaint(Gfx.color(jiHex), 32f, Gfx.sans(false))
        val yiRows = flowChips(info.yi, yiPaint, CONTENT_W, 18f, 12f)
        val jiRows = flowChips(info.ji, jiPaint, CONTENT_W, 18f, 12f)
        val chipH = (yiPaint.descent() - yiPaint.ascent()) + 10f * 2
        val chipGap = 12f
        fun chipBlockH(rows: List<ChipRow>): Float =
            if (rows.isEmpty()) 36f else rows.size * chipH + (rows.size - 1) * chipGap

        // 头部
        var y = 118f
        y += 36f + 28f  // 品牌字
        y += 56f + 22f // 公历日期
        y += 58f + 20f // 标签胶囊
        val lunarPaint = Gfx.textPaint(Gfx.color(p.text), 146f, Gfx.serif(true))
        val lunarText = "${info.lunarMonthCn}${info.lunarDayCn}"
        val lunarWidth = lunarPaint.measureText(lunarText)
        val lunarSize = if (lunarWidth > 850f) 146f * 850f / lunarWidth else 146f
        y += lunarSize * 1.08f + 20f // 农历大字
        y += 46f + 12f              // 干支生肖
        y += 36f                    // 月相候应
        val headerBottom = y

        // 卡片一：今日所宜 / 今日所忌
        var cy = headerBottom + 32f
        val headH = 48f
        val dividerH = 2f + 26f * 2
        val card1H = CARD_PAD_Y + headH + 20f + chipBlockH(yiRows) +
            dividerH + headH + 20f + chipBlockH(jiRows) + CARD_PAD_Y
        val card1 = CardBox(cy, card1H)
        cy += card1H + 32f

        // 卡片二：黄历 2 列 × 4 行 + 彭祖百忌
        val valuePaint = Gfx.textPaint(Gfx.color(p.text), 38f, Gfx.sans(true))
        val kv = huangliItems(info)
        val valueSizes = kv.map { (_, v) -> fitValue(valuePaint, v, 412f) }
        val huangliLuck = kv.mapIndexed { i, _ ->
            when (i) {
                0 -> info.tianShenLuck == "吉"
                3 -> info.xiuLuck == "吉"
                else -> null
            }
        }
        val rowH = 34f + 6f + 48f
        val rowGap = 24f
        val kvRows = (kv.size + 1) / 2
        val kvH = kvRows * rowH + (kvRows - 1) * rowGap
        val pzPaint = Gfx.textPaint(Gfx.color(p.text2), 34f, Gfx.sans(false))
        val pzLines = Gfx.wrap("${info.pengZuGan}　${info.pengZuZhi}", pzPaint, CONTENT_W)
        val pzBlockH = 34f + 10f + pzLines.size * 46f
        val card2H = CARD_PAD_Y + kvH + dividerH + pzBlockH + CARD_PAD_Y
        val card2 = CardBox(cy, card2H)
        cy += card2H + 32f

        // 卡片三：诸神方位 5 列
        val godRowH = 34f + 6f + 48f
        val card3H = CARD_PAD_Y + 34f + 16f + godRowH + CARD_PAD_Y
        val card3 = CardBox(cy, card3H)
        cy += card3H + 32f

        // 卡片四：十二时辰吉凶 6 × 2
        val times = TimeLuck.of(info)
        val gridRows = 2
        val cellH = 88f
        val gridH = gridRows * cellH + (gridRows - 1) * 12f
        val card4H = CARD_PAD_Y + 44f + 20f + gridH + CARD_PAD_Y
        val card4 = CardBox(cy, card4H)
        cy += card4H + 44f

        val footerTop = cy
        val contentBottom = footerTop + 57f
        return Layout(
            headerBottom = headerBottom,
            yiRows = yiRows,
            jiRows = jiRows,
            huangli = kv,
            huangliLuck = huangliLuck,
            huangliValueSize = valueSizes,
            pzLines = pzLines,
            times = times,
            lunarSize = lunarSize,
            card1 = card1,
            card2 = card2,
            card3 = card3,
            card4 = card4,
            footerTop = footerTop,
            contentBottom = contentBottom
        )
    }

    // ---------------------------------------------------------------------
    // 绘制：复用 measure 的布局结果
    // ---------------------------------------------------------------------

    private fun draw(canvas: Canvas, l: Layout, p: Palette, info: DayInfo, date: LocalDate) {
        val h = maxOf(1920f, l.contentBottom + BOTTOM_PAD)
        Gfx.bgGradient(canvas, W.toFloat(), h.toFloat(), p)

        val accent = Gfx.color(p.accent)
        val accentB = Gfx.color(p.accentB)
        val text = Gfx.color(p.text)
        val text2 = Gfx.color(p.text2)
        val muted = Gfx.color(p.muted)
        val hair = Gfx.color(p.text, 28)
        val jiHex = if (p.light) "C0392B" else "E2604A"
        val jiColor = Gfx.color(jiHex)
        val accentLine = Gfx.color(p.accent, 115)
        val accentSoft = Gfx.color(p.accent, 28)
        val jiLine = Gfx.color(jiHex, 118)
        val jiSoft = Gfx.color(jiHex, 26)

        // 外框
        Gfx.roundRect(canvas, 28f, 28f, W - 28f, h - 28f, 52f, null, Gfx.color(p.accent, 102), 2.5f)

        val cx = W / 2f

        // ---- 头部 ----
        var y = 118f
        val brandPaint = Gfx.textPaint(muted, 30f, Gfx.sans(true), Paint.Align.CENTER)
        canvas.drawText("知历 · 日签", cx, y + 18f, brandPaint)
        y += 36f + 28f
        val solarPaint = Gfx.textPaint(text, 46f, Gfx.serif(true), Paint.Align.CENTER)
        canvas.drawText("${date.year}年${date.monthValue}月${date.dayOfMonth}日 · 星期${Dates.weekdayCN(date)}", cx, y + 28f, solarPaint)
        y += 56f + 22f

        // 标签胶囊（居中）
        val badge = when {
            info.jieQi.isNotEmpty() -> "节气 · ${info.jieQi}"
            info.festivals.isNotEmpty() -> info.festivals.joinToString(" · ")
            else -> "万年历"
        }
        val badgePaint = Gfx.textPaint(accentB, 30f, Gfx.sans(true))
        val badgeW = badgePaint.measureText(badge) + 30f * 2
        Gfx.pill(canvas, cx - badgeW / 2f, y, badge, badgePaint, accentSoft, accentLine, 30f, 9f)
        y += 58f + 20f

        // 农历大字（超宽按比例缩小）
        val lunarPaint = Gfx.textPaint(text, l.lunarSize, Gfx.serif(true), Paint.Align.CENTER)
        canvas.drawText("${info.lunarMonthCn}${info.lunarDayCn}", cx, y + l.lunarSize * 0.82f, lunarPaint)
        y += l.lunarSize * 1.08f + 20f

        val gzPaint = Gfx.textPaint(text2, 36f, Gfx.sans(false), Paint.Align.CENTER)
        canvas.drawText("${info.yearGz}年 · ${info.monthGz}月 · ${info.dayGz}日 · 属${info.zodiac}", cx, y + 23f, gzPaint)
        y += 46f + 12f
        val moonPaint = Gfx.textPaint(muted, 28f, Gfx.sans(false), Paint.Align.CENTER)
        canvas.drawText("月相 ${info.yueXiang} · 候应 ${info.wuHou}", cx, y + 18f, moonPaint)

        // ---- 卡片一：宜忌 ----
        drawYiJiCard(canvas, l, p, accent, jiColor, accentLine, accentSoft, jiLine, jiSoft, muted, text)

        // ---- 卡片二：黄历 + 彭祖百忌 ----
        drawHuangliCard(canvas, l, p, text, text2, muted, hair)

        // ---- 卡片三：诸神方位 ----
        drawGodsCard(canvas, l, p, info, accentB, muted)

        // ---- 卡片四：十二时辰吉凶 ----
        drawShichenCard(canvas, l, p, text)

        // ---- 页脚：知历印章 + 两侧短线 ----
        val sealPaint = Gfx.textPaint(accentB, 34f, Gfx.serif(true), Paint.Align.CENTER)
        val sealText = "知历"
        val sealW = sealPaint.measureText(sealText) + 18f * 2
        val sealH = 34f + 16f
        val sealTop = l.footerTop
        val sealRect = RectF(cx - sealW / 2f, sealTop, cx + sealW / 2f, sealTop + sealH)
        canvas.drawRoundRect(sealRect, 12f, 12f, Gfx.fill(accentSoft))
        canvas.drawRoundRect(sealRect, 12f, 12f, Gfx.stroke(accentLine, 2f))
        canvas.drawText(sealText, cx, Gfx.centerBaseY(sealPaint, sealTop + sealH / 2f), sealPaint)
        val lineY = sealTop + sealH / 2f
        val lineGap = 20f
        val lineLen = 72f
        canvas.drawLine(cx - sealW / 2f - lineGap - lineLen, lineY, cx - sealW / 2f - lineGap, lineY, Gfx.stroke(accentLine, 2f))
        canvas.drawLine(cx + sealW / 2f + lineGap, lineY, cx + sealW / 2f + lineGap + lineLen, lineY, Gfx.stroke(accentLine, 2f))
    }

    private fun cardRect(top: Float, height: Float): RectF =
        RectF(CARD_X, top, CARD_X + CARD_W, top + height)

    private fun drawYiJiCard(
        canvas: Canvas, l: Layout, p: Palette,
        accent: Int, jiColor: Int, accentLine: Int, accentSoft: Int,
        jiLine: Int, jiSoft: Int, muted: Int, text: Int
    ) {
        val box = l.card1
        Gfx.roundRect(canvas, cardRect(box.top, box.height).left, box.top,
            cardRect(box.top, box.height).right, box.top + box.height, 34f,
            Gfx.color(p.panel, 190), Gfx.color(p.text, 28), 2.5f)

        val innerX = CARD_X + CARD_PAD_X
        var blockTop = box.top + CARD_PAD_Y
        val headH = 48f

        drawHeadRow(canvas, innerX, blockTop, headH, "宜", "今日所宜", accent, accentLine, accentSoft, text)
        var chipsTop = blockTop + headH + 20f
        drawChips(canvas, l.yiRows, chipsTop, innerX, 32f, 18f, 10f, 12f, accent, accentLine, accentSoft, muted)

        val dividerTop = chipsTop + chipsHeight(l.yiRows) + 26f
        canvas.drawLine(innerX, dividerTop, innerX + CONTENT_W, dividerTop, Gfx.stroke(Gfx.color(p.text, 28), 2f))

        blockTop = dividerTop + 26f
        drawHeadRow(canvas, innerX, blockTop, headH, "忌", "今日所忌", jiColor, jiLine, jiSoft, text)
        chipsTop = blockTop + headH + 20f
        drawChips(canvas, l.jiRows, chipsTop, innerX, 32f, 18f, 10f, 12f, jiColor, jiLine, jiSoft, muted)
    }

    private fun drawHeadRow(
        canvas: Canvas, x: Float, top: Float, headH: Float, badgeText: String, title: String,
        badgeColor: Int, badgeLine: Int, badgeSoft: Int, text: Int
    ) {
        val r = 24f
        val circle = RectF(x, top + (headH - r * 2) / 2f, x + r * 2, top + (headH - r * 2) / 2f + r * 2)
        canvas.drawRoundRect(circle, r, r, Gfx.fill(badgeSoft))
        canvas.drawRoundRect(circle, r, r, Gfx.stroke(badgeLine, 2f))
        val badgePaint = Gfx.textPaint(badgeColor, 28f, Gfx.serif(true), Paint.Align.CENTER)
        canvas.drawText(badgeText, circle.centerX(), Gfx.centerBaseY(badgePaint, circle.centerY()), badgePaint)
        val titlePaint = Gfx.textPaint(text, 36f, Gfx.sans(true))
        canvas.drawText(title, x + r * 2 + 16f, Gfx.centerBaseY(titlePaint, top + headH / 2f), titlePaint)
    }

    private fun chipsHeight(rows: List<ChipRow>): Float {
        if (rows.isEmpty()) return 36f
        val paint = Gfx.textPaint(0, 32f, Gfx.sans(false))
        val chipH = (paint.descent() - paint.ascent()) + 10f * 2
        return rows.size * chipH + (rows.size - 1) * 12f
    }

    private fun drawChips(
        canvas: Canvas, rows: List<ChipRow>, top: Float, innerX: Float,
        chipSize: Float, padH: Float, padV: Float, gap: Float,
        chipColor: Int, chipLine: Int, chipSoft: Int, muted: Int
    ) {
        val paint = Gfx.textPaint(chipColor, chipSize, Gfx.sans(false))
        val chipH = (paint.descent() - paint.ascent()) + padV * 2
        if (rows.isEmpty()) {
            val nonePaint = Gfx.textPaint(muted, 32f, Gfx.sans(false))
            canvas.drawText("无", innerX, top + chipH / 2f, nonePaint)
            return
        }
        rows.forEachIndexed { rowIdx, row ->
            var x = innerX
            val rowTop = top + rowIdx * (chipH + gap)
            for (term in row.terms) {
                val w = paint.measureText(term) + padH * 2
                val rect = RectF(x, rowTop, x + w, rowTop + chipH)
                canvas.drawRoundRect(rect, 16f, 16f, Gfx.fill(chipSoft))
                canvas.drawRoundRect(rect, 16f, 16f, Gfx.stroke(chipLine, 2f))
                canvas.drawText(term, x + padH, Gfx.centerBaseY(paint, rowTop + chipH / 2f), paint)
                x += w + gap
            }
        }
    }

    private fun drawHuangliCard(
        canvas: Canvas, l: Layout, p: Palette, text: Int, text2: Int, muted: Int, hair: Int
    ) {
        val box = l.card2
        Gfx.roundRect(canvas, CARD_X, box.top, CARD_X + CARD_W, box.top + box.height, 34f,
            Gfx.color(p.panel, 190), hair, 2.5f)
        val innerX = CARD_X + CARD_PAD_X
        val colW = 412f
        val colGap = 56f
        val rowH = 34f + 6f + 48f
        val rowGap = 24f

        val labelPaint = Gfx.textPaint(muted, 27f, Gfx.sans(false))
        l.huangli.forEachIndexed { i, (k, v) ->
            val col = i % 2
            val row = i / 2
            val x = innerX + col * (colW + colGap)
            val rowTop = box.top + CARD_PAD_Y + row * (rowH + rowGap)
            canvas.drawText(k, x, rowTop + 34f, labelPaint)
            val luckFlag = l.huangliLuck[i]
            val valueColor = when (luckFlag) {
                true -> Gfx.color(LuckColors.goodHex(p.light))
                false -> Gfx.color(LuckColors.badHex(p.light))
                null -> text
            }
            val valuePaint = Gfx.textPaint(valueColor, l.huangliValueSize[i], Gfx.sans(true))
            canvas.drawText(v, x, rowTop + 34f + 6f + 48f, valuePaint)
        }

        val kvRows = (l.huangli.size + 1) / 2
        val kvH = kvRows * rowH + (kvRows - 1) * rowGap
        val dividerTop = box.top + CARD_PAD_Y + kvH + 26f
        canvas.drawLine(innerX, dividerTop, innerX + CONTENT_W, dividerTop, Gfx.stroke(hair, 2f))

        val pzLabelPaint = Gfx.textPaint(muted, 27f, Gfx.sans(false))
        canvas.drawText("彭祖百忌", innerX, dividerTop + 26f + 34f, pzLabelPaint)
        val pzPaint = Gfx.textPaint(text2, 34f, Gfx.sans(false))
        l.pzLines.forEachIndexed { lineIdx, line ->
            canvas.drawText(line, innerX, dividerTop + 26f + 34f + 10f + lineIdx * 46f + 30f, pzPaint)
        }
    }

    private fun drawGodsCard(canvas: Canvas, l: Layout, p: Palette, info: DayInfo, accentB: Int, muted: Int) {
        val box = l.card3
        Gfx.roundRect(canvas, CARD_X, box.top, CARD_X + CARD_W, box.top + box.height, 34f,
            Gfx.color(p.panel, 190), Gfx.color(p.text, 28), 2.5f)
        val innerX = CARD_X + CARD_PAD_X
        val labelPaint = Gfx.textPaint(muted, 27f, Gfx.sans(false))
        canvas.drawText("诸神方位", innerX, box.top + CARD_PAD_Y + 34f, labelPaint)

        val gods = listOf(
            "喜神" to info.xiShen, "财神" to info.caiShen, "福神" to info.fuShen,
            "阳贵" to info.yangGui, "阴贵" to info.yinGui
        )
        val colW = CONTENT_W / 5
        val valuePaint = Gfx.textPaint(accentB, 40f, Gfx.serif(true), Paint.Align.CENTER)
        val godLabelPaint = Gfx.textPaint(muted, 26f, Gfx.sans(false), Paint.Align.CENTER)
        val rowTop = box.top + CARD_PAD_Y + 34f + 16f
        gods.forEachIndexed { i, (k, v) ->
            val gx = innerX + colW * (i + 0.5f)
            canvas.drawText(k, gx, rowTop + 34f, godLabelPaint)
            canvas.drawText(v, gx, rowTop + 34f + 6f + 48f, valuePaint)
        }
    }

    private fun drawShichenCard(
        canvas: Canvas, l: Layout, p: Palette, text: Int
    ) {
        val box = l.card4
        Gfx.roundRect(canvas, CARD_X, box.top, CARD_X + CARD_W, box.top + box.height, 34f,
            Gfx.color(p.panel, 190), Gfx.color(p.text, 28), 2.5f)
        val innerX = CARD_X + CARD_PAD_X

        val goodHex = LuckColors.goodHex(p.light)
        val badHex = LuckColors.badHex(p.light)
        val titlePaint = Gfx.textPaint(text, 36f, Gfx.sans(true))
        canvas.drawText("十二时辰吉凶", innerX, box.top + CARD_PAD_Y + 30f, titlePaint)
        val goodCount = TimeLuck.goodCount(l.times)
        val countPaint = Gfx.textPaint(Gfx.color(goodHex), 28f, Gfx.sans(false), Paint.Align.RIGHT)
        canvas.drawText("吉时 $goodCount 个", innerX + CONTENT_W, box.top + CARD_PAD_Y + 30f, countPaint)

        val gridTop = box.top + CARD_PAD_Y + 44f + 20f
        val cellW = (CONTENT_W - 5 * 12f) / 6
        val cellH = 88f
        l.times.forEachIndexed { i, t ->
            val col = i % 6
            val row = i / 6
            val x = innerX + col * (cellW + 12f)
            val y = gridTop + row * (cellH + 12f)
            val luckHex = if (t.isGood) goodHex else badHex
            val cellColor = Gfx.color(luckHex)
            val cellSoft = Gfx.color(luckHex, if (t.isGood) 30 else 28)
            val cellLine = Gfx.color(luckHex, 122)
            val rect = RectF(x, y, x + cellW, y + cellH)
            canvas.drawRoundRect(rect, 16f, 16f, Gfx.fill(cellSoft))
            canvas.drawRoundRect(rect, 16f, 16f, Gfx.stroke(cellLine, 2f))
            val zhiPaint = Gfx.textPaint(cellColor, 34f, Gfx.serif(true), Paint.Align.CENTER)
            canvas.drawText("${t.zhi}时", x + cellW / 2f, y + cellH / 2f - 2f, zhiPaint)
            val luckPaint = Gfx.textPaint(cellColor, 24f, Gfx.sans(true), Paint.Align.CENTER)
            canvas.drawText(t.luckLabel, x + cellW / 2f, y + cellH / 2f + 22f, luckPaint)
        }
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
