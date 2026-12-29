package com.inhabit.app.core.designsystem.shape

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/**
 * Hardware-accelerated G2 continuous curvature (squircle) [Shape].
 * Transitions from zero curvature along straight edges through exact G2-matched
 * cubic Bézier lead-ins into a central circular arc (tapered gracefully to a pure
 * circle when radius approaches half the shortest edge).
 */
@Immutable
data class G2RoundedCornerShape(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomEnd: Dp,
    val bottomStart: Dp,
    val smoothing: Float = DEFAULT_SMOOTHING,
) : Shape {

    constructor(radius: Dp, smoothing: Float = DEFAULT_SMOOTHING) : this(
        topStart = radius,
        topEnd = radius,
        bottomEnd = radius,
        bottomStart = radius,
        smoothing = smoothing,
    )

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            return Outline.Rectangle(Rect.Zero)
        }

        val isRtl = layoutDirection == LayoutDirection.Rtl
        val rawTL = with(density) { (if (isRtl) topEnd else topStart).toPx() }
        val rawTR = with(density) { (if (isRtl) topStart else topEnd).toPx() }
        val rawBR = with(density) { (if (isRtl) bottomStart else bottomEnd).toPx() }
        val rawBL = with(density) { (if (isRtl) bottomEnd else bottomStart).toPx() }

        val layout = computeLayout(
            width = w,
            height = h,
            rawTL = rawTL,
            rawTR = rawTR,
            rawBR = rawBR,
            rawBL = rawBL,
            requestedSmoothing = smoothing,
        )

        if (layout.isRectangle) {
            return Outline.Rectangle(Rect(0f, 0f, w, h))
        }

        return Outline.Generic(buildG2PathFromLayout(layout))
    }

    companion object {
        const val DEFAULT_SMOOTHING = 0.6f
        private const val EPS = 0.001f

        internal data class CornerParams(
            val r: Float,
            val p: Float,
            val s: Float,
            val betaRad: Double,
            val arcSweepDeg: Float,
            val arcInsetAlongEdge: Float,
            val p1DistFromI: Float,
        )

        internal data class SquircleLayout(
            val width: Float,
            val height: Float,
            val topLeft: CornerParams,
            val topRight: CornerParams,
            val bottomRight: CornerParams,
            val bottomLeft: CornerParams,
        ) {
            val isEmpty: Boolean
                get() = width <= 0f || height <= 0f

            val isRectangle: Boolean
                get() = topLeft.r <= EPS && topRight.r <= EPS && bottomRight.r <= EPS && bottomLeft.r <= EPS
        }

        internal fun computeLayout(
            width: Float,
            height: Float,
            rawTL: Float,
            rawTR: Float,
            rawBR: Float,
            rawBL: Float,
            requestedSmoothing: Float = DEFAULT_SMOOTHING,
        ): SquircleLayout {
            val zero = CornerParams(0f, 0f, 0f, 0.0, 0f, 0f, 0f)
            if (!width.isFinite() || !height.isFinite() || width <= 0f || height <= 0f) {
                return SquircleLayout(0f, 0f, zero, zero, zero, zero)
            }
            val safeSmoothing = if (requestedSmoothing.isFinite()) requestedSmoothing.coerceIn(0f, 1f) else DEFAULT_SMOOTHING
            val minEdge = min(width, height)
            val halfMin = minEdge * 0.5f

            var tl = min(if (rawTL.isFinite()) rawTL.coerceAtLeast(0f) else 0f, halfMin)
            var tr = min(if (rawTR.isFinite()) rawTR.coerceAtLeast(0f) else 0f, halfMin)
            var br = min(if (rawBR.isFinite()) rawBR.coerceAtLeast(0f) else 0f, halfMin)
            var bl = min(if (rawBL.isFinite()) rawBL.coerceAtLeast(0f) else 0f, halfMin)

            // Proportional corner clamping guarantees adjacent arcs never overlap
            val scale = minOf(
                if (tl + tr > width) width / (tl + tr) else 1f,
                if (bl + br > width) width / (bl + br) else 1f,
                if (tl + bl > height) height / (tl + bl) else 1f,
                if (tr + br > height) height / (tr + br) else 1f,
            )
            if (scale < 1f) {
                tl *= scale
                tr *= scale
                br *= scale
                bl *= scale
            }

            return SquircleLayout(
                width = width,
                height = height,
                topLeft = computeCornerParams(tl, halfMin, safeSmoothing),
                topRight = computeCornerParams(tr, halfMin, safeSmoothing),
                bottomRight = computeCornerParams(br, halfMin, safeSmoothing),
                bottomLeft = computeCornerParams(bl, halfMin, safeSmoothing),
            )
        }

        private fun computeCornerParams(
            radius: Float,
            edgeBudget: Float,
            requestedSmoothing: Float,
        ): CornerParams {
            if (radius <= EPS || edgeBudget <= EPS) {
                return CornerParams(0f, 0f, 0f, 0.0, 0f, 0f, 0f)
            }
            val r = min(radius, edgeBudget)
            val maxRatio = edgeBudget / r
            // Smoothly taper smoothing -> 0 as radius approaches half the shortest edge (full capsule/circle)
            val s = when {
                requestedSmoothing <= EPS || maxRatio <= 1f + EPS -> 0f
                maxRatio >= 1f + requestedSmoothing -> requestedSmoothing
                else -> (maxRatio - 1f).coerceIn(0f, requestedSmoothing)
            }
            if (s <= EPS) {
                return CornerParams(
                    r = r,
                    p = r,
                    s = 0f,
                    betaRad = 0.0,
                    arcSweepDeg = 90f,
                    arcInsetAlongEdge = r,
                    p1DistFromI = 0f,
                )
            }
            val p = min(r * (1f + s), edgeBudget)
            val betaDeg = 45.0 * s
            val betaRad = Math.toRadians(betaDeg)
            val halfBeta = betaRad * 0.5
            val tanHalfBeta = tan(halfBeta)
            val arcSweepDeg = (90.0 * (1.0 - s)).toFloat()
            val arcInsetFromCorner = (r * (1.0 - tanHalfBeta)).toFloat()
            val maxK = (p - arcInsetFromCorner).coerceAtLeast(0f)
            val cosHalf = cos(halfBeta)
            val exactK = (0.75 * r * sin(halfBeta) / (cosHalf * cosHalf * cosHalf)).toFloat()
            return CornerParams(
                r = r,
                p = p,
                s = s,
                betaRad = betaRad,
                arcSweepDeg = arcSweepDeg,
                arcInsetAlongEdge = arcInsetFromCorner,
                p1DistFromI = exactK.coerceIn(0f, maxK),
            )
        }

        internal fun buildG2PathFromLayout(layout: SquircleLayout): Path {
            val width = layout.width
            val height = layout.height
            val cTL = layout.topLeft
            val cTR = layout.topRight
            val cBR = layout.bottomRight
            val cBL = layout.bottomLeft

            val path = Path()

            // Start after top-left corner along top edge (clockwise winding)
            path.moveTo(cTL.p, 0f)

            // TOP-RIGHT corner (entering +X along y=0, exiting +Y along x=width)
            path.lineTo((width - cTR.p).coerceAtLeast(cTL.p), 0f)
            if (cTR.r > EPS) {
                val sinB = sin(cTR.betaRad).toFloat()
                val cosB = cos(cTR.betaRad).toFloat()
                if (cTR.s > EPS) {
                    val ix = width - cTR.arcInsetAlongEdge
                    val p1x = ix - cTR.p1DistFromI
                    val a1x = width - cTR.r + cTR.r * sinB
                    val a1y = cTR.r - cTR.r * cosB
                    path.cubicTo(p1x, 0f, ix, 0f, a1x, a1y)
                }
                if (cTR.arcSweepDeg > EPS) {
                    val startAngle = (-90.0 + Math.toDegrees(cTR.betaRad)).toFloat()
                    path.arcTo(
                        rect = Rect(width - 2f * cTR.r, 0f, width, 2f * cTR.r),
                        startAngleDegrees = startAngle,
                        sweepAngleDegrees = cTR.arcSweepDeg,
                        forceMoveTo = false,
                    )
                }
                if (cTR.s > EPS) {
                    val iy = cTR.arcInsetAlongEdge
                    val p2y = iy + cTR.p1DistFromI
                    path.cubicTo(width, iy, width, p2y, width, cTR.p)
                }
            }

            // BOTTOM-RIGHT corner (entering +Y along x=width, exiting -X along y=height)
            path.lineTo(width, (height - cBR.p).coerceAtLeast(cTR.p))
            if (cBR.r > EPS) {
                val sinB = sin(cBR.betaRad).toFloat()
                val cosB = cos(cBR.betaRad).toFloat()
                if (cBR.s > EPS) {
                    val iy = height - cBR.arcInsetAlongEdge
                    val p1y = iy - cBR.p1DistFromI
                    val a1x = width - cBR.r + cBR.r * cosB
                    val a1y = height - cBR.r + cBR.r * sinB
                    path.cubicTo(width, p1y, width, iy, a1x, a1y)
                }
                if (cBR.arcSweepDeg > EPS) {
                    val startAngle = Math.toDegrees(cBR.betaRad).toFloat()
                    path.arcTo(
                        rect = Rect(width - 2f * cBR.r, height - 2f * cBR.r, width, height),
                        startAngleDegrees = startAngle,
                        sweepAngleDegrees = cBR.arcSweepDeg,
                        forceMoveTo = false,
                    )
                }
                if (cBR.s > EPS) {
                    val ix = width - cBR.arcInsetAlongEdge
                    val p2x = ix - cBR.p1DistFromI
                    path.cubicTo(ix, height, p2x, height, width - cBR.p, height)
                }
            }

            // BOTTOM-LEFT corner (entering -X along y=height, exiting -Y along x=0)
            path.lineTo(cBL.p.coerceAtMost(width - cBR.p), height)
            if (cBL.r > EPS) {
                val sinB = sin(cBL.betaRad).toFloat()
                val cosB = cos(cBL.betaRad).toFloat()
                if (cBL.s > EPS) {
                    val ix = cBL.arcInsetAlongEdge
                    val p1x = ix + cBL.p1DistFromI
                    val a1x = cBL.r - cBL.r * sinB
                    val a1y = height - cBL.r + cBL.r * cosB
                    path.cubicTo(p1x, height, ix, height, a1x, a1y)
                }
                if (cBL.arcSweepDeg > EPS) {
                    val startAngle = (90.0 + Math.toDegrees(cBL.betaRad)).toFloat()
                    path.arcTo(
                        rect = Rect(0f, height - 2f * cBL.r, 2f * cBL.r, height),
                        startAngleDegrees = startAngle,
                        sweepAngleDegrees = cBL.arcSweepDeg,
                        forceMoveTo = false,
                    )
                }
                if (cBL.s > EPS) {
                    val iy = height - cBL.arcInsetAlongEdge
                    val p2y = iy - cBL.p1DistFromI
                    path.cubicTo(0f, iy, 0f, p2y, 0f, height - cBL.p)
                }
            }

            // TOP-LEFT corner (entering -Y along x=0, exiting +X along y=0)
            path.lineTo(0f, cTL.p.coerceAtMost(height - cBL.p))
            if (cTL.r > EPS) {
                val sinB = sin(cTL.betaRad).toFloat()
                val cosB = cos(cTL.betaRad).toFloat()
                if (cTL.s > EPS) {
                    val iy = cTL.arcInsetAlongEdge
                    val p1y = iy + cTL.p1DistFromI
                    val a1x = cTL.r - cTL.r * cosB
                    val a1y = cTL.r - cTL.r * sinB
                    path.cubicTo(0f, p1y, 0f, iy, a1x, a1y)
                }
                if (cTL.arcSweepDeg > EPS) {
                    val startAngle = (180.0 + Math.toDegrees(cTL.betaRad)).toFloat()
                    path.arcTo(
                        rect = Rect(0f, 0f, 2f * cTL.r, 2f * cTL.r),
                        startAngleDegrees = startAngle,
                        sweepAngleDegrees = cTL.arcSweepDeg,
                        forceMoveTo = false,
                    )
                }
                if (cTL.s > EPS) {
                    val ix = cTL.arcInsetAlongEdge
                    val p2x = ix + cTL.p1DistFromI
                    path.cubicTo(ix, 0f, p2x, 0f, cTL.p, 0f)
                }
            }

            path.close()
            return path
        }
    }
}

