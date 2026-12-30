package com.inhabit.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.motion.LocalReducedMotion
import com.inhabit.app.core.designsystem.motion.MorphCheckCloseIcon
import com.inhabit.app.core.designsystem.motion.MotionMath

/**
 * Overshoot pill toggle switch using an underdamped spring (`dampingRatio = 0.55f`),
 * mid-travel horizontal stretch (`scaleX ~1.12f`), fast track color crossfade (`160ms`),
 * and pure Canvas `MorphCheckCloseIcon` inside the thumb.
 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalInhabitColors.current
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }

    val trackWidth = 54.dp
    val trackHeight = 32.dp

    val overshootSpringDp = remember(reducedMotion) {
        if (reducedMotion) {
            tween<androidx.compose.ui.unit.Dp>(80)
        } else {
            spring(dampingRatio = 0.48f, stiffness = 480f)
        }
    }
    val overshootSpringFloat = remember(reducedMotion) {
        if (reducedMotion) {
            tween<Float>(80)
        } else {
            spring(dampingRatio = 0.48f, stiffness = 480f)
        }
    }

    val thumbSize by animateDpAsState(
        targetValue = if (checked) 24.dp else 18.dp,
        animationSpec = overshootSpringDp,
        label = "switch_thumb_size",
    )

    val thumbOffsetX by animateDpAsState(
        targetValue = if (checked) 26.dp else 7.dp,
        animationSpec = overshootSpringDp,
        label = "switch_thumb_offset",
    )

    val travelProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = overshootSpringFloat,
        label = "switch_stretch_progress",
    )

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.nestedPill.copy(alpha = 0.45f)
            checked -> MaterialTheme.colorScheme.primary
            else -> colors.nestedPill
        },
        animationSpec = tween(durationMillis = if (reducedMotion) 60 else 160),
        label = "switch_track_color",
    )

    val thumbColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            checked -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = if (reducedMotion) 60 else 160),
        label = "switch_thumb_color",
    )

    val iconTint = if (checked) {
        MaterialTheme.colorScheme.primary
    } else {
        colors.nestedPill
    }

    val borderColor = if (checked) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
    }

    Box(
        modifier = modifier
            .tactilePressScale(interactionSource = interactionSource, enabled = enabled)
            .size(width = trackWidth, height = trackHeight)
            .clip(CircleShape)
            .background(trackColor)
            .border(width = 1.5.dp, color = borderColor, shape = CircleShape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetX.roundToPx(), 0) }
                .graphicsLayer {
                    scaleX = MotionMath.safeSwitchStretch(travelProgress, reducedMotion)
                    scaleY = MotionMath.safeSwitchSquashY(travelProgress, reducedMotion)
                }
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor),
            contentAlignment = Alignment.Center,
        ) {
            MorphCheckCloseIcon(
                checked = checked,
                tint = iconTint,
                size = if (checked) 14.dp else 11.dp,
                strokeWidth = if (checked) 2.2.dp else 1.8.dp,
            )
        }
    }
}
