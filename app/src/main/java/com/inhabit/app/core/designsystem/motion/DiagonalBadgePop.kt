package com.inhabit.app.core.designsystem.motion

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * Keeps the parent anchor completely stationary while popping a badge diagonally
 * out from icon center (`-6dp,+6dp -> 0,0`) with an overshoot spring (`dampingRatio = 0.52f`).
 */
@Composable
fun AnchoredBadgeBox(
    showBadge: Boolean,
    badge: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    badgeAlignment: Alignment = Alignment.TopEnd,
    restingOffsetX: Dp = 4.dp,
    restingOffsetY: Dp = (-4).dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (showBadge) 1f else 0f,
        animationSpec = if (reducedMotion) {
            tween(120)
        } else {
            spring(dampingRatio = 0.52f, stiffness = 550f)
        },
        label = "diag_badge_scale",
    )
    val tx by animateDpAsState(
        targetValue = if (showBadge || reducedMotion) 0.dp else (-6).dp,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.52f, stiffness = 550f)
        },
        label = "diag_badge_tx",
    )
    val ty by animateDpAsState(
        targetValue = if (showBadge || reducedMotion) 0.dp else 6.dp,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.52f, stiffness = 550f)
        },
        label = "diag_badge_ty",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        content()
        if (scale > 0.01f) {
            Box(
                modifier = Modifier
                    .align(badgeAlignment)
                    .offset { IntOffset(restingOffsetX.roundToPx(), restingOffsetY.roundToPx()) }
                    .graphicsLayer {
                        translationX = tx.toPx()
                        translationY = ty.toPx()
                        scaleX = scale
                        scaleY = scale
                        alpha = scale.coerceIn(0f, 1f)
                    },
            ) {
                badge()
            }
        }
    }
}
