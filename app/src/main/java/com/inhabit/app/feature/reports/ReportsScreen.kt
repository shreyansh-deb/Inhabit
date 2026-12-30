package com.inhabit.app.feature.reports

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inhabit.app.core.audio.InhabitSoundEngine
import com.inhabit.app.core.designsystem.FourLeafCloverShape
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.LocalInhabitFontFamily
import com.inhabit.app.core.designsystem.LocalInhabitFontScale
import com.inhabit.app.core.designsystem.LocalInhabitGlassStyle
import com.inhabit.app.core.designsystem.LocalInhabitMotion
import com.inhabit.app.core.designsystem.ScallopedCookieShape
import com.inhabit.app.core.designsystem.TonalBentoSpec
import com.inhabit.app.core.designsystem.components.InhabitBrandMark
import com.inhabit.app.core.designsystem.components.InhabitGlassSurface
import com.inhabit.app.core.designsystem.components.InhabitPresenceMark
import com.inhabit.app.core.designsystem.components.LiquidBackdropHost
import com.inhabit.app.core.designsystem.components.ScallopedHaloBadge
import com.inhabit.app.core.designsystem.components.SurfaceBentoCard
import com.inhabit.app.core.easteregg.PresencePosture
import com.inhabit.app.core.designsystem.components.WavyProgressIndicator
import com.inhabit.app.core.designsystem.components.tactilePressScale
import com.inhabit.app.core.designsystem.inhabitTabularMetricStyle
import com.inhabit.app.core.designsystem.motion.AmbientHueBadge
import com.inhabit.app.core.designsystem.motion.AnchoredBadgeBox
import com.inhabit.app.core.designsystem.motion.LocalReducedMotion
import com.inhabit.app.core.designsystem.motion.MorphChevronArrowIcon
import com.inhabit.app.core.designsystem.motion.SyncedAccordionCard
import com.inhabit.app.core.designsystem.motion.snappyResize
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import com.inhabit.app.core.reports.DailyTaskRow
import com.inhabit.app.core.reports.HabitMatrixRow
import com.inhabit.app.core.reports.HeatmapDayCell
import com.inhabit.app.core.reports.HydrationDayBar
import com.inhabit.app.core.reports.InhabitReport
import com.inhabit.app.core.reports.MatrixCellState
import com.inhabit.app.core.reports.ReportAggregator
import com.inhabit.app.core.reports.ReportPeriod
import com.inhabit.app.core.reports.RhythmTier
import com.inhabit.app.core.reports.SleepWakePoint
import com.inhabit.app.data.local.HabitColorTone
import com.inhabit.app.data.local.RoutineRole
import com.inhabit.app.data.preferences.GlassStyle
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val TOOLTIP_DATE_FMT = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val TOOLTIP_DAY_FMT = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

