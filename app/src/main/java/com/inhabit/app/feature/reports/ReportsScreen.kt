package com.inhabit.app.feature.reports

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inhabit.app.core.audio.InhabitSoundEngine
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.LocalInhabitFontFamily
import com.inhabit.app.core.designsystem.LocalInhabitFontScale
import com.inhabit.app.core.designsystem.LocalInhabitMotion
import com.inhabit.app.core.designsystem.components.tactilePressScale
import com.inhabit.app.core.designsystem.inhabitTabularMetricStyle
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import com.inhabit.app.core.reports.DailyTaskRow
import com.inhabit.app.core.reports.HabitMatrixRow
import com.inhabit.app.core.reports.HeatmapDayCell
import com.inhabit.app.core.reports.HydrationDayBar
import com.inhabit.app.core.reports.InhabitReport
import com.inhabit.app.core.reports.MatrixCellState
import com.inhabit.app.core.reports.ReportAggregator
import com.inhabit.app.core.reports.ReportPeriod
import com.inhabit.app.core.reports.SleepWakePoint
import com.inhabit.app.data.local.RoutineRole
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Editorial Daily, Weekly, and Monthly Reports view built with G2 continuous curvature,
 * tabular numerals, zero emojis, and full 5-theme Light/Dark contrast.
 */
