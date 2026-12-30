package com.inhabit.app.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import com.inhabit.app.core.designsystem.shape.G2TopRoundedShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.inhabit.app.BuildConfig
import com.inhabit.app.core.alarm.ActiveQuietState
import com.inhabit.app.core.alarm.QuietWindowEvaluator
import com.inhabit.app.core.audio.InhabitSoundEngine
import com.inhabit.app.core.designsystem.FourLeafCloverShape
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.LocalInhabitFontFamily
import com.inhabit.app.core.designsystem.LocalInhabitFontScale
import com.inhabit.app.core.designsystem.LocalInhabitMotion
import com.inhabit.app.core.designsystem.RoundedPentagonShape
import com.inhabit.app.core.designsystem.ScallopedCookieShape
import com.inhabit.app.core.designsystem.accentSpecFor
import com.inhabit.app.core.designsystem.inhabitTabularMetricStyle
import com.inhabit.app.core.designsystem.components.InhabitBrandMark
import com.inhabit.app.core.designsystem.components.InhabitSnackbarData
import com.inhabit.app.core.designsystem.components.ExpressiveSwitch
import com.inhabit.app.core.designsystem.components.LiquidBackdropHost
import com.inhabit.app.core.designsystem.components.SurfaceBentoCard
import com.inhabit.app.core.designsystem.components.TonalBentoCard
import com.inhabit.app.core.designsystem.components.tactilePressScale
import com.inhabit.app.core.designsystem.motion.AmbientHueBadge
import com.inhabit.app.core.designsystem.motion.AnchoredBadgeBox
import com.inhabit.app.core.designsystem.motion.MorphPausePlayIcon
import com.inhabit.app.core.designsystem.motion.MorphSoundMuteIcon
import com.inhabit.app.core.designsystem.motion.snappyResize
import com.inhabit.app.core.haptics.HapticsEngine
import com.inhabit.app.core.permissions.InhabitPermissionSnapshot
import com.inhabit.app.core.permissions.InhabitPermissions
import com.inhabit.app.core.permissions.PermissionsHubRows
import com.inhabit.app.core.permissions.RestrictedPermissionTarget
import com.inhabit.app.core.permissions.RestrictedSettingsGuideSheet
import com.inhabit.app.core.rewards.RewardsSummary
import com.inhabit.app.core.update.GitHubReleaseInfo
import com.inhabit.app.core.update.UpdateUiState
import com.inhabit.app.data.local.HabitColorTone
import com.inhabit.app.data.local.entity.QuietAfterWindowPolicy
import com.inhabit.app.data.local.entity.QuietWindowEntity
import com.inhabit.app.data.preferences.AccentPalette
import com.inhabit.app.data.preferences.AppFont
import com.inhabit.app.data.preferences.DockStyle
import com.inhabit.app.data.preferences.GlassStyle
import com.inhabit.app.data.preferences.PerformanceMode
import com.inhabit.app.data.preferences.SoundProfile
import com.inhabit.app.data.preferences.ThemeMode
import com.inhabit.app.data.preferences.UserPreferences
import com.inhabit.app.data.preferences.UserPreferencesRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class SettingsModalRequest {
    APPEARANCE,
    ROUTINE_RULES,
    QUIET_WINDOWS,
}

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    soundEngine: InhabitSoundEngine,
    hapticsEngine: HapticsEngine,
    rewardsSummary: RewardsSummary = RewardsSummary(),
    updateUiState: UpdateUiState = UpdateUiState.Idle,
    pendingUpdateRelease: GitHubReleaseInfo? = null,
    canInstallPackages: Boolean = true,
    pendingModalRequest: SettingsModalRequest? = null,
    modalRequestNonce: Int = 0,
    onConsumeModalRequest: () -> Unit = {},
    onOpenRewards: () -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenWhatsNew: () -> Unit = {},
    onOpenFeatureGuide: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onUnlockDeveloperLab: () -> Unit = {},
    onHideDeveloperLab: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onSheetVisibilityChanged: (Boolean) -> Unit = {},
    onCycleTheme: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectAccentPalette: (AccentPalette) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectAppFont: (AppFont) -> Unit,
    onSelectGlassStyle: (GlassStyle) -> Unit,
    onChangeLiquidGlassMicroBlurDp: (Float) -> Unit = {},
    onCycleGlassStyle: () -> Unit,
    onSelectDockStyle: (DockStyle) -> Unit,
    onChangeDockScale: (Float) -> Unit,
    onChangeFontScale: (Float) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onChangeSoundVolume: (Float) -> Unit,
    onSelectSoundProfile: (SoundProfile) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleRespectRingerMode: (Boolean) -> Unit = {},
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleDisableAnimations: (Boolean) -> Unit,
    onToggleAutoUpdateNotifications: (Boolean) -> Unit = {},
    onCheckUpdatesNow: () -> Unit = {},
    onOpenUpdateSheet: () -> Unit = {},
    onSimulateUpdateSheet: () -> Unit = {},
    onTriggerUpdateNotification: () -> Unit = {},
    frozenQueueCount: Int = 0,
    quietWindows: List<QuietWindowEntity> = emptyList(),
    activeQuietState: ActiveQuietState = ActiveQuietState(),
    onToggleManualPauseQuick: () -> Unit = {},
    onApplyManualPause: (untilEpochMs: Long, policy: QuietAfterWindowPolicy) -> Unit = { _, _ -> },
    onResumeManualPauseNow: () -> Unit = {},
    onToggleQuietWindow: (Long, Boolean) -> Unit = { _, _ -> },
    onSaveQuietWindow: (QuietWindowEntity) -> Unit = {},
    onDeleteQuietWindow: (Long) -> Unit = {},
    onReorderQuietWindows: (List<Long>) -> Unit = {},
    developerLabActions: DeveloperLabActions = DeveloperLabActions(),
    onResetPreferences: () -> Unit,
    onShowSnackbar: (InhabitSnackbarData) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val motion = LocalInhabitMotion.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showRoutineRulesSheet by remember { mutableStateOf(false) }
    var showPermissionsSheet by remember { mutableStateOf(false) }
    var showDeveloperLabSheet by remember { mutableStateOf(false) }
    var showQuietWindowsSheet by remember { mutableStateOf(false) }
    var showManualPauseSheet by remember { mutableStateOf(false) }
    var showPerformanceSheet by remember { mutableStateOf(false) }
    var previewRestrictedGuideTarget by remember { mutableStateOf<RestrictedPermissionTarget?>(null) }
    var lastVolumeNotch by remember { mutableIntStateOf(-1) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var lastVersionTapMs by remember { mutableLongStateOf(0L) }

    var permissionSnapshot by remember {
        mutableStateOf(
            InhabitPermissions.snapshot(
                context = context,
                simulateMissing = preferences.simulateMissingPermissions,
            ),
        )
    }

    LaunchedEffect(modalRequestNonce) {
        when (pendingModalRequest) {
            SettingsModalRequest.APPEARANCE -> showAppearanceSheet = true
            SettingsModalRequest.ROUTINE_RULES -> showRoutineRulesSheet = true
            SettingsModalRequest.QUIET_WINDOWS -> showQuietWindowsSheet = true
            null -> Unit
        }
        if (pendingModalRequest != null) {
            onConsumeModalRequest()
        }
    }

    LaunchedEffect(preferences.simulateMissingPermissions) {
        permissionSnapshot = InhabitPermissions.snapshot(
            context = context,
            simulateMissing = preferences.simulateMissingPermissions,
        )
    }

    DisposableEffect(lifecycleOwner, preferences.simulateMissingPermissions) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionSnapshot = InhabitPermissions.snapshot(
                    context = context,
                    simulateMissing = preferences.simulateMissingPermissions,
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(
        showAppearanceSheet,
        showRoutineRulesSheet,
        showPermissionsSheet,
        showDeveloperLabSheet,
        showQuietWindowsSheet,
        showManualPauseSheet,
        showPerformanceSheet,
        previewRestrictedGuideTarget,
    ) {
        onSheetVisibilityChanged(
            showAppearanceSheet ||
                showRoutineRulesSheet ||
                showPermissionsSheet ||
                showDeveloperLabSheet ||
                showQuietWindowsSheet ||
                showManualPauseSheet ||
                showPerformanceSheet ||
                previewRestrictedGuideTarget != null,
        )
    }
    DisposableEffect(Unit) {
        onDispose { onSheetVisibilityChanged(false) }
    }

    val accentSpec = accentSpecFor(preferences.accentPalette)
    val previewDots = listOf(
        if (colors.isDark) accentSpec.darkPrimary else accentSpec.lightPrimary,
        accentSpec.secondary,
        colors.lime,
    )

    LiquidBackdropHost(
        key = "settings",
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 16.dp,
                bottom = 128.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "settings_header", contentType = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Preferences",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            // Compact top Quick Toggles pill bar (Theme, Glass, Sound, Pause)
            item(key = "quick_toggles", contentType = "quick_toggles") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickTogglePill(
                            label = "Theme",
                            status = preferences.themeMode.displayName,
                            icon = Icons.Rounded.Palette,
                            active = true,
                            onClick = {
                                soundEngine.playSoftTap()
                                onCycleTheme()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        QuickTogglePill(
                            label = "Glass",
                            status = preferences.glassStyle.displayName,
                            icon = Icons.Rounded.BlurOn,
                            active = preferences.glassStyle != GlassStyle.SOLID,
                            onClick = {
                                val nextWillEnable = preferences.glassStyle != GlassStyle.LIQUID_GLASS
                                soundEngine.playToggle(nextWillEnable)
                                onCycleGlassStyle()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        QuickTogglePill(
                            label = "Sound",
                            status = if (preferences.soundEnabled) "On" else "Muted",
                            icon = if (preferences.soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            customIcon = { fg ->
                                MorphSoundMuteIcon(isMuted = !preferences.soundEnabled, tint = fg, size = 19.dp)
                            },
                            active = preferences.soundEnabled,
                            onClick = {
                                val next = !preferences.soundEnabled
                                soundEngine.soundEnabled = next
                                onToggleSound(next)
                                soundEngine.playToggle(next)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        QuickTogglePill(
                            label = "Pause",
                            status = if (preferences.manualPauseEnabled) "On" else "Off",
                            icon = Icons.Rounded.NotificationsPaused,
                            customIcon = { fg ->
                                MorphPausePlayIcon(isPaused = !preferences.manualPauseEnabled, tint = fg, size = 19.dp)
                            },
                            active = preferences.manualPauseEnabled,
                            onClick = {
                                soundEngine.playToggle(!preferences.manualPauseEnabled)
                                onToggleManualPauseQuick()
                            },
                            onLongClick = {
                                soundEngine.playSoftTap()
                                showManualPauseSheet = true
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    AnimatedVisibility(
                        visible = preferences.glassStyle == GlassStyle.LIQUID_GLASS,
                        modifier = Modifier.snappyResize(),
                        enter = expandVertically(animationSpec = motion.snappyDockSpring()) + fadeIn(tween(150)),
                        exit = shrinkVertically(animationSpec = motion.snappyDockSpring()) + fadeOut(tween(110)),
                    ) {
                        LiquidGlassBlurSliderCard(
                            microBlurEnabled = preferences.liquidGlassMicroBlurEnabled,
                            microBlurDp = preferences.liquidGlassMicroBlurDp,
                            soundEngine = soundEngine,
                            onChangeBlurDp = onChangeLiquidGlassMicroBlurDp,
                        )
                    }
                }
            }

            // 1. Look & Feel hero card
            item(key = "look_and_feel_hero", contentType = "hero_card") {
                TonalBentoCard(
                    tone = HabitColorTone.PLUM,
                    cornerRadius = 28.dp,
                    watermarkShape = ScallopedCookieShape(lobes = 8, depthFraction = 0.12f),
                    onClick = {
                        soundEngine.playSoftTap()
                        showAppearanceSheet = true
                    },
                ) { spec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                previewDots.forEach { dotColor ->
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(dotColor),
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Theme, Font & Glass",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = spec.subtleText,
                                )
                            }

                            Text(
                                text = "Look & Feel",
                                style = MaterialTheme.typography.headlineMedium,
                                color = spec.onContainer,
                            )

                            val accentSummary = if (preferences.useDynamicColor) {
                                "Dynamic"
                            } else {
                                preferences.accentPalette.displayName
                            }
                            Text(
                                text = "${preferences.themeMode.displayName}  •  $accentSummary  •  ${preferences.appFont.displayName}  •  ${preferences.glassStyle.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = spec.subtleText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(spec.pillContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open Look & Feel",
                                tint = spec.onPill,
                            )
                        }
                    }
                }
            }

            // 2. Routine Rules (Quiet Windows + Silent/Vibrate Freeze + Manual Pause)
            item(key = "routine_rules_card", contentType = "routine_rules") {
                TonalBentoCard(
                    tone = HabitColorTone.ROYAL_BLUE,
                    cornerRadius = 26.dp,
                    watermarkShape = RoundedPentagonShape(),
                    onClick = {
                        soundEngine.playSoftTap()
                        showRoutineRulesSheet = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { spec ->
                    val enabledSchedules = quietWindows.count { it.isEnabled }
                    val statusLine = when {
                        activeQuietState.isActive -> {
                            val endPart = if (activeQuietState.endsAtEpochMs > 0L) {
                                " until ${QuietWindowEvaluator.formatEpochTime(activeQuietState.endsAtEpochMs)}"
                            } else {
                                ""
                            }
                            "${activeQuietState.label} active$endPart  •  ${activeQuietState.effectivePolicy.label}"
                        }
                        frozenQueueCount > 0 ->
                            "$frozenQueueCount reminder(s) held until Ringing returns"
                        else ->
                            "$enabledSchedules schedule(s) on  •  Silent freeze ${if (preferences.respectRingerMode) "On" else "Off"}"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = spec.subtleText,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Sleep, College & Silent Freeze",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = spec.subtleText,
                                )
                            }
                            Text(
                                text = "Routine Rules",
                                style = MaterialTheme.typography.titleLarge,
                                color = spec.onContainer,
                            )
                            Text(
                                text = statusLine,
                                style = inhabitTabularMetricStyle(
                                    fontFamily = fontFamily,
                                    sizeSp = 12.5f,
                                    fontScale = fontScale,
                                    weight = FontWeight.Medium,
                                ),
                                color = spec.subtleText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(spec.pillContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open Routine Rules",
                                tint = spec.onPill,
                            )
                        }
                    }
                }
            }

            // 3. Sound & Haptics
            item(key = "sound_haptics_card", contentType = "sound_haptics") {
                TonalBentoCard(
                    tone = HabitColorTone.TEAL,
                    cornerRadius = 26.dp,
                    watermarkShape = FourLeafCloverShape(),
                    modifier = Modifier.fillMaxWidth(),
                ) { spec ->
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Sound & Haptics",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = spec.onContainer,
                                )
                                Text(
                                    text = "${preferences.soundProfile.displayName}  •  Volume ${(preferences.soundVolume * 100f).roundToInt()}%",
                                    style = inhabitTabularMetricStyle(
                                        fontFamily = fontFamily,
                                        sizeSp = 12.5f,
                                        fontScale = fontScale,
                                        weight = FontWeight.Medium,
                                    ),
                                    color = spec.subtleText,
                                )
                            }

                            ExpressiveSwitch(
                                checked = preferences.soundEnabled,
                                onCheckedChange = { enabled ->
                                    soundEngine.soundEnabled = enabled
                                    onToggleSound(enabled)
                                    soundEngine.playToggle(enabled)
                                },
                            )
                        }

                        Slider(
                            value = preferences.soundVolume,
                            onValueChange = { raw ->
                                val notch = (raw * 10f).roundToInt()
                                if (notch != lastVolumeNotch) {
                                    lastVolumeNotch = notch
                                    soundEngine.soundVolume = raw
                                    soundEngine.playDetentTick()
                                }
                                onChangeSoundVolume(raw)
                            },
                            enabled = preferences.soundEnabled,
                            valueRange = 0f..1f,
                            steps = 9,
                            colors = SliderDefaults.colors(
                                thumbColor = spec.pillContainer,
                                activeTrackColor = spec.pillContainer,
                                inactiveTrackColor = spec.onContainer.copy(alpha = 0.16f),
                                activeTickColor = spec.onPill,
                                inactiveTickColor = spec.onContainer.copy(alpha = 0.35f),
                            ),
                        )

                        Surface(
                            shape = CircleShape,
                            color = spec.onContainer.copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                SoundProfile.entries.forEach { profile ->
                                    val selected = preferences.soundProfile == profile
                                    val bg by animateColorAsState(
                                        targetValue = if (selected) spec.pillContainer else Color.Transparent,
                                        animationSpec = motion.expressiveSpring(),
                                        label = "sound_profile_bg",
                                    )
                                    val fg = if (selected) spec.onPill else spec.onContainer
                                    val interactionSource = remember { MutableInteractionSource() }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .tactilePressScale(interactionSource = interactionSource)
                                            .clip(CircleShape)
                                            .background(bg)
                                            .clickable(
                                                interactionSource = interactionSource,
                                                indication = null,
                                            ) {
                                                soundEngine.playProfileSignaturePreview(profile)
                                                onSelectSoundProfile(profile)
                                            }
                                            .padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = profile.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = fg,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Vibration,
                                    contentDescription = null,
                                    tint = spec.onContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Touch Haptics",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = spec.onContainer,
                                )
                            }
                            ExpressiveSwitch(
                                checked = preferences.hapticsEnabled,
                                onCheckedChange = { enabled ->
                                    hapticsEngine.hapticsEnabled = enabled
                                    onToggleHaptics(enabled)
                                    soundEngine.playToggle(enabled)
                                },
                            )
                        }
                    }
                }
            }

            // 4. Permissions (clean 3-column status summary + Manage sheet with Restricted Settings guide)
            item(key = "permissions_card", contentType = "permissions_card") {
                SurfaceBentoCard(
                    containerColor = colors.card,
                    cornerRadius = 26.dp,
                    onClick = {
                        soundEngine.playSoftTap()
                        permissionSnapshot = InhabitPermissions.snapshot(
                            context = context,
                            simulateMissing = preferences.simulateMissingPermissions,
                        )
                        showPermissionsSheet = true
                    },
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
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
                                    .background(colors.nestedPill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (permissionSnapshot.totalGrantedCount == 6 && colors.isDark) {
                                        colors.lime
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Permissions",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${permissionSnapshot.totalGrantedCount} of 6 granted  •  Tap to review or unlock",
                                    style = inhabitTabularMetricStyle(
                                        fontFamily = fontFamily,
                                        sizeSp = 12f,
                                        fontScale = fontScale,
                                        weight = FontWeight.Normal,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open Permissions",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PermissionMiniBadge(
                                label = "Alerts",
                                icon = Icons.Rounded.NotificationsActive,
                                granted = permissionSnapshot.notificationsGranted && permissionSnapshot.exactAlarmsGranted,
                                modifier = Modifier.weight(1f),
                            )
                            PermissionMiniBadge(
                                label = "Overlay",
                                icon = Icons.Rounded.Layers,
                                granted = permissionSnapshot.overlayGranted,
                                modifier = Modifier.weight(1f),
                            )
                            PermissionMiniBadge(
                                label = "Usage",
                                icon = Icons.Rounded.QueryStats,
                                granted = permissionSnapshot.usageAccessGranted,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // 5. Updates & Guide (5-tap version unlock, Check for Updates, Update Notifications, What's New, Guide)
            item(key = "updates_guide_card", contentType = "updates_guide") {
                val checkInteraction = remember { MutableInteractionSource() }
                val readyRelease = pendingUpdateRelease ?: when (updateUiState) {
                    is UpdateUiState.Available -> updateUiState.release
                    is UpdateUiState.Downloading -> updateUiState.release
                    is UpdateUiState.PermissionRequired -> updateUiState.release
                    is UpdateUiState.ReadyToInstall -> updateUiState.release
                    else -> null
                }
                val isChecking = updateUiState is UpdateUiState.Checking
                val lastCheckedLabel = remember(preferences.lastUpdateCheckEpochMs) {
                    if (preferences.lastUpdateCheckEpochMs <= 0L) {
                        "Not checked yet"
                    } else {
                        val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.ENGLISH)
                        "Checked ${fmt.format(Date(preferences.lastUpdateCheckEpochMs))}"
                    }
                }

                SurfaceBentoCard(
                    containerColor = colors.card,
                    cornerRadius = 26.dp,
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        // Version row with Android-style 5-tap Developer Lab unlock
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val nowMs = System.currentTimeMillis()
                                    val baseCount = if (nowMs - lastVersionTapMs > 3_500L) 0 else versionTapCount
                                    lastVersionTapMs = nowMs
                                    val result = UserPreferencesRepository.evaluateDevLabTap(
                                        currentTapCount = baseCount,
                                        alreadyUnlocked = preferences.developerLabUnlocked,
                                    )
                                    versionTapCount = result.newTapCount
                                    if (result.justUnlocked) {
                                        soundEngine.playHabitComplete()
                                        onUnlockDeveloperLab()
                                    } else {
                                        soundEngine.playSoftTap()
                                    }
                                    result.feedbackMessage?.let { msg ->
                                        onShowSnackbar(
                                            InhabitSnackbarData(
                                                message = msg,
                                                icon = if (result.unlocked) {
                                                    Icons.Rounded.BugReport
                                                } else {
                                                    Icons.Rounded.SystemUpdate
                                                },
                                            ),
                                        )
                                    }
                                }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AnchoredBadgeBox(
                                showBadge = readyRelease != null,
                                restingOffsetX = 2.dp,
                                restingOffsetY = (-2).dp,
                                badge = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                },
                            ) {
                                InhabitBrandMark(size = 40.dp)
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Inhabit v${BuildConfig.VERSION_NAME}",
                                    style = inhabitTabularMetricStyle(
                                        fontFamily = fontFamily,
                                        sizeSp = 15.5f,
                                        fontScale = fontScale,
                                        weight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (readyRelease != null) {
                                        "v${readyRelease.normalizedVersion} ready to install"
                                    } else {
                                        lastCheckedLabel
                                    },
                                    style = inhabitTabularMetricStyle(
                                        fontFamily = fontFamily,
                                        sizeSp = 12f,
                                        fontScale = fontScale,
                                        weight = FontWeight.Normal,
                                    ),
                                    color = if (readyRelease != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .tactilePressScale(interactionSource = checkInteraction, enabled = !isChecking)
                                    .clip(CircleShape)
                                    .background(
                                        if (readyRelease != null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            colors.nestedPill
                                        },
                                    )
                                    .clickable(
                                        interactionSource = checkInteraction,
                                        indication = null,
                                        enabled = !isChecking,
                                    ) {
                                        soundEngine.playSoftTap()
                                        if (readyRelease != null) {
                                            onOpenUpdateSheet()
                                        } else {
                                            onCheckUpdatesNow()
                                        }
                                    }
                                    .padding(horizontal = 13.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = when {
                                        isChecking -> "..."
                                        readyRelease != null -> "Update"
                                        else -> "Check for Updates"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (readyRelease != null) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = colors.nestedPill,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(G2RoundedCornerShape(14.dp))
                                    .background(colors.nestedPill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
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
                                    text = "Update Notifications",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Notify quietly when a new release arrives",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ExpressiveSwitch(
                                checked = preferences.autoUpdateNotificationsEnabled,
                                onCheckedChange = { enabled ->
                                    soundEngine.playToggle(enabled)
                                    onToggleAutoUpdateNotifications(enabled)
                                },
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = colors.nestedPill,
                        )

                        SettingsActionRow(
                            title = "What's New",
                            subtitle = "Highlights from version ${BuildConfig.VERSION_NAME}",
                            icon = Icons.Rounded.AutoAwesome,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = {
                                soundEngine.playSoftTap()
                                onOpenWhatsNew()
                            },
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = colors.nestedPill,
                        )

                        SettingsActionRow(
                            title = "How Inhabit Works",
                            subtitle = "Quick guide to timers, links, shields, and quiet rules",
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = {
                                soundEngine.playSoftTap()
                                onOpenFeatureGuide()
                            },
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = colors.nestedPill,
                        )

                        SettingsActionRow(
                            title = "Backup & Restore",
                            subtitle = "Save or restore an offline JSON copy of your routines",
                            icon = Icons.Rounded.Save,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = {
                                soundEngine.playSoftTap()
                                onOpenBackupRestore()
                            },
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = colors.nestedPill,
                        )

                        SettingsActionRow(
                            title = "Reports & Story Share",
                            subtitle = "Daily, weekly, and monthly rhythm reports + 9:16 posters",
                            icon = Icons.Rounded.QueryStats,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = {
                                soundEngine.playSoftTap()
                                onOpenReports()
                            },
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = colors.nestedPill,
                        )

                        SettingsActionRow(
                            title = "Rewards & Milestones",
                            subtitle = "${rewardsSummary.momentumStreak}d streak  •  ${rewardsSummary.unlockedMilestones.size}/8 milestones",
                            icon = Icons.Rounded.EmojiEvents,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = {
                                soundEngine.playSoftTap()
                                onOpenRewards()
                            },
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = colors.nestedPill,
                        )

                        SettingsActionRow(
                            title = "Reset Preferences",
                            subtitle = "Restore default theme, glass, and audio settings",
                            icon = Icons.Rounded.RestartAlt,
                            iconTint = colors.coral,
                            onClick = {
                                soundEngine.playUndoOrDelete()
                                onResetPreferences()
                                onShowSnackbar(
                                    InhabitSnackbarData(
                                        message = "Preferences restored to defaults",
                                        icon = Icons.Rounded.RestartAlt,
                                    ),
                                )
                            },
                        )
                    }
                }
            }

            // Developer Lab card — strictly hidden unless unlocked via 5-tap version gesture
            if (preferences.developerLabUnlocked) {
                item(key = "developer_lab_card", contentType = "dev_lab") {
                    SurfaceBentoCard(
                        containerColor = colors.card,
                        cornerRadius = 26.dp,
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            SettingsActionRow(
                                title = "Developer Lab",
                                subtitle = "Sandbox triggers, update previews, and diagnostics",
                                icon = Icons.Rounded.BugReport,
                                iconTint = MaterialTheme.colorScheme.primary,
                                onClick = {
                                    soundEngine.playSoftTap()
                                    showDeveloperLabSheet = true
                                },
                            )
                            AmbientHueBadge(
                                text = "Dev",
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 12.dp, end = 48.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAppearanceSheet) {
        AppearanceSheet(
            preferences = preferences,
            soundEngine = soundEngine,
            onSelectThemeMode = onSelectThemeMode,
            onSelectAccentPalette = onSelectAccentPalette,
            onToggleDynamicColor = onToggleDynamicColor,
            onSelectAppFont = onSelectAppFont,
            onSelectGlassStyle = onSelectGlassStyle,
            onChangeLiquidGlassMicroBlurDp = onChangeLiquidGlassMicroBlurDp,
            onSelectDockStyle = onSelectDockStyle,
            onChangeDockScale = onChangeDockScale,
            onChangeFontScale = onChangeFontScale,
            onDismiss = { showAppearanceSheet = false },
        )
    }

    if (showRoutineRulesSheet) {
        RoutineRulesSheet(
            quietWindows = quietWindows,
            activeQuietState = activeQuietState,
            respectRingerMode = preferences.respectRingerMode,
            frozenQueueCount = frozenQueueCount,
            manualPauseEnabled = preferences.manualPauseEnabled,
            manualPauseUntilEpochMs = preferences.manualPauseUntilEpochMs,
            manualPausePolicy = preferences.resolvedManualPausePolicy(),
            soundEngine = soundEngine,
            onToggleQuietWindow = onToggleQuietWindow,
            onToggleRespectRingerMode = onToggleRespectRingerMode,
            onToggleManualPauseQuick = onToggleManualPauseQuick,
            onOpenQuietWindowsManager = {
                showRoutineRulesSheet = false
                showQuietWindowsSheet = true
            },
            onOpenManualPauseTimer = {
                showRoutineRulesSheet = false
                showManualPauseSheet = true
            },
            onDismiss = { showRoutineRulesSheet = false },
        )
    }

    if (showPerformanceSheet) {
        PerformanceModeSheet(
            currentMode = preferences.performanceMode,
            disableAnimations = preferences.disableAnimations,
            soundEngine = soundEngine,
            onSelectPerformanceMode = onSelectPerformanceMode,
            onToggleDisableAnimations = onToggleDisableAnimations,
            onDismiss = { showPerformanceSheet = false },
        )
    }

    if (showPermissionsSheet) {
        PermissionsHubSheet(
            snapshot = permissionSnapshot,
            simulateMissingPermissions = preferences.simulateMissingPermissions,
            soundEngine = soundEngine,
            onRefreshSnapshot = {
                permissionSnapshot = InhabitPermissions.snapshot(
                    context = context,
                    simulateMissing = preferences.simulateMissingPermissions,
                )
            },
            onDismiss = { showPermissionsSheet = false },
        )
    }

    if (showDeveloperLabSheet) {
        DeveloperLabSheet(
            soundEngine = soundEngine,
            canInstallPackages = canInstallPackages,
            autoUpdateNotificationsEnabled = preferences.autoUpdateNotificationsEnabled,
            skippedVersion = preferences.skippedVersion,
            lastNotifiedVersion = preferences.lastNotifiedVersion,
            frozenQueueCount = frozenQueueCount,
            activeQuietState = activeQuietState,
            simulateMissingPermissions = preferences.simulateMissingPermissions,
            respectRingerMode = preferences.respectRingerMode,
            forceBypassFreeze = preferences.forceBypassFreeze,
            actions = developerLabActions.copy(
                onPreviewRestrictedSettingsGuide = {
                    showDeveloperLabSheet = false
                    previewRestrictedGuideTarget = RestrictedPermissionTarget.OVERLAY
                },
                onHideDeveloperLab = {
                    showDeveloperLabSheet = false
                    versionTapCount = 0
                    onHideDeveloperLab()
                },
            ),
            onDismiss = { showDeveloperLabSheet = false },
        )
    }

    if (showManualPauseSheet) {
        ManualPauseSheet(
            manualPauseEnabled = preferences.manualPauseEnabled,
            manualPauseUntilEpochMs = preferences.manualPauseUntilEpochMs,
            currentPolicy = preferences.resolvedManualPausePolicy(),
            soundEngine = soundEngine,
            onApplyPause = onApplyManualPause,
            onResumeNow = onResumeManualPauseNow,
            onDismiss = { showManualPauseSheet = false },
        )
    }

    if (showQuietWindowsSheet) {
        QuietWindowsSheet(
            windows = quietWindows,
            activeQuietState = activeQuietState,
            soundEngine = soundEngine,
            onToggleWindow = onToggleQuietWindow,
            onSaveWindow = onSaveQuietWindow,
            onDeleteWindow = onDeleteQuietWindow,
            onReorderWindows = onReorderQuietWindows,
            onDismiss = { showQuietWindowsSheet = false },
        )
    }

    previewRestrictedGuideTarget?.let { target ->
        RestrictedSettingsGuideSheet(
            target = target,
            soundEngine = soundEngine,
            onDismiss = { previewRestrictedGuideTarget = null },
        )
    }
}

@Composable
private fun PermissionMiniBadge(
    label: String,
    icon: ImageVector,
    granted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalInhabitColors.current
    Surface(
        shape = G2RoundedCornerShape(14.dp),
        color = colors.nestedPill,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.Check else icon,
                contentDescription = null,
                tint = if (granted) {
                    if (colors.isDark) colors.lime else colors.emerald
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PermissionsHubSheet(
    snapshot: InhabitPermissionSnapshot,
    simulateMissingPermissions: Boolean,
    soundEngine: InhabitSoundEngine,
    onRefreshSnapshot: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalInhabitColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var lastPromptStartMs by remember { mutableStateOf(0L) }
    var restrictedGuideTarget by remember { mutableStateOf<RestrictedPermissionTarget?>(null) }
    var pendingRestrictedTarget by remember { mutableStateOf<RestrictedPermissionTarget?>(null) }
    var returnedRestrictedStillDenied by remember { mutableStateOf<RestrictedPermissionTarget?>(null) }

    DisposableEffect(lifecycleOwner, simulateMissingPermissions) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshSnapshot()
                val attempted = pendingRestrictedTarget
                if (attempted != null) {
                    val fresh = InhabitPermissions.snapshot(
                        context = context,
                        simulateMissing = simulateMissingPermissions,
                    )
                    val granted = when (attempted) {
                        RestrictedPermissionTarget.OVERLAY -> fresh.overlayGranted
                        RestrictedPermissionTarget.USAGE_ACCESS -> fresh.usageAccessGranted
                    }
                    returnedRestrictedStillDenied = if (!granted) attempted else null
                    pendingRestrictedTarget = null
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onRefreshSnapshot()
        val elapsedMs = System.currentTimeMillis() - lastPromptStartMs
        if (!granted && elapsedMs < 180L) {
            InhabitPermissions.openAppNotificationSettings(context)
        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Permissions",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Needed for timely rings, lock screen takeovers, and app shields.",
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
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            returnedRestrictedStillDenied?.let { deniedTarget ->
                Surface(
                    shape = G2RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(G2RoundedCornerShape(20.dp))
                        .clickable {
                            soundEngine.playSoftTap()
                            restrictedGuideTarget = deniedTarget
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saw \"Restricted setting\" for ${deniedTarget.label}?",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "Tap for the quick 10-second Android 13+ unlock guide",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = "Guide",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            Surface(
                shape = G2RoundedCornerShape(24.dp),
                color = colors.sheetField,
                modifier = Modifier.fillMaxWidth(),
            ) {
                PermissionsHubRows(
                    snapshot = snapshot,
                    soundEngine = soundEngine,
                    iconBgColor = colors.sheetContainer,
                    dividerColor = colors.sheetContainer,
                    onShowRestrictedGuide = { target -> restrictedGuideTarget = target },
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
                    modifier = Modifier.padding(18.dp),
                )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PerformanceModeSheet(
    currentMode: PerformanceMode,
    disableAnimations: Boolean,
    soundEngine: InhabitSoundEngine,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleDisableAnimations: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalInhabitColors.current
    val motion = LocalInhabitMotion.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Performance & Motion",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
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

            Surface(
                shape = CircleShape,
                color = colors.sheetField,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PerformanceMode.entries.forEach { mode ->
                        val selected = currentMode == mode
                        val bg by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                            animationSpec = motion.expressiveSpring(),
                            label = "perf_pill_bg",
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
                                    onSelectPerformanceMode(mode)
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = fg,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Surface(
                shape = G2RoundedCornerShape(22.dp),
                color = colors.sheetField,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reduce motion",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Turn off spring bounces and flowing waves",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    ExpressiveSwitch(
                        checked = disableAnimations,
                        onCheckedChange = { disabled ->
                            soundEngine.playToggle(disabled)
                            onToggleDisableAnimations(disabled)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassBlurSliderCard(
    microBlurEnabled: Boolean,
    microBlurDp: Float,
    soundEngine: InhabitSoundEngine,
    onChangeBlurDp: (Float) -> Unit,
) {
    val colors = LocalInhabitColors.current
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val activeBlurDp = if (microBlurEnabled) microBlurDp.coerceIn(0.5f, 6.0f) else 0f
    var lastBlurStep by remember { mutableIntStateOf((activeBlurDp * 2f).roundToInt()) }

    Surface(
        shape = G2RoundedCornerShape(22.dp),
        color = colors.card,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BlurOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = "Liquid Glass blur",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = if (activeBlurDp <= 0f) {
                        "Off"
                    } else {
                        String.format(Locale.US, "%.1f dp", activeBlurDp)
                    },
                    style = inhabitTabularMetricStyle(
                        fontFamily = fontFamily,
                        sizeSp = 12.5f,
                        fontScale = fontScale,
                        weight = FontWeight.SemiBold,
                    ),
                    color = if (activeBlurDp <= 0f) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    maxLines = 1,
                    softWrap = false,
                )
            }

            Slider(
                value = activeBlurDp,
                onValueChange = { raw ->
                    val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(0.0f, 6.0f)
                    val stepIdx = (snapped * 2f).roundToInt()
                    if (stepIdx != lastBlurStep) {
                        lastBlurStep = stepIdx
                        soundEngine.playDetentTick()
                    }
                    onChangeBlurDp(snapped)
                },
                valueRange = 0.0f..6.0f,
                steps = 11,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = colors.nestedPill,
                    activeTickColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveTickColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickTogglePill(
    label: String,
    status: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    customIcon: (@Composable (Color) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalInhabitColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            colors.card
        },
        label = "quick_toggle_bg",
    )
    val labelFg = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val statusFg = if (active) {
        if (colors.isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = G2RoundedCornerShape(20.dp),
        color = bg,
        modifier = modifier
            .tactilePressScale(interactionSource = interactionSource)
            .clip(G2RoundedCornerShape(20.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            if (customIcon != null) {
                customIcon(statusFg)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = statusFg,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                    color = labelFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = statusFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
) {
    val colors = LocalInhabitColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.nestedPill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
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
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