/**
 * Material 3 Expressive Daily, Weekly, and Monthly Reports view built with borderless
 * tonal Bento cards, G2 continuous curvature (`smoothing = 0.6f`), tabular numerals,
 * interactive chart scrubbing, and full 5-theme Light/Dark parity.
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
    onStoryUnavailableHint: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = LocalInhabitColors.current
    val motion = LocalInhabitMotion.current
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val glassStyle = LocalInhabitGlassStyle.current

    val hasMeaningfulHistory = report.isDemo ||
        report.completedTasks > 0 ||
        report.hydrationLogged > 0 ||
        report.sleepWakePoints.any { it.actualSleepMin != null || it.actualWakeMin != null }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var headerHeightPx by remember { mutableIntStateOf(0) }
    val topContentPadding = remember(headerHeightPx, statusTop) {
        if (headerHeightPx > 0) {
            with(density) { headerHeightPx.toDp() } + 8.dp
        } else {
            statusTop + 168.dp
        }
    }

    var previousPeriodOrdinal by remember { mutableIntStateOf(selectedPeriod.ordinal) }
    val slideDirection = if (selectedPeriod.ordinal >= previousPeriodOrdinal) 1 else -1
    LaunchedEffect(selectedPeriod) {
        previousPeriodOrdinal = selectedPeriod.ordinal
    }

    val canvasTopFade = Brush.verticalGradient(
        0.0f to colors.canvas,
        0.78f to colors.canvas.copy(alpha = 0.94f),
        1.0f to colors.canvas.copy(alpha = 0f),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        // Full-bleed scrolling backdrop recorded cleanly before insets for 1:1 glass alignment
        LiquidBackdropHost(
            key = "reports",
            modifier = Modifier.fillMaxSize(),
        ) {
            AnimatedContent(
                targetState = report,
                transitionSpec = {
                    if (reducedMotion || !motion.animationsEnabled) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val dur = 180
                        val specInt = tween<IntOffset>(dur, easing = FastOutSlowInEasing)
                        val specFloat = tween<Float>(dur, easing = FastOutSlowInEasing)
                        (fadeIn(specFloat) +
                            scaleIn(initialScale = 0.975f, animationSpec = specFloat) +
                            slideInHorizontally(specInt) { fullWidth ->
                                (fullWidth * 0.05f * slideDirection).roundToInt()
                            }) togetherWith
                            (fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                scaleOut(targetScale = 0.985f, animationSpec = specFloat) +
                                slideOutHorizontally(specInt) { fullWidth ->
                                    (-fullWidth * 0.05f * slideDirection).roundToInt()
                                })
                    }
                },
                label = "reports_period_transition",
                modifier = Modifier
                    .fillMaxSize()
                    .snappyResize(),
            ) { activeReport ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = topContentPadding,
                        bottom = navBottom + 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (!activeReport.isDemo &&
                        activeReport.completedTasks == 0 &&
                        activeReport.hydrationLogged == 0 &&
                        activeReport.sleepWakePoints.all { it.actualSleepMin == null && it.actualWakeMin == null }
                    ) {
                        item(key = "reports_empty_state", contentType = "empty") {
                            SurfaceBentoCard(
                                containerColor = colors.card,
                                cornerRadius = 28.dp,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    InhabitPresenceMark(
                                        posture = PresencePosture.RESTING,
                                        size = 54.dp,
                                    )
                                    Text(
                                        text = if (activeReport.scheduledTasks == 0) {
                                            "Day one starts here"
                                        } else {
                                            "No logs recorded yet"
                                        },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "Wake and sleep drift, hydration pacing, and rhythm scores fill in as you check off habits. Log your first routine to unlock Story posters.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "hero_rhythm_${activeReport.period.name}", contentType = "hero") {
                            RhythmScoreHeroCard(report = activeReport)
                        }

                        item(key = "sleep_wake_${activeReport.period.name}", contentType = "sleep") {
                            SleepWakeRhythmCard(
                                report = activeReport,
                                soundEngine = soundEngine,
                            )
                        }

                        item(key = "hydration_${activeReport.period.name}", contentType = "hydration") {
                            HydrationPacingCard(
                                report = activeReport,
                                soundEngine = soundEngine,
                            )
                        }

                        item(key = "tasks_consistency_${activeReport.period.name}", contentType = "tasks") {
                            TasksConsistencyCard(
                                report = activeReport,
                                soundEngine = soundEngine,
                            )
                        }
                    }
                }
            }
        }

        // Compact floating header chrome outside the backdrop source so Story pill refracts cards cleanly
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(canvasTopFade)
                .onSizeChanged { sz -> headerHeightPx = sz.height }
                .padding(top = statusTop + 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            soundEngine.playSoftTap()
                            onBack()
                        },
                        interactionSource = backInteraction,
                        modifier = Modifier.tactilePressScale(interactionSource = backInteraction),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Reports",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                letterSpacing = (-0.4).sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (report.isDemo) {
                            SmallTonalBadge(
                                text = "Preview",
                                containerColor = colors.elevated,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                StoryHeaderPill(
                    glassStyle = glassStyle,
                    soundEngine = soundEngine,
                    enabled = hasMeaningfulHistory,
                    onClick = {
                        if (hasMeaningfulHistory) {
                            onShareStory()
                        } else {
                            onStoryUnavailableHint()
                        }
                    },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PeriodSegmentedPill(
                    selectedPeriod = selectedPeriod,
                    onSelect = { period ->
                        soundEngine.playTabSelect(period.ordinal)
                        onSelectPeriod(period)
                    },
                )

                DateRangeStepper(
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
        }
    }
}

@Composable
private fun StoryHeaderPill(
    glassStyle: GlassStyle,
    soundEngine: InhabitSoundEngine,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalInhabitColors.current
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val solidBg = MaterialTheme.colorScheme.primaryContainer
    val solidFg = MaterialTheme.colorScheme.onPrimaryContainer
    val baseContentTint = if (glassStyle == GlassStyle.SOLID) solidFg else MaterialTheme.colorScheme.onSurface
    val contentTint = if (enabled) baseContentTint else baseContentTint.copy(alpha = 0.45f)
    val tintOverride = when (glassStyle) {
        GlassStyle.SOLID -> if (enabled) solidBg else colors.elevated
        GlassStyle.TRANSLUCENT -> MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 0.22f else 0.08f)
        GlassStyle.LIQUID_GLASS -> Color.Transparent
    }

    InhabitGlassSurface(
        shape = CircleShape,
        solidColor = solidBg,
        liquidBlurRadius = 7.dp,
        tintOverride = tintOverride,
        liquidTintOverride = tintOverride,
        glassStyle = glassStyle,
        modifier = modifier
            .shadow(elevation = if (glassStyle == GlassStyle.SOLID) 2.dp else 8.dp, shape = CircleShape, clip = false)
            .tactilePressScale(interactionSource = interaction)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
            ) {
                soundEngine.playSoftTap()
                onClick()
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Open Story Studio",
                tint = contentTint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Story",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = contentTint,
            )
            MorphChevronArrowIcon(
                extended = isPressed,
                tint = contentTint,
                size = 14.dp,
            )
        }
    }
}

@Composable
private fun PeriodSegmentedPill(
    selectedPeriod: ReportPeriod,
    onSelect: (ReportPeriod) -> Unit,
) {
    val colors = LocalInhabitColors.current
    val reducedMotion = LocalReducedMotion.current
    val trackColor by animateColorAsState(
        targetValue = colors.card,
        animationSpec = tween(if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
        label = "period_track_color",
    )
    val thumbColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary,
        animationSpec = tween(if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
        label = "period_thumb_color",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CircleShape)
            .background(trackColor)
            .padding(4.dp),
    ) {
        val segmentWidth = maxWidth / ReportPeriod.entries.size
        val targetOffset: Dp = segmentWidth * selectedPeriod.ordinal
        val indicatorOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = if (reducedMotion) {
                tween(0)
            } else {
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
            },
            label = "report_period_thumb",
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(thumbColor),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            ReportPeriod.entries.forEach { period ->
                val selected = period == selectedPeriod
                val labelColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(if (reducedMotion) 0 else 180, easing = FastOutSlowInEasing),
                    label = "period_label_${period.name}",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(period) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = period.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = labelColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DateRangeStepper(
    label: String,
    canStepForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val reducedMotion = LocalReducedMotion.current
    val pillColor by animateColorAsState(
        targetValue = colors.elevated,
        animationSpec = tween(if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
        label = "date_stepper_bg",
    )

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = pillColor,
            modifier = Modifier.height(38.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous period",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Text(
                    text = label,
                    style = inhabitTabularMetricStyle(
                        fontFamily = fontFamily,
                        sizeSp = 13.5f,
                        fontScale = fontScale,
                        weight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                IconButton(
                    onClick = onNext,
                    enabled = canStepForward,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next period",
                        tint = if (canStepForward) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                        },
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

/**
 * Reusable borderless tonal Bento card supporting top-right or bottom-right 8% organic watermarks
 * and smooth animated theme transitions across all 5 theme modes.
 */
@Composable
private fun ReportTonalCard(
    tone: HabitColorTone,
    modifier: Modifier = Modifier,
    watermarkShape: Shape = ScallopedCookieShape(lobes = 8, depthFraction = 0.12f),
    watermarkAtTopEnd: Boolean = false,
    accentBlend: Color? = null,
    accentBlendFraction: Float = 0f,
    content: @Composable BoxScope.(TonalBentoSpec) -> Unit,
) {
    val colors = LocalInhabitColors.current
    val reducedMotion = LocalReducedMotion.current
    val spec = colors.tonalBento(tone)
    val startTarget = if (accentBlend != null && accentBlendFraction > 0f) {
        lerp(spec.start, accentBlend, accentBlendFraction)
    } else {
        spec.start
    }
    val endTarget = if (accentBlend != null && accentBlendFraction > 0f) {
        lerp(spec.end, accentBlend, accentBlendFraction * 0.65f)
    } else {
        spec.end
    }
    val animStart by animateColorAsState(
        targetValue = startTarget,
        animationSpec = tween(if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
        label = "bento_start_${tone.name}",
    )
    val animEnd by animateColorAsState(
        targetValue = endTarget,
        animationSpec = tween(if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
        label = "bento_end_${tone.name}",
    )
    val watermarkTint = if (colors.isDark) {
        spec.onContainer.copy(alpha = 0.08f)
    } else {
        spec.onContainer.copy(alpha = 0.07f)
    }
    val shape = G2RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(animStart, animEnd)))
            .clipToBounds(),
    ) {
        Box(
            modifier = Modifier
                .align(if (watermarkAtTopEnd) Alignment.TopEnd else Alignment.BottomEnd)
                .offset(x = 34.dp, y = if (watermarkAtTopEnd) (-34).dp else 34.dp)
                .size(152.dp)
                .clip(watermarkShape)
                .background(watermarkTint),
        )
        content(spec.copy(start = animStart, end = animEnd))
    }
}

