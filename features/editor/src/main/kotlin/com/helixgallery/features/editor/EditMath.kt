// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.features.editor

import kotlin.math.roundToInt

internal enum class EditFilter { None, Mono, Sepia, Vivid, Cool, Warm, Fade }

/** Proporção do corte. [Free] (o padrão) não trava nada; as demais travam nos valores fixos de [ratio] (largura / altura). */
internal enum class CropAspect(val ratio: Float?) {
    Free(null), Square(1f), FourThree(4f / 3f), ThreeFour(3f / 4f), SixteenNine(16f / 9f), NineSixteen(9f / 16f);

    /** A mesma proporção depois de girar a foto um quarto de volta (4:3 vira 3:4). */
    fun swapped(): CropAspect = when (this) {
        FourThree -> ThreeFour
        ThreeFour -> FourThree
        SixteenNine -> NineSixteen
        NineSixteen -> SixteenNine
        else -> this
    }

    /** Largura / altura que a moldura precisa ter (null = livre). */
    fun lockRatio(): Float? = ratio
}

/**
 * A moldura do corte, em frações (0 a 1) da foto **já girada e espelhada**, do jeito que a pessoa a vê.
 */
internal data class CropFrame(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    val isFull: Boolean get() = left <= 0.0005f && top <= 0.0005f && right >= 0.9995f && bottom >= 0.9995f

    /** Move a moldura inteira, sem sair da foto e sem mudar o tamanho. */
    fun movedBy(dx: Float, dy: Float): CropFrame {
        val l = (left + dx).coerceIn(0f, 1f - width)
        val t = (top + dy).coerceIn(0f, 1f - height)
        return CropFrame(l, t, l + width, t + height)
    }

    /** Aumenta ou diminui a moldura em volta do centro, mantendo a proporção; não muda nada se não couber. */
    fun scaledBy(factor: Float): CropFrame {
        val w = width * factor
        val h = height * factor
        if (w > 1f || h > 1f || w < MIN_SIZE || h < MIN_SIZE) return this
        val l = (centerX - w / 2f).coerceIn(0f, 1f - w)
        val t = (centerY - h / 2f).coerceIn(0f, 1f - h)
        return CropFrame(l, t, l + w, t + h)
    }

    /** A moldura depois de girar a foto um quarto de volta no sentido horário (o mesmo trecho da foto). */
    fun rotatedClockwise(): CropFrame = CropFrame(1f - bottom, left, 1f - top, right)

    fun rotatedCounterClockwise(): CropFrame = CropFrame(top, 1f - right, bottom, 1f - left)

    fun flippedHorizontally(): CropFrame = CropFrame(1f - right, top, 1f - left, bottom)

    companion object {
        val Full = CropFrame(0f, 0f, 1f, 1f)

        /** Menor lado que a moldura pode ter, em fração da foto. */
        const val MIN_SIZE = 0.08f
    }
}

internal enum class CropHandle { TopLeft, Top, TopRight, Right, BottomRight, Bottom, BottomLeft, Left, Move }

/**
 * A moldura depois de arrastar [handle] por ([dx], [dy]) (frações da foto, somadas desde o começo do gesto).
 * Com [ratio] (largura / altura em pixels), a proporção é mantida e só os cantos valem; sem ele, cada lado é livre.
 */
internal fun CropFrame.dragged(handle: CropHandle, dx: Float, dy: Float, ratio: Float?, imageW: Float, imageH: Float): CropFrame {
    if (handle == CropHandle.Move) return movedBy(dx, dy)
    val min = CropFrame.MIN_SIZE
    val moveLeft = handle == CropHandle.TopLeft || handle == CropHandle.BottomLeft || handle == CropHandle.Left
    val moveRight = handle == CropHandle.TopRight || handle == CropHandle.BottomRight || handle == CropHandle.Right
    val moveTop = handle == CropHandle.TopLeft || handle == CropHandle.TopRight || handle == CropHandle.Top
    val moveBottom = handle == CropHandle.BottomLeft || handle == CropHandle.BottomRight || handle == CropHandle.Bottom
    if (ratio == null) {
        var l = left
        var t = top
        var r = right
        var b = bottom
        if (moveLeft) l = (left + dx).coerceIn(0f, r - min)
        if (moveRight) r = (right + dx).coerceIn(l + min, 1f)
        if (moveTop) t = (top + dy).coerceIn(0f, b - min)
        if (moveBottom) b = (bottom + dy).coerceIn(t + min, 1f)
        return CropFrame(l, t, r, b)
    }
    val isCorner = (moveLeft || moveRight) && (moveTop || moveBottom)
    if (!isCorner) return this
    // O canto oposto fica parado; o arrastado define o maior retângulo da proporção que cabe até ele.
    val anchorX = if (moveLeft) right else left
    val anchorY = if (moveTop) bottom else top
    val signX = if (moveLeft) -1f else 1f
    val signY = if (moveTop) -1f else 1f
    val cornerX = (if (moveLeft) left else right) + dx
    val cornerY = (if (moveTop) top else bottom) + dy
    val ratioN = ratio * imageH / imageW // largura / altura em frações da foto
    val maxW = if (signX > 0) 1f - anchorX else anchorX
    val maxH = if (signY > 0) 1f - anchorY else anchorY
    var w = ((cornerX - anchorX) * signX).coerceAtLeast(0f)
    var h = ((cornerY - anchorY) * signY).coerceAtLeast(0f)
    if (w / ratioN > h) w = h * ratioN else h = w / ratioN
    if (w < min) {
        w = min
        h = w / ratioN
    }
    if (h < min) {
        h = min
        w = h * ratioN
    }
    val fit = minOf(1f, maxW / w, maxH / h)
    w *= fit
    h *= fit
    val l = if (signX > 0) anchorX else anchorX - w
    val t = if (signY > 0) anchorY else anchorY - h
    return CropFrame(l, t, l + w, t + h)
}

