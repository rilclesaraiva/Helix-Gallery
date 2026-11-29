// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.features.editor

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditMathTest {
    private val identity = floatArrayOf(
        1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f,
    )

    @Test fun defaultParams_giveIdentityMatrix() {
        assertArrayEquals(identity, colorMatrix(EditParams()), 1e-4f)
        assertTrue(EditParams().isUnchanged)
    }

    @Test fun brightness_addsToChannels() {
        val m = colorMatrix(EditParams(brightness = 0.5f))
        assertEquals(127.5f, m[4], 1e-3f)
        assertEquals(127.5f, m[9], 1e-3f)
        assertEquals(127.5f, m[14], 1e-3f)
        assertEquals(0f, m[19], 1e-6f)
    }

    @Test fun monoFilter_makesChannelsEqual() {
        val m = colorMatrix(EditParams(filter = EditFilter.Mono))
        for (j in 0 until 3) {
            assertEquals(m[j], m[5 + j], 1e-4f)
            assertEquals(m[j], m[10 + j], 1e-4f)
        }
    }

    @Test fun thenApply_withIdentityKeepsMatrix() {
        val m = filterMatrix(EditFilter.Sepia)
        assertArrayEquals(m, thenApply(m, identity), 1e-5f)
        assertArrayEquals(m, thenApply(identity, m), 1e-5f)
    }

    @Test fun cropRect_fullFrame_isWholeImage() {
        assertEquals(CropRect(0, 0, 400, 200), cropRect(400, 200, CropFrame.Full))
    }

    @Test fun cropRect_roundsFractionsToPixels() {
        assertEquals(CropRect(100, 50, 200, 100), cropRect(400, 200, CropFrame(0.25f, 0.25f, 0.75f, 0.75f)))
    }

    @Test fun cropRect_neverEmpty() {
        val r = cropRect(100, 100, CropFrame(0.5f, 0.5f, 0.5f, 0.5f))
        assertTrue(r.width >= 1 && r.height >= 1)
    }

    @Test fun movedBy_staysInsideAndKeepsSize() {
        val f = CropFrame(0.2f, 0.2f, 0.6f, 0.6f).movedBy(1f, -1f)
        assertEquals(0.6f, f.left, 1e-5f)
        assertEquals(1f, f.right, 1e-5f)
        assertEquals(0f, f.top, 1e-5f)
        assertEquals(0.4f, f.height, 1e-5f)
    }

    @Test fun rotatedClockwise_thenCounterClockwise_isIdentity() {
        val f = CropFrame(0.1f, 0.2f, 0.5f, 0.9f)
        val back = f.rotatedClockwise().rotatedCounterClockwise()
        assertEquals(f.left, back.left, 1e-5f)
        assertEquals(f.top, back.top, 1e-5f)
        assertEquals(f.right, back.right, 1e-5f)
        assertEquals(f.bottom, back.bottom, 1e-5f)
    }

    @Test fun rotatedClockwise_movesTopLeftToTopRight() {
        // O canto de cima à esquerda da foto vai para o canto de cima à direita.
        val f = CropFrame(0f, 0f, 0.2f, 0.4f).rotatedClockwise()
        assertEquals(CropFrame(0.6f, 0f, 1f, 0.2f), f)
    }

    @Test fun flippedHorizontally_mirrorsLeftAndRight() {
        assertEquals(CropFrame(0.7f, 0.1f, 0.9f, 0.5f), CropFrame(0.1f, 0.1f, 0.3f, 0.5f).flippedHorizontally())
    }

    @Test fun dragged_free_movesOnlyTheTouchedEdge() {
        val f = CropFrame(0.2f, 0.2f, 0.8f, 0.8f).dragged(CropHandle.Left, -0.1f, 0.5f, null, 100f, 100f)
        assertEquals(CropFrame(0.1f, 0.2f, 0.8f, 0.8f), f)
    }

    @Test fun dragged_free_respectsMinimumSize() {
        val f = CropFrame(0.2f, 0.2f, 0.8f, 0.8f).dragged(CropHandle.Right, -5f, 0f, null, 100f, 100f)
        assertEquals(0.2f + CropFrame.MIN_SIZE, f.right, 1e-5f)
    }

    @Test fun dragged_lockedRatio_keepsRatioOnCorner() {
        val f = CropFrame(0.1f, 0.1f, 0.5f, 0.5f).dragged(CropHandle.BottomRight, 0.3f, 0.05f, 2f, 200f, 200f)
        assertEquals(2f, f.width * 200f / (f.height * 200f), 1e-3f)
        assertEquals(0.1f, f.left, 1e-5f)
        assertEquals(0.1f, f.top, 1e-5f)
    }

    @Test fun dragged_lockedRatio_staysInsideImage() {
        val f = CropFrame(0.1f, 0.1f, 0.5f, 0.5f).dragged(CropHandle.BottomRight, 5f, 5f, 1f, 100f, 100f)
        assertTrue(f.right <= 1f + 1e-5f && f.bottom <= 1f + 1e-5f)
    }

    @Test fun dragged_lockedRatio_ignoresEdges() {
        val f = CropFrame(0.1f, 0.1f, 0.5f, 0.5f)
        assertEquals(f, f.dragged(CropHandle.Top, 0f, 0.2f, 1f, 100f, 100f))
    }

    @Test fun fittedToRatio_square_onWideImage() {
        val f = CropFrame.Full.fittedToRatio(1f, 400f, 200f)
        assertEquals(0.5f, f.width, 1e-5f)
        assertEquals(1f, f.height, 1e-5f)
        assertEquals(0.25f, f.left, 1e-5f)
    }

    @Test fun fittedToRatio_followsTheFrameCenterWithinBounds() {
        val f = CropFrame(0f, 0f, 0.2f, 0.2f).fittedToRatio(1f, 400f, 200f)
        assertEquals(0f, f.left, 1e-5f)
        assertEquals(0f, f.top, 1e-5f)
    }

    @Test fun aspect_swappedAndLockRatio() {
        assertEquals(CropAspect.ThreeFour, CropAspect.FourThree.swapped())
        assertEquals(CropAspect.SixteenNine, CropAspect.NineSixteen.swapped())
        assertEquals(CropAspect.Free, CropAspect.Free.swapped())
        assertEquals(null, CropAspect.Free.lockRatio())
        assertEquals(1f, CropAspect.Square.lockRatio()!!, 1e-5f)
    }

    @Test fun rotated_followsTheVisibleDirection_evenWhenFlipped() {
        assertEquals(1, EditParams().rotated(clockwise = true).rotationSteps)
        assertEquals(-1, EditParams().rotated(clockwise = false).rotationSteps)
        assertEquals(-1, EditParams(flipHorizontal = true).rotated(clockwise = true).rotationSteps)
        assertEquals(1, EditParams(flipHorizontal = true).rotated(clockwise = false).rotationSteps)
    }

    @Test fun rotated_fourTimes_isUnchanged() {
        var p = EditParams()
        repeat(4) { p = p.rotated(clockwise = true) }
        assertTrue(p.isUnchanged)
    }

    @Test fun rotated_swapsTheLockedAspect() {
        val p = EditParams(aspect = CropAspect.FourThree).rotated(clockwise = true)
        assertEquals(CropAspect.ThreeFour, p.aspect)
    }

    @Test fun flipped_twice_isUnchanged() {
        assertTrue(EditParams().flipped().flipped().isUnchanged)
        assertFalse(EditParams().flipped().isUnchanged)
    }

    @Test fun withAspect_lockedFitsTheFrame_freeKeepsIt() {
        val locked = EditParams().withAspect(CropAspect.Square, 400f, 200f)
        assertEquals(0.5f, locked.crop.width, 1e-5f)
        val frame = CropFrame(0.1f, 0.1f, 0.4f, 0.4f)
        assertEquals(frame, EditParams(crop = frame).withAspect(CropAspect.Free, 400f, 200f).crop)
    }

    @Test fun withAspect_usesTheRotatedSize() {
        // Foto 400x200 girada um quarto vira 200x400: o quadrado maior ocupa a largura toda.
        val p = EditParams(rotationSteps = 1).withAspect(CropAspect.Square, 400f, 200f)
        assertEquals(1f, p.crop.width, 1e-5f)
        assertEquals(0.5f, p.crop.height, 1e-5f)
    }

    @Test fun fitScale_matchesTheBoundingBox() {
        assertEquals(2f, fitScale(200f, 100f, 100f, 50f, 0f), 1e-4f)
        assertEquals(2f, fitScale(100f, 200f, 100f, 50f, 90f), 1e-4f)
        assertEquals(1f, fitScale(100f, 100f, 100f, 100f, 0f), 1e-4f)
    }

    @Test fun displaySize_swapsOnOddSteps() {
        assertEquals(100f to 50f, displaySize(100f, 50f, 0))
        assertEquals(50f to 100f, displaySize(100f, 50f, 1))
        assertEquals(50f to 100f, displaySize(100f, 50f, -1))
        assertEquals(100f to 50f, displaySize(100f, 50f, 4))
    }

    @Test fun scaledBy_keepsCenterAndRatio_andRefusesToOverflow() {
        val f = CropFrame(0.25f, 0.25f, 0.75f, 0.5f).scaledBy(0.5f)
        assertEquals(0.25f, f.width, 1e-5f)
        assertEquals(0.5f, f.centerX, 1e-5f)
        assertEquals(CropFrame.Full, CropFrame.Full.scaledBy(1.5f))
        val tiny = CropFrame(0.1f, 0.1f, 0.2f, 0.2f)
        assertEquals(tiny, tiny.scaledBy(0.5f))
    }

    @Test fun displayToSource_undoesRotationAndFlip() {
        assertEquals(0f to 0f, displayToSource(1f, 0f, 1, false))
        assertEquals(0f to 0f, displayToSource(1f, 0f, 0, true))
        assertEquals(0f to 0f, displayToSource(0f, 0f, 1, true))
        assertEquals(0.3f to 0.8f, displayToSource(0.3f, 0.8f, 4, false))
    }

    @Test fun displayToSource_matchesForwardRotation() {
        // Girando um quarto no sentido horário, o ponto (x, y) da foto original vai para (1 - y, x).
        val (x, y) = displayToSource(1f - 0.25f, 0.6f, 1, false)
        assertEquals(0.6f, x, 1e-5f)
        assertEquals(0.25f, y, 1e-5f)
    }

    @Test fun marks_makeParamsChanged_andUndoRestores() {
        val mark = StrokeMark(MarkKind.Pen, 0, 0.01f, listOf(MarkPoint(0.1f, 0.1f)))
        assertFalse(EditParams(marks = listOf(mark)).isUnchanged)
        assertTrue(EditParams(marks = listOf(mark)).copy(marks = emptyList()).isUnchanged)
    }
}
