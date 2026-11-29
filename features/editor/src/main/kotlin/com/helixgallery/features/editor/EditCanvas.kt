// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.features.editor

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.helixgallery.core.designsystem.theme.helixEffectsSpec
import com.helixgallery.core.designsystem.theme.helixSpatialSpec
import kotlin.math.abs

/** Onde a foto (em frações 0 a 1 da foto já girada) cai na tela. */
private class Geo(
    val cx: Float,
    val cy: Float,
    val k: Float,
    val w: Float,
    val h: Float,
    val viewCx: Float,
    val viewCy: Float,
) {
    fun toScreen(nx: Float, ny: Float) = Offset(cx + k * (nx - viewCx) * w, cy + k * (ny - viewCy) * h)

    /** O caminho inverso de [toScreen]: onde um ponto da tela cai na foto (frações da foto girada). */
    fun toDisplay(p: Offset): Offset = Offset(viewCx + (p.x - cx) / (k * w), viewCy + (p.y - cy) / (k * h))
}

/** Onde um ponto da tela cai na foto original (frações), desfazendo o giro e o espelho de [params]. */
private fun Geo.toSource(screen: Offset, params: EditParams): MarkPoint {
    val d = toDisplay(screen)
    val (x, y) = displayToSource(d.x, d.y, params.rotationSteps, params.flipHorizontal)
    return MarkPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
}

/** O que a caneta/pincel da aba Marcação faz: [width] é fração do lado menor da foto. */
internal data class Marking(val kind: MarkKind, val color: Color, val width: Float)

private class PendingStroke(val marking: Marking, val points: List<Offset>, val widthPx: Float)

private fun smoothPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x, points[0].y)
    if (points.size == 1) {
        path.lineTo(points[0].x + 0.1f, points[0].y)
        return path
    }
    for (i in 1 until points.size) {
        val prev = points[i - 1]
        val cur = points[i]
        path.quadraticTo(prev.x, prev.y, (prev.x + cur.x) / 2f, (prev.y + cur.y) / 2f)
    }
    path.lineTo(points.last().x, points.last().y)
    return path
}

private fun handlePoints(tl: Offset, br: Offset, free: Boolean): List<Pair<CropHandle, Offset>> {
    val mx = (tl.x + br.x) / 2f
    val my = (tl.y + br.y) / 2f
    val corners = listOf(
        CropHandle.TopLeft to tl,
        CropHandle.TopRight to Offset(br.x, tl.y),
        CropHandle.BottomLeft to Offset(tl.x, br.y),
        CropHandle.BottomRight to br,
    )
    if (!free) return corners
    return corners + listOf(
        CropHandle.Top to Offset(mx, tl.y),
        CropHandle.Bottom to Offset(mx, br.y),
        CropHandle.Left to Offset(tl.x, my),
        CropHandle.Right to Offset(br.x, my),
    )
}

private fun hitTest(pos: Offset, geo: Geo, frame: CropFrame, free: Boolean, radius: Float): CropHandle? {
    val tl = geo.toScreen(frame.left, frame.top)
    val br = geo.toScreen(frame.right, frame.bottom)
    var best: CropHandle? = null
    var bestDistance = radius
    for ((handle, point) in handlePoints(tl, br, free)) {
        val d = (point - pos).getDistance()
        if (d < bestDistance) {
            bestDistance = d
            best = handle
        }
    }
    if (best != null) return best
    return if (pos.x in tl.x..br.x && pos.y in tl.y..br.y) CropHandle.Move else null
}

/**
 * A foto do editor: gira, espelha, corta e põe a cor por cima de [image] direto na tela (sem refazer bitmap),
 * tudo animado. Com [cropping], mostra a foto inteira com a moldura do corte para arrastar; fora disso mostra só
 * o trecho cortado (a moldura "fecha" sobre a foto em mola).
 */
