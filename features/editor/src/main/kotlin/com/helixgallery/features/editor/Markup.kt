// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.features.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.roundToInt

internal enum class MarkKind { Pen, Highlighter, Blur, Pixelate, Text }

/** Um ponto da marcação, em frações (0 a 1) da foto **original** (sem girar nem cortar). */
internal data class MarkPoint(val x: Float, val y: Float)

/** Uma marcação já feita. Fica em frações da foto original, então girar e cortar depois não a desloca. */
internal sealed interface Mark

/** Um traço de [kind]; [width] é fração do lado menor da foto; [color] é ARGB (ignorada em borrar e pixelar). */
internal data class StrokeMark(val kind: MarkKind, val color: Int, val width: Float, val points: List<MarkPoint>) : Mark

/** Um texto: [size] é a altura da letra em fração do lado menor da foto; ([x], [y]) é o centro, em frações da foto original. */
internal data class TextMark(val text: String, val color: Int, val size: Float, val x: Float, val y: Float) : Mark

/** Raio do borrão e tamanho do bloco do pixelado, em fração do lado menor da foto. */
private const val BLUR_RADIUS = 0.015f
private const val PIXEL_BLOCK = 0.012f

/** Desenha as [marks] numa cópia de [base] (que não muda). A prévia e o arquivo salvo usam este mesmo código. */
internal fun applyMarks(base: Bitmap, marks: List<Mark>): Bitmap {
    val out = base.copy(Bitmap.Config.ARGB_8888, true) ?: return base
    val canvas = Canvas(out)
    for (mark in marks) {
        when (mark) {
            is StrokeMark -> drawStroke(canvas, out, mark)
            is TextMark -> drawText(canvas, out, mark)
        }
    }
    return out
}

private fun strokePath(points: List<MarkPoint>, w: Float, h: Float): Path {
    val path = Path()
    path.moveTo(points[0].x * w, points[0].y * h)
    if (points.size == 1) {
        path.lineTo(points[0].x * w + 0.1f, points[0].y * h)
        return path
    }
    for (i in 1 until points.size) {
        val prev = points[i - 1]
        val cur = points[i]
        path.quadTo(prev.x * w, prev.y * h, (prev.x + cur.x) / 2f * w, (prev.y + cur.y) / 2f * h)
    }
    path.lineTo(points.last().x * w, points.last().y * h)
    return path
}

private fun drawStroke(canvas: Canvas, bitmap: Bitmap, mark: StrokeMark) {
    if (mark.points.isEmpty()) return
    val w = bitmap.width.toFloat()
    val h = bitmap.height.toFloat()
    val path = strokePath(mark.points, w, h)
    val width = max(1f, mark.width * minOf(w, h))
    when (mark.kind) {
        MarkKind.Pen, MarkKind.Highlighter -> {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = if (mark.kind == MarkKind.Highlighter) Paint.Cap.SQUARE else Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = width
                color = mark.color
            }
            canvas.drawPath(path, paint)
        }
        MarkKind.Blur, MarkKind.Pixelate -> cover(canvas, bitmap, path, width, mark.kind)
        MarkKind.Text -> Unit
    }
}

private fun textLayout(mark: TextMark, w: Float, h: Float): StaticLayout {
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mark.color
        textSize = max(8f, mark.size * minOf(w, h))
        typeface = Typeface.DEFAULT_BOLD
    }
    val width = ceil(minOf(StaticLayout.getDesiredWidth(mark.text, paint), max(1f, w * 0.9f))).toInt().coerceAtLeast(1)
    return StaticLayout.Builder.obtain(mark.text, 0, mark.text.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .build()
}

/** Largura e altura do texto em frações de uma foto de [w] x [h] pixels (para saber onde a pessoa tocou). */
internal fun textExtent(mark: TextMark, w: Float, h: Float): Pair<Float, Float> {
    val layout = textLayout(mark, w, h)
    return layout.width / w to layout.height / h
}

