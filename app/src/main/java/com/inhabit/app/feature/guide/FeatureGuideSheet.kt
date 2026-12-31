package com.inhabit.app.feature.guide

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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.inhabit.app.core.audio.InhabitSoundEngine
import com.inhabit.app.core.designsystem.FourLeafCloverShape
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.LocalInhabitFontFamily
import com.inhabit.app.core.designsystem.LocalInhabitFontScale
import com.inhabit.app.core.designsystem.ScallopedCookieShape
import com.inhabit.app.core.designsystem.inhabitTabularMetricStyle
import com.inhabit.app.core.designsystem.components.tactilePressScale
import com.inhabit.app.core.designsystem.motion.MorphChevronArrowIcon
import com.inhabit.app.core.designsystem.motion.SyncedAccordionCard
import com.inhabit.app.core.easteregg.EasterEggId
import com.inhabit.app.core.update.HighlightActionTarget
import androidx.compose.ui.text.font.FontWeight

@Immutable
private data class GuideTopic(
    val id: String,
    val title: String,
    val summary: String,
    val actionLabel: String,
    val icon: ImageVector,
    val target: HighlightActionTarget,
)

private val guideTopics = listOf(
    GuideTopic(
        id = "rolling_timers",
        title = "Rolling Hydration & Interval Timers",
        summary = "Interval habits like Hydration automatically shift their next reminder based on when you actually log or snooze. If you snooze from 10:30 to 10:45 and drink then, your next 90-minute reminder moves cleanly to 12:15.",
        actionLabel = "Open",
        icon = Icons.Rounded.WaterDrop,
        target = HighlightActionTarget.ROUTINES,
    ),
    GuideTopic(
        id = "hold_to_complete",
        title = "2-Second Hold-to-Complete",
        summary = "Scrolling down Today will never accidentally mark a habit done. Press and hold any habit card for 2 seconds until it pops into Completed; your hold stays locked onto that card even if your thumb drifts, and Undo is always one tap away.",
        actionLabel = "Try it",
        icon = Icons.Rounded.TouchApp,
        target = HighlightActionTarget.TODAY,
    ),
    GuideTopic(
        id = "strictness_levels",
        title = "Gentle, Alarm & Lockdown",
        summary = "Use Gentle for quiet check-ins with quick actions, Alarm for habits that should keep ringing until answered, and Lockdown for must-do routines that stay pinned over your screen until you hold to complete or snooze.",
        actionLabel = "Open",
        icon = Icons.Rounded.Lock,
        target = HighlightActionTarget.ADD_HABIT,
    ),
    GuideTopic(
        id = "linked_habits",
        title = "Linked Habits (Chaining)",
        summary = "Open More options inside any habit to link it to another routine, such as Wake Up followed 10 minutes later by Hydration. Keep the fallback start time switch on if you still want a backup alert when the first habit is skipped.",
        actionLabel = "Try it",
        icon = Icons.Rounded.Link,
        target = HighlightActionTarget.ADD_HABIT,
    ),
    GuideTopic(
        id = "quiet_windows",
        title = "Quiet Windows (Sleep & College)",
        summary = "Set recurring schedules for times you should not be interrupted. Drop mode (great for Sleep) deletes missed alarms and snoozes completely, while Hold & Resume (great for College) queues reminders and delivers them when the window ends. Use Pause anytime for a quick break.",
        actionLabel = "Open",
        icon = Icons.Rounded.Bedtime,
        target = HighlightActionTarget.QUIET_WINDOWS,
    ),
    GuideTopic(
        id = "silent_freeze",
        title = "Silent & Vibrate Freeze",
        summary = "When Respect Silent & Vibrate is on, Inhabit holds alerts while your phone is muted or vibrating instead of disturbing a meeting or class. As soon as you switch back to Ringing, queued reminders resume sequentially.",
        actionLabel = "Open",
        icon = Icons.AutoMirrored.Rounded.VolumeOff,
        target = HighlightActionTarget.ROUTINE_RULES,
    ),
    GuideTopic(
        id = "focus_shields",
        title = "Focus Shields",
        summary = "Block distracting apps with Quiet Hours for scheduled breaks, Daily Cap for time budgets, or Earn Unlock to keep apps locked until you finish a chosen habit. If you urgently need an app, hold 3 seconds on the blocker for a 5-minute Grace Pass.",
        actionLabel = "Open",
        icon = Icons.Rounded.Shield,
        target = HighlightActionTarget.SHIELDS,
    ),
    GuideTopic(
        id = "themes_updates",
        title = "Themes, Glass & Direct Updates",
        summary = "Switch between five themes (System, Light, Dusk, Dark, OLED), three glass styles (Solid, Translucent, Liquid Glass), and custom fonts in Look & Feel. Check for signed releases and install updates directly from Settings -> Updates & Guide.",
        actionLabel = "Try it",
        icon = Icons.Rounded.Palette,
        target = HighlightActionTarget.APPEARANCE,
    ),
)

