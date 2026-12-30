package com.inhabit.app.core.designsystem.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.inhabit.app.core.designsystem.InhabitPaletteTokens
import com.inhabit.app.core.designsystem.LocalInhabitGlassStyle
import com.inhabit.app.core.designsystem.ScallopedCookieShape
import com.inhabit.app.core.designsystem.motion.AmbientHueBadge
import com.inhabit.app.core.designsystem.motion.LocalReducedMotion
import com.inhabit.app.core.designsystem.motion.MotionMath
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import com.inhabit.app.data.preferences.GlassStyle
import kotlinx.coroutines.delay
import kotlin.math.abs

@Immutable
data class InhabitSnackbarData(
    val id: Long = System.nanoTime(),
    val message: String,
    val actionLabel: String? = null,
    val icon: ImageVector = Icons.Rounded.WaterDrop,
    val onAction: (() -> Unit)? = null,
    val ambientBadgeLabel: String? = null,
)

/**
 * Single-banner wrapper forwarding straight into the Sonner-style [ExpressiveSnackbarStackHost].
 */
@Composable
fun ExpressiveSnackbarHost(
    snackbarData: InhabitSnackbarData?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    autoDismissMs: Long = 4200L,
) {
    ExpressiveSnackbarStackHost(
        banners = if (snackbarData != null) listOf(snackbarData) else emptyList(),
        onDismissId = { onDismiss() },
        modifier = modifier,
        autoDismissMs = autoDismissMs,
    )
}

/**
 * Sonner-style depth-compressed floating banner stack capped at 3 visible banners above the dock.
 * Supports swipe-to-dismiss, `key(item.id)` identity stability, and GPU-only depth transforms.
 */
@Composable
fun ExpressiveSnackbarStackHost(
    banners: List<InhabitSnackbarData>,
    onDismissId: (Long) -> Unit,
    modifier: Modifier = Modifier,
    autoDismissMs: Long = 4200L,
) {
    val reducedMotion = LocalReducedMotion.current
    val visible = remember(banners) {
        MotionMath.capVisibleBanners(banners, MotionMath.MAX_VISIBLE_BANNERS)
    }

    if (visible.isEmpty()) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        visible.forEachIndexed { index, data ->
            key(data.id) {
                val transform = MotionMath.bannerTransformForIndex(
                    index = index,
                    totalCount = visible.size,
                    reducedMotion = reducedMotion,
                )
                val isFront = transform.depth == 0
                var dragOffsetX by remember(data.id) { mutableFloatStateOf(0f) }

                LaunchedEffect(data.id) {
                    delay(autoDismissMs)
                    onDismissId(data.id)
                }

                val stackSpringFloat = if (reducedMotion) {
                    tween<Float>(120)
                } else {
                    spring(dampingRatio = 0.68f, stiffness = 420f)
                }
                val stackSpringDp = if (reducedMotion) {
                    tween<androidx.compose.ui.unit.Dp>(120)
                } else {
                    spring(dampingRatio = 0.68f, stiffness = 420f)
                }

                val animScale by animateFloatAsState(
                    targetValue = transform.scale,
                    animationSpec = stackSpringFloat,
                    label = "banner_stack_scale",
                )
                val animTranslationY by animateDpAsState(
                    targetValue = transform.translationYDp.dp,
                    animationSpec = stackSpringDp,
                    label = "banner_stack_ty",
                )
                val animAlpha by animateFloatAsState(
                    targetValue = transform.alpha * (1f - (abs(dragOffsetX) / 420f).coerceIn(0f, 0.85f)),
                    animationSpec = stackSpringFloat,
                    label = "banner_stack_alpha",
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex((index + 1).toFloat())
                        .graphicsLayer {
                            scaleX = animScale
                            scaleY = animScale
                            translationX = dragOffsetX
                            translationY = animTranslationY.toPx()
                            alpha = animAlpha.coerceIn(0f, 1f)
                        }
                        .pointerInput(data.id, isFront) {
                            if (!isFront) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (abs(dragOffsetX) > 180f) {
                                        onDismissId(data.id)
                                    } else {
                                        dragOffsetX = 0f
                                    }
                                },
                                onDragCancel = { dragOffsetX = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetX += dragAmount
                                },
                            )
                        },
                ) {
                    ExpressiveSnackbar(
                        data = data,
                        onDismiss = { onDismissId(data.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun ExpressiveSnackbar(
    data: InhabitSnackbarData,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDarkBackdrop = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassStyle = LocalInhabitGlassStyle.current
    val shape = G2RoundedCornerShape(28.dp)
    val snackbarTint = when (glassStyle) {
        GlassStyle.SOLID -> InhabitPaletteTokens.SnackbarIndigo
        GlassStyle.TRANSLUCENT -> InhabitPaletteTokens.SnackbarIndigo.copy(alpha = if (isDarkBackdrop) 0.34f else 0.72f)
        GlassStyle.LIQUID_GLASS -> InhabitPaletteTokens.SnackbarIndigo
    }
    val actionInteraction = remember { MutableInteractionSource() }
    val dismissInteraction = remember { MutableInteractionSource() }

    InhabitGlassSurface(
        shape = shape,
        solidColor = InhabitPaletteTokens.SnackbarIndigo,
        tintOverride = snackbarTint,
        liquidTintOverride = snackbarTint,
        glassStyle = glassStyle,
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 12.dp, shape = shape, clip = false),
    ) {
        Row(
            modifier = Modifier
                .padding(start = 8.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(ScallopedCookieShape(lobes = 8, depthFraction = 0.11f))
                    .background(Color(0xFFDCE0FF)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = null,
                    tint = Color(0xFF22277A),
                    modifier = Modifier.size(19.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (data.ambientBadgeLabel != null) {
                    AmbientHueBadge(
                        text = data.ambientBadgeLabel,
                        contentColor = Color.White,
                    )
                }
                Text(
                    text = data.message,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (data.actionLabel != null && data.onAction != null) {
                Box(
                    modifier = Modifier
                        .tactilePressScale(interactionSource = actionInteraction)
                        .clip(CircleShape)
                        .background(Color(0x52090B2E))
                        .clickable(
                            interactionSource = actionInteraction,
                            indication = null,
                        ) {
                            data.onAction.invoke()
                            onDismiss()
                        }
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = data.actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFE6E8FF),
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                interactionSource = dismissInteraction,
                modifier = Modifier
                    .tactilePressScale(interactionSource = dismissInteraction)
                    .size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}
