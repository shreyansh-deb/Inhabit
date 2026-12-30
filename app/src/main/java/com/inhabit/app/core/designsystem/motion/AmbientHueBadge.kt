package com.inhabit.app.core.designsystem.motion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Restrained hue-shifting pill reserved exclusively for compact highlight tags
 * (`Locked In` 90+ score badge and the tiny unlocked `Dev` label).
 */
@Composable
fun AmbientHueBadge(
    text: String,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val reducedMotion = LocalReducedMotion.current
    val basePrimary = MaterialTheme.colorScheme.primary
    val baseTertiary = MaterialTheme.colorScheme.tertiary
    val shape = G2RoundedCornerShape(14.dp)

    val phase = if (MotionMath.shouldRunContinuousLoop(reducedMotion)) {
        val transition = rememberInfiniteTransition(label = "ambient_hue_badge")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ambient_hue_angle",
        )
        angle
    } else {
        0f
    }

    val brush = if (reducedMotion) {
        Brush.linearGradient(
            listOf(basePrimary.copy(alpha = 0.22f), baseTertiary.copy(alpha = 0.22f)),
        )
    } else {
        val sx = 0.5f + 0.5f * cos(phase)
        val sy = 0.5f + 0.5f * sin(phase)
        Brush.linearGradient(
            colors = listOf(
                basePrimary.copy(alpha = 0.30f),
                baseTertiary.copy(alpha = 0.28f),
                basePrimary.copy(alpha = 0.20f),
            ),
            start = Offset(sx * 160f, sy * 60f),
            end = Offset((1f - sx) * 160f + 120f, (1f - sy) * 60f + 40f),
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1,
        )
    }
}