@Composable
internal fun EditCanvas(
    image: ImageBitmap,
    params: EditParams,
    cropping: Boolean,
    onCropChange: (CropFrame) -> Unit,
    modifier: Modifier = Modifier,
    marking: Marking? = null,
    onMark: (StrokeMark) -> Unit = {},
    onTextTap: (point: MarkPoint, index: Int?) -> Unit = { _, _ -> },
    onTextMove: (index: Int, x: Float, y: Float) -> Unit = { _, _, _ -> },
) {
    val spatial: FiniteAnimationSpec<Float> = helixSpatialSpec()
    val effects: FiniteAnimationSpec<Float> = helixEffectsSpec()
    val steps = params.rotationSteps
    val angle by animateFloatAsState(targetValue = steps * 90f, animationSpec = spatial, label = "angle")
    val residual = angle - steps * 90f
    val rotating = abs(residual) > 0.5f
    var dragging by remember { mutableStateOf(false) }
    val frameSpec: FiniteAnimationSpec<Float> = if (dragging || rotating) snap() else spatial

    val view = if (cropping) CropFrame.Full else params.crop
    val viewLeft by animateFloatAsState(view.left, spatial, label = "viewLeft")
    val viewTop by animateFloatAsState(view.top, spatial, label = "viewTop")
    val viewRight by animateFloatAsState(view.right, spatial, label = "viewRight")
    val viewBottom by animateFloatAsState(view.bottom, spatial, label = "viewBottom")
    val frameLeft by animateFloatAsState(params.crop.left, frameSpec, label = "frameLeft")
    val frameTop by animateFloatAsState(params.crop.top, frameSpec, label = "frameTop")
    val frameRight by animateFloatAsState(params.crop.right, frameSpec, label = "frameRight")
    val frameBottom by animateFloatAsState(params.crop.bottom, frameSpec, label = "frameBottom")
    val frameAlpha by animateFloatAsState(if (cropping && !rotating) 1f else 0f, effects, label = "frameAlpha")

    // A mola pode passar um pouco do alvo: o recorte nunca sai da foto.
    val vl = viewLeft.coerceIn(0f, 0.98f)
    val vt = viewTop.coerceIn(0f, 0.98f)
    val vr = viewRight.coerceIn(vl + 0.02f, 1f)
    val vb = viewBottom.coerceIn(vt + 0.02f, 1f)
    val fl = frameLeft.coerceIn(0f, 0.98f)
    val ft = frameTop.coerceIn(0f, 0.98f)
    val fr = frameRight.coerceIn(fl + 0.02f, 1f)
    val fb = frameBottom.coerceIn(ft + 0.02f, 1f)

    val bw = image.width.toFloat()
    val bh = image.height.toFloat()
    val (dw, dh) = displaySize(bw, bh, steps)
    var box by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val inset = with(density) { 16.dp.toPx() }
    val k = fitScale(
        (box.width - 2 * inset).coerceAtLeast(1f),
        (box.height - 2 * inset).coerceAtLeast(1f),
        dw * (vr - vl),
        dh * (vb - vt),
        residual,
    )
    val geo = Geo(box.width / 2f, box.height / 2f, k, dw, dh, (vl + vr) / 2f, (vt + vb) / 2f)
    val colors = remember(params.brightness, params.contrast, params.saturation, params.filter) {
        ColorFilter.colorMatrix(ColorMatrix(colorMatrix(params)))
    }
    // O traço que o dedo está fazendo e os já soltos que ainda esperam a imagem refeita aparecer.
    val live = remember { mutableStateListOf<Offset>() }
    val pending = remember { mutableStateListOf<PendingStroke>() }
    LaunchedEffect(image) { pending.clear() }
    val markingNow by rememberUpdatedState(marking)
    val onMarkNow by rememberUpdatedState(onMark)
    val onTextTapNow by rememberUpdatedState(onTextTap)
    val onTextMoveNow by rememberUpdatedState(onTextMove)
    val geoNow by rememberUpdatedState(geo)
    val paramsNow by rememberUpdatedState(params)
    val onChangeNow by rememberUpdatedState(onCropChange)
    val frameColor = MaterialTheme.colorScheme.primary
    val dimColor = MaterialTheme.colorScheme.scrim
    val free = params.aspect.lockRatio() == null

    val descBigger = stringResource(R.string.editor_crop_bigger)
    val descSmaller = stringResource(R.string.editor_crop_smaller)
    val descUp = stringResource(R.string.editor_crop_up)
    val descDown = stringResource(R.string.editor_crop_down)
    val descLeft = stringResource(R.string.editor_crop_left)
    val descRight = stringResource(R.string.editor_crop_right)
    val a11y = if (cropping) {
        Modifier.semantics {
            customActions = listOf(
                CustomAccessibilityAction(descBigger) { onChangeNow(paramsNow.crop.scaledBy(1.1f)); true },
                CustomAccessibilityAction(descSmaller) { onChangeNow(paramsNow.crop.scaledBy(0.9f)); true },
                CustomAccessibilityAction(descUp) { onChangeNow(paramsNow.crop.movedBy(0f, -0.05f)); true },
                CustomAccessibilityAction(descDown) { onChangeNow(paramsNow.crop.movedBy(0f, 0.05f)); true },
                CustomAccessibilityAction(descLeft) { onChangeNow(paramsNow.crop.movedBy(-0.05f, 0f)); true },
                CustomAccessibilityAction(descRight) { onChangeNow(paramsNow.crop.movedBy(0.05f, 0f)); true },
            )
        }
    } else {
        Modifier
    }

    Canvas(
        modifier
            .fillMaxSize()
            .onSizeChanged { box = it }
            .then(a11y)
            .pointerInput(marking?.kind == MarkKind.Text) {
                if (markingNow?.kind != MarkKind.Text) return@pointerInput
                detectTapGestures(
                    onTap = { pos ->
                        val p = paramsNow
                        val at = geoNow.toSource(pos, p)
                        onTextTapNow(at, hitText(p.marks, at.x, at.y, image.width.toFloat(), image.height.toFloat()))
                    },
                )
            }
            .pointerInput(marking != null) {
                if (markingNow == null) return@pointerInput
                var dragText: Int? = null
                var grab = MarkPoint(0f, 0f)
                detectDragGestures(
                    onDragStart = { pos ->
                        if (markingNow?.kind == MarkKind.Text) {
                            val p = paramsNow
                            val at = geoNow.toSource(pos, p)
                            val index = hitText(p.marks, at.x, at.y, image.width.toFloat(), image.height.toFloat())
                            dragText = index
                            val text = index?.let { p.marks[it] as? TextMark }
                            if (text != null) grab = MarkPoint(at.x - text.x, at.y - text.y)
                        } else {
                            live.clear()
                            live.add(pos)
                        }
                    },
                    onDragEnd = {
                        if (markingNow?.kind == MarkKind.Text) {
                            dragText = null
                            return@detectDragGestures
                        }
                        val mk = markingNow
                        if (mk != null && live.isNotEmpty()) {
                            val g = geoNow
                            val p = paramsNow
                            val points = live.map { o ->
                                val d = g.toDisplay(o)
                                val (x, y) = displayToSource(d.x, d.y, p.rotationSteps, p.flipHorizontal)
                                MarkPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
                            }
                            val widthPx = mk.width * minOf(image.width, image.height) * g.k
                            pending.add(PendingStroke(mk, live.toList(), widthPx))
                            onMarkNow(StrokeMark(mk.kind, mk.color.toArgb(), mk.width, points))
                        }
                        live.clear()
                    },
                    onDragCancel = {
                        dragText = null
                        live.clear()
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (markingNow?.kind == MarkKind.Text) {
                            val index = dragText ?: return@detectDragGestures
                            val at = geoNow.toSource(change.position, paramsNow)
                            onTextMoveNow(index, (at.x - grab.x).coerceIn(0f, 1f), (at.y - grab.y).coerceIn(0f, 1f))
                        } else {
                            live.add(change.position)
                        }
                    },
                )
            }
            .pointerInput(cropping) {
                if (!cropping) return@pointerInput
                var handle: CropHandle? = null
                var start = CropFrame.Full
                var total = Offset.Zero
                val touchRadius = 28.dp.toPx()
                detectDragGestures(
                    onDragStart = { pos ->
                        val p = paramsNow
                        val (w, h) = displaySize(image.width.toFloat(), image.height.toFloat(), p.rotationSteps)
                        total = Offset.Zero
                        start = p.crop
                        handle = hitTest(pos, geoNow, p.crop, p.aspect.lockRatio() == null, touchRadius)
                        dragging = handle != null
                    },
                    onDragEnd = {
                        handle = null
                        dragging = false
                    },
                    onDragCancel = {
                        handle = null
                        dragging = false
                    },
                    onDrag = { change, amount ->
                        val h = handle ?: return@detectDragGestures
                        change.consume()
                        total += amount
                        val g = geoNow
                        val p = paramsNow
                        val (w, ht) = displaySize(image.width.toFloat(), image.height.toFloat(), p.rotationSteps)
                        onChangeNow(
                            start.dragged(h, total.x / (g.k * g.w), total.y / (g.k * g.h), p.aspect.lockRatio(), w, ht),
                        )
                    },
                )
            },
    ) {
        val viewTl = geo.toScreen(vl, vt)
        val viewBr = geo.toScreen(vr, vb)
        val draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
            withTransform({
                translate(geo.cx, geo.cy)
                scale(geo.k, geo.k, Offset.Zero)
                translate((0.5f - geo.viewCx) * dw, (0.5f - geo.viewCy) * dh)
                scale(if (params.flipHorizontal) -1f else 1f, 1f, Offset.Zero)
                rotate(angle, Offset.Zero)
                translate(-bw / 2f, -bh / 2f)
            }) {
                drawImage(image, colorFilter = colors, filterQuality = FilterQuality.Medium)
            }
        }
        if (rotating) {
            draw()
        } else {
            clipRect(viewTl.x, viewTl.y, viewBr.x, viewBr.y) {
                draw()
                // Pena e realce aparecem já como ficam; borrão e pixelado aparecem só demarcados
                // até o dedo sair e a imagem refeita chegar.
                val mk = markingNow
                for (stroke in pending) drawStrokeOverlay(stroke.marking, stroke.widthPx, stroke.points, frameColor)
                if (mk != null && live.isNotEmpty()) {
                    drawStrokeOverlay(mk, mk.width * minOf(bw, bh) * geo.k, live.toList(), frameColor)
                }
            }
        }

        if (frameAlpha > 0.01f) {
            val alpha = frameAlpha
            val tl = geo.toScreen(fl, ft)
            val br = geo.toScreen(fr, fb)
            val imgTl = geo.toScreen(0f, 0f)
            val imgBr = geo.toScreen(1f, 1f)
            val dim = dimColor.copy(alpha = 0.55f * alpha)
            val fullW = imgBr.x - imgTl.x
            drawRect(dim, imgTl, Size(fullW, (tl.y - imgTl.y).coerceAtLeast(0f)))
            drawRect(dim, Offset(imgTl.x, br.y), Size(fullW, (imgBr.y - br.y).coerceAtLeast(0f)))
            drawRect(dim, Offset(imgTl.x, tl.y), Size((tl.x - imgTl.x).coerceAtLeast(0f), br.y - tl.y))
            drawRect(dim, Offset(br.x, tl.y), Size((imgBr.x - br.x).coerceAtLeast(0f), br.y - tl.y))

            val line = frameColor.copy(alpha = alpha)
            val faint = frameColor.copy(alpha = 0.45f * alpha)
            val thin = 1.dp.toPx()
            for (i in 1..2) {
                val x = tl.x + (br.x - tl.x) * i / 3f
                val y = tl.y + (br.y - tl.y) * i / 3f
                drawLine(faint, Offset(x, tl.y), Offset(x, br.y), thin)
                drawLine(faint, Offset(tl.x, y), Offset(br.x, y), thin)
            }
            drawRect(line, tl, Size(br.x - tl.x, br.y - tl.y), style = Stroke(1.5.dp.toPx()))

            val thick = 4.dp.toPx()
            val arm = 20.dp.toPx()
            for ((handle, p) in handlePoints(tl, br, free)) {
                val dx = if (p.x <= tl.x + 1f) 1f else if (p.x >= br.x - 1f) -1f else 0f
                val dy = if (p.y <= tl.y + 1f) 1f else if (p.y >= br.y - 1f) -1f else 0f
                val corner = (handle == CropHandle.TopLeft || handle == CropHandle.TopRight ||
                    handle == CropHandle.BottomLeft || handle == CropHandle.BottomRight)
                if (corner) {
                    drawLine(line, p, Offset(p.x + dx * arm, p.y), thick, StrokeCap.Round)
                    drawLine(line, p, Offset(p.x, p.y + dy * arm), thick, StrokeCap.Round)
                } else if (dx == 0f) {
                    drawLine(line, Offset(p.x - arm / 2f, p.y), Offset(p.x + arm / 2f, p.y), thick, StrokeCap.Round)
                } else {
                    drawLine(line, Offset(p.x, p.y - arm / 2f), Offset(p.x, p.y + arm / 2f), thick, StrokeCap.Round)
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStrokeOverlay(
    marking: Marking,
    widthPx: Float,
    points: List<Offset>,
    markColor: Color,
) {
    if (marking.kind == MarkKind.Text) return
    val covering = marking.kind == MarkKind.Blur || marking.kind == MarkKind.Pixelate
    val cap = if (marking.kind == MarkKind.Highlighter) StrokeCap.Square else StrokeCap.Round
    drawPath(
        smoothPath(points),
        color = if (covering) markColor.copy(alpha = 0.45f) else marking.color,
        style = Stroke(width = widthPx, cap = cap, join = StrokeJoin.Round),
    )
}