/**
 * [CornerBasedShape] adapter exposing exact G2 squircle geometry to Material 3 [androidx.compose.material3.Shapes].
 */
class G2CornerBasedShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
    val smoothing: Float = G2RoundedCornerShape.DEFAULT_SMOOTHING,
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {

    constructor(radius: Dp, smoothing: Float = G2RoundedCornerShape.DEFAULT_SMOOTHING) : this(
        topStart = CornerSize(radius),
        topEnd = CornerSize(radius),
        bottomEnd = CornerSize(radius),
        bottomStart = CornerSize(radius),
        smoothing = smoothing,
    )

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val layout = G2RoundedCornerShape.computeLayout(
            width = size.width,
            height = size.height,
            rawTL = if (isRtl) topEnd else topStart,
            rawTR = if (isRtl) topStart else topEnd,
            rawBR = if (isRtl) bottomStart else bottomEnd,
            rawBL = if (isRtl) bottomEnd else bottomStart,
            requestedSmoothing = smoothing,
        )
        return when {
            layout.isEmpty -> Outline.Rectangle(Rect.Zero)
            layout.isRectangle -> Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
            else -> Outline.Generic(G2RoundedCornerShape.buildG2PathFromLayout(layout))
        }
    }

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ): CornerBasedShape = G2CornerBasedShape(
        topStart = topStart,
        topEnd = topEnd,
        bottomEnd = bottomEnd,
        bottomStart = bottomStart,
        smoothing = smoothing,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is G2CornerBasedShape) return false
        return topStart == other.topStart &&
            topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd &&
            bottomStart == other.bottomStart &&
            smoothing == other.smoothing
    }

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        result = 31 * result + smoothing.hashCode()
        return result
    }
}

/**
 * Convenience constructor for top-rounded ModalBottomSheet G2 squircle corners.
 */
@Suppress("FunctionName")
fun G2TopRoundedShape(
    radius: Dp,
    smoothing: Float = G2RoundedCornerShape.DEFAULT_SMOOTHING,
): G2RoundedCornerShape = G2RoundedCornerShape(
    topStart = radius,
    topEnd = radius,
    bottomEnd = 0.dp,
    bottomStart = 0.dp,
    smoothing = smoothing,
)
