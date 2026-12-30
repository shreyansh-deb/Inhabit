package com.inhabit.app.core.designsystem.motion

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Compact stepped vertical ticker using a static top/bottom alpha fade mask
 * (`CompositingStrategy.Offscreen` + `BlendMode.DstIn`) while translating text in discrete beats.
 */
@Composable
fun SteppedMaskedTicker(
    messages: List<String>,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodySmall,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    lineHeightDp: Dp = 20.dp,
    stepIntervalMs: Long = 3200L,
    paused: Boolean = false,
) {
    if (messages.isEmpty()) return
    val reducedMotion = LocalReducedMotion.current
    var activeIndex by remember(messages) { mutableIntStateOf(0) }

    LaunchedEffect(messages, paused, reducedMotion, stepIntervalMs) {
        if (messages.size <= 1 || paused || reducedMotion) return@LaunchedEffect
        while (true) {
            delay(stepIntervalMs.coerceAtLeast(1500L))
            activeIndex = (activeIndex + 1) % messages.size
        }
    }

    val safeIndex = activeIndex.coerceIn(0, messages.lastIndex)
    val animatedIndex by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 280,
            easing = FastOutSlowInEasing,
        ),
        label = "ticker_step_y",
    )

    val fadeBrush = remember {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.18f to Color.Black,
            0.82f to Color.Black,
            1.0f to Color.Transparent,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(lineHeightDp)
            .clipToBounds()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                drawRect(brush = fadeBrush, blendMode = BlendMode.DstIn)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        messages.forEachIndexed { idx, line ->
            val offsetLines = idx - animatedIndex
            if (offsetLines in -1.2f..1.2f) {
                Text(
                    text = line,
                    style = style,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = offsetLines * lineHeightDp.toPx()
                            alpha = (1f - kotlin.math.abs(offsetLines)).coerceIn(0f, 1f)
                        },
                )
            }
        }
    }
}