/** O maior retângulo da proporção [ratio] que cabe na foto, com o centro o mais perto possível do da moldura. */
internal fun CropFrame.fittedToRatio(ratio: Float, imageW: Float, imageH: Float): CropFrame {
    val ratioN = ratio * imageH / imageW
    var w = 1f
    var h = w / ratioN
    if (h > 1f) {
        h = 1f
        w = h * ratioN
    }
    val l = (centerX - w / 2f).coerceIn(0f, 1f - w)
    val t = (centerY - h / 2f).coerceIn(0f, 1f - h)
    return CropFrame(l, t, l + w, t + h)
}

/**
 * Onde um ponto da foto como a pessoa a vê ([u], [v] em frações da foto girada e espelhada) cai na foto original.
 * É o caminho inverso de girar [steps] quartos de volta e depois espelhar.
 */
internal fun displayToSource(u: Float, v: Float, steps: Int, flip: Boolean): Pair<Float, Float> {
    var x = if (flip) 1f - u else u
    var y = v
    repeat(steps.mod(4)) {
        // Desfaz um quarto de volta no sentido horário: (u, v) vem de (x, y) = (v, 1 - u).
        val nx = y
        val ny = 1f - x
        x = nx
        y = ny
    }
    return x to y
}

/** As dimensões da foto (largura, altura) depois de [steps] quartos de volta. */
internal fun displaySize(width: Float, height: Float, steps: Int): Pair<Float, Float> =
    if (steps.mod(2) == 0) width to height else height to width

/**
 * Quanto ampliar uma área de [w] x [h] girada em [degrees] para ela caber numa caixa de [boxW] x [boxH]
 * (a caixa que envolve o retângulo girado).
 */
internal fun fitScale(boxW: Float, boxH: Float, w: Float, h: Float, degrees: Float): Float {
    val rad = Math.toRadians(degrees.toDouble())
    val c = kotlin.math.abs(kotlin.math.cos(rad)).toFloat()
    val s = kotlin.math.abs(kotlin.math.sin(rad)).toFloat()
    val bw = w * c + h * s
    val bh = w * s + h * c
    return minOf(boxW / bw, boxH / bh)
}

internal data class EditParams(
    /** Quartos de volta; cresce e diminui sem limite (o app anima a diferença), vale `mod 4`. */
    val rotationSteps: Int = 0,
    val flipHorizontal: Boolean = false,
    val aspect: CropAspect = CropAspect.Free,
    val crop: CropFrame = CropFrame.Full,
    /** -1 a 1. */
    val brightness: Float = 0f,
    /** 0,5 a 1,5 (1 = igual). */
    val contrast: Float = 1f,
    /** 0 a 2 (1 = igual). */
    val saturation: Float = 1f,
    val filter: EditFilter = EditFilter.None,
    /** Caneta, realce, borrão e pixelado, na ordem em que foram feitos. */
    val marks: List<Mark> = emptyList(),
) {
    val isUnchanged: Boolean
        get() = copy(rotationSteps = rotationSteps.mod(4), aspect = CropAspect.Free, crop = if (crop.isFull) CropFrame.Full else crop) == EditParams()

    /** Gira [clockwise] (do jeito que a pessoa vê); a moldura acompanha o mesmo trecho da foto. */
    fun rotated(clockwise: Boolean): EditParams {
        // A rotação é guardada antes do espelho: com a foto espelhada, o sentido que se vê é o contrário.
        val delta = if (clockwise != flipHorizontal) 1 else -1
        return copy(
            rotationSteps = rotationSteps + delta,
            crop = if (clockwise) crop.rotatedClockwise() else crop.rotatedCounterClockwise(),
            aspect = aspect.swapped(),
        )
    }

    fun flipped(): EditParams = copy(flipHorizontal = !flipHorizontal, crop = crop.flippedHorizontally())

    /** Escolhe a proporção; se for travada, a moldura vai para o maior retângulo dela (a pessoa move depois). */
    fun withAspect(choice: CropAspect, sourceW: Float, sourceH: Float): EditParams {
        val (w, h) = displaySize(sourceW, sourceH, rotationSteps)
        val ratio = choice.lockRatio() ?: return copy(aspect = choice)
        return copy(aspect = choice, crop = crop.fittedToRatio(ratio, w, h))
    }
}

