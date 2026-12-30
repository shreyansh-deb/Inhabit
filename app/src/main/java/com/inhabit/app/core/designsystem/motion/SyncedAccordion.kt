package com.inhabit.app.core.designsystem.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape

/**
 * Reusable G2-rounded accordion pairing `expandVertically`/`shrinkVertically`
 * with a chevron rotating `0f -> 180f` on the exact same `260ms FastOutSlowInEasing` timeline.
 */
@Composable
fun SyncedAccordionCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    containerColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    headerPaddingHorizontal: Dp = 16.dp,
    headerPaddingVertical: Dp = 14.dp,
    bodySpacing: Dp = 12.dp,
    chevronTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    headerContent: @Composable RowScope.() -> Unit,
    bodyContent: @Composable ColumnScope.() -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val shape = G2RoundedCornerShape(cornerRadius)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 280,
            easing = FastOutSlowInEasing,
        ),
        label = "accordion_chevron_rot",
    )

    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggle,
                    )
                    .padding(horizontal = headerPaddingHorizontal, vertical = headerPaddingVertical),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    content = headerContent,
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = chevronTint,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = rotation },
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (reducedMotion) {
                    fadeIn(tween(120))
                } else {
                    expandVertically(tween(280, easing = FastOutSlowInEasing)) +
                        fadeIn(tween(220, easing = FastOutSlowInEasing))
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(100))
                } else {
                    shrinkVertically(tween(280, easing = FastOutSlowInEasing)) +
                        fadeOut(tween(170, easing = FastOutSlowInEasing))
                },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = headerPaddingHorizontal,
                            end = headerPaddingHorizontal,
                            bottom = headerPaddingVertical,
                        ),
                    verticalArrangement = Arrangement.spacedBy(bodySpacing),
                    content = bodyContent,
                )
            }
        }
    }
}

/**
 * Header-only flipping chevron synced to the same `260ms FastOutSlowInEasing` curve,
 * ideal for collapsible LazyColumn section headers like `Completed (N)` on `TodayScreen`.
 */
@Composable
fun SyncedChevronIcon(
    expanded: Boolean,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    val reducedMotion = LocalReducedMotion.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 280,
            easing = FastOutSlowInEasing,
        ),
        label = "synced_section_chevron",
    )
    Icon(
        imageVector = Icons.Rounded.KeyboardArrowDown,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = rotation },
    )
}
