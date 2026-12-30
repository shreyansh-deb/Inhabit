package com.inhabit.app.core.designsystem.motion

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape

private fun lerpF(start: Float, end: Float, t: Float): Float = start + (end - start) * t

/**
 * Pure Canvas shared-geometry icon morphing smoothly between `X` (`checked = false`)
 * and `Check` (`checked = true`) without swapping composables.
 */
@Composable
fun MorphCheckCloseIcon(
    checked: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    strokeWidth: Dp = 2.1.dp,
) {
    val reducedMotion = LocalReducedMotion.current
    val t by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 80 else 280,
            easing = FastOutSlowInEasing,
        ),
        label = "morph_check_close",
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = strokeWidth.toPx()

        // Segment 1: Close diagonal (0.24,0.24)-(0.76,0.76) -> Check short leg (0.18,0.52)-(0.42,0.76)
        val s1Start = Offset(lerpF(0.24f, 0.18f, t) * w, lerpF(0.24f, 0.52f, t) * h)
        val s1End = Offset(lerpF(0.76f, 0.42f, t) * w, lerpF(0.76f, 0.76f, t) * h)

        // Segment 2: Close diagonal (0.24,0.76)-(0.76,0.24) -> Check long leg (0.42,0.76)-(0.84,0.26)
        val s2Start = Offset(lerpF(0.24f, 0.42f, t) * w, lerpF(0.76f, 0.76f, t) * h)
        val s2End = Offset(lerpF(0.76f, 0.84f, t) * w, lerpF(0.24f, 0.26f, t) * h)

        drawLine(
            color = tint,
            start = s1Start,
            end = s1End,
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = s2Start,
            end = s2End,
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Morphs two vertical pause bars (`isPaused = false`) into a crisp rounded play triangle (`isPaused = true`).
 */
@Composable
fun MorphPausePlayIcon(
    isPaused: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    val reducedMotion = LocalReducedMotion.current
    val t by animateFloatAsState(
        targetValue = if (isPaused) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 80 else 280,
            easing = FastOutSlowInEasing,
        ),
        label = "morph_pause_play",
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        if (t <= 0.01f) {
            val barW = w * 0.22f
            val barH = h * 0.64f
            val top = h * 0.18f
            val barShape = G2RoundedCornerShape(3.dp)
            val outline = barShape.createOutline(Size(barW, barH), layoutDirection, this)
            translate(left = w * 0.22f, top = top) {
                drawOutline(outline = outline, color = tint)
            }
            translate(left = w * 0.56f, top = top) {
                drawOutline(outline = outline, color = tint)
            }
        } else {
            // Left half morphs from left pause bar into left half of play triangle
            val leftPath = Path().apply {
                moveTo(lerpF(0.22f, 0.26f, t) * w, lerpF(0.18f, 0.16f, t) * h)
                lineTo(lerpF(0.44f, 0.56f, t) * w, lerpF(0.18f, 0.34f, t) * h)
                lineTo(lerpF(0.44f, 0.56f, t) * w, lerpF(0.82f, 0.66f, t) * h)
                lineTo(lerpF(0.22f, 0.26f, t) * w, lerpF(0.82f, 0.84f, t) * h)
                close()
            }
            // Right half morphs from right pause bar into triangle apex
            val rightPath = Path().apply {
                moveTo(lerpF(0.56f, 0.54f, t) * w, lerpF(0.18f, 0.33f, t) * h)
                lineTo(lerpF(0.78f, 0.84f, t) * w, lerpF(0.18f, 0.50f, t) * h)
                lineTo(lerpF(0.78f, 0.84f, t) * w, lerpF(0.82f, 0.50f, t) * h)
                lineTo(lerpF(0.56f, 0.54f, t) * w, lerpF(0.82f, 0.67f, t) * h)
                close()
            }
            val roundStroke = Stroke(
                width = w * lerpF(0.04f, 0.09f, t),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            drawPath(leftPath, color = tint)
            drawPath(rightPath, color = tint)
            drawPath(leftPath, color = tint, style = roundStroke)
            drawPath(rightPath, color = tint, style = roundStroke)
        }
    }
}

/**
 * Retracts sound wave arcs smoothly while animating a diagonal strike-through stroke
 * across the speaker silhouette when muted.
 */
@Composable
fun MorphSoundMuteIcon(
    isMuted: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    val reducedMotion = LocalReducedMotion.current
    val t by animateFloatAsState(
        targetValue = if (isMuted) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 80 else 280,
            easing = FastOutSlowInEasing,
        ),
        label = "morph_sound_mute",
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f

        val speaker = Path().apply {
            moveTo(w * 0.14f, h * 0.39f)
            lineTo(w * 0.31f, h * 0.39f)
            lineTo(w * 0.50f, h * 0.22f)
            lineTo(w * 0.50f, h * 0.78f)
            lineTo(w * 0.31f, h * 0.61f)
            lineTo(w * 0.14f, h * 0.61f)
            close()
        }
        drawPath(speaker, color = tint)
        drawPath(speaker, color = tint, style = Stroke(width = sw * 0.5f, join = StrokeJoin.Round))

        // Sound waves retract and fade as t -> 1
        val waveAlpha = (1f - t * 1.15f).coerceIn(0f, 1f)
        if (waveAlpha > 0.02f) {
            val innerArcR = w * (0.14f * (1f - t * 0.3f))
            drawArc(
                color = tint.copy(alpha = waveAlpha),
                startAngle = -50f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = Offset(w * 0.52f - innerArcR, h * 0.50f - innerArcR),
                size = Size(innerArcR * 2f, innerArcR * 2f),
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
            val outerArcR = w * (0.28f * (1f - t * 0.25f))
            drawArc(
                color = tint.copy(alpha = waveAlpha * 0.9f),
                startAngle = -50f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = Offset(w * 0.54f - outerArcR, h * 0.50f - outerArcR),
                size = Size(outerArcR * 2f, outerArcR * 2f),
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
        }

        // Diagonal strike-through draws across cleanly as t -> 1
        if (t > 0.02f) {
            val start = Offset(w * 0.16f, h * 0.16f)
            val fullEnd = Offset(w * 0.86f, h * 0.86f)
            val currentEnd = Offset(
                lerpF(start.x, fullEnd.x, t),
                lerpF(start.y, fullEnd.y, t),
            )
            drawLine(
                color = tint,
                start = start,
                end = currentEnd,
                strokeWidth = sw * 1.05f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Extends a compact chevron into a crisp forward arrow when pressed or active.
 */
@Composable
fun MorphChevronArrowIcon(
    extended: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    strokeWidth: Dp = 2.dp,
) {
    val reducedMotion = LocalReducedMotion.current
    val t by animateFloatAsState(
        targetValue = if (extended) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 70 else 280,
            easing = FastOutSlowInEasing,
        ),
        label = "morph_chevron_arrow",
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = strokeWidth.toPx()

        val headShiftX = lerpF(0f, 0.12f, t)
        val tipX = (0.64f + headShiftX) * w
        val wingX = (0.36f + headShiftX) * w

        drawLine(
            color = tint,
            start = Offset(wingX, h * 0.24f),
            end = Offset(tipX, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(wingX, h * 0.76f),
            end = Offset(tipX, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        if (t > 0.02f) {
            val stemStartX = lerpF(tipX - w * 0.02f, w * 0.16f, t)
            drawLine(
                color = tint.copy(alpha = t.coerceIn(0f, 1f)),
                start = Offset(stemStartX, h * 0.50f),
                end = Offset(tipX, h * 0.50f),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
    }
}