/**
 * Permanent 100% solid opaque "How Inhabit Works" feature guide with expandable cards
 * and direct deep links to each screen or sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureGuideSheet(
    soundEngine: InhabitSoundEngine,
    discoveredCuriosities: Set<String> = emptySet(),
    onNavigateTarget: (HighlightActionTarget) -> Unit,
    onReplayOnboarding: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expandedTopicId by remember { mutableStateOf<String?>(guideTopics.firstOrNull()?.id) }
    var showCuriositiesList by remember { mutableStateOf(false) }
    val discoveredIds = remember(discoveredCuriosities) {
        discoveredCuriosities.mapNotNull { raw ->
            runCatching { EasterEggId.valueOf(raw) }.getOrNull()
        }.toSet()
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "How Inhabit Works",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Tap any topic to expand details or jump right in",
                        style = MaterialTheme.typography.bodySmall,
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
                        contentDescription = "Close Guide",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            guideTopics.forEach { topic ->
                val expanded = expandedTopicId == topic.id
                SyncedAccordionCard(
                    expanded = expanded,
                    onToggle = {
                        soundEngine.playSoftTap()
                        expandedTopicId = if (expanded) null else topic.id
                    },
                    containerColor = colors.sheetField,
                    cornerRadius = 22.dp,
                    headerPaddingHorizontal = 16.dp,
                    headerPaddingVertical = 14.dp,
                    headerContent = {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (expanded) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        colors.sheetContainer
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = topic.icon,
                                contentDescription = null,
                                tint = if (expanded) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Text(
                            text = topic.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    bodyContent = {
                        Text(
                            text = topic.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val actionInteraction = remember { MutableInteractionSource() }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .tactilePressScale(interactionSource = actionInteraction)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = actionInteraction,
                                    indication = null,
                                ) {
                                    soundEngine.playTabSelect(1)
                                    onDismiss()
                                    onNavigateTarget(topic.target)
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = topic.actionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                MorphChevronArrowIcon(
                                    extended = expanded,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    size = 15.dp,
                                )
                            }
                        }
                    },
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                TextButton(
                    onClick = {
                        soundEngine.playTabSelect(0)
                        onDismiss()
                        onReplayOnboarding()
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp),
                    )
                    Text(
                        text = "Replay Onboarding",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            if (discoveredIds.isNotEmpty()) {
                val totalCount = EasterEggId.entries.size
                SyncedAccordionCard(
                    expanded = showCuriositiesList,
                    onToggle = {
                        soundEngine.playDetentTick()
                        showCuriositiesList = !showCuriositiesList
                    },
                    containerColor = colors.sheetField,
                    cornerRadius = 20.dp,
                    headerPaddingHorizontal = 14.dp,
                    headerPaddingVertical = 11.dp,
                    headerContent = {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(FourLeafCloverShape())
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = "Curiosities found: ${discoveredIds.size} / $totalCount",
                            style = inhabitTabularMetricStyle(
                                fontFamily = fontFamily,
                                sizeSp = 13f,
                                fontScale = fontScale,
                                weight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    bodyContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            EasterEggId.entries.forEach { egg ->
                                val found = egg in discoveredIds
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (found) egg.displayName else "?",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (found) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        },
                                    )
                                    Surface(
                                        shape = G2RoundedCornerShape(10.dp),
                                        color = if (found) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            colors.sheetContainer
                                        },
                                    ) {
                                        Text(
                                            text = if (found) "Found" else "Hidden",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (found) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}
