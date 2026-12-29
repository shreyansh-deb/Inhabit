package com.inhabit.app.feature.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.inhabit.app.core.audio.InhabitSoundEngine
import com.inhabit.app.core.designsystem.FourLeafCloverShape
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.LocalInhabitFontFamily
import com.inhabit.app.core.designsystem.LocalInhabitFontScale
import com.inhabit.app.core.designsystem.LocalInhabitGlassStyle
import com.inhabit.app.core.designsystem.LocalInhabitMotion
import com.inhabit.app.core.designsystem.ScallopedCookieShape
import com.inhabit.app.core.designsystem.inhabitTabularMetricStyle
import com.inhabit.app.core.designsystem.components.InhabitBrandMark
import com.inhabit.app.core.designsystem.components.InhabitGlassSurface
import com.inhabit.app.core.designsystem.components.LiquidBackdropHost
import com.inhabit.app.core.designsystem.components.ScallopedHaloBadge
import com.inhabit.app.core.designsystem.components.SurfaceBentoCard
import com.inhabit.app.core.designsystem.components.TonalBentoCard
import com.inhabit.app.core.designsystem.components.WavyProgressIndicator
import com.inhabit.app.core.designsystem.components.tactilePressScale
import com.inhabit.app.core.designsystem.glass.rememberLiquidBackdropState
import com.inhabit.app.core.haptics.HapticsEngine
import com.inhabit.app.core.permissions.InhabitPermissions
import com.inhabit.app.core.permissions.PermissionsHubRows
import com.inhabit.app.core.permissions.RestrictedPermissionTarget
import com.inhabit.app.core.permissions.RestrictedSettingsGuideSheet
import com.inhabit.app.data.local.HabitColorTone
import com.inhabit.app.data.preferences.GlassStyle
import com.inhabit.app.data.preferences.ThemeMode
import com.inhabit.app.data.preferences.UserPreferences
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun OnboardingScreen(
    preferences: UserPreferences,
    soundEngine: InhabitSoundEngine,
    hapticsEngine: HapticsEngine,
    onSelectTheme: (ThemeMode) -> Unit,
    onCycleGlassStyle: () -> Unit,
    onSkipOnboarding: () -> Unit,
    onCompleteOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val motion = LocalInhabitMotion.current
    val scope = rememberCoroutineScope()
    val totalPages = 5
    val pagerState = rememberPagerState(pageCount = { totalPages })
    val hazeState = remember { HazeState() }
    val skipInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val startInteraction = remember { MutableInteractionSource() }
    var restrictedGuideTarget by remember { mutableStateOf<RestrictedPermissionTarget?>(null) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .drop(1)
            .collect { soundEngine.playDetentTick() }
    }

    val blurRadius by animateDpAsState(
        targetValue = if (
            restrictedGuideTarget != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            motion.animationsEnabled
        ) {
            14.dp
        } else {
            0.dp
        },
        animationSpec = tween(durationMillis = if (motion.animationsEnabled) 200 else 0),
        label = "onboarding_guide_blur",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .then(
                if (blurRadius > 0.dp) {
                    Modifier.blur(radius = blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val liquidBackdropState = rememberLiquidBackdropState()
            LiquidBackdropHost(
                key = "onboarding",
                hazeState = hazeState,
                liquidBackdropState = liquidBackdropState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.canvas),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    when (page) {
                        0 -> HabitsHydrationHoldPage(
                            soundEngine = soundEngine,
                            hapticsEngine = hapticsEngine,
                        )
                        1 -> StrictnessComparisonPage()
                        2 -> SleepCollegeSilentPage()
                        3 -> ShieldsAndLinksPage()
                        4 -> QuickSetupPage(
                            activeTheme = preferences.themeMode,
                            glassStyle = preferences.glassStyle,
                            simulateMissingPermissions = preferences.simulateMissingPermissions,
                            soundEngine = soundEngine,
                            onCycleTheme = {
                                val entries = ThemeMode.entries
                                val next = entries[(preferences.themeMode.ordinal + 1) % entries.size]
                                onSelectTheme(next)
                            },
                            onCycleGlassStyle = onCycleGlassStyle,
                            onOpenRestrictedGuide = { target -> restrictedGuideTarget = target },
                        )
                    }
                }
            }

            // Always-visible top bar: tabular page indicator + Skip pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                InhabitGlassSurface(
                    shape = CircleShape,
                    solidColor = colors.card,
                    liquidBlurRadius = 7.dp,
                    hazeState = hazeState,
                    backdropState = liquidBackdropState,
                    modifier = Modifier.shadow(elevation = 6.dp, shape = CircleShape, clip = false),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / $totalPages",
                        style = inhabitTabularMetricStyle(
                            fontFamily = fontFamily,
                            sizeSp = 12.5f,
                            fontScale = fontScale,
                            weight = FontWeight.SemiBold,
                        ),
                        color = if (LocalInhabitGlassStyle.current != GlassStyle.SOLID) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }

                InhabitGlassSurface(
                    shape = CircleShape,
                    solidColor = colors.card,
                    liquidBlurRadius = 7.dp,
                    hazeState = hazeState,
                    backdropState = liquidBackdropState,
                    modifier = Modifier
                        .tactilePressScale(interactionSource = skipInteraction)
                        .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
                        .clickable(
                            interactionSource = skipInteraction,
                            indication = null,
                        ) {
                            soundEngine.playSoftTap()
                            onSkipOnboarding()
                        },
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Dedicated bottom controls inside navigationBarsPadding (never overlaps pager dots)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (pagerState.currentPage == totalPages - 1) {
                Button(
                    onClick = {
                        soundEngine.playHabitComplete()
                        onCompleteOnboarding()
                    },
                    interactionSource = startInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactilePressScale(interactionSource = startInteraction),
                ) {
                    Text(
                        text = "Get Started",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                }

                OnboardingPagerDots(
                    totalPages = totalPages,
                    currentPage = pagerState.currentPage,
                    onSelectPage = { index ->
                        soundEngine.playTabSelect(index)
                        scope.launch { pagerState.animateScrollToPage(index) }
                    },
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    OnboardingPagerDots(
                        totalPages = totalPages,
                        currentPage = pagerState.currentPage,
                        onSelectPage = { index ->
                            soundEngine.playTabSelect(index)
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                    )

                    Button(
                        onClick = {
                            soundEngine.playTabSelect(pagerState.currentPage + 1)
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        },
                        interactionSource = nextInteraction,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier.tactilePressScale(interactionSource = nextInteraction),
                    ) {
                        Text(
                            text = "Next",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    restrictedGuideTarget?.let { target ->
        RestrictedSettingsGuideSheet(
            target = target,
            soundEngine = soundEngine,
            onDismiss = { restrictedGuideTarget = null },
        )
    }
}

@Composable
private fun OnboardingPagerDots(
    totalPages: Int,
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
) {
    val colors = LocalInhabitColors.current
    val motion = LocalInhabitMotion.current

    Surface(
        shape = CircleShape,
        color = colors.card,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(totalPages) { index ->
                val active = currentPage == index
                val width by animateDpAsState(
                    targetValue = if (active) 28.dp else 9.dp,
                    animationSpec = motion.expressiveSpring(),
                    label = "pager_dot_width",
                )
                val dotColor by animateColorAsState(
                    targetValue = if (active) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        colors.nestedPill
                    },
                    animationSpec = motion.expressiveSpring(),
                    label = "pager_dot_color",
                )
                Box(
                    modifier = Modifier
                        .height(9.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(dotColor)
                        .clickable { onSelectPage(index) },
                )
            }
        }
    }
}

// Page 1: Habits, Hydration & Hold-to-Complete
@Composable
private fun HabitsHydrationHoldPage(
    soundEngine: InhabitSoundEngine,
    hapticsEngine: HapticsEngine,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    var isHolding by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var completed by remember { mutableStateOf(false) }

    LaunchedEffect(isHolding) {
        if (isHolding && !completed) {
            val durationNs = 2_000_000_000.0
            var lastBucket = -1
            var lastTimeNs = withFrameNanos { it }
            while (isHolding && !completed) {
                val nowNs = withFrameNanos { it }
                val deltaNs = (nowNs - lastTimeNs).coerceAtLeast(0L)
                lastTimeNs = nowNs
                val next = (holdProgress + (deltaNs / durationNs).toFloat()).coerceIn(0f, 1f)
                holdProgress = next
                val bucket = (next * 4f).toInt()
                if (bucket in 1..3 && bucket != lastBucket) {
                    lastBucket = bucket
                    soundEngine.playDetentTick()
                }
                if (next >= 1f) {
                    completed = true
                    isHolding = false
                    soundEngine.playHabitComplete()
                }
            }
        }
    }

    LaunchedEffect(isHolding, completed) {
        if (!isHolding && !completed && holdProgress > 0f) {
            holdProgress = 0f
        }
    }

    val animatedIdle by animateFloatAsState(
        targetValue = if (completed) 1f else holdProgress,
        animationSpec = LocalInhabitMotion.current.expressiveSpring(),
        label = "onb_hold_demo",
    )
    val displayProgress = if (isHolding) holdProgress else animatedIdle

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 66.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TonalBentoCard(
            tone = HabitColorTone.PLUM,
            cornerRadius = 28.dp,
            watermarkShape = ScallopedCookieShape(lobes = 8, depthFraction = 0.12f),
        ) { spec ->
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InhabitBrandMark(size = 50.dp)
                    Column {
                        Text(
                            text = "Welcome to Inhabit",
                            style = MaterialTheme.typography.titleSmall,
                            color = spec.subtleText,
                        )
                        Text(
                            text = "Habits, Hydration & Hold-to-Complete",
                            style = MaterialTheme.typography.headlineSmall,
                            color = spec.onContainer,
                        )
                    }
                }
                Text(
                    text = "Track daily habits, weekly routines, and rolling interval reminders like water every 90 minutes. Drinking late or hitting snooze shifts the rest of your day automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.subtleText,
                )
                WavyProgressIndicator(
                    progress = 0.65f,
                    activeColor = spec.pillContainer,
                    trackColor = if (colors.isDark) Color.Black.copy(alpha = 0.25f) else spec.onContainer.copy(alpha = 0.14f),
                    percentageColor = spec.onContainer,
                    showPercentage = true,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = null,
                        tint = spec.pillContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Add the Home Screen Hydration widget to log +1 glass in one tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.onContainer,
                    )
                }
            }
        }

        SurfaceBentoCard(
            containerColor = colors.card,
            cornerRadius = 26.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Try the 2-second hold",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (completed) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    completed = false
                                    holdProgress = 0f
                                    soundEngine.playUndoOrDelete()
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reset demo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                val pillBg by animateColorAsState(
                    targetValue = when {
                        completed -> colors.emerald
                        isHolding -> MaterialTheme.colorScheme.primaryContainer
                        else -> colors.nestedPill
                    },
                    label = "onb_p1_pill_bg",
                )
                val pillFg = when {
                    completed -> colors.onEmerald
                    isHolding -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                val remaining = String.format(Locale.US, "%.1fs", ((1f - displayProgress) * 2f).coerceIn(0f, 2f))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(pillBg)
                        .pointerInput(completed) {
                            if (completed) return@pointerInput
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                isHolding = true
                                hapticsEngine.heavyDetent()
                                waitForUpOrCancellation()
                                isHolding = false
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Icon(
                                    imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = pillFg,
                                    modifier = Modifier.size(20.dp),
                                )
                                AnimatedContent(
                                    targetState = completed,
                                    label = "onb_hold_text",
                                ) { done ->
                                    Text(
                                        text = when {
                                            done -> "Habit Completed"
                                            isHolding -> "Keep holding..."
                                            else -> "Hold 2s to Complete"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = pillFg,
                                    )
                                }
                            }
                            Text(
                                text = if (completed) "Done" else remaining,
                                style = inhabitTabularMetricStyle(
                                    fontFamily = fontFamily,
                                    sizeSp = 12.5f,
                                    fontScale = fontScale,
                                    weight = FontWeight.SemiBold,
                                ),
                                color = if (completed) colors.lime else MaterialTheme.colorScheme.primary,
                            )
                        }
                        WavyProgressIndicator(
                            progress = displayProgress,
                            activeColor = if (completed) colors.lime else MaterialTheme.colorScheme.primary,
                            trackColor = colors.card.copy(alpha = 0.65f),
                            showPercentage = false,
                        )
                    }
                }

                Text(
                    text = "Holding prevents accidental check-offs while scrolling through your day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// Page 2: Choose Your Strictness
@Composable
private fun StrictnessComparisonPage() {
    val colors = LocalInhabitColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 66.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Reminder levels",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Choose Your Strictness",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Pick how firmly each habit should remind you, from a quiet nudge to an unmissable full-screen lock.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OnboardingFeatureCard(
            tone = HabitColorTone.ROYAL_BLUE,
            icon = Icons.Rounded.NotificationsNone,
            badge = "Tier 1",
            title = "Gentle",
            description = "Quiet notification with quick actions to mark done or snooze without interrupting what you are doing.",
        )
        OnboardingFeatureCard(
            tone = HabitColorTone.TEAL,
            icon = Icons.Rounded.Alarm,
            badge = "Tier 2",
            title = "Alarm",
            description = "Rings continuously with gentle ascending chimes and vibration until you mark it done or snooze.",
        )
        OnboardingFeatureCard(
            tone = HabitColorTone.ROSE,
            icon = Icons.Rounded.Lock,
            badge = "Tier 3",
            title = "Lockdown",
            description = "Full-screen takeover that stays on top until you hold to finish or hold to snooze.",
        )

        Surface(
            shape = G2RoundedCornerShape(18.dp),
            color = colors.card,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "You can mix and match strictness per habit anytime inside the habit editor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

// Page 3: Sleep, College & Silent Mode
@Composable
private fun SleepCollegeSilentPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 66.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Quiet protection",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Sleep, College & Silent Mode",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Stay focused in class and rest through the night without deleting your habits.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OnboardingFeatureCard(
            tone = HabitColorTone.PLUM,
            icon = Icons.Rounded.Bedtime,
            badge = "Drop",
            title = "Sleep Window",
            description = "Deletes missed alarms and snoozes completely during sleep hours so nothing wakes you up.",
        )
        OnboardingFeatureCard(
            tone = HabitColorTone.ROYAL_BLUE,
            icon = Icons.Rounded.School,
            badge = "Hold & Resume",
            title = "College Window",
            description = "Saves reminders silently while class is in session and fires them once your schedule ends.",
        )
        OnboardingFeatureCard(
            tone = HabitColorTone.TEAL,
            icon = Icons.AutoMirrored.Rounded.VolumeOff,
            badge = "Auto",
            title = "Silent & Vibrate Freeze",
            description = "Pauses reminders whenever your phone is muted and automatically resumes them when you switch back to Ringing.",
        )
    }
}

// Page 4: Focus Shields & Linked Habits
@Composable
private fun ShieldsAndLinksPage() {
    val colors = LocalInhabitColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 66.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "App limits & chains",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Focus Shields & Linked Habits",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Protect your attention from distracting apps and chain routines so one win triggers the next.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SurfaceBentoCard(
            containerColor = colors.card,
            cornerRadius = 26.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Focus Shields",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OnboardingBulletRow(
                    icon = Icons.Rounded.Schedule,
                    title = "Quiet Hours",
                    subtitle = "Block selected apps during late nights or deep work.",
                )
                HorizontalDivider(color = colors.nestedPill)
                OnboardingBulletRow(
                    icon = Icons.Rounded.Timer,
                    title = "Daily Cap",
                    subtitle = "Pause apps once you reach your daily time budget.",
                )
                HorizontalDivider(color = colors.nestedPill)
                OnboardingBulletRow(
                    icon = Icons.Rounded.Shield,
                    title = "Earn Unlock",
                    subtitle = "Keep distracting apps blocked until you finish a chosen habit. Hold 3s on any blocker for an emergency 5-minute Grace Pass.",
                )
            }
        }

        TonalBentoCard(
            tone = HabitColorTone.BRONZE,
            cornerRadius = 26.dp,
            watermarkShape = FourLeafCloverShape(),
        ) { spec ->
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ScallopedHaloBadge(
                        icon = Icons.Rounded.Link,
                        badgeColor = spec.pillContainer,
                        iconTint = spec.onPill,
                        haloColor = spec.pillContainer,
                        badgeSize = 42.dp,
                        iconSize = 20.dp,
                    )
                    Text(
                        text = "Linked Habits",
                        style = MaterialTheme.typography.titleLarge,
                        color = spec.onContainer,
                    )
                }
                Text(
                    text = "Chain any routine to follow another. Example: checking off Wake Up automatically starts a 10-minute timer for Hydration, with an optional backup start time if you forget.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.subtleText,
                )
            }
        }
    }
}