/** O índice do último texto de [marks] que cobre o ponto ([x], [y]) (frações da foto), com uma folga para o dedo. */
internal fun hitText(marks: List<Mark>, x: Float, y: Float, w: Float, h: Float): Int? {
    for (i in marks.indices.reversed()) {
        val mark = marks[i] as? TextMark ?: continue
        if (mark.text.isBlank()) continue
        val (ew, eh) = textExtent(mark, w, h)
        if (kotlin.math.abs(x - mark.x) <= ew / 2f + 0.03f && kotlin.math.abs(y - mark.y) <= eh / 2f + 0.03f) return i
    }
    return null
}

private fun drawText(canvas: Canvas, bitmap: Bitmap, mark: TextMark) {
    if (mark.text.isBlank()) return
    val w = bitmap.width.toFloat()
    val h = bitmap.height.toFloat()
    val layout = textLayout(mark, w, h)
    canvas.save()
    canvas.translate(mark.x * w - layout.width / 2f, mark.y * h - layout.height / 2f)
    layout.draw(canvas)
    canvas.restore()
}

/** Borra ou pixela só o que o traço cobre: refaz o trecho da foto e o recorta pela máscara do traço. */
private fun cover(canvas: Canvas, bitmap: Bitmap, path: Path, width: Float, kind: MarkKind) {
    val bounds = RectF()
    path.computeBounds(bounds, true)
    val pad = width / 2f + 2f
    val region = Rect(
        floor(bounds.left - pad).toInt().coerceAtLeast(0),
        floor(bounds.top - pad).toInt().coerceAtLeast(0),
        ceil(bounds.right + pad).toInt().coerceAtMost(bitmap.width),
        ceil(bounds.bottom + pad).toInt().coerceAtMost(bitmap.height),
    )
    if (region.width() < 1 || region.height() < 1) return
    val side = minOf(bitmap.width, bitmap.height).toFloat()
    val piece = Bitmap.createBitmap(bitmap, region.left, region.top, region.width(), region.height())
    val effect = if (kind == MarkKind.Blur) blurred(piece, side * BLUR_RADIUS) else pixelated(piece, side * PIXEL_BLOCK)
    val layer = canvas.saveLayer(RectF(region), null)
    val mask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = width
        color = Color.WHITE
    }
    canvas.drawPath(path, mask)
    val keep = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN) }
    canvas.drawBitmap(effect, region.left.toFloat(), region.top.toFloat(), keep)
    canvas.restoreToCount(layer)
    if (effect !== piece) effect.recycle()
    if (piece !== bitmap) piece.recycle()
}

private fun halved(src: Bitmap): Bitmap =
    Bitmap.createScaledBitmap(src, max(1, src.width / 2), max(1, src.height / 2), true)

/** Borrão: encolhe pela metade várias vezes (cada passo faz a média) e volta ao tamanho com suavização. */
private fun blurred(src: Bitmap, radius: Float): Bitmap {
    val steps = ceil(log2(max(2f, radius))).toInt().coerceIn(1, 6)
    var cur = src
    repeat(steps) {
        val next = halved(cur)
        if (cur !== src && cur !== next) cur.recycle()
        cur = next
    }
    val up = Bitmap.createScaledBitmap(cur, src.width, src.height, true)
    if (cur !== src && cur !== up) cur.recycle()
    return up
}

/** Pixelado: tira a média em blocos de [block] pixels e volta ao tamanho sem suavizar. */
private fun pixelated(src: Bitmap, block: Float): Bitmap {
    val b = max(2f, block)
    val sw = max(1, (src.width / b).roundToInt())
    val sh = max(1, (src.height / b).roundToInt())
    var cur = src
    while (cur.width / 2 >= sw && cur.height / 2 >= sh) {
        val next = halved(cur)
        if (cur !== src && cur !== next) cur.recycle()
        cur = next
    }
    val small = Bitmap.createScaledBitmap(cur, sw, sh, true)
    if (cur !== src && cur !== small) cur.recycle()
    val up = Bitmap.createScaledBitmap(small, src.width, src.height, false)
    if (small !== src && small !== up) small.recycle()
    return up
}
