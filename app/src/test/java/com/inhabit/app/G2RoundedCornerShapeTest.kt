package com.inhabit.app

import androidx.compose.ui.unit.dp
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import com.inhabit.app.core.designsystem.shape.G2TopRoundedShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class G2RoundedCornerShapeTest {

    private fun assertValidCorner(
        corner: G2RoundedCornerShape.Companion.CornerParams,
        maxBudget: Float,
    ) {
        assertTrue("r must be finite", corner.r.isFinite())
        assertTrue("p must be finite", corner.p.isFinite())
        assertTrue("s must be finite", corner.s.isFinite())
        assertTrue("arcSweepDeg must be finite", corner.arcSweepDeg.isFinite())
        assertTrue("arcInsetAlongEdge must be finite", corner.arcInsetAlongEdge.isFinite())
        assertTrue("p1DistFromI must be finite", corner.p1DistFromI.isFinite())
        assertTrue("r >= 0", corner.r >= 0f)
        assertTrue("p >= r", corner.p >= corner.r - 0.001f)
        assertTrue("p <= budget", corner.p <= maxBudget + 0.001f)
        assertTrue("s in 0..1", corner.s in 0f..1f)
        assertTrue("arcSweep in 0..90", corner.arcSweepDeg in 0f..90f)
        assertTrue("p1DistFromI >= 0", corner.p1DistFromI >= 0f)
        assertTrue(
            "p1 must remain within tangent transition",
            corner.p1DistFromI <= (corner.p - corner.arcInsetAlongEdge) + 0.001f,
        )
    }

    @Test
    fun standardCard_24dp_producesExactG2ContinuousParameters() {
        val layout = G2RoundedCornerShape.computeLayout(
            width = 360f,
            height = 140f,
            rawTL = 24f,
            rawTR = 24f,
            rawBR = 24f,
            rawBL = 24f,
            requestedSmoothing = 0.6f,
        )
        assertFalse(layout.isEmpty)
        assertFalse(layout.isRectangle)
        val budget = 70f
        listOf(layout.topLeft, layout.topRight, layout.bottomRight, layout.bottomLeft).forEach {
            assertValidCorner(it, budget)
            assertEquals(24f, it.r, 0.001f)
            assertEquals(0.6f, it.s, 0.001f)
            assertEquals(24f * 1.6f, it.p, 0.001f)
            assertEquals(36f, it.arcSweepDeg, 0.05f)
        }
    }

    @Test
    fun smallChip_12dp_producesFiniteNonInvertedBounds() {
        val layout = G2RoundedCornerShape.computeLayout(
            width = 96f,
            height = 40f,
            rawTL = 12f,
            rawTR = 12f,
            rawBR = 12f,
            rawBL = 12f,
            requestedSmoothing = 0.6f,
        )
        assertFalse(layout.isEmpty)
        assertFalse(layout.isRectangle)
        val budget = 20f
        listOf(layout.topLeft, layout.topRight, layout.bottomRight, layout.bottomLeft).forEach {
            assertValidCorner(it, budget)
            assertEquals(12f, it.r, 0.001f)
            assertEquals(0.6f, it.s, 0.001f)
        }
        assertTrue(layout.topLeft.p + layout.topRight.p <= layout.width)
        assertTrue(layout.topLeft.p + layout.bottomLeft.p <= layout.height)
    }

    @Test
    fun asymmetricSheet_topRoundedOnly_leavesBottomCornersSharp() {
        val sheetShape = G2TopRoundedShape(28.dp)
        assertEquals(28.dp, sheetShape.topStart)
        assertEquals(28.dp, sheetShape.topEnd)
        assertEquals(0.dp, sheetShape.bottomEnd)
        assertEquals(0.dp, sheetShape.bottomStart)

        val layout = G2RoundedCornerShape.computeLayout(
            width = 360f,
            height = 500f,
            rawTL = 28f,
            rawTR = 28f,
            rawBR = 0f,
            rawBL = 0f,
            requestedSmoothing = sheetShape.smoothing,
        )
        assertValidCorner(layout.topLeft, 180f)
        assertValidCorner(layout.topRight, 180f)
        assertEquals(0f, layout.bottomRight.r, 0.001f)
        assertEquals(0f, layout.bottomLeft.r, 0.001f)
        assertEquals(0.6f, layout.topLeft.s, 0.001f)
    }

    @Test
    fun zeroSize_andNaNInputs_areHandledSafely() {
        val zero = G2RoundedCornerShape.computeLayout(0f, 0f, 24f, 24f, 24f, 24f)
        assertTrue(zero.isEmpty)
        assertTrue(zero.isRectangle)
        assertValidCorner(zero.topLeft, 0f)

        val thin = G2RoundedCornerShape.computeLayout(120f, 0f, 24f, 24f, 24f, 24f)
        assertTrue(thin.isEmpty)
        assertTrue(thin.isRectangle)

        val nanInput = G2RoundedCornerShape.computeLayout(100f, 80f, Float.NaN, -10f, Float.POSITIVE_INFINITY, 0f)
        assertFalse(nanInput.isEmpty)
        listOf(nanInput.topLeft, nanInput.topRight, nanInput.bottomRight, nanInput.bottomLeft).forEach {
            assertValidCorner(it, 40f)
        }
    }

    @Test
    fun fullPillAndCircle_taperSmoothingToZeroWithNoOverlap() {
        val pill = G2RoundedCornerShape.computeLayout(
            width = 320f,
            height = 64f,
            rawTL = 999f,
            rawTR = 999f,
            rawBR = 999f,
            rawBL = 999f,
            requestedSmoothing = 0.6f,
        )
        listOf(pill.topLeft, pill.topRight, pill.bottomRight, pill.bottomLeft).forEach {
            assertValidCorner(it, 32f)
            assertEquals(32f, it.r, 0.001f)
            assertEquals(0f, it.s, 0.001f)
            assertEquals(90f, it.arcSweepDeg, 0.001f)
        }

        val circle = G2RoundedCornerShape.computeLayout(
            width = 56f,
            height = 56f,
            rawTL = 28f,
            rawTR = 28f,
            rawBR = 28f,
            rawBL = 28f,
            requestedSmoothing = 0.6f,
        )
        assertEquals(28f, circle.topLeft.r, 0.001f)
        assertEquals(0f, circle.topLeft.s, 0.001f)
        assertEquals(28f, circle.topLeft.p, 0.001f)
    }

    @Test
    fun dataClassEquality_matchesIdenticalParameters() {
        val a = G2RoundedCornerShape(24.dp, smoothing = 0.6f)
        val b = G2RoundedCornerShape(24.dp, smoothing = 0.6f)
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }
}
