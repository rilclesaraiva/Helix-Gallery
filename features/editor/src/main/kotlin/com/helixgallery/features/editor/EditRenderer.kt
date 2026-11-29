// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.features.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect

/**
 * Aplica as edições: desenha as marcações, gira e espelha, corta pela moldura e passa a matriz de cor. A prévia e o arquivo
 * salvo usam este mesmo código (o que se vê é o que se salva). [maxSide] limita o lado maior do resultado.
 */
internal fun renderEdit(source: Bitmap, params: EditParams, maxSide: Int? = null): Bitmap {
    val marked = if (params.marks.isEmpty()) source else applyMarks(source, params.marks)
    val matrix = Matrix().apply {
        postRotate(90f * (params.rotationSteps.mod(4)))
        if (params.flipHorizontal) postScale(-1f, 1f)
    }
    val rotated = if (matrix.isIdentity) {
        marked
    } else {
        Bitmap.createBitmap(marked, 0, 0, marked.width, marked.height, matrix, true)
    }
    val crop = cropRect(rotated.width, rotated.height, params.crop)
    var outW = crop.width
    var outH = crop.height
    if (maxSide != null && maxOf(outW, outH) > maxSide) {
        val scale = maxSide.toFloat() / maxOf(outW, outH)
        outW = (outW * scale).toInt().coerceAtLeast(1)
        outH = (outH * scale).toInt().coerceAtLeast(1)
    }
    val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix(colorMatrix(params)))
    }
    Canvas(out).drawBitmap(
        rotated,
        Rect(crop.left, crop.top, crop.left + crop.width, crop.top + crop.height),
        Rect(0, 0, outW, outH),
        paint,
    )
    // As cópias intermediárias não servem mais (a original nunca é liberada aqui).
    if (rotated !== source && rotated !== marked) rotated.recycle()
    if (marked !== source) marked.recycle()
    return out
}
