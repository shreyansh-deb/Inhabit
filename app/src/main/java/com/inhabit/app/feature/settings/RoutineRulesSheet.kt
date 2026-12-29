package com.inhabit.app.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import com.inhabit.app.core.designsystem.shape.G2TopRoundedShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.inhabit.app.core.alarm.ActiveQuietState
import com.inhabit.app.core.alarm.QuietWindowEvaluator
import com.inhabit.app.core.audio.InhabitSoundEngine
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.LocalInhabitFontFamily
import com.inhabit.app.core.designsystem.LocalInhabitFontScale
import com.inhabit.app.core.designsystem.ScallopedCookieShape
import com.inhabit.app.core.designsystem.inhabitTabularMetricStyle
import com.inhabit.app.core.designsystem.components.ExpressiveSwitch
import com.inhabit.app.core.designsystem.components.tactilePressScale
import com.inhabit.app.data.local.entity.QuietAfterWindowPolicy
import com.inhabit.app.data.local.entity.QuietWindowEntity

/**
 * Unified 100% solid opaque sheet combining Quiet Windows (Sleep & College),
 * Silent & Vibrate Mode Freeze, and Manual Pause controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineRulesSheet(
    quietWindows: List<QuietWindowEntity>,
    activeQuietState: ActiveQuietState,
    respectRingerMode: Boolean,
    frozenQueueCount: Int,
    manualPauseEnabled: Boolean,
    manualPauseUntilEpochMs: Long,
    manualPausePolicy: QuietAfterWindowPolicy,
    soundEngine: InhabitSoundEngine,
    onToggleQuietWindow: (Long, Boolean) -> Unit,
    onToggleRespectRingerMode: (Boolean) -> Unit,
    onToggleManualPauseQuick: () -> Unit,
    onOpenQuietWindowsManager: () -> Unit,
    onOpenManualPauseTimer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showHelpCard by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.sheetContainer,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = G2TopRoundedShape(28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(ScallopedCookieShape(lobes = 8, depthFraction = 0.12f))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Routine Rules",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (activeQuietState.isActive) {
                            val endSuffix = if (activeQuietState.endsAtEpochMs > 0L) {
                                " until ${QuietWindowEvaluator.formatEpochTime(activeQuietState.endsAtEpochMs)}"
                            } else {
                                ""
                            }
                            "${activeQuietState.label} active$endSuffix"
                        } else {
                            "Choose when Inhabit stays quiet or holds reminders"
                        },
                        style = inhabitTabularMetricStyle(
                            fontFamily = fontFamily,
                            sizeSp = 12.5f,
                            fontScale = fontScale,
                            weight = FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        soundEngine.playSoftTap()
                        onDismiss()
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Collapsible plain-English guide
            Surface(
                shape = G2RoundedCornerShape(22.dp),
                color = colors.sheetField,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                soundEngine.playSoftTap()
                                showHelpCard = !showHelpCard
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "How this works",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (showHelpCard) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AnimatedVisibility(
                        visible = showHelpCard,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Text(
                            text = "Drop (Sleep): deletes missed alarms and snoozes so nothing wakes you. Hold & Resume (College): saves reminders and fires them when class ends. Silent Freeze holds alerts while muted until Ringing returns.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        )
                    }
                }
            }

            // Quiet Windows (Sleep, College, custom)
            Surface(
                shape = G2RoundedCornerShape(24.dp),
                color = colors.sheetField,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Quiet Schedules",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${quietWindows.count { it.isEnabled }} of ${quietWindows.size} enabled",
                                style = inhabitTabularMetricStyle(
                                    fontFamily = fontFamily,
                                    sizeSp = 12f,
                                    fontScale = fontScale,
                                    weight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val manageInteraction = remember { MutableInteractionSource() }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .tactilePressScale(interactionSource = manageInteraction)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = manageInteraction,
                                    indication = null,
                                ) {
                                    soundEngine.playSoftTap()
                                    onOpenQuietWindowsManager()
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    quietWindows.forEachIndexed { idx, window ->
                        if (idx > 0) {
                            HorizontalDivider(color = colors.sheetContainer)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(colors.sheetContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = quietWindowIconFor(window.iconKey),
                                    contentDescription = null,
                                    tint = if (window.isEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Text(
                                    text = window.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${window.timeRangeLabel()}  •  ${window.resolvedPolicy().label}",
                                    style = inhabitTabularMetricStyle(
                                        fontFamily = fontFamily,
                                        sizeSp = 12f,
                                        fontScale = fontScale,
                                        weight = FontWeight.Normal,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            ExpressiveSwitch(
                                checked = window.isEnabled,
                                onCheckedChange = { enabled ->
                                    soundEngine.playToggle(enabled)
                                    onToggleQuietWindow(window.id, enabled)
                                },
                            )
                        }
                    }
                }
            }

            // Silent & Vibrate Freeze
            Surface(
                shape = G2RoundedCornerShape(24.dp),
                color = colors.sheetField,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.sheetContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Silent & Vibrate Freeze",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (frozenQueueCount > 0) {
                                "$frozenQueueCount reminder(s) held until Ringing returns"
                            } else {
                                "Pause alerts while muted and resume once Ringing returns"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ExpressiveSwitch(
                        checked = respectRingerMode,
                        onCheckedChange = { enabled ->
                            soundEngine.respectRingerMode = enabled
                            onToggleRespectRingerMode(enabled)
                            soundEngine.playToggle(enabled)
                        },
                    )
                }
            }

            // Manual Pause
            Surface(
                shape = G2RoundedCornerShape(24.dp),
                color = colors.sheetField,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colors.sheetContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsPaused,
                                contentDescription = null,
                                tint = if (manualPauseEnabled) colors.coral else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Manual Pause",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val pauseSubtitle = when {
                                manualPauseEnabled && manualPauseUntilEpochMs > 0L ->
                                    "Until ${QuietWindowEvaluator.formatEpochTime(manualPauseUntilEpochMs)}  •  ${manualPausePolicy.label}"
                                manualPauseEnabled ->
                                    "Paused until turned off  •  ${manualPausePolicy.label}"
                                else ->
                                    "Silence all alarms and reminders right now"
                            }
                            Text(
                                text = pauseSubtitle,
                                style = inhabitTabularMetricStyle(
                                    fontFamily = fontFamily,
                                    sizeSp = 12f,
                                    fontScale = fontScale,
                                    weight = FontWeight.Normal,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = manualPauseEnabled,
                            onCheckedChange = {
                                soundEngine.playToggle(!manualPauseEnabled)
                                onToggleManualPauseQuick()
                            },
                        )
                    }

                    val timerInteraction = remember { MutableInteractionSource() }
                    Surface(
                        shape = CircleShape,
                        color = colors.sheetContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePressScale(interactionSource = timerInteraction)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = timerInteraction,
                                indication = null,
                            ) {
                                soundEngine.playSoftTap()
                                onOpenManualPauseTimer()
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = "Set pause timer & after-pause rule",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