@Composable
private fun RhythmScoreHeroCard(report: InhabitReport) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val motion = LocalInhabitMotion.current
    val reducedMotion = LocalReducedMotion.current
    val primary = MaterialTheme.colorScheme.primary

    val animatedProgress by animateFloatAsState(
        targetValue = (report.rhythmScore / 100f).coerceIn(0f, 1f),
        animationSpec = if (!reducedMotion && motion.animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
        } else {
            tween(0)
        },
        label = "rhythm_gauge_progress",
    )

    val postureScale by animateFloatAsState(
        targetValue = when (report.tier) {
            RhythmTier.LOCKED_IN -> 1.06f
            RhythmTier.STEADY -> 1.0f
            RhythmTier.BUILDING -> 0.96f
            RhythmTier.RESETTING -> 0.92f
        },
        animationSpec = if (!reducedMotion && motion.animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            tween(0)
        },
        label = "hero_posture_scale",
    )

    ReportTonalCard(
        tone = HabitColorTone.PLUM,
        watermarkShape = ScallopedCookieShape(lobes = 8, depthFraction = 0.12f),
        watermarkAtTopEnd = true,
        accentBlend = primary,
        accentBlendFraction = if (colors.isDark) 0.16f else 0.10f,
    ) { spec ->
        val gaugeTrack = spec.onContainer.copy(alpha = if (colors.isDark) 0.16f else 0.12f)
        val gaugeFill = if (colors.isDark) spec.pillContainer else lerp(spec.pillContainer, primary, 0.35f)
        val chipBg = spec.onContainer.copy(alpha = if (colors.isDark) 0.12f else 0.08f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnchoredBadgeBox(
                        showBadge = report.currentStreakDays > 0,
                        badgeAlignment = Alignment.TopEnd,
                        restingOffsetX = 6.dp,
                        restingOffsetY = (-4).dp,
                        badge = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (colors.isDark) colors.lime else colors.emerald),
                            )
                        },
                    ) {
                        InhabitBrandMark(
                            size = 36.dp,
                            modifier = Modifier.graphicsLayer {
                                scaleX = postureScale
                                scaleY = postureScale
                            },
                        )
                    }

                    if (report.tier == RhythmTier.LOCKED_IN) {
                        AmbientHueBadge(
                            text = report.tier.label,
                            contentColor = spec.onContainer,
                        )
                    } else {
                        SmallTonalBadge(
                            text = report.tier.label,
                            containerColor = spec.onContainer.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                            contentColor = spec.onContainer,
                        )
                    }
                }

                AnchoredBadgeBox(
                    showBadge = report.currentStreakDays > 0,
                    badgeAlignment = Alignment.CenterEnd,
                    restingOffsetX = 0.dp,
                    restingOffsetY = 0.dp,
                    badge = {
                        SmallTonalBadge(
                            text = "${report.currentStreakDays}d streak",
                            icon = Icons.Rounded.LocalFireDepartment,
                            containerColor = spec.pillContainer,
                            contentColor = spec.onPill,
                        )
                    },
                ) {
                    Spacer(modifier = Modifier.size(width = 1.dp, height = 26.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Rhythm score",
                        style = MaterialTheme.typography.labelLarge,
                        color = spec.subtleText,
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
                        color = spec.onContainer,
                    )
                    Text(
                        text = when {
                            report.scheduledTasks == 0 -> "No scheduled habits in this range"
                            report.period == ReportPeriod.DAILY ->
                                "${report.completedTasks} of ${report.scheduledTasks} habits completed"
                            else ->
                                "${report.completionRatePercent}% consistency across ${report.completedTasks}/${report.scheduledTasks} tasks"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.subtleText,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(106.dp)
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
                                color = gaugeFill,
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
                            color = spec.onContainer,
                        )
                        Text(
                            text = "done",
                            style = MaterialTheme.typography.labelSmall,
                            color = spec.subtleText,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BentoMiniStat(
                    label = "Snoozes",
                    value = report.totalSnoozes.toString(),
                    containerColor = chipBg,
                    labelColor = spec.subtleText,
                    valueColor = spec.onContainer,
                    modifier = Modifier.weight(1f),
                )
                BentoMiniStat(
                    label = if (report.period == ReportPeriod.DAILY) "Hydration" else "Clean days",
                    value = if (report.period == ReportPeriod.DAILY) {
                        if (report.hydrationTarget > 0) "${report.hydrationLogged}/${report.hydrationTarget}" else "None"
                    } else {
                        "${report.snoozeFreeDays}d"
                    },
                    containerColor = chipBg,
                    labelColor = spec.subtleText,
                    valueColor = spec.onContainer,
                    modifier = Modifier.weight(1f),
                )
                BentoMiniStat(
                    label = "Avg sleep",
                    value = report.avgSleepDurationMin?.let { ReportAggregator.formatDuration(it) } ?: "—",
                    containerColor = chipBg,
                    labelColor = spec.subtleText,
                    valueColor = spec.onContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BentoMiniStat(
    label: String,
    value: String,
    containerColor: Color,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    Surface(
        shape = G2RoundedCornerShape(18.dp),
        color = containerColor,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                maxLines = 1,
            )
            Text(
                text = value,
                style = inhabitTabularMetricStyle(
                    fontFamily = fontFamily,
                    sizeSp = 15.5f,
                    fontScale = fontScale,
                    weight = FontWeight.Bold,
                ),
                color = valueColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SleepWakeRhythmCard(
    report: InhabitReport,
    soundEngine: InhabitSoundEngine,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    var selectedIdx by remember(report.period, report.startDate) { mutableStateOf<Int?>(null) }

    ReportTonalCard(
        tone = HabitColorTone.ROYAL_BLUE,
        watermarkShape = FourLeafCloverShape(),
    ) { spec ->
        val innerBg = spec.onContainer.copy(alpha = if (colors.isDark) 0.11f else 0.07f)
        val wakeAccent = if (colors.isDark) colors.lime else colors.emerald
        val sleepAccent = if (colors.isDark) spec.pillContainer else spec.onContainer

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .snappyResize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScallopedHaloBadge(
                    icon = Icons.Rounded.Bedtime,
                    badgeColor = spec.pillContainer,
                    iconTint = spec.onPill,
                    haloColor = spec.pillContainer,
                    badgeSize = 38.dp,
                    iconSize = 18.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sleep & wake rhythm",
                        style = MaterialTheme.typography.titleMedium,
                        color = spec.onContainer,
                    )
                    Text(
                        text = if (!report.hasSleepOrWakeConfigured) {
                            "Tag Wake Up or Sleep roles in Edit Habit"
                        } else if (report.period == ReportPeriod.DAILY) {
                            "Scheduled vs actual check-in times"
                        } else {
                            "Tap any day to inspect sleep band"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.subtleText,
                    )
                }
            }

            if (!report.hasSleepOrWakeConfigured) {
                BentoEmptyHint(
                    text = "Score is automatically re-weighted across your active tasks and hydration until you tag a Wake Up or Sleep habit.",
                    containerColor = innerBg,
                    contentColor = spec.subtleText,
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
                        iconAccent = wakeAccent,
                        spec = spec,
                        containerColor = innerBg,
                        isDark = colors.isDark,
                        modifier = Modifier.weight(1f),
                    )
                    SleepSummaryTile(
                        title = "Sleep",
                        icon = Icons.Rounded.Bedtime,
                        scheduledMin = report.sleepScheduledAvgMin,
                        actualMin = report.sleepActualAvgMin,
                        driftMin = report.sleepDriftAvgMin,
                        snoozes = report.sleepSnoozes,
                        iconAccent = sleepAccent,
                        spec = spec,
                        containerColor = innerBg,
                        isDark = colors.isDark,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (report.period == ReportPeriod.DAILY) {
                    val point = report.sleepWakePoints.firstOrNull()
                    if (point != null) {
                        DailySleepWakeTimeline(
                            point = point,
                            wakeColor = wakeAccent,
                            sleepColor = sleepAccent,
                            spec = spec,
                            trackBg = innerBg,
                        )
                    }
                } else {
                    FloatingSleepWakeBandChart(
                        points = report.sleepWakePoints,
                        selectedIndex = selectedIdx,
                        onSelectIndex = { idx ->
                            soundEngine.playDetentTick()
                            selectedIdx = if (selectedIdx == idx) null else idx
                        },
                        targetSleepMin = report.sleepScheduledAvgMin ?: (23 * 60 + 30),
                        targetWakeMin = report.wakeScheduledAvgMin ?: (7 * 60),
                        barColor = sleepAccent,
                        highlightColor = if (colors.isDark) colors.lime else MaterialTheme.colorScheme.primary,
                        guideColor = spec.subtleText.copy(alpha = 0.45f),
                        trackColor = innerBg,
                        labelColor = spec.subtleText,
                    )

                    val selectedPoint = selectedIdx?.let { report.sleepWakePoints.getOrNull(it) }
                    AnimatedVisibility(
                        visible = selectedPoint != null,
                        enter = fadeIn(tween(150)) + expandVertically(tween(200, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(160, easing = FastOutSlowInEasing)),
                    ) {
                        selectedPoint?.let { pt ->
                            val dateTag = if (report.period == ReportPeriod.WEEKLY) {
                                pt.date.format(TOOLTIP_DAY_FMT)
                            } else {
                                pt.date.format(TOOLTIP_DATE_FMT)
                            }
                            val detail = buildString {
                                append(dateTag)
                                if (pt.actualSleepMin != null) {
                                    append(" • Sleep ")
                                    append(ReportAggregator.formatMinute(pt.actualSleepMin))
                                }
                                if (pt.actualWakeMin != null) {
                                    append(if (pt.actualSleepMin != null) " → Wake " else " • Wake ")
                                    append(ReportAggregator.formatMinute(pt.actualWakeMin))
                                }
                                if (pt.sleepDurationMin != null) {
                                    append(" • ")
                                    append(ReportAggregator.formatDuration(pt.sleepDurationMin))
                                }
                                if (pt.actualSleepMin == null && pt.actualWakeMin == null) {
                                    append(" • No sleep or wake logs")
                                }
                            }
                            Surface(
                                shape = G2RoundedCornerShape(14.dp),
                                color = spec.onContainer.copy(alpha = if (colors.isDark) 0.16f else 0.11f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = detail,
                                    style = inhabitTabularMetricStyle(fontFamily, 12f, fontScale, FontWeight.SemiBold),
                                    color = spec.onContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Overnight average",
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.subtleText,
                        )
                        Text(
                            text = report.avgSleepDurationMin?.let { ReportAggregator.formatDuration(it) } ?: "Need paired logs",
                            style = inhabitTabularMetricStyle(
                                fontFamily = fontFamily,
                                sizeSp = 13f,
                                fontScale = fontScale,
                                weight = FontWeight.SemiBold,
                            ),
                            color = spec.onContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepSummaryTile(
    title: String,
    icon: ImageVector,
    scheduledMin: Int?,
    actualMin: Int?,
    driftMin: Int?,
    snoozes: Int,
    iconAccent: Color,
    spec: TonalBentoSpec,
    containerColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val isGood = driftMin != null && driftMin <= 10
    val isLate = driftMin != null && driftMin > 10
    val driftBg = when {
        isGood -> (if (isDark) colors.lime else colors.emerald).copy(alpha = 0.20f)
        isLate -> colors.coral.copy(alpha = 0.22f)
        else -> spec.onContainer.copy(alpha = 0.10f)
    }
    val driftFg = when {
        isGood -> if (isDark) colors.lime else colors.emerald
        isLate -> colors.coral
        else -> spec.subtleText
    }

    Surface(
        shape = G2RoundedCornerShape(20.dp),
        color = containerColor,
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
                    tint = iconAccent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = spec.subtleText,
                )
            }

            Text(
                text = actualMin?.let { ReportAggregator.formatMinute(it) } ?: "--:--",
                style = inhabitTabularMetricStyle(
                    fontFamily = fontFamily,
                    sizeSp = 24f,
                    fontScale = fontScale,
                    weight = FontWeight.Bold,
                ),
                color = spec.onContainer,
            )

            Text(
                text = if (scheduledMin != null && actualMin != null) {
                    "Goal ${ReportAggregator.formatMinute(scheduledMin)}"
                } else if (scheduledMin != null) {
                    "Goal ${ReportAggregator.formatMinute(scheduledMin)}"
                } else {
                    "Not logged yet"
                },
                style = inhabitTabularMetricStyle(
                    fontFamily = fontFamily,
                    sizeSp = 11.5f,
                    fontScale = fontScale,
                    weight = FontWeight.Medium,
                ),
                color = spec.subtleText,
            )

            if (driftMin != null || snoozes > 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (driftMin != null) {
                        Surface(
                            shape = G2RoundedCornerShape(10.dp),
                            color = driftBg,
                        ) {
                            Text(
                                text = ReportAggregator.formatDrift(driftMin),
                                style = inhabitTabularMetricStyle(
                                    fontFamily = fontFamily,
                                    sizeSp = 11f,
                                    fontScale = fontScale,
                                    weight = FontWeight.SemiBold,
                                ),
                                color = driftFg,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (snoozes > 0) {
                        Text(
                            text = "${snoozes}x",
                            style = inhabitTabularMetricStyle(
                                fontFamily = fontFamily,
                                sizeSp = 11f,
                                fontScale = fontScale,
                                weight = FontWeight.Medium,
                            ),
                            color = spec.subtleText,
                            maxLines = 1,
                        )
                    }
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
    spec: TonalBentoSpec,
    trackBg: Color,
) {
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val trackShape = G2RoundedCornerShape(12.dp)
    val pillShape = G2RoundedCornerShape(8.dp)
    val notchColor = spec.onContainer.copy(alpha = 0.28f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackHeight = 12.dp.toPx()
                val topY = (size.height - trackHeight) / 2f
                val trackOutline = trackShape.createOutline(
                    Size(size.width, trackHeight),
                    layoutDirection,
                    this,
                )
                translate(top = topY) {
                    drawOutline(outline = trackOutline, color = trackBg)
                }

                fun xFor(min: Int): Float = ((ReportAggregator.normalizeMinuteOfDay(min) / 1440f) * size.width)
                    .coerceIn(7.dp.toPx(), size.width - 7.dp.toPx())

                val wAct = point.actualWakeMin
                val sAct = point.actualSleepMin
                if (wAct != null && sAct != null) {
                    val xWake = xFor(wAct)
                    val xSleep = xFor(sAct)
                    val startX = minOf(xWake, xSleep)
                    val spanW = (maxOf(xWake, xSleep) - startX).coerceAtLeast(8.dp.toPx())
                    val spanOutline = trackShape.createOutline(
                        Size(spanW, trackHeight),
                        layoutDirection,
                        this,
                    )
                    translate(left = startX, top = topY) {
                        drawOutline(
                            outline = spanOutline,
                            brush = Brush.horizontalGradient(
                                listOf(wakeColor.copy(alpha = 0.55f), sleepColor.copy(alpha = 0.65f)),
                            ),
                        )
                    }
                }

                // Goal notches
                val notchW = 3.dp.toPx()
                val notchH = 20.dp.toPx()
                val notchOutline = pillShape.createOutline(Size(notchW, notchH), layoutDirection, this)
                point.scheduledWakeMin?.let {
                    translate(left = xFor(it) - notchW / 2f, top = (size.height - notchH) / 2f) {
                        drawOutline(notchOutline, color = notchColor)
                    }
                }
                point.scheduledSleepMin?.let {
                    translate(left = xFor(it) - notchW / 2f, top = (size.height - notchH) / 2f) {
                        drawOutline(notchOutline, color = notchColor)
                    }
                }

                // Actual G2 pill markers
                val markW = 8.dp.toPx()
                val markH = 22.dp.toPx()
                val markOutline = pillShape.createOutline(Size(markW, markH), layoutDirection, this)
                wAct?.let {
                    translate(left = xFor(it) - markW / 2f, top = (size.height - markH) / 2f) {
                        drawOutline(markOutline, color = wakeColor)
                    }
                }
                sAct?.let {
                    translate(left = xFor(it) - markW / 2f, top = (size.height - markH) / 2f) {
                        drawOutline(markOutline, color = sleepColor)
                    }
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
                color = spec.subtleText,
            )
            Text(
                text = point.sleepDurationMin?.let { "Overnight ${ReportAggregator.formatDuration(it)}" } ?: "12:00",
                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.SemiBold),
                color = if (point.sleepDurationMin != null) spec.onContainer else spec.subtleText,
            )
            Text(
                text = "24:00",
                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                color = spec.subtleText,
            )
        }
    }
}

@Composable
private fun FloatingSleepWakeBandChart(
    points: List<SleepWakePoint>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    targetSleepMin: Int,
    targetWakeMin: Int,
    barColor: Color,
    highlightColor: Color,
    guideColor: Color,
    trackColor: Color,
    labelColor: Color,
) {
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val axisStart = -180f // 21:00
    val axisEnd = 660f    // 11:00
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
                .height(152.dp)
                .pointerInput(points.size) {
                    detectTapGestures { offset ->
                        val count = points.size.coerceAtLeast(1)
                        val idx = ((offset.x / size.width.toFloat()) * count).toInt().coerceIn(0, count - 1)
                        onSelectIndex(idx)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = points.size.coerceAtLeast(1)
                val step = size.width / count.toFloat()
                val barW = (step * if (count <= 7) 0.44f else 0.64f).coerceIn(4.dp.toPx(), 20.dp.toPx())
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                fun yFor(min: Int): Float {
                    val normY = ((relMin(min) - axisStart) / axisSpan).coerceIn(0f, 1f)
                    return normY * size.height
                }

                // Dashed target guides
                drawLine(
                    color = guideColor,
                    start = Offset(0f, yFor(targetSleepMin)),
                    end = Offset(size.width, yFor(targetSleepMin)),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = dash,
                )
                drawLine(
                    color = guideColor,
                    start = Offset(0f, yFor(targetWakeMin)),
                    end = Offset(size.width, yFor(targetWakeMin)),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = dash,
                )

                points.forEachIndexed { i, pt ->
                    val isSelected = selectedIndex == i
                    val left = step * i + (step - barW) / 2f
                    val trackOutline = barShape.createOutline(
                        Size(barW, size.height),
                        layoutDirection,
                        this,
                    )
                    translate(left = left, top = 0f) {
                        drawOutline(trackOutline, color = trackColor.copy(alpha = if (isSelected) 0.9f else 0.55f))
                    }

                    val fill = if (isSelected) highlightColor else barColor
                    val sMin = pt.actualSleepMin
                    val wMin = pt.actualWakeMin
                    if (sMin != null && wMin != null) {
                        val top = yFor(sMin).coerceAtMost(yFor(wMin))
                        val bottom = yFor(sMin).coerceAtLeast(yFor(wMin))
                        val lift = if (isSelected) 3.dp.toPx() else 0f
                        val h = (bottom - top + lift * 2f).coerceAtLeast(8.dp.toPx())
                        val outline = barShape.createOutline(Size(barW, h), layoutDirection, this)
                        translate(left = left, top = (top - lift).coerceAtLeast(0f)) {
                            drawOutline(outline, color = fill)
                        }
                    } else if (wMin != null) {
                        val markH = if (isSelected) 12.dp.toPx() else 9.dp.toPx()
                        val outline = barShape.createOutline(Size(barW, markH), layoutDirection, this)
                        translate(left = left, top = yFor(wMin) - markH / 2f) {
                            drawOutline(outline, color = fill)
                        }
                    } else if (sMin != null) {
                        val markH = if (isSelected) 12.dp.toPx() else 9.dp.toPx()
                        val outline = barShape.createOutline(Size(barW, markH), layoutDirection, this)
                        translate(left = left, top = yFor(sMin) - markH / 2f) {
                            drawOutline(outline, color = fill.copy(alpha = 0.72f))
                        }
                    }
                }
            }
        }
        if (points.size <= 7) {
            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEachIndexed { idx, pt ->
                    Text(
                        text = pt.label,
                        style = inhabitTabularMetricStyle(
                            fontFamily,
                            11f,
                            fontScale,
                            if (selectedIndex == idx) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selectedIndex == idx) highlightColor else labelColor,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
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
                    color = labelColor,
                )
                Text(
                    text = "Goal ${ReportAggregator.formatMinute(targetSleepMin)} – ${ReportAggregator.formatMinute(targetWakeMin)}",
                    style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                    color = labelColor,
                )
                Text(
                    text = "Day ${points.size}",
                    style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                    color = labelColor,
                )
            }
        }
    }
}

@Composable
private fun HydrationPacingCard(
    report: InhabitReport,
    soundEngine: InhabitSoundEngine,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    var selectedIdx by remember(report.period, report.startDate) { mutableStateOf<Int?>(null) }

    ReportTonalCard(
        tone = HabitColorTone.TEAL,
        watermarkShape = ScallopedCookieShape(lobes = 8, depthFraction = 0.12f),
    ) { spec ->
        val innerBg = spec.onContainer.copy(alpha = if (colors.isDark) 0.12f else 0.08f)
        val barBaseColor = if (colors.isDark) spec.subtleText.copy(alpha = 0.78f) else spec.pillContainer.copy(alpha = 0.62f)
        val goalHitColor = if (colors.isDark) spec.pillContainer else colors.emerald
        val dawnColor = colors.tonalBento(HabitColorTone.BRONZE).pillContainer
        val dayColor = if (colors.isDark) spec.pillContainer else spec.pillContainer
        val eveningColor = colors.tonalBento(HabitColorTone.ROYAL_BLUE).pillContainer

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .snappyResize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScallopedHaloBadge(
                    icon = Icons.Rounded.WaterDrop,
                    badgeColor = spec.pillContainer,
                    iconTint = spec.onPill,
                    haloColor = spec.pillContainer,
                    badgeSize = 38.dp,
                    iconSize = 18.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hydration pacing",
                        style = MaterialTheme.typography.titleMedium,
                        color = spec.onContainer,
                    )
                    Text(
                        text = if (!report.hasHydrationConfigured) {
                            "Add an interval hydration habit to track spacing"
                        } else if (report.period == ReportPeriod.DAILY) {
                            "Glass progress and timestamps across 24 hours"
                        } else {
                            "${report.hydrationGoalHitDays}/${report.hydrationTotalDays} days hit daily target"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.subtleText,
                    )
                }
            }

            if (!report.hasHydrationConfigured) {
                BentoEmptyHint(
                    text = "Your Rhythm Score automatically re-weights until an interval Hydration habit is active.",
                    containerColor = innerBg,
                    contentColor = spec.subtleText,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BentoMiniStat(
                        label = "Glasses",
                        value = "${report.hydrationLogged}/${report.hydrationTarget}",
                        containerColor = innerBg,
                        labelColor = spec.subtleText,
                        valueColor = spec.onContainer,
                        modifier = Modifier.weight(1f),
                    )
                    BentoMiniStat(
                        label = "Avg gap",
                        value = report.hydrationAvgGapMin?.let { ReportAggregator.formatDuration(it) } ?: "—",
                        containerColor = innerBg,
                        labelColor = spec.subtleText,
                        valueColor = spec.onContainer,
                        modifier = Modifier.weight(1f),
                    )
                    BentoMiniStat(
                        label = if (report.period == ReportPeriod.DAILY) "Span" else "Goal days",
                        value = if (report.period == ReportPeriod.DAILY) {
                            val f = report.hydrationFirstMin
                            val l = report.hydrationLastMin
                            if (f != null && l != null) {
                                "${ReportAggregator.formatMinute(f)}–${ReportAggregator.formatMinute(l)}"
                            } else {
                                "No logs"
                            }
                        } else {
                            "${report.hydrationGoalHitDays}/${report.hydrationTotalDays}"
                        },
                        containerColor = innerBg,
                        labelColor = spec.subtleText,
                        valueColor = spec.onContainer,
                        modifier = Modifier.weight(1.15f),
                    )
                }

                if (report.period == ReportPeriod.DAILY) {
                    val dailyRatio = if (report.hydrationTarget > 0) {
                        (report.hydrationLogged.toFloat() / report.hydrationTarget.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    WavyProgressIndicator(
                        progress = dailyRatio,
                        activeColor = goalHitColor,
                        trackColor = innerBg,
                        endDotColor = spec.onContainer,
                        percentageColor = spec.onContainer,
                        strokeWidth = 5.dp,
                        amplitude = 4.dp,
                        wavelength = 24.dp,
                    )
                    HydrationPulseStrip(
                        eventMinutes = report.hydrationEventMinutesToday,
                        accent = goalHitColor,
                        trackColor = innerBg,
                        labelColor = spec.subtleText,
                    )
                } else {
                    HydrationRhythmBars(
                        bars = report.hydrationDayBars,
                        selectedIndex = selectedIdx,
                        onSelectIndex = { idx ->
                            soundEngine.playDetentTick()
                            selectedIdx = if (selectedIdx == idx) null else idx
                        },
                        barColor = barBaseColor,
                        hitColor = goalHitColor,
                        highlightColor = spec.onContainer,
                        trackColor = innerBg,
                        labelColor = spec.subtleText,
                    )

                    val selectedBar = selectedIdx?.let { report.hydrationDayBars.getOrNull(it) }
                    AnimatedVisibility(
                        visible = selectedBar != null,
                        enter = fadeIn(tween(150)) + expandVertically(tween(200, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(160, easing = FastOutSlowInEasing)),
                    ) {
                        selectedBar?.let { bar ->
                            val detail = buildString {
                                append(bar.date.format(TOOLTIP_DATE_FMT))
                                append(" • ${bar.glasses}/${bar.target} glasses")
                                if (bar.avgGapMin != null) {
                                    append(" • ")
                                    append(ReportAggregator.formatDuration(bar.avgGapMin))
                                    append(" avg gap")
                                }
                            }
                            Surface(
                                shape = G2RoundedCornerShape(14.dp),
                                color = spec.onContainer.copy(alpha = if (colors.isDark) 0.16f else 0.11f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = detail,
                                    style = inhabitTabularMetricStyle(fontFamily, 12f, fontScale, FontWeight.SemiBold),
                                    color = spec.onContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Morning / Afternoon / Evening distribution across the full selected date window
                val buckets = report.hydrationBuckets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (buckets.total == 0 && report.hydrationLogged > 0) {
                        Text(
                            text = "No timestamps logged",
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.subtleText,
                        )
                    } else {
                        val total = buckets.total.coerceAtLeast(1)
                        val mWeight = buckets.morning.toFloat() / total
                        val aWeight = buckets.afternoon.toFloat() / total
                        val eWeight = buckets.evening.toFloat() / total
                        val segShape = G2RoundedCornerShape(6.dp)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            if (buckets.total == 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(segShape)
                                        .background(innerBg),
                                )
                            } else {
                                if (mWeight > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(mWeight)
                                            .fillMaxHeight()
                                            .clip(segShape)
                                            .background(dawnColor),
                                    )
                                }
                                if (aWeight > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(aWeight)
                                            .fillMaxHeight()
                                            .clip(segShape)
                                            .background(dayColor),
                                    )
                                }
                                if (eWeight > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(eWeight)
                                            .fillMaxHeight()
                                            .clip(segShape)
                                            .background(eveningColor),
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
                                style = inhabitTabularMetricStyle(fontFamily, 11.5f, fontScale, FontWeight.Medium),
                                color = spec.subtleText,
                            )
                            Text(
                                text = "Afternoon ${buckets.afternoon}",
                                style = inhabitTabularMetricStyle(fontFamily, 11.5f, fontScale, FontWeight.Medium),
                                color = spec.subtleText,
                            )
                            Text(
                                text = "Evening ${buckets.evening}",
                                style = inhabitTabularMetricStyle(fontFamily, 11.5f, fontScale, FontWeight.Medium),
                                color = spec.subtleText,
                            )
                        }

                        if (buckets.total in 1 until report.hydrationLogged) {
                            Text(
                                text = "${buckets.total} of ${report.hydrationLogged} glasses timestamped",
                                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Normal),
                                color = spec.subtleText.copy(alpha = 0.80f),
                            )
                        }
                    }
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
    labelColor: Color,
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
                color = labelColor,
            )
            Text(
                text = "12:00",
                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                color = labelColor,
            )
            Text(
                text = "24:00",
                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.Medium),
                color = labelColor,
            )
        }
    }
}

@Composable
private fun HydrationRhythmBars(
    bars: List<HydrationDayBar>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    barColor: Color,
    hitColor: Color,
    highlightColor: Color,
    trackColor: Color,
    labelColor: Color,
) {
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val barShape = G2RoundedCornerShape(6.dp)
    val maxVal = bars.maxOfOrNull { maxOf(it.glasses, it.target) }?.coerceAtLeast(1) ?: 8

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
                .pointerInput(bars.size) {
                    detectTapGestures { offset ->
                        val count = bars.size.coerceAtLeast(1)
                        val idx = ((offset.x / size.width.toFloat()) * count).toInt().coerceIn(0, count - 1)
                        onSelectIndex(idx)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = bars.size.coerceAtLeast(1)
                val step = size.width / count.toFloat()
                val barW = (step * if (count <= 7) 0.48f else 0.65f).coerceIn(4.dp.toPx(), 24.dp.toPx())
                bars.forEachIndexed { idx, bar ->
                    val isSelected = selectedIndex == idx
                    val left = idx * step + (step - barW) / 2f
                    val bgOutline = barShape.createOutline(Size(barW, size.height), layoutDirection, this)
                    translate(left = left, top = 0f) {
                        drawOutline(bgOutline, color = trackColor.copy(alpha = if (isSelected) 0.9f else 0.55f))
                    }
                    if (bar.glasses > 0) {
                        val ratio = (bar.glasses.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                        val h = size.height * ratio
                        val fillOutline = barShape.createOutline(Size(barW, h), layoutDirection, this)
                        val color = when {
                            isSelected -> highlightColor
                            bar.hitGoal -> hitColor
                            else -> barColor
                        }
                        translate(left = left, top = size.height - h) {
                            drawOutline(fillOutline, color = color)
                        }
                    }
                }
            }
        }
        if (bars.size <= 7) {
            Row(modifier = Modifier.fillMaxWidth()) {
                bars.forEachIndexed { idx, bar ->
                    Text(
                        text = bar.label,
                        style = inhabitTabularMetricStyle(
                            fontFamily,
                            11f,
                            fontScale,
                            if (selectedIndex == idx) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selectedIndex == idx) highlightColor else labelColor,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun TasksConsistencyCard(
    report: InhabitReport,
    soundEngine: InhabitSoundEngine,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    var showOverflowTasks by remember(report.period, report.startDate) { mutableStateOf(false) }

    SurfaceBentoCard(
        containerColor = colors.card,
        cornerRadius = 28.dp,
        watermarkShape = ScallopedCookieShape(lobes = 8, depthFraction = 0.12f),
        watermarkColor = MaterialTheme.colorScheme.primary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .snappyResize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScallopedHaloBadge(
                    icon = Icons.Rounded.Checklist,
                    badgeColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    haloColor = MaterialTheme.colorScheme.primary,
                    badgeSize = 38.dp,
                    iconSize = 18.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (report.period) {
                            ReportPeriod.DAILY -> "Task ledger"
                            ReportPeriod.WEEKLY -> "Weekly habit matrix"
                            ReportPeriod.MONTHLY -> "Monthly rhythm heatmap"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when (report.period) {
                            ReportPeriod.DAILY -> "Actual check-in time and snooze drift"
                            ReportPeriod.WEEKLY -> "Mon to Sun completion squircles"
                            ReportPeriod.MONTHLY -> "Tap any day to inspect score and logs"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when (report.period) {
                ReportPeriod.DAILY -> {
                    if (report.dailyTasks.isEmpty()) {
                        EmptyMetricHint(text = "No habits scheduled for this day.")
                    } else {
                        val (primaryRows, overflowRows) = remember(report.dailyTasks) {
                            if (report.dailyTasks.size <= 5) {
                                report.dailyTasks to emptyList()
                            } else {
                                val incomplete = report.dailyTasks.filterNot { it.isCompleted }
                                val completed = report.dailyTasks.filter { it.isCompleted }
                                val ordered = incomplete + completed
                                ordered.take(5) to ordered.drop(5)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            primaryRows.forEach { row ->
                                DailyTaskLedgerRow(row = row)
                            }
                            if (overflowRows.isNotEmpty()) {
                                SyncedAccordionCard(
                                    expanded = showOverflowTasks,
                                    onToggle = {
                                        soundEngine.playSoftTap()
                                        showOverflowTasks = !showOverflowTasks
                                    },
                                    containerColor = colors.nestedPill,
                                    cornerRadius = 18.dp,
                                    headerPaddingHorizontal = 14.dp,
                                    headerPaddingVertical = 12.dp,
                                    bodySpacing = 8.dp,
                                    headerContent = {
                                        Text(
                                            text = if (showOverflowTasks) {
                                                "Hide extra tasks"
                                            } else {
                                                "Show ${overflowRows.size} more task${if (overflowRows.size == 1) "" else "s"}"
                                            },
                                            style = inhabitTabularMetricStyle(
                                                fontFamily = fontFamily,
                                                sizeSp = 13f,
                                                fontScale = fontScale,
                                                weight = FontWeight.SemiBold,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    bodyContent = {
                                        overflowRows.forEach { row ->
                                            DailyTaskLedgerRow(
                                                row = row,
                                                containerColor = colors.elevated,
                                            )
                                        }
                                    },
                                )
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
                    MonthlyHeatmapGrid(
                        cells = report.heatmapCells,
                        soundEngine = soundEngine,
                        anchorKey = "${report.period.name}_${report.startDate}",
                    )
                }
            }

            if (report.period != ReportPeriod.DAILY && (report.mostConsistentHabit != null || report.mostSnoozedHabit != null)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    report.mostConsistentHabit?.let { stat ->
                        val bronze = colors.tonalBento(HabitColorTone.BRONZE)
                        Surface(
                            shape = G2RoundedCornerShape(20.dp),
                            color = bronze.start,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(FourLeafCloverShape())
                                        .background(bronze.pillContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = bronze.onPill,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "Most consistent",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = bronze.subtleText,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = stat.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = bronze.onContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${stat.ratePercent}%",
                                        style = inhabitTabularMetricStyle(fontFamily, 12f, fontScale, FontWeight.SemiBold),
                                        color = bronze.pillContainer,
                                    )
                                }
                            }
                        }
                    }
                    report.mostSnoozedHabit?.let { stat ->
                        val rose = colors.tonalBento(HabitColorTone.ROSE)
                        Surface(
                            shape = G2RoundedCornerShape(20.dp),
                            color = rose.start,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Most snoozed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = rose.subtleText,
                                    maxLines = 1,
                                )
                                Text(
                                    text = stat.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = rose.onContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${stat.totalSnoozes} snooze${if (stat.totalSnoozes == 1) "" else "s"}",
                                    style = inhabitTabularMetricStyle(fontFamily, 12f, fontScale, FontWeight.SemiBold),
                                    color = if (colors.isDark) colors.coral else rose.pillContainer,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTaskLedgerRow(
    row: DailyTaskRow,
    containerColor: Color = LocalInhabitColors.current.nestedPill,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val reducedMotion = LocalReducedMotion.current
    val statusTint by animateColorAsState(
        targetValue = if (row.isCompleted) colors.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(if (reducedMotion) 0 else 200, easing = FastOutSlowInEasing),
        label = "task_status_${row.habitId}",
    )

    Surface(
        shape = G2RoundedCornerShape(18.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(statusTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (row.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = statusTint,
                    modifier = Modifier.size(18.dp),
                )
            }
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
                        append(row.role.label)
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
                    style = inhabitTabularMetricStyle(fontFamily, 11.5f, fontScale, FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = when {
                        row.isInterval -> "${row.completedCount}/${row.targetCount}"
                        row.actualCompletedMinuteOfDay != null -> ReportAggregator.formatMinute(row.actualCompletedMinuteOfDay)
                        else -> "Pending"
                    },
                    style = inhabitTabularMetricStyle(fontFamily, 13.5f, fontScale, FontWeight.SemiBold),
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
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "${row.snoozeCount}",
                                style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.SemiBold),
                                color = colors.coral,
                            )
                        }
                        if (row.driftMinutes != null && abs(row.driftMinutes) >= 5) {
                            val late = row.driftMinutes > 10
                            Surface(
                                shape = G2RoundedCornerShape(8.dp),
                                color = (if (late) colors.coral else MaterialTheme.colorScheme.primary).copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = ReportAggregator.formatDrift(row.driftMinutes),
                                    style = inhabitTabularMetricStyle(fontFamily, 10.5f, fontScale, FontWeight.SemiBold),
                                    color = if (late) colors.coral else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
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
    val tileShape = G2RoundedCornerShape(6.dp)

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
                    textAlign = TextAlign.Center,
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
                        MatrixCellState.MISSED -> colors.coral.copy(alpha = 0.30f)
                        MatrixCellState.FUTURE -> colors.nestedPill.copy(alpha = 0.45f)
                        MatrixCellState.NOT_SCHEDULED -> Color.Transparent
                    }
                    Box(
                        modifier = Modifier.weight(0.32f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(tileShape)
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
private fun MonthlyHeatmapGrid(
    cells: List<HeatmapDayCell>,
    soundEngine: InhabitSoundEngine,
    anchorKey: String,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val primary = MaterialTheme.colorScheme.primary
    val tileShape = G2RoundedCornerShape(10.dp)
    val firstDayOffset = cells.firstOrNull()?.date?.dayOfWeek?.value?.minus(1) ?: 0
    val totalSlots = firstDayOffset + cells.size
    val rows = (totalSlots + 6) / 7
    val dayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")
    var selectedIdx by remember(anchorKey) { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier.snappyResize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        style = inhabitTabularMetricStyle(fontFamily, 11f, fontScale, FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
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
                            val isSelected = selectedIdx == idx
                            val bg = when {
                                cell.isFuture || score == null -> colors.nestedPill.copy(alpha = 0.45f)
                                score >= 90 -> primary
                                score >= 75 -> primary.copy(alpha = 0.72f)
                                score >= 55 -> primary.copy(alpha = 0.48f)
                                score > 0 -> primary.copy(alpha = 0.24f)
                                else -> colors.nestedPill
                            }
                            val fg = when {
                                score != null && score >= 75 -> MaterialTheme.colorScheme.onPrimary
                                cell.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val ringColor = MaterialTheme.colorScheme.onSurface
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(tileShape)
                                    .background(bg)
                                    .drawBehind {
                                        if (isSelected) {
                                            val outline = tileShape.createOutline(size, layoutDirection, this)
                                            drawOutline(outline, color = ringColor, style = Stroke(width = 2.dp.toPx()))
                                        }
                                    }
                                    .clickable(enabled = !cell.isFuture) {
                                        soundEngine.playDetentTick()
                                        selectedIdx = if (selectedIdx == idx) null else idx
                                    },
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

        val selectedCell = selectedIdx?.let { cells.getOrNull(it) }
        AnimatedVisibility(
            visible = selectedCell != null,
            enter = fadeIn(tween(150)) + expandVertically(tween(200, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(160, easing = FastOutSlowInEasing)),
        ) {
            selectedCell?.let { cell ->
                val summary = buildString {
                    append(cell.date.format(TOOLTIP_DATE_FMT))
                    append(" • ")
                    append(if (cell.rhythmScore != null) "Rhythm ${cell.rhythmScore}" else "No score")
                    if (cell.scheduledTasks > 0) {
                        append(" • ${cell.completedTasks}/${cell.scheduledTasks} habits")
                    }
                    if (cell.hydrationTarget > 0) {
                        append(" • ${cell.hydrationLogged}/${cell.hydrationTarget} glasses")
                    }
                }
                Surface(
                    shape = G2RoundedCornerShape(14.dp),
                    color = colors.nestedPill,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = summary,
                        style = inhabitTabularMetricStyle(fontFamily, 12f, fontScale, FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Less",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            listOf(
                colors.nestedPill,
                primary.copy(alpha = 0.24f),
                primary.copy(alpha = 0.48f),
                primary.copy(alpha = 0.72f),
                primary,
            ).forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(G2RoundedCornerShape(4.dp))
                        .background(swatch),
                )
            }
            Text(
                text = "More",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
private fun SmallTonalBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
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
private fun BentoEmptyHint(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = G2RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun EmptyMetricHint(text: String) {
    val colors = LocalInhabitColors.current
    BentoEmptyHint(
        text = text,
        containerColor = colors.nestedPill,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