// Page 5: Quick Setup (Theme/Glass preview + Permissions Hub)
@Composable
private fun QuickSetupPage(
    activeTheme: ThemeMode,
    glassStyle: GlassStyle,
    simulateMissingPermissions: Boolean,
    soundEngine: InhabitSoundEngine,
    onCycleTheme: () -> Unit,
    onCycleGlassStyle: () -> Unit,
    onOpenRestrictedGuide: (RestrictedPermissionTarget) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalInhabitColors.current

    var permissionSnapshot by remember {
        mutableStateOf(
            InhabitPermissions.snapshot(context, simulateMissing = simulateMissingPermissions),
        )
    }
    var pendingRestrictedTarget by remember { mutableStateOf<RestrictedPermissionTarget?>(null) }
    var lastPromptStartMs by remember { mutableStateOf(0L) }

    LaunchedEffect(simulateMissingPermissions) {
        permissionSnapshot = InhabitPermissions.snapshot(context, simulateMissing = simulateMissingPermissions)
    }

    DisposableEffect(lifecycleOwner, simulateMissingPermissions) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionSnapshot = InhabitPermissions.snapshot(context, simulateMissing = simulateMissingPermissions)
                pendingRestrictedTarget = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionSnapshot = InhabitPermissions.snapshot(context, simulateMissing = simulateMissingPermissions)
        val elapsedMs = System.currentTimeMillis() - lastPromptStartMs
        if (!granted && elapsedMs < 180L) {
            InhabitPermissions.openAppNotificationSettings(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 66.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Quick setup",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Ready when you are.",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Grant only the permissions you want active now. Everything stays editable anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Quick Theme & Glass preview pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val themeInteraction = remember { MutableInteractionSource() }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .tactilePressScale(interactionSource = themeInteraction)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = themeInteraction,
                        indication = null,
                    ) {
                        soundEngine.playSoftTap()
                        onCycleTheme()
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Theme: ${activeTheme.displayName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                    )
                }
            }

            val glassInteraction = remember { MutableInteractionSource() }
            Surface(
                shape = CircleShape,
                color = colors.card,
                modifier = Modifier
                    .weight(1f)
                    .tactilePressScale(interactionSource = glassInteraction)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = glassInteraction,
                        indication = null,
                    ) {
                        soundEngine.playToggle(glassStyle != GlassStyle.LIQUID_GLASS)
                        onCycleGlassStyle()
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BlurOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = glassStyle.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }

        SurfaceBentoCard(
            containerColor = colors.card,
            cornerRadius = 28.dp,
        ) {
            PermissionsHubRows(
                snapshot = permissionSnapshot,
                soundEngine = soundEngine,
                iconBgColor = colors.nestedPill,
                dividerColor = colors.nestedPill,
                onShowRestrictedGuide = onOpenRestrictedGuide,
                onRestrictedAttempted = { target -> pendingRestrictedTarget = target },
                onRequestNotifications = {
                    val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !runtimeGranted) {
                        lastPromptStartMs = System.currentTimeMillis()
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        InhabitPermissions.openAppNotificationSettings(context)
                    }
                },
                modifier = Modifier.padding(20.dp),
            )
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    tone: HabitColorTone,
    icon: ImageVector,
    badge: String,
    title: String,
    description: String,
) {
    TonalBentoCard(
        tone = tone,
        cornerRadius = 26.dp,
        watermarkShape = ScallopedCookieShape(lobes = 8, depthFraction = 0.11f),
    ) { spec ->
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    ScallopedHaloBadge(
                        icon = icon,
                        badgeColor = spec.pillContainer,
                        iconTint = spec.onPill,
                        haloColor = spec.pillContainer,
                        badgeSize = 42.dp,
                        iconSize = 20.dp,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = spec.onContainer,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = spec.onContainer.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = spec.onContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = spec.subtleText,
            )
        }
    }
}

@Composable
private fun OnboardingBulletRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    val colors = LocalInhabitColors.current
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.nestedPill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