@Composable
fun ReportsScreen(
    report: InhabitReport,
    selectedPeriod: ReportPeriod,
    canStepForward: Boolean,
    soundEngine: InhabitSoundEngine,
    onBack: () -> Unit,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onStepDate: (Int) -> Unit,
    onShareStory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalInhabitColors.current
    val motion = LocalInhabitMotion.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = {
                        soundEngine.playSoftTap()
                        onBack()
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column {
                    Text(
                        text = "Reports",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (report.isDemo) "Demo preview" else "Routine telemetry",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val shareInteraction = remember { MutableInteractionSource() }
            Surface(
                shape = G2RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .tactilePressScale(interactionSource = shareInteraction)
                    .clip(G2RoundedCornerShape(18.dp))
                    .clickable(
                        interactionSource = shareInteraction,
                        indication = null,
                    ) {
                        soundEngine.playSoftTap()
                        onShareStory()
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.IosShare,
                        contentDescription = "Share Story",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Story",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        // Period switcher + date navigator
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PeriodSegmentedPill(
                selectedPeriod = selectedPeriod,
                onSelect = { period ->
                    soundEngine.playTabSelect(period.ordinal)
                    onSelectPeriod(period)
                },
            )

            DateRangeNavigator(
                label = report.headerLabel,
                canStepForward = canStepForward,
                onPrevious = {
                    soundEngine.playDetentTick()
                    onStepDate(-1)
                },
                onNext = {
                    soundEngine.playDetentTick()
                    onStepDate(+1)
                },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
            targetState = report,
            transitionSpec = {
                fadeIn(tween(if (motion.animationsEnabled) 200 else 0)) togetherWith
                    fadeOut(tween(if (motion.animationsEnabled) 140 else 0))
            },
            label = "reports_content_transition",
            modifier = Modifier.weight(1f),
        ) { activeReport ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 6.dp,
                    bottom = 36.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "hero_rhythm") {
                    HeroRhythmScoreCard(
                        report = activeReport,
                        onShareStory = {
                            soundEngine.playSoftTap()
                            onShareStory()
                        },
                    )
                }

                item(key = "sleep_wake_card") {
                    SleepWakeRhythmCard(report = activeReport)
                }

                item(key = "hydration_card") {
                    HydrationFrequencyCard(report = activeReport)
                }

                item(key = "tasks_consistency_card") {
                    TasksConsistencyCard(report = activeReport)
                }
            }
        }
    }
}

@Composable
private fun PeriodSegmentedPill(
    selectedPeriod: ReportPeriod,
    onSelect: (ReportPeriod) -> Unit,
) {
    val colors = LocalInhabitColors.current
    val motion = LocalInhabitMotion.current
    val containerShape = G2RoundedCornerShape(20.dp)
    val thumbShape = G2RoundedCornerShape(16.dp)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(containerShape)
            .background(colors.card)
            .padding(4.dp),
    ) {
        val segmentWidth = maxWidth / ReportPeriod.entries.size
        val targetOffset: Dp = segmentWidth * selectedPeriod.ordinal
        val indicatorOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = motion.snappyDockSpring(),
            label = "report_period_thumb",
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(thumbShape)
                .background(MaterialTheme.colorScheme.primary),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            ReportPeriod.entries.forEach { period ->
                val selected = period == selectedPeriod
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(thumbShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(period) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = period.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DateRangeNavigator(
    label: String,
    canStepForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current

    Surface(
        shape = G2RoundedCornerShape(18.dp),
        color = colors.elevated,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous period",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = label,
                style = inhabitTabularMetricStyle(
                    fontFamily = fontFamily,
                    sizeSp = 15f,
                    fontScale = fontScale,
                    weight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = onNext,
                enabled = canStepForward,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next period",
                    tint = if (canStepForward) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
                    },
                )
            }
        }
    }
}

@Composable
private fun HeroRhythmScoreCard(
    report: InhabitReport,
    onShareStory: () -> Unit,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val motion = LocalInhabitMotion.current

    val primary = MaterialTheme.colorScheme.primary
    val secondaryContainer = MaterialTheme.colorScheme.primaryContainer
    val animatedProgress by animateFloatAsState(
        targetValue = (report.rhythmScore / 100f).coerceIn(0f, 1f),
        animationSpec = if (motion.animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
        } else {
            tween(0)
        },
        label = "rhythm_gauge_progress",
    )

    val cardShape = G2RoundedCornerShape(28.dp)
    val gaugeTrack = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val cardGradient = if (colors.isDark) {
        Brush.linearGradient(
            listOf(
                colors.promo.copy(alpha = 0.42f),
                colors.card,
            ),
        )
    } else {
        Brush.linearGradient(
            listOf(
                secondaryContainer.copy(alpha = 0.65f),
                colors.elevated,
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardGradient)
            .padding(22.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmallTonalBadge(
                        text = report.tier.label,
                        containerColor = primary.copy(alpha = 0.18f),
                        contentColor = if (colors.isDark) primary else MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    if (report.currentStreakDays > 0) {
                        SmallTonalBadge(
                            text = "${report.currentStreakDays}d streak",
                            icon = Icons.Rounded.LocalFireDepartment,
                            containerColor = colors.nestedPill,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                val ctaInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onShareStory,
                    interactionSource = ctaInteraction,
                    shape = G2RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.tactilePressScale(interactionSource = ctaInteraction),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Share Story",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Rhythm score",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = report.rhythmScore.toString(),
                        style = inhabitTabularMetricStyle(
                            fontFamily = fontFamily,
                            sizeSp = 60f,
                            fontScale = fontScale,
                            weight = FontWeight.Bold,
                            letterSpacingSp = -2f,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when {
                            report.scheduledTasks == 0 -> "No scheduled habits in this range"
                            report.period == ReportPeriod.DAILY ->
                                "${report.completedTasks}/${report.scheduledTasks} habits completed today"
                            else ->
                                "${report.completionRatePercent}% consistency across ${report.completedTasks}/${report.scheduledTasks} tasks"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .drawBehind {
                            val strokeW = 10.dp.toPx()
                            val inset = strokeW / 2f + 2.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            val arcTopLeft = Offset(inset, inset)
                            drawArc(
                                color = gaugeTrack,
                                startAngle = 140f,
                                sweepAngle = 260f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = primary,
                                startAngle = 140f,
                                sweepAngle = 260f * animatedProgress,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${report.completionRatePercent}%",
                            style = inhabitTabularMetricStyle(
                                fontFamily = fontFamily,
                                sizeSp = 20f,
                                fontScale = fontScale,
                                weight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "done",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroMiniStat(
                    label = "Snoozes",
                    value = report.totalSnoozes.toString(),
                    modifier = Modifier.weight(1f),
                )
                HeroMiniStat(
                    label = if (report.period == ReportPeriod.DAILY) "Hydration" else "Clean days",
                    value = if (report.period == ReportPeriod.DAILY) {
                        if (report.hydrationTarget > 0) "${report.hydrationLogged}/${report.hydrationTarget}" else "None"
                    } else {
                        "${report.snoozeFreeDays}d"
                    },
                    modifier = Modifier.weight(1f),
                )
                HeroMiniStat(
                    label = "Avg sleep",
                    value = report.avgSleepDurationMin?.let { ReportAggregator.formatDuration(it) } ?: "N/A",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    Surface(
        shape = G2RoundedCornerShape(18.dp),
        color = colors.nestedPill.copy(alpha = if (colors.isDark) 0.72f else 0.90f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = inhabitTabularMetricStyle(
                    fontFamily = fontFamily,
                    sizeSp = 16f,
                    fontScale = fontScale,
                    weight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SleepWakeRhythmCard(report: InhabitReport) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val primary = MaterialTheme.colorScheme.primary
    val accentSleep = MaterialTheme.colorScheme.tertiary

    ReportSectionCard(
        title = "Sleep & wake rhythm",
        subtitle = if (!report.hasSleepOrWakeConfigured) {
            "Assign Wake Up or Sleep roles in Edit Habit > More options"
        } else if (report.period == ReportPeriod.DAILY) {
            "Scheduled vs actual check-in times and drift"
        } else {
            "Floating band from bedtime to morning wake up"
        },
        icon = Icons.Rounded.Bedtime,
    ) {
        if (!report.hasSleepOrWakeConfigured) {
            EmptyMetricHint(
                text = "Score is automatically re-weighted across your active tasks and hydration until you tag a Wake Up or Sleep habit.",
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SleepSummaryTile(
                    title = "Wake Up",
                    icon = Icons.Rounded.WbSunny,
                    scheduledMin = report.wakeScheduledAvgMin,
                    actualMin = report.wakeActualAvgMin,
                    driftMin = report.wakeDriftAvgMin,
                    snoozes = report.wakeSnoozes,
                    accent = primary,
                    modifier = Modifier.weight(1f),
                )
                SleepSummaryTile(
                    title = "Sleep",
                    icon = Icons.Rounded.Bedtime,
                    scheduledMin = report.sleepScheduledAvgMin,
                    actualMin = report.sleepActualAvgMin,
                    driftMin = report.sleepDriftAvgMin,
                    snoozes = report.sleepSnoozes,
                    accent = accentSleep,
                    modifier = Modifier.weight(1f),
                )
            }

            if (report.period == ReportPeriod.DAILY) {
                val point = report.sleepWakePoints.firstOrNull()
                if (point != null) {
                    DailySleepWakeTimeline(point = point, wakeColor = primary, sleepColor = accentSleep)
                }
            } else {
                FloatingSleepWakeBandChart(
                    points = report.sleepWakePoints,
                    targetSleepMin = report.sleepScheduledAvgMin ?: (23 * 60 + 30),
                    targetWakeMin = report.wakeScheduledAvgMin ?: (7 * 60),
                    barColor = primary,
                    guideColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                    trackColor = colors.nestedPill,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Overnight average",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = report.avgSleepDurationMin?.let { ReportAggregator.formatDuration(it) } ?: "Need paired logs",
                        style = inhabitTabularMetricStyle(
                            fontFamily = fontFamily,
                            sizeSp = 13f,
                            fontScale = fontScale,
                            weight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepSummaryTile(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    scheduledMin: Int?,
    actualMin: Int?,
    driftMin: Int?,
    snoozes: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val driftColor = when {
        driftMin == null -> MaterialTheme.colorScheme.onSurfaceVariant
        abs(driftMin) <= 10 -> colors.emerald
        abs(driftMin) <= 25 -> accent
        else -> colors.coral
    }

    Surface(
        shape = G2RoundedCornerShape(20.dp),
        color = colors.nestedPill,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = actualMin?.let { ReportAggregator.formatMinute(it) } ?: "--:--",
                style = inhabitTabularMetricStyle(
                    fontFamily = fontFamily,
                    sizeSp = 22f,
                    fontScale = fontScale,
                    weight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = if (scheduledMin != null && actualMin != null) {
                    "Goal ${ReportAggregator.formatMinute(scheduledMin)}"
                } else if (scheduledMin != null) {
                    "Set for ${ReportAggregator.formatMinute(scheduledMin)}"
                } else {
                    "Not logged yet"
                },
                style = inhabitTabularMetricStyle(
                    fontFamily = fontFamily,
                    sizeSp = 11f,
                    fontScale = fontScale,
                    weight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (driftMin != null) {
                    Text(
                        text = ReportAggregator.formatDrift(driftMin),
                        style = inhabitTabularMetricStyle(
                            fontFamily = fontFamily,
                            sizeSp = 11f,
                            fontScale = fontScale,
                            weight = FontWeight.SemiBold,
                        ),
                        color = driftColor,
                    )
                }
                if (snoozes > 0) {
                    Text(
                        text = "• $snoozes snooze${if (snoozes == 1) "" else "s"}",
                        style = inhabitTabularMetricStyle(
                            fontFamily = fontFamily,
                            sizeSp = 11f,
                            fontScale = fontScale,
                            weight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun DailySleepWakeTimeline(
    point: SleepWakePoint,
    wakeColor: Color,
    sleepColor: Color,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val trackShape = G2RoundedCornerShape(12.dp)
    val trackBg = colors.nestedPill
    val markerBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackHeight = 10.dp.toPx()
                val topY = (size.height - trackHeight) / 2f
                val outline = trackShape.createOutline(
                    Size(size.width, trackHeight),
                    layoutDirection,
                    this,
                )
                translate(top = topY) {
                    drawOutline(outline = outline, color = trackBg)
                }
                val cy = size.height / 2f
                fun xFor(min: Int): Float = ((ReportAggregator.normalizeMinuteOfDay(min) / 1440f) * size.width)
                    .coerceIn(8.dp.toPx(), size.width - 8.dp.toPx())

                point.scheduledWakeMin?.let {
                    drawCircle(color = markerBg, radius = 5.dp.toPx(), center = Offset(xFor(it), cy))
                }
                point.scheduledSleepMin?.let {
                    drawCircle(color = markerBg, radius = 5.dp.toPx(), center = Offset(xFor(it), cy))
                }
                point.actualWakeMin?.let {
                    drawCircle(color = wakeColor, radius = 7.dp.toPx(), center = Offset(xFor(it), cy))
                }
                point.actualSleepMin?.let {
                    drawCircle(color = sleepColor, radius = 7.dp.toPx(), center = Offset(xFor(it), cy))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "00:00",
                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = point.sleepDurationMin?.let { "Overnight ${ReportAggregator.formatDuration(it)}" } ?: "12:00",
                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.SemiBold),
                color = if (point.sleepDurationMin != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "24:00",
                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FloatingSleepWakeBandChart(
    points: List<SleepWakePoint>,
    targetSleepMin: Int,
    targetWakeMin: Int,
    barColor: Color,
    guideColor: Color,
    trackColor: Color,
) {
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    // Night window axis: 21:00 (-180) .. 11:00 (+660) relative to midnight
    val axisStart = -180f
    val axisEnd = 660f
    val axisSpan = axisEnd - axisStart
    val barShape = G2RoundedCornerShape(8.dp)

    fun relMin(raw: Int): Float {
        val norm = ReportAggregator.normalizeMinuteOfDay(raw)
        return if (norm >= 720) (norm - 1440).toFloat() else norm.toFloat()
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = points.size.coerceAtLeast(1)
                val step = size.width / count.toFloat()
                val barW = (step * if (count <= 7) 0.44f else 0.62f).coerceIn(4.dp.toPx(), 20.dp.toPx())
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                fun yFor(min: Int): Float {
                    val normY = ((relMin(min) - axisStart) / axisSpan).coerceIn(0f, 1f)
                    return normY * size.height
                }

                // Dashed target guides
                val ySleep = yFor(targetSleepMin)
                val yWake = yFor(targetWakeMin)
                drawLine(
                    color = guideColor,
                    start = Offset(0f, ySleep),
                    end = Offset(size.width, ySleep),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = dash,
                )
                drawLine(
                    color = guideColor,
                    start = Offset(0f, yWake),
                    end = Offset(size.width, yWake),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = dash,
                )

                points.forEachIndexed { i, pt ->
                    val left = step * i + (step - barW) / 2f
                    val trackOutline = barShape.createOutline(
                        Size(barW, size.height),
                        layoutDirection,
                        this,
                    )
                    translate(left = left, top = 0f) {
                        drawOutline(trackOutline, color = trackColor.copy(alpha = 0.5f))
                    }

                    val sMin = pt.actualSleepMin
                    val wMin = pt.actualWakeMin
                    if (sMin != null && wMin != null) {
                        val top = yFor(sMin).coerceAtMost(yFor(wMin))
                        val bottom = yFor(sMin).coerceAtLeast(yFor(wMin))
                        val h = (bottom - top).coerceAtLeast(8.dp.toPx())
                        val outline = barShape.createOutline(Size(barW, h), layoutDirection, this)
                        translate(left = left, top = top) {
                            drawOutline(outline, color = barColor)
                        }
                    } else if (wMin != null) {
                        drawCircle(
                            color = barColor,
                            radius = (barW * 0.42f).coerceAtMost(6.dp.toPx()),
                            center = Offset(left + barW / 2f, yFor(wMin)),
                        )
                    } else if (sMin != null) {
                        drawCircle(
                            color = barColor.copy(alpha = 0.65f),
                            radius = (barW * 0.42f).coerceAtMost(6.dp.toPx()),
                            center = Offset(left + barW / 2f, yFor(sMin)),
                        )
                    }
                }
            }
        }
        if (points.size <= 7) {
            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Text(
                        text = pt.label,
                        style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Day 1",
                    style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Target ${ReportAggregator.formatMinute(targetSleepMin)} - ${ReportAggregator.formatMinute(targetWakeMin)}",
                    style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Day ${points.size}",
                    style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HydrationFrequencyCard(report: InhabitReport) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val accent = MaterialTheme.colorScheme.primary
    val hitColor = colors.emerald

    ReportSectionCard(
        title = "Hydration pacing",
        subtitle = if (!report.hasHydrationConfigured) {
            "Add an interval hydration habit to track spacing"
        } else if (report.period == ReportPeriod.DAILY) {
            "Exact glass timestamps across 24 hours"
        } else {
            "${report.hydrationGoalHitDays}/${report.hydrationTotalDays} days hit daily target"
        },
        icon = Icons.Rounded.WaterDrop,
    ) {
        if (!report.hasHydrationConfigured) {
            EmptyMetricHint(
                text = "Your Rhythm Score automatically re-weights until an interval Hydration habit is active.",
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroMiniStat(
                    label = "Glasses",
                    value = "${report.hydrationLogged}/${report.hydrationTarget}",
                    modifier = Modifier.weight(1f),
                )
                HeroMiniStat(
                    label = "Avg gap",
                    value = report.hydrationAvgGapMin?.let { ReportAggregator.formatDuration(it) } ?: "N/A",
                    modifier = Modifier.weight(1f),
                )
                HeroMiniStat(
                    label = if (report.period == ReportPeriod.DAILY) "Span" else "Goal days",
                    value = if (report.period == ReportPeriod.DAILY) {
                        val f = report.hydrationFirstMin
                        val l = report.hydrationLastMin
                        if (f != null && l != null) {
                            "${ReportAggregator.formatMinute(f)}-${ReportAggregator.formatMinute(l)}"
                        } else {
                            "No logs"
                        }
                    } else {
                        "${report.hydrationGoalHitDays}/${report.hydrationTotalDays}"
                    },
                    modifier = Modifier.weight(1.15f),
                )
            }

            if (report.period == ReportPeriod.DAILY) {
                HydrationPulseStrip(
                    eventMinutes = report.hydrationEventMinutesToday,
                    accent = accent,
                    trackColor = colors.nestedPill,
                )
            } else {
                HydrationRhythmBars(
                    bars = report.hydrationDayBars,
                    barColor = accent,
                    hitColor = hitColor,
                    trackColor = colors.nestedPill,
                )
            }

            // 3-segment Morning / Afternoon / Evening balance bar
            val buckets = report.hydrationBuckets
            val total = buckets.total.coerceAtLeast(1)
            val mWeight = buckets.morning.toFloat() / total
            val aWeight = buckets.afternoon.toFloat() / total
            val eWeight = buckets.evening.toFloat() / total

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(G2RoundedCornerShape(6.dp))
                        .background(colors.nestedPill),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (buckets.total == 0) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        if (mWeight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(mWeight)
                                    .fillMaxHeight()
                                    .background(accent.copy(alpha = 0.55f)),
                            )
                        }
                        if (aWeight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(aWeight)
                                    .fillMaxHeight()
                                    .background(accent),
                            )
                        }
                        if (eWeight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(eWeight)
                                    .fillMaxHeight()
                                    .background(hitColor),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Morning ${buckets.morning}",
                        style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Afternoon ${buckets.afternoon}",
                        style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Evening ${buckets.evening}",
                        style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun HydrationPulseStrip(
    eventMinutes: List<Int>,
    accent: Color,
    trackColor: Color,
) {
    val barShape = G2RoundedCornerShape(6.dp)
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
        ) {
            val lineH = 6.dp.toPx()
            val y = (size.height - lineH) / 2f
            val baseOutline = barShape.createOutline(Size(size.width, lineH), layoutDirection, this)
            translate(top = y) {
                drawOutline(baseOutline, color = trackColor)
            }
            val pillW = 6.dp.toPx()
            val pillH = 26.dp.toPx()
            val pillOutline = barShape.createOutline(Size(pillW, pillH), layoutDirection, this)
            eventMinutes.forEach { min ->
                val x = ((min.coerceIn(0, 1439) / 1440f) * (size.width - pillW))
                translate(left = x, top = (size.height - pillH) / 2f) {
                    drawOutline(pillOutline, color = accent)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "00:00",
                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "12:00",
                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "24:00",
                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HydrationRhythmBars(
    bars: List<HydrationDayBar>,
    barColor: Color,
    hitColor: Color,
    trackColor: Color,
) {
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val barShape = G2RoundedCornerShape(6.dp)
    val maxVal = bars.maxOfOrNull { maxOf(it.glasses, it.target) }?.coerceAtLeast(1) ?: 8

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
        ) {
            val count = bars.size.coerceAtLeast(1)
            val step = size.width / count.toFloat()
            val barW = (step * if (count <= 7) 0.48f else 0.65f).coerceIn(4.dp.toPx(), 24.dp.toPx())
            bars.forEachIndexed { idx, bar ->
                val left = idx * step + (step - barW) / 2f
                val bgOutline = barShape.createOutline(Size(barW, size.height), layoutDirection, this)
                translate(left = left, top = 0f) {
                    drawOutline(bgOutline, color = trackColor.copy(alpha = 0.55f))
                }
                if (bar.glasses > 0) {
                    val ratio = (bar.glasses.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                    val h = size.height * ratio
                    val fillOutline = barShape.createOutline(Size(barW, h), layoutDirection, this)
                    translate(left = left, top = size.height - h) {
                        drawOutline(fillOutline, color = if (bar.hitGoal) hitColor else barColor)
                    }
                }
            }
        }
        if (bars.size <= 7) {
            Row(modifier = Modifier.fillMaxWidth()) {
                bars.forEach { bar ->
                    Text(
                        text = bar.label,
                        style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun TasksConsistencyCard(report: InhabitReport) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current

    ReportSectionCard(
        title = when (report.period) {
            ReportPeriod.DAILY -> "Task ledger"
            ReportPeriod.WEEKLY -> "Weekly habit matrix"
            ReportPeriod.MONTHLY -> "Monthly rhythm heatmap"
        },
        subtitle = when (report.period) {
            ReportPeriod.DAILY -> "Actual check-in time and snooze drift"
            ReportPeriod.WEEKLY -> "Mon to Sun completion dots"
            ReportPeriod.MONTHLY -> "Daily score intensity across the month"
        },
        icon = Icons.Rounded.Schedule,
    ) {
        when (report.period) {
            ReportPeriod.DAILY -> {
                if (report.dailyTasks.isEmpty()) {
                    EmptyMetricHint(text = "No habits scheduled for this day.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        report.dailyTasks.forEach { row ->
                            DailyTaskLedgerRow(row = row)
                        }
                    }
                }
            }

            ReportPeriod.WEEKLY -> {
                if (report.habitMatrix.isEmpty()) {
                    EmptyMetricHint(text = "No habits scheduled for this week.")
                } else {
                    WeeklyMatrixView(rows = report.habitMatrix)
                }
            }

            ReportPeriod.MONTHLY -> {
                MonthlyHeatmapGrid(cells = report.heatmapCells)
            }
        }

        if (report.period != ReportPeriod.DAILY && (report.mostConsistentHabit != null || report.mostSnoozedHabit != null)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                report.mostConsistentHabit?.let { stat ->
                    Surface(
                        shape = G2RoundedCornerShape(18.dp),
                        color = colors.nestedPill,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Most consistent",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stat.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${stat.ratePercent}%",
                                style = inhabitTabularMetricStyle(fontFamily, 12f, fontScale, FontWeight.SemiBold),
                                color = colors.emerald,
                            )
                        }
                    }
                }
                report.mostSnoozedHabit?.let { stat ->
                    Surface(
                        shape = G2RoundedCornerShape(18.dp),
                        color = colors.nestedPill,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Most snoozed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stat.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${stat.totalSnoozes} snooze${if (stat.totalSnoozes == 1) "" else "s"}",
                                style = inhabitTabularMetricStyle(fontFamily, 12f, fontScale, FontWeight.SemiBold),
                                color = colors.coral,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTaskLedgerRow(row: DailyTaskRow) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val statusTint = if (row.isCompleted) colors.emerald else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = G2RoundedCornerShape(18.dp),
        color = colors.nestedPill,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (row.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = statusTint,
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = buildString {
                    if (row.role != RoutineRole.GENERAL) {
                        append(RoutineRoleLabels.labelFor(row.role))
                        append(" • ")
                    }
                    if (row.isInterval) {
                        append("${row.completedCount}/${row.targetCount} logged")
                    } else if (row.scheduledMinuteOfDay != null) {
                        append("Due ${ReportAggregator.formatMinute(row.scheduledMinuteOfDay)}")
                    }
                }
                Text(
                    text = meta,
                    style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        row.isInterval -> "${row.completedCount}/${row.targetCount}"
                        row.actualCompletedMinuteOfDay != null -> ReportAggregator.formatMinute(row.actualCompletedMinuteOfDay)
                        else -> "Pending"
                    },
                    style = inhabitTabularMetricStyle(fontFamily, 13f, fontScale, FontWeight.SemiBold),
                    color = if (row.isCompleted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (row.snoozeCount > 0 || (row.driftMinutes != null && abs(row.driftMinutes) >= 5)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (row.snoozeCount > 0) {
                            Icon(
                                imageVector = Icons.Rounded.Snooze,
                                contentDescription = null,
                                tint = colors.coral,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = "${row.snoozeCount}",
                                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.SemiBold),
                                color = colors.coral,
                            )
                        }
                        if (row.driftMinutes != null && abs(row.driftMinutes) >= 5) {
                            Text(
                                text = ReportAggregator.formatDrift(row.driftMinutes),
                                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                                color = if (abs(row.driftMinutes) <= 20) MaterialTheme.colorScheme.primary else colors.coral,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyMatrixView(rows: List<HabitMatrixRow>) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val dayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")
    val dotShape = G2RoundedCornerShape(6.dp)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.weight(1.35f))
            dayHeaders.forEach { d ->
                Text(
                    text = d,
                    style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.32f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1.35f)
                        .padding(end = 6.dp),
                )
                row.cells.take(7).forEach { cell ->
                    val cellColor = when (cell) {
                        MatrixCellState.COMPLETED -> colors.emerald
                        MatrixCellState.COMPLETED_SNOOZED -> MaterialTheme.colorScheme.primary
                        MatrixCellState.MISSED -> colors.coral.copy(alpha = 0.28f)
                        MatrixCellState.FUTURE -> colors.nestedPill.copy(alpha = 0.45f)
                        MatrixCellState.NOT_SCHEDULED -> Color.Transparent
                    }
                    Box(
                        modifier = Modifier.weight(0.32f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(dotShape)
                                .background(cellColor),
                        )
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(color = colors.emerald, label = "Done")
            LegendDot(color = MaterialTheme.colorScheme.primary, label = "Snoozed")
            LegendDot(color = colors.coral.copy(alpha = 0.35f), label = "Missed")
        }
    }
}

@Composable
private fun MonthlyHeatmapGrid(cells: List<HeatmapDayCell>) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val primary = MaterialTheme.colorScheme.primary
    val tileShape = G2RoundedCornerShape(10.dp)
    val firstDayOffset = cells.firstOrNull()?.date?.dayOfWeek?.value?.minus(1) ?: 0
    val totalSlots = firstDayOffset + cells.size
    val rows = (totalSlots + 6) / 7
    val dayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            dayHeaders.forEach { d ->
                Text(
                    text = d,
                    style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c - firstDayOffset
                    if (idx !in cells.indices) {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val cell = cells[idx]
                        val score = cell.rhythmScore
                        val bg = when {
                            cell.isFuture || score == null -> colors.nestedPill.copy(alpha = 0.45f)
                            score >= 90 -> primary
                            score >= 75 -> primary.copy(alpha = 0.72f)
                            score >= 55 -> primary.copy(alpha = 0.42f)
                            score > 0 -> primary.copy(alpha = 0.22f)
                            else -> colors.nestedPill
                        }
                        val fg = when {
                            score != null && score >= 75 -> MaterialTheme.colorScheme.onPrimary
                            cell.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(tileShape)
                                .background(bg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = cell.dayOfMonth.toString(),
                                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.SemiBold),
                                color = fg,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(G2RoundedCornerShape(4.dp))
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReportSectionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val colors = LocalInhabitColors.current
    Surface(
        shape = G2RoundedCornerShape(26.dp),
        color = colors.card,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SmallTonalBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        shape = G2RoundedCornerShape(14.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EmptyMetricHint(text: String) {
    val colors = LocalInhabitColors.current
    Surface(
        shape = G2RoundedCornerShape(16.dp),
        color = colors.nestedPill,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
        )
    }
}

internal object RoutineRoleLabels {
    fun labelFor(role: RoutineRole): String = role.label
}
