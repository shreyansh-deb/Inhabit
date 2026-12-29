package com.inhabit.app.feature.routines

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import com.inhabit.app.core.designsystem.shape.G2TopRoundedShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.inhabit.app.core.alarm.HabitLinkValidator
import com.inhabit.app.core.audio.InhabitSoundEngine
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.LocalInhabitFontFamily
import com.inhabit.app.core.designsystem.LocalInhabitFontScale
import com.inhabit.app.core.designsystem.LocalInhabitMotion
import com.inhabit.app.core.designsystem.ScallopedCookieShape
import com.inhabit.app.core.designsystem.inhabitTabularMetricStyle
import com.inhabit.app.core.designsystem.components.ExpressiveSwitch
import com.inhabit.app.core.designsystem.components.habitIconFor
import com.inhabit.app.core.designsystem.components.tactilePressScale
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitColorTone
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitIconKey
import com.inhabit.app.data.local.RoutineRole
import com.inhabit.app.data.local.StrictnessTier
import com.inhabit.app.data.local.TimeOfDayBucket
import java.time.DayOfWeek

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditHabitSheet(
    existingHabit: HabitEntity?,
    allHabits: List<HabitEntity> = emptyList(),
    hydrationUnitMl: Int = 300,
    soundEngine: InhabitSoundEngine,
    onSave: (HabitEntity) -> Unit,
    onDelete: ((HabitEntity) -> Unit)? = null,
    onTestReminder: ((HabitEntity) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val motion = LocalInhabitMotion.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingHabit) { mutableStateOf(existingHabit?.title ?: "") }
    var subtitle by remember(existingHabit) { mutableStateOf(existingHabit?.subtitle ?: "") }
    var selectedTone by remember(existingHabit) {
        mutableStateOf(existingHabit?.resolvedColorTone() ?: HabitColorTone.PLUM)
    }
    var selectedIcon by remember(existingHabit) {
        mutableStateOf(existingHabit?.resolvedIconKey() ?: HabitIconKey.FOCUS)
    }
    var selectedRole by remember(existingHabit) {
        mutableStateOf(existingHabit?.resolvedRole() ?: RoutineRole.GENERAL)
    }
    var frequency by remember(existingHabit) {
        mutableStateOf(existingHabit?.resolvedFrequency() ?: FrequencyType.DAILY)
    }
    var startMinutes by remember(existingHabit) {
        mutableIntStateOf(existingHabit?.startTimeMinutes ?: 8 * 60)
    }
    var endMinutes by remember(existingHabit) {
        mutableIntStateOf(existingHabit?.endTimeMinutes ?: 24 * 60)
    }
    var intervalMinutes by remember(existingHabit) {
        mutableIntStateOf(existingHabit?.intervalMinutes ?: 90)
    }
    var targetCount by remember(existingHabit) {
        mutableIntStateOf(existingHabit?.targetCount ?: if (selectedIcon == HabitIconKey.WATER) 8 else 1)
    }
    var scheduledMinutes by remember(existingHabit) {
        mutableIntStateOf(existingHabit?.scheduledTimeMinutes ?: 19 * 60 + 30)
    }
    var daysMask by remember(existingHabit) {
        mutableIntStateOf(existingHabit?.daysOfWeekMask ?: HabitEntity.dayBit(DayOfWeek.FRIDAY))
    }
    var strictness by remember(existingHabit) {
        mutableStateOf(existingHabit?.resolvedStrictness() ?: StrictnessTier.GENTLE)
    }
    val validLinkCandidates = remember(existingHabit?.id, allHabits) {
        HabitLinkValidator.validParentCandidates(existingHabit?.id ?: 0L, allHabits)
    }
    var moreOptionsExpanded by remember(existingHabit) {
        mutableStateOf(existingHabit?.isLinkedToParent() == true)
    }
    var linkedParentId by remember(existingHabit) {
        mutableStateOf(existingHabit?.linkedParentHabitId?.takeIf { id -> validLinkCandidates.any { it.id == id } })
    }
    var linkedDelayMinutes by remember(existingHabit) {
        mutableIntStateOf(HabitLinkValidator.normalizeDelayMinutes(existingHabit?.linkedDelayMinutes ?: 10))
    }
    var linkedFallbackToStartTime by remember(existingHabit) {
        mutableStateOf(existingHabit?.linkedFallbackToStartTime ?: true)
    }
    var showCustomDelay by remember(existingHabit) {
        mutableStateOf((existingHabit?.linkedDelayMinutes ?: 10) !in listOf(5, 10, 15, 30))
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
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (existingHabit == null) "New Habit" else "Edit Habit",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (existingHabit != null && onDelete != null) {
                        IconButton(
                            onClick = {
                                soundEngine.playUndoOrDelete()
                                onDelete(existingHabit)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Habit",
                                tint = colors.coral,
                            )
                        }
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
            }

            // Title input (upfront minimal form — notes, color, icon & linking live under More options)
            TextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        text = "Habit name (e.g., Hydration, Evening Dry Fruits)",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                singleLine = true,
                shape = G2RoundedCornerShape(20.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colors.sheetField,
                    unfocusedContainerColor = colors.sheetField,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            // 3-Way Frequency Segmented Pill
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Frequency",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    shape = CircleShape,
                    color = colors.sheetField,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FrequencyType.entries.forEach { option ->
                            val selected = frequency == option
                            val bg by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = motion.expressiveSpring(),
                                label = "freq_seg_bg",
                            )
                            val fg = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .clickable {
                                        soundEngine.playSoftTap()
                                        frequency = option
                                        if (option == FrequencyType.INTERVAL && targetCount < 2) {
                                            targetCount = 8
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = fg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Dynamic Progressive-Disclosure Controls
                AnimatedContent(
                    targetState = frequency,
                    label = "freq_disclosure",
                ) { mode ->
                    Surface(
                        shape = G2RoundedCornerShape(24.dp),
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
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            when (mode) {
                                FrequencyType.INTERVAL -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        TimePillButton(
                                            label = "Start",
                                            minutes = startMinutes,
                                            onClick = {
                                                val h = (startMinutes / 60).coerceIn(0, 23)
                                                val m = startMinutes % 60
                                                TimePickerDialog(
                                                    context,
                                                    { _, pickedH, pickedM ->
                                                        soundEngine.playSoftTap()
                                                        val pickedStart = pickedH * 60 + pickedM
                                                        startMinutes = pickedStart
                                                        if (endMinutes <= pickedStart) {
                                                            endMinutes = (pickedStart + 60).coerceAtMost(24 * 60)
                                                        }
                                                    },
                                                    h,
                                                    m,
                                                    true,
                                                ).show()
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                        TimePillButton(
                                            label = "End",
                                            minutes = endMinutes,
                                            onClick = {
                                                val h = (endMinutes / 60).coerceIn(0, 23)
                                                val m = endMinutes % 60
                                                TimePickerDialog(
                                                    context,
                                                    { _, pickedH, pickedM ->
                                                        soundEngine.playSoftTap()
                                                        val picked = pickedH * 60 + pickedM
                                                        val resolvedEnd = if (picked == 0) 24 * 60 else picked
                                                        endMinutes = if (resolvedEnd <= startMinutes) {
                                                            (startMinutes + 60).coerceAtMost(24 * 60)
                                                        } else {
                                                            resolvedEnd
                                                        }
                                                    },
                                                    h,
                                                    m,
                                                    true,
                                                ).show()
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    // Inhabit pills
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Inhabit",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            listOf(45, 60, 90, 120).forEach { mins ->
                                                val active = intervalMinutes == mins
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (active) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        colors.sheetContainer
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            soundEngine.playSoftTap()
                                                            intervalMinutes = mins
                                                        },
                                                ) {
                                                    Text(
                                                        text = "${mins}m",
                                                        style = inhabitTabularMetricStyle(
                                                            fontFamily = fontFamily,
                                                            sizeSp = 12f,
                                                            fontScale = fontScale,
                                                            weight = FontWeight.SemiBold,
                                                        ),
                                                        color = if (active) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 9.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Daily Target stepper
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column {
                                            Text(
                                                text = "Daily Target",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = if (selectedIcon == HabitIconKey.WATER) {
                                                    "${targetCount * hydrationUnitMl} ml total"
                                                } else {
                                                    "$targetCount check-ins per day"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            StepperCircleButton(
                                                icon = Icons.Rounded.Remove,
                                                contentDescription = "Decrease target",
                                                onClick = {
                                                    if (targetCount > 1) {
                                                        targetCount -= 1
                                                        soundEngine.playDetentTick()
                                                    }
                                                },
                                            )
                                            Text(
                                                text = targetCount.toString(),
                                                style = inhabitTabularMetricStyle(
                                                    fontFamily = fontFamily,
                                                    sizeSp = 16f,
                                                    fontScale = fontScale,
                                                    weight = FontWeight.Bold,
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            StepperCircleButton(
                                                icon = Icons.Rounded.Add,
                                                contentDescription = "Increase target",
                                                onClick = {
                                                    if (targetCount < 16) {
                                                        targetCount += 1
                                                        soundEngine.playDetentTick()
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }

                                FrequencyType.DAILY -> {
                                    TimePillButton(
                                        label = "Reminder Time",
                                        minutes = scheduledMinutes,
                                        showPeriodBadge = true,
                                        onClick = {
                                            val h = (scheduledMinutes / 60).coerceIn(0, 23)
                                            val m = scheduledMinutes % 60
                                            TimePickerDialog(
                                                context,
                                                { _, pickedH, pickedM ->
                                                    soundEngine.playSoftTap()
                                                    scheduledMinutes = pickedH * 60 + pickedM
                                                },
                                                h,
                                                m,
                                                true,
                                            ).show()
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                FrequencyType.WEEKLY -> {
                                    Text(
                                        text = "Active Weekdays",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        dayLetters.forEachIndexed { idx, letter ->
                                            val bit = 1 shl idx
                                            val active = (daysMask and bit) != 0
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(
                                                        if (active) {
                                                            ScallopedCookieShape(lobes = 8, depthFraction = 0.11f)
                                                        } else {
                                                            CircleShape
                                                        },
                                                    )
                                                    .background(
                                                        if (active) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            colors.sheetContainer
                                                        },
                                                    )
                                                    .clickable {
                                                        soundEngine.playSoftTap()
                                                        val toggled = daysMask xor bit
                                                        if (toggled != 0) {
                                                            daysMask = toggled
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = letter,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (active) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    TimePillButton(
                                        label = "Reminder Time",
                                        minutes = scheduledMinutes,
                                        showPeriodBadge = true,
                                        onClick = {
                                            val h = (scheduledMinutes / 60).coerceIn(0, 23)
                                            val m = scheduledMinutes % 60
                                            TimePickerDialog(
                                                context,
                                                { _, pickedH, pickedM ->
                                                    soundEngine.playSoftTap()
                                                    scheduledMinutes = pickedH * 60 + pickedM
                                                },
                                                h,
                                                m,
                                                true,
                                            ).show()
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3-Way Strictness Segmented Pill
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Strictness",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    shape = CircleShape,
                    color = colors.sheetField,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StrictnessTier.entries.forEach { tier ->
                            val selected = strictness == tier
                            val bg by animateColorAsState(
                                targetValue = if (selected) {
                                    when (tier) {
                                        StrictnessTier.GENTLE -> MaterialTheme.colorScheme.primary
                                        StrictnessTier.ALARM -> colors.lime
                                        StrictnessTier.LOCKDOWN -> colors.coral
                                    }
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = motion.expressiveSpring(),
                                label = "strictness_seg_bg",
                            )
                            val fg = if (selected) {
                                when (tier) {
                                    StrictnessTier.GENTLE -> MaterialTheme.colorScheme.onPrimary
                                    StrictnessTier.ALARM -> colors.onLime
                                    StrictnessTier.LOCKDOWN -> colors.onCoral
                                }
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .clickable {
                                        soundEngine.playSoftTap()
                                        strictness = tier
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tier.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = fg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = strictness.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            // Collapsible More options: linked habit chaining
            Surface(
                shape = G2RoundedCornerShape(24.dp),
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
                                moreOptionsExpanded = !moreOptionsExpanded
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "More options",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (linkedParentId != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = "+${linkedDelayMinutes}m",
                                        style = inhabitTabularMetricStyle(
                                            fontFamily = fontFamily,
                                            sizeSp = 11f,
                                            fontScale = fontScale,
                                            weight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = if (moreOptionsExpanded) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = if (moreOptionsExpanded) "Collapse options" else "Expand options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(
                        visible = moreOptionsExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Note",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextField(
                                    value = subtitle,
                                    onValueChange = { subtitle = it },
                                    placeholder = {
                                        Text(
                                            text = "Short cue or note (optional)",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    },
                                    singleLine = true,
                                    shape = G2RoundedCornerShape(18.dp),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = colors.sheetContainer,
                                        unfocusedContainerColor = colors.sheetContainer,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Color & Icon",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    HabitColorTone.entries.forEach { tone ->
                                        val active = selectedTone == tone
                                        val spec = colors.tonalBento(tone)
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(
                                                    if (active) {
                                                        ScallopedCookieShape(lobes = 8, depthFraction = 0.12f)
                                                    } else {
                                                        CircleShape
                                                    },
                                                )
                                                .background(spec.start)
                                                .clickable {
                                                    soundEngine.playSoftTap()
                                                    selectedTone = tone
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (active) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = tone.label,
                                                    tint = spec.onContainer,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    HabitIconKey.entries.forEach { iconKey ->
                                        val active = selectedIcon == iconKey
                                        val bg by animateColorAsState(
                                            targetValue = if (active) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                colors.sheetContainer
                                            },
                                            animationSpec = motion.expressiveSpring(),
                                            label = "icon_pick_bg",
                                        )
                                        val fg = if (active) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(bg)
                                                .clickable {
                                                    soundEngine.playSoftTap()
                                                    selectedIcon = iconKey
                                                    if (iconKey == HabitIconKey.WATER && frequency == FrequencyType.INTERVAL && targetCount == 1) {
                                                        targetCount = 8
                                                    }
                                                    if (iconKey == HabitIconKey.WATER && selectedRole == RoutineRole.GENERAL) {
                                                        selectedRole = RoutineRole.HYDRATION
                                                    } else if (iconKey == HabitIconKey.SLEEP && selectedRole == RoutineRole.GENERAL) {
                                                        selectedRole = RoutineRole.SLEEP
                                                    }
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = habitIconFor(iconKey),
                                                contentDescription = iconKey.label,
                                                tint = fg,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Routine role (for Reports)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    RoutineRole.entries.forEach { role ->
                                        val active = selectedRole == role
                                        Surface(
                                            shape = G2RoundedCornerShape(14.dp),
                                            color = if (active) MaterialTheme.colorScheme.primary else colors.sheetContainer,
                                            modifier = Modifier
                                                .clip(G2RoundedCornerShape(14.dp))
                                                .clickable {
                                                    soundEngine.playSoftTap()
                                                    selectedRole = role
                                                },
                                        ) {
                                            Text(
                                                text = role.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (active) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Link to another habit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (validLinkCandidates.isEmpty()) {
                                    Text(
                                        text = "Add another habit first to chain reminders together.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        val noneSelected = linkedParentId == null
                                        Surface(
                                            shape = CircleShape,
                                            color = if (noneSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                colors.sheetContainer
                                            },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    soundEngine.playSoftTap()
                                                    linkedParentId = null
                                                },
                                        ) {
                                            Text(
                                                text = "None",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (noneSelected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                            )
                                        }
                                        validLinkCandidates.forEach { candidate ->
                                            val selected = linkedParentId == candidate.id
                                            Surface(
                                                shape = CircleShape,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    colors.sheetContainer
                                                },
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        soundEngine.playSoftTap()
                                                        linkedParentId = candidate.id
                                                    },
                                            ) {
                                                Text(
                                                    text = candidate.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = linkedParentId != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Delay after completing parent",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            listOf(5, 10, 15, 30).forEach { mins ->
                                                val active = !showCustomDelay && linkedDelayMinutes == mins
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (active) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        colors.sheetContainer
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            soundEngine.playSoftTap()
                                                            showCustomDelay = false
                                                            linkedDelayMinutes = mins
                                                        },
                                                ) {
                                                    Text(
                                                        text = "${mins}m",
                                                        style = inhabitTabularMetricStyle(
                                                            fontFamily = fontFamily,
                                                            sizeSp = 12f,
                                                            fontScale = fontScale,
                                                            weight = FontWeight.SemiBold,
                                                        ),
                                                        color = if (active) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 9.dp),
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = if (showCustomDelay) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    colors.sheetContainer
                                                },
                                                modifier = Modifier
                                                    .weight(1.25f)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        soundEngine.playSoftTap()
                                                        showCustomDelay = true
                                                    },
                                            ) {
                                                Text(
                                                    text = "Custom",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = if (showCustomDelay) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 9.dp),
                                                )
                                            }
                                        }

                                        AnimatedVisibility(visible = showCustomDelay) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = "Custom delay (1 - 240 min)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    StepperCircleButton(
                                                        icon = Icons.Rounded.Remove,
                                                        contentDescription = "Decrease delay",
                                                        onClick = {
                                                            if (linkedDelayMinutes > HabitLinkValidator.MIN_DELAY_MINUTES) {
                                                                linkedDelayMinutes = (linkedDelayMinutes - 5)
                                                                    .coerceAtLeast(HabitLinkValidator.MIN_DELAY_MINUTES)
                                                                soundEngine.playDetentTick()
                                                            }
                                                        },
                                                    )
                                                    Text(
                                                        text = "${linkedDelayMinutes}m",
                                                        style = inhabitTabularMetricStyle(
                                                            fontFamily = fontFamily,
                                                            sizeSp = 14f,
                                                            fontScale = fontScale,
                                                            weight = FontWeight.Bold,
                                                        ),
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    StepperCircleButton(
                                                        icon = Icons.Rounded.Add,
                                                        contentDescription = "Increase delay",
                                                        onClick = {
                                                            if (linkedDelayMinutes < HabitLinkValidator.MAX_DELAY_MINUTES) {
                                                                linkedDelayMinutes = (linkedDelayMinutes + 5)
                                                                    .coerceAtMost(HabitLinkValidator.MAX_DELAY_MINUTES)
                                                                soundEngine.playDetentTick()
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "Use start time as fallback",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "Still reminds at your start time if you forget to check off the first habit.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        ExpressiveSwitch(
                                            checked = linkedFallbackToStartTime,
                                            onCheckedChange = { checked ->
                                                soundEngine.playToggle(checked)
                                                linkedFallbackToStartTime = checked
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val buildHabitEntity = { resolvedTitle: String ->
                val finalTarget = if (frequency == FrequencyType.INTERVAL) {
                    targetCount.coerceAtLeast(1)
                } else {
                    1
                }
                HabitEntity(
                    id = existingHabit?.id ?: 0L,
                    title = resolvedTitle,
                    subtitle = subtitle.trim(),
                    iconKey = selectedIcon.name,
                    colorTone = selectedTone.name,
                    frequencyType = frequency.name,
                    startTimeMinutes = startMinutes,
                    endTimeMinutes = endMinutes,
                    intervalMinutes = intervalMinutes,
                    targetCount = finalTarget,
                    scheduledTimeMinutes = scheduledMinutes,
                    daysOfWeekMask = if (frequency == FrequencyType.WEEKLY) daysMask else HabitEntity.ALL_DAYS_MASK,
                    strictness = strictness.name,
                    isActive = existingHabit?.isActive ?: true,
                    sortOrder = existingHabit?.sortOrder ?: 10,
                    linkedParentHabitId = linkedParentId,
                    linkedDelayMinutes = HabitLinkValidator.normalizeDelayMinutes(linkedDelayMinutes),
                    linkedFallbackToStartTime = linkedFallbackToStartTime,
                    nextScheduledEpochMs = existingHabit?.nextScheduledEpochMs ?: 0L,
                    routineRole = selectedRole.name,
                )
            }

            if (existingHabit != null && onTestReminder != null) {
                val testInteraction = remember { MutableInteractionSource() }
                Surface(
                    shape = CircleShape,
                    color = colors.sheetField,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactilePressScale(interactionSource = testInteraction)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = testInteraction,
                            indication = null,
                        ) {
                            val cleanTitle = title.trim().ifEmpty { existingHabit.title }
                            soundEngine.playSoftTap()
                            onTestReminder(buildHabitEntity(cleanTitle))
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Test Reminder (5s)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.sheetContainer,
                        ) {
                            Text(
                                text = strictness.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Save Button
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) return@Button
                    val entity = buildHabitEntity(cleanTitle)
                    soundEngine.playHabitComplete()
                    onSave(entity)
                },
                enabled = title.trim().isNotEmpty(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (existingHabit == null) "Save Habit" else "Update Habit",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun TimePillButton(
    label: String,
    minutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPeriodBadge: Boolean = false,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = G2RoundedCornerShape(18.dp),
        color = colors.sheetContainer,
        modifier = modifier
            .tactilePressScale(interactionSource = interactionSource)
            .clip(G2RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = HabitEntity.formatMinutes(minutes),
                    style = inhabitTabularMetricStyle(
                        fontFamily = fontFamily,
                        sizeSp = 14f,
                        fontScale = fontScale,
                        weight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (showPeriodBadge) {
                    val period = TimeOfDayBucket.fromMinutes(minutes)
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = LocalInhabitColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .tactilePressScale(interactionSource = interactionSource)
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.sheetContainer)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
        )
    }
}
