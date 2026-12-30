package com.inhabit.app.core.designsystem.motion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import kotlin.math.PI
import kotlin.math.sin

/**
 * Single-Canvas G2-clipped asynchronous dot matrix loader.
 * Unmount immediately once loaded so zero animation loops leak.
 */
@Composable
fun DotFieldLoader(
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.primary,
    cornerRadius: Dp = 18.dp,
    columns: Int = 8,
    rows: Int = 8,
    dotRadiusDp: Dp = 2.4.dp,
) {
    val reducedMotion = LocalReducedMotion.current
    val phase = if (MotionMath.shouldRunContinuousLoop(reducedMotion)) {
        val transition = rememberInfiniteTransition(label = "dot_field_phase")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "dot_field_angle",
        )
        value
    } else {
        0.8f
    }

    Canvas(
        modifier = modifier.clip(G2RoundedCornerShape(cornerRadius)),
    ) {
        val safeCols = columns.coerceAtLeast(2)
        val safeRows = rows.coerceAtLeast(2)
        val stepX = size.width / safeCols.toFloat()
        val stepY = size.height / safeRows.toFloat()
        val dotR = dotRadiusDp.toPx()

        for (r in 0 until safeRows) {
            for (c in 0 until safeCols) {
                val seed = ((r * 37 + c * 17) % 23) * 0.41f
                val alpha = if (reducedMotion) {
                    0.28f
                } else {
                    0.15f + 0.50f * (0.5f + 0.5f * sin(phase + seed))
                }
                drawCircle(
                    color = dotColor.copy(alpha = alpha.coerceIn(0f, 1f)),
                    radius = dotR,
                    center = Offset((c + 0.5f) * stepX, (r + 0.5f) * stepY),
                )
            }
        }
    }
}