internal data class CropRect(val left: Int, val top: Int, val width: Int, val height: Int)

/** A moldura em pixels de uma foto de [width] x [height] (já girada). */
internal fun cropRect(width: Int, height: Int, frame: CropFrame): CropRect {
    val l = (frame.left * width).roundToInt().coerceIn(0, width - 1)
    val t = (frame.top * height).roundToInt().coerceIn(0, height - 1)
    val r = (frame.right * width).roundToInt().coerceIn(l + 1, width)
    val b = (frame.bottom * height).roundToInt().coerceIn(t + 1, height)
    return CropRect(l, t, r - l, b - t)
}

private val IDENTITY = floatArrayOf(
    1f, 0f, 0f, 0f, 0f,
    0f, 1f, 0f, 0f, 0f,
    0f, 0f, 1f, 0f, 0f,
    0f, 0f, 0f, 1f, 0f,
)

/** A matriz que aplica [a] e depois [b] (formato 4x5 do Android: linhas R, G, B, A; a quinta coluna soma). */
internal fun thenApply(a: FloatArray, b: FloatArray): FloatArray {
    val out = FloatArray(20)
    for (i in 0 until 4) {
        for (j in 0 until 5) {
            var sum = 0f
            for (k in 0 until 4) sum += b[i * 5 + k] * a[k * 5 + j]
            if (j == 4) sum += b[i * 5 + 4]
            out[i * 5 + j] = sum
        }
    }
    return out
}

internal fun saturationMatrix(s: Float): FloatArray = floatArrayOf(
    0.213f + 0.787f * s, 0.715f - 0.715f * s, 0.072f - 0.072f * s, 0f, 0f,
    0.213f - 0.213f * s, 0.715f + 0.285f * s, 0.072f - 0.072f * s, 0f, 0f,
    0.213f - 0.213f * s, 0.715f - 0.715f * s, 0.072f + 0.928f * s, 0f, 0f,
    0f, 0f, 0f, 1f, 0f,
)

private fun contrastMatrix(c: Float): FloatArray {
    val t = 128f * (1f - c)
    return floatArrayOf(
        c, 0f, 0f, 0f, t,
        0f, c, 0f, 0f, t,
        0f, 0f, c, 0f, t,
        0f, 0f, 0f, 1f, 0f,
    )
}

private fun brightnessMatrix(b: Float): FloatArray {
    val t = b * 255f
    return floatArrayOf(
        1f, 0f, 0f, 0f, t,
        0f, 1f, 0f, 0f, t,
        0f, 0f, 1f, 0f, t,
        0f, 0f, 0f, 1f, 0f,
    )
}

private fun scaleMatrix(r: Float, g: Float, b: Float): FloatArray = floatArrayOf(
    r, 0f, 0f, 0f, 0f,
    0f, g, 0f, 0f, 0f,
    0f, 0f, b, 0f, 0f,
    0f, 0f, 0f, 1f, 0f,
)

internal fun filterMatrix(filter: EditFilter): FloatArray = when (filter) {
    EditFilter.None -> IDENTITY
    EditFilter.Mono -> saturationMatrix(0f)
    EditFilter.Sepia -> floatArrayOf(
        0.393f, 0.769f, 0.189f, 0f, 0f,
        0.349f, 0.686f, 0.168f, 0f, 0f,
        0.272f, 0.534f, 0.131f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )
    EditFilter.Vivid -> thenApply(saturationMatrix(1.4f), contrastMatrix(1.1f))
    EditFilter.Cool -> scaleMatrix(0.92f, 1f, 1.1f)
    EditFilter.Warm -> scaleMatrix(1.1f, 1f, 0.9f)
    EditFilter.Fade -> thenApply(thenApply(saturationMatrix(0.8f), contrastMatrix(0.85f)), brightnessMatrix(0.05f))
}

/** O filtro e depois saturação, contraste e brilho, numa matriz só. */
internal fun colorMatrix(p: EditParams): FloatArray {
    var m = filterMatrix(p.filter)
    m = thenApply(m, saturationMatrix(p.saturation))
    m = thenApply(m, contrastMatrix(p.contrast))
    m = thenApply(m, brightnessMatrix(p.brightness))
    return m
}
