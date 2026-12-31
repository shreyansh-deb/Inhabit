package com.inhabit.app

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.inhabit.app.core.alarm.AlarmNotificationHelper
import com.inhabit.app.core.alarm.InhabitAlarmService
import com.inhabit.app.core.alarm.FrozenReminderResumer
import com.inhabit.app.core.alarm.HabitAlarmScheduler
import com.inhabit.app.core.alarm.HabitLinkTriggerEngine
import com.inhabit.app.core.alarm.QuietWindowEndReceiver
import com.inhabit.app.core.alarm.QuietWindowEvaluator
import com.inhabit.app.core.alarm.ReminderFreezeWatcherService
import com.inhabit.app.core.alarm.TestTriggerConstants
import com.inhabit.app.core.backup.BackupParseResult
import com.inhabit.app.core.backup.BackupSummary
import com.inhabit.app.core.backup.InhabitBackupManager
import com.inhabit.app.core.backup.InhabitBackupPayload
import com.inhabit.app.core.easteregg.EasterEggEngine
import com.inhabit.app.core.easteregg.EasterEggPreferences
import com.inhabit.app.core.easteregg.EasterEggReaction
import com.inhabit.app.core.easteregg.EasterEggSoundCue
import com.inhabit.app.core.easteregg.PresencePosture
import com.inhabit.app.core.permissions.InhabitPermissions
import com.inhabit.app.core.shield.FocusShieldService
import com.inhabit.app.data.local.StrictnessTier
import com.inhabit.app.data.local.entity.QuietAfterWindowPolicy
import com.inhabit.app.data.local.entity.QuietWindowEntity
import com.inhabit.app.feature.lockdown.LockdownActivity
import com.inhabit.app.feature.settings.BackupRestoreSheet
import com.inhabit.app.feature.settings.DeveloperLabActions
import com.inhabit.app.feature.settings.RestoreConfirmDialog
import com.inhabit.app.core.designsystem.InhabitTheme
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.LocalInhabitGlassStyle
import com.inhabit.app.core.crash.InhabitCrashHandler
import com.inhabit.app.feature.crash.CrashRecoveryDialog
import com.inhabit.app.core.designsystem.LocalInhabitMotion
import com.inhabit.app.core.designsystem.components.InhabitGlassSurface
import com.inhabit.app.core.designsystem.components.InhabitSnackbarData
import com.inhabit.app.core.designsystem.components.InhabitTab
import com.inhabit.app.core.designsystem.components.ExpressiveSnackbarStackHost
import com.inhabit.app.core.designsystem.motion.MotionMath
import com.inhabit.app.core.designsystem.components.FloatingAdaptiveDock
import com.inhabit.app.core.designsystem.components.LocalInhabitHazeState
import com.inhabit.app.core.designsystem.components.tactilePressScale
import com.inhabit.app.core.designsystem.glass.LocalLiquidBackdropCaptureEnabled
import com.inhabit.app.core.designsystem.glass.LocalLiquidBackdropState
import com.inhabit.app.core.designsystem.glass.rememberLiquidBackdropState
import com.inhabit.app.core.rewards.EasterEggDetector
import com.inhabit.app.core.rewards.EasterEggId
import com.inhabit.app.core.rewards.StreakAndRewardsEngine
import com.inhabit.app.core.shield.ShieldBlockDecision
import com.inhabit.app.core.update.GitHubReleaseInfo
import com.inhabit.app.core.update.HighlightActionTarget
import com.inhabit.app.core.update.ReleaseHighlightsRegistry
import com.inhabit.app.core.update.UpdateUiState
import com.inhabit.app.feature.guide.FeatureGuideSheet
import com.inhabit.app.core.reports.DemoReportsFactory
import com.inhabit.app.core.reports.ReportAggregator
import com.inhabit.app.core.reports.ReportPeriod
import com.inhabit.app.feature.reports.ReportsScreen
import com.inhabit.app.feature.reports.StoryShareSheet
import com.inhabit.app.feature.update.UpdateAvailableSheet
import com.inhabit.app.feature.update.WhatsNewSheet
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.HabitIconKey
import com.inhabit.app.data.local.HabitLogEntity
import com.inhabit.app.data.local.entity.ShieldRuleType
import com.inhabit.app.data.preferences.GlassStyle
import com.inhabit.app.data.preferences.PerformanceMode
import com.inhabit.app.data.preferences.ThemeMode
import com.inhabit.app.data.preferences.UserPreferences
import com.inhabit.app.data.preferences.UserPreferencesRepository
import com.inhabit.app.di.AppContainer
import com.inhabit.app.feature.onboarding.OnboardingScreen
import com.inhabit.app.feature.rewards.RewardsSheet
import com.inhabit.app.feature.routines.AddEditHabitSheet
import com.inhabit.app.feature.routines.RoutinesScreen
import com.inhabit.app.feature.settings.SettingsModalRequest
import com.inhabit.app.feature.settings.SettingsScreen
import com.inhabit.app.feature.shields.ShieldBlockActivity
import com.inhabit.app.feature.shields.ShieldsScreen
import com.inhabit.app.feature.today.TodayCompletionController
import com.inhabit.app.feature.today.TodayScreen
import com.inhabit.app.feature.widget.HydrationGlanceWidget
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class MainActivity : ComponentActivity() {

    private var requestedTabFromIntent by mutableStateOf<InhabitTab?>(null)
    private var requestedLinkedHabitId by mutableStateOf<Long?>(null)
    private var requestedOpenUpdateSheet by mutableStateOf(false)
    private var requestedSimulatedUpdate by mutableStateOf(false)
    private var intentDispatchNonce by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        consumeNavigationIntent(intent)

        val container = (application as InhabitApplication).container
        var isPrefsReady = false
        splashScreen.setKeepOnScreenCondition { !isPrefsReady }

        setContent {
            val prefs by container.userPreferencesRepository.userPreferencesFlow
                .collectAsStateWithLifecycle(initialValue = null)
            isPrefsReady = prefs != null

            val resolvedPrefs = prefs
            val activity = LocalContext.current as? Activity
            LaunchedEffect(resolvedPrefs?.performanceMode) {
                val mode = resolvedPrefs?.performanceMode ?: return@LaunchedEffect
                activity?.applyPreferredRefreshRate(mode)
            }

            if (resolvedPrefs == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                )
            } else {
                InhabitTheme(
                    themeMode = resolvedPrefs.themeMode,
                    accentPalette = resolvedPrefs.accentPalette,
                    useDynamicColor = resolvedPrefs.useDynamicColor,
                    appFont = resolvedPrefs.appFont,
                    glassStyle = resolvedPrefs.glassStyle,
                    liquidGlassMicroBlurEnabled = resolvedPrefs.liquidGlassMicroBlurEnabled,
                    liquidGlassMicroBlurDp = resolvedPrefs.liquidGlassMicroBlurDp,
                    fontScale = resolvedPrefs.fontScale,
                    performanceMode = resolvedPrefs.performanceMode,
                    disableAnimations = resolvedPrefs.disableAnimations,
                ) {
                    InhabitRootApp(
                        preferences = resolvedPrefs,
                        container = container,
                        requestedTabFromIntent = requestedTabFromIntent,
                        requestedLinkedHabitId = requestedLinkedHabitId,
                        requestedOpenUpdateSheet = requestedOpenUpdateSheet,
                        requestedSimulatedUpdate = requestedSimulatedUpdate,
                        intentDispatchNonce = intentDispatchNonce,
                        onClearIntentRoute = {
                            requestedTabFromIntent = null
                            requestedOpenUpdateSheet = false
                            requestedSimulatedUpdate = false
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNavigationIntent(intent)
    }

    private fun consumeNavigationIntent(intent: Intent?) {
        val rawTab = intent?.getStringExtra(EXTRA_OPEN_TAB)
        val parsedTab = when (rawTab) {
            "TODAY" -> InhabitTab.TODAY
            "ROUTINES" -> InhabitTab.ROUTINES
            "SHIELDS" -> InhabitTab.SHIELDS
            "SETTINGS" -> InhabitTab.SETTINGS
            else -> null
        }
        val habitId = intent?.getLongExtra(EXTRA_LINKED_HABIT_ID, -1L)?.takeIf { it > 0L }
        val openUpdate = intent?.getBooleanExtra(EXTRA_OPEN_UPDATE_SHEET, false) == true
        val simulatedUpdate = intent?.getBooleanExtra(EXTRA_UPDATE_SIMULATED, false) == true
        if (parsedTab != null || habitId != null || openUpdate) {
            requestedTabFromIntent = parsedTab ?: InhabitTab.TODAY
            requestedLinkedHabitId = habitId
            requestedOpenUpdateSheet = openUpdate
            requestedSimulatedUpdate = simulatedUpdate
            intentDispatchNonce++
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val EXTRA_LINKED_HABIT_ID = "extra_linked_habit_id"
        const val EXTRA_OPEN_UPDATE_SHEET = "extra_open_update_sheet"
        const val EXTRA_UPDATE_SIMULATED = "extra_update_simulated"
    }
}

@Suppress("DEPRECATION")
private fun Activity.applyPreferredRefreshRate(performanceMode: PerformanceMode) {
    runCatching {
        val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            windowManager.defaultDisplay
        } ?: return

        val currentMode = activeDisplay.mode
        val targetModeId = if (performanceMode == PerformanceMode.LITE) {
            0
        } else {
            activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?.modeId ?: 0
        }

        if (window.attributes.preferredDisplayModeId != targetModeId) {
            window.attributes = window.attributes.apply {
                preferredDisplayModeId = targetModeId
            }
        }
    }
}

@Composable
private fun InhabitRootApp(
    preferences: UserPreferences,
    container: AppContainer,
    requestedTabFromIntent: InhabitTab? = null,
    requestedLinkedHabitId: Long? = null,
    requestedOpenUpdateSheet: Boolean = false,
    requestedSimulatedUpdate: Boolean = false,
    intentDispatchNonce: Int = 0,
    onClearIntentRoute: () -> Unit = {},
) {
    val colors = LocalInhabitColors.current
    val motion = LocalInhabitMotion.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val appContext = context.applicationContext
    val prefsRepo = container.userPreferencesRepository
    val inhabitRepo = container.inhabitRepository
    val alarmScheduler = container.habitAlarmScheduler
    val appsRepo = container.installedAppsRepository
    val shieldController = container.shieldServiceController
    val soundEngine = container.soundEngine
    val hapticsEngine = container.hapticsEngine
    val updateManager = container.appUpdateManager
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    var highlightedHabitId by remember { mutableStateOf<Long?>(null) }
    var pendingCrashReport by remember {
        mutableStateOf(InhabitCrashHandler.readPendingReport(appContext))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowDate = LocalDate.now()
                if (nowDate != currentDate) {
                    currentDate = nowDate
                    scope.launch {
                        alarmScheduler.rescheduleAllActiveHabits()
                        HydrationGlanceWidget.refreshAll(appContext)
                    }
                }
                scope.launch { shieldController.reconcile() }
                scope.launch {
                    prefsRepo.clearExpiredManualPauseIfNeeded()
                    val qState = QuietWindowEndReceiver.reconcileEndBoundarySchedule(appContext)
                    if (!qState.isActive &&
                        FrozenReminderResumer.isRingerNormal(appContext) &&
                        inhabitRepo.getFrozenReminderCount() > 0
                    ) {
                        FrozenReminderResumer.resumeQueuedReminders(appContext)
                    }
                }
                updateManager.recheckInstallPermissionAndAutoLaunch()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        HabitAlarmScheduler.reconcileAllAlarms(appContext)
    }

    LaunchedEffect(currentDate) {
        val now = LocalDateTime.now()
        val nextMidnight = currentDate.plusDays(1).atStartOfDay()
        val msUntilMidnight = ChronoUnit.MILLIS.between(now, nextMidnight).coerceAtLeast(1_000L)
        delay(msUntilMidnight + 250L)
        val rolledDate = LocalDate.now()
        if (rolledDate != currentDate) {
            currentDate = rolledDate
            alarmScheduler.rescheduleAllActiveHabits()
            HydrationGlanceWidget.refreshAll(appContext)
        }
    }

    val todayHabitsFlow = remember(currentDate) {
        inhabitRepo.observeTodayHabits(currentDate)
    }
    val todayHabits by todayHabitsFlow
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allHabits by inhabitRepo.observeAllHabits()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allLogs by inhabitRepo.observeAllLogs()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allHydrationEvents by inhabitRepo.observeAllHydrationEvents()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allSnoozeEvents by inhabitRepo.observeAllSnoozeEvents()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val shields by inhabitRepo.observeShields()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val frozenReminders by inhabitRepo.observeFrozenReminders()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val quietWindows by inhabitRepo.observeQuietWindows()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var quietClockEpochMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(
        quietWindows,
        preferences.manualPauseEnabled,
        preferences.manualPauseUntilEpochMs,
        preferences.manualPausePolicy,
    ) {
        while (true) {
            val nowMs = System.currentTimeMillis()
            quietClockEpochMs = nowMs
            prefsRepo.clearExpiredManualPauseIfNeeded(nowMs)
            val evaluated = QuietWindowEvaluator.evaluate(
                windows = quietWindows,
                manualPauseEnabled = preferences.manualPauseEnabled,
                manualPauseUntilEpochMs = preferences.manualPauseUntilEpochMs,
                manualPausePolicy = preferences.manualPausePolicy,
                nowEpochMs = nowMs,
            )
            val nextWakeMs = when {
                evaluated.endsAtEpochMs > nowMs ->
                    (evaluated.endsAtEpochMs - nowMs + 150L).coerceAtMost(30_000L)
                else -> 30_000L
            }
            delay(nextWakeMs)
        }
    }

    val activeQuietState = remember(
        quietWindows,
        preferences.manualPauseEnabled,
        preferences.manualPauseUntilEpochMs,
        preferences.manualPausePolicy,
        quietClockEpochMs,
    ) {
        QuietWindowEvaluator.evaluate(
            windows = quietWindows,
            manualPauseEnabled = preferences.manualPauseEnabled,
            manualPauseUntilEpochMs = preferences.manualPauseUntilEpochMs,
            manualPausePolicy = preferences.manualPausePolicy,
            nowEpochMs = quietClockEpochMs,
        )
    }
    val todayLogs by remember(currentDate) {
        container.database.inhabitDao().observeLogsForDate(currentDate.toString())
    }.collectAsStateWithLifecycle(initialValue = emptyList<HabitLogEntity>())
    val todayLogsByHabitId = remember(todayLogs) { todayLogs.associateBy { it.habitId } }

    val rewardsSummary = remember(
        allHabits,
        allLogs,
        currentDate,
        preferences.unlockedMilestones,
        preferences.unlockedEasterEggs,
        preferences.shieldKeeperEarned,
    ) {
        StreakAndRewardsEngine.computeSummary(
            habits = allHabits,
            logs = allLogs,
            today = currentDate,
            persistedMilestoneKeys = preferences.unlockedMilestones,
            persistedEasterEggKeys = preferences.unlockedEasterEggs,
            shieldKeeperEarned = preferences.shieldKeeperEarned,
        )
    }

    LaunchedEffect(rewardsSummary.unlockedMilestones) {
        val currentKeys = rewardsSummary.unlockedMilestones.map { it.name }.toSet()
        val missing = currentKeys - preferences.unlockedMilestones
        if (missing.isNotEmpty()) {
            prefsRepo.recordRewardProgress(
                milestoneIds = missing,
                dateKey = currentDate.toString(),
            )
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(InhabitTab.TODAY) }
    var snackbarStack by remember { mutableStateOf<List<InhabitSnackbarData>>(emptyList()) }
    val pushSnackbar: (InhabitSnackbarData) -> Unit = { data ->
        snackbarStack = MotionMath.capVisibleBanners(snackbarStack + data, MotionMath.MAX_VISIBLE_BANNERS)
    }
    var showHabitSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var isChildSheetOpen by remember { mutableStateOf(false) }
    var showRewardsSheet by remember { mutableStateOf(false) }
    var showReportsScreen by remember { mutableStateOf(false) }
    var reportPeriod by rememberSaveable { mutableStateOf(ReportPeriod.DAILY) }
    var reportAnchorDateKey by rememberSaveable { mutableStateOf(currentDate.toString()) }
    var showStorySheet by remember { mutableStateOf(false) }
    var storyDemoMode by remember { mutableStateOf(false) }
    var demoStoryPeriod by remember { mutableStateOf(ReportPeriod.DAILY) }
    var showUpdateSheet by remember { mutableStateOf(false) }
    var showWhatsNewSheet by remember { mutableStateOf(false) }
    var showFeatureGuideSheet by remember { mutableStateOf(false) }
    var pendingSettingsModal by remember { mutableStateOf<SettingsModalRequest?>(null) }
    var settingsModalNonce by remember { mutableIntStateOf(0) }
    var activeUpdateRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
    var awaitingManualUpdateFeedback by remember { mutableStateOf(false) }

    val updateUiState by updateManager.uiState.collectAsStateWithLifecycle()
    val pendingUpdateRelease by updateManager.pendingUpdateRelease.collectAsStateWithLifecycle()

    val easterEggEngine = remember {
        EasterEggEngine(initialDiscovered = preferences.discoveredCuriosities)
    }
    val easterEggPrefs = remember(prefsRepo) { EasterEggPreferences(prefsRepo) }
    LaunchedEffect(preferences.discoveredCuriosities) {
        easterEggEngine.syncDiscoveredFromStorage(preferences.discoveredCuriosities)
    }

    var presenceWobbleNonce by remember { mutableIntStateOf(0) }
    var presencePokeNonce by remember { mutableIntStateOf(0) }
    var presenceStubbornNonce by remember { mutableIntStateOf(0) }
    var presenceOrbitNonce by remember { mutableIntStateOf(0) }
    var presenceQuietPulseNonce by remember { mutableIntStateOf(0) }
    var presenceRippleNonce by remember { mutableIntStateOf(0) }
    var nightOwlGlow by remember { mutableStateOf(false) }
    var nightOwlTickerLine by remember { mutableStateOf<String?>(null) }
    var shakeHabitId by remember { mutableStateOf<Long?>(null) }
    var shakeNonce by remember { mutableIntStateOf(0) }
    var hydrationSurgeNonce by remember { mutableIntStateOf(0) }

    var showBackupRestoreSheet by remember { mutableStateOf(false) }
    var pendingRestorePayload by remember { mutableStateOf<InhabitBackupPayload?>(null) }
    var pendingRestoreSummary by remember { mutableStateOf<BackupSummary?>(null) }

    val presencePosture = remember(todayHabits, activeQuietState) {
        if (activeQuietState.isActive) {
            PresencePosture.RESTING
        } else {
            val scheduled = todayHabits.filter { it.habit.resolvedFrequency() != FrequencyType.INTERVAL }
            if (scheduled.isEmpty()) {
                PresencePosture.STEADY
            } else {
                val doneCount = scheduled.count { it.isCompleted }
                val ratio = doneCount.toFloat() / scheduled.size.toFloat()
                when {
                    ratio >= 1f -> PresencePosture.THRIVING
                    ratio >= 0.5f -> PresencePosture.STEADY
                    ratio > 0f -> PresencePosture.SLIPPING
                    else -> PresencePosture.WILTING
                }
            }
        }
    }

    fun handleEasterEggReaction(
        reaction: EasterEggReaction,
        onUndoHydration: (() -> Unit)? = null,
    ) {
        when (reaction.soundCue) {
            EasterEggSoundCue.INVERTED_WOOD_BLIP -> soundEngine.playInvertedWoodBlip()
            EasterEggSoundCue.HYDRATION_FLOOD_ARPEGGIO -> soundEngine.playHydrationFloodArpeggio()
            EasterEggSoundCue.PRESENCE_PING -> soundEngine.playPresencePing()
            EasterEggSoundCue.LOW_WOOD_THUD -> soundEngine.playLowWoodThud()
            EasterEggSoundCue.CLEAN_SWEEP_BLOOM -> soundEngine.playCleanSweepBloomChord()
            EasterEggSoundCue.SOFT_TAP -> soundEngine.playSoftTap()
        }
        if (reaction.shakeHabitId != null) {
            shakeHabitId = reaction.shakeHabitId
            shakeNonce++
        }
        if (reaction.wobblePresence) presenceWobbleNonce++
        if (reaction.surgeHydrationWave) hydrationSurgeNonce++
        if (reaction.presenceStubbornUpright) presenceStubbornNonce++
        if (reaction.presenceDotOrbit) presenceOrbitNonce++
        if (reaction.presenceQuietPulse) presenceQuietPulseNonce++
        if (reaction.nightOwlGlow) {
            nightOwlGlow = true
            nightOwlTickerLine = reaction.message
        }
        if (reaction.cleanSweepRipple) presenceRippleNonce++
        if (reaction.newlyDiscovered) {
            scope.launch { easterEggPrefs.recordDiscovered(reaction.id) }
        }
        pushSnackbar(
            InhabitSnackbarData(
                message = reaction.message,
                actionLabel = if (reaction.hasUndoAction && onUndoHydration != null) "Undo" else null,
                icon = when {
                    reaction.useAmbientBadge -> Icons.Rounded.AutoAwesome
                    reaction.surgeHydrationWave -> Icons.Rounded.WaterDrop
                    else -> Icons.Rounded.EmojiEvents
                },
                onAction = if (reaction.hasUndoAction) onUndoHydration else null,
                ambientBadgeLabel = if (reaction.useAmbientBadge) "Clean Sweep" else null,
            ),
        )
    }

    fun evaluateCleanSweepAfterChange(
        updatedHabitId: Long,
        updatedCount: Int,
        updatedCompleted: Boolean,
    ) {
        val dateKey = currentDate.toString()
        val projected = todayHabits.map { item ->
            if (item.habit.id == updatedHabitId) {
                item.copy(completedCount = updatedCount, isCompleted = updatedCompleted)
            } else {
                item
            }
        }
        val scheduled = projected.filter { it.habit.resolvedFrequency() != FrequencyType.INTERVAL }
        val hydration = projected.filter { it.habit.resolvedFrequency() == FrequencyType.INTERVAL }
        val totalSnoozes = allSnoozeEvents
            .filter { it.dateKey == dateKey }
            .sumOf { it.count }
        val sweep = easterEggEngine.onEvaluateCleanSweep(
            dateKey = dateKey,
            completedScheduledCount = scheduled.count { it.isCompleted },
            totalScheduledCount = scheduled.size,
            hydrationLogged = hydration.sumOf { it.completedCount },
            hydrationTarget = hydration.sumOf { it.habit.targetCount.coerceAtLeast(1) },
            totalSnoozesToday = totalSnoozes,
        )
        if (sweep != null) {
            handleEasterEggReaction(sweep)
        }
    }

    LaunchedEffect(currentDate) {
        val nightReaction = easterEggEngine.onCheckNightOwl(currentDate, LocalTime.now())
        if (nightReaction != null) {
            handleEasterEggReaction(nightReaction)
        } else {
            val minuteOfDay = LocalTime.now().hour * 60 + LocalTime.now().minute
            nightOwlGlow = minuteOfDay in 120..270
            if (!nightOwlGlow) nightOwlTickerLine = null
        }
    }

    var snoozeTrackerSeeded by remember { mutableStateOf(false) }
    val seenSnoozeCountsByHabit = remember(currentDate) { mutableMapOf<Long, Int>() }
    LaunchedEffect(allSnoozeEvents, currentDate) {
        val dateKey = currentDate.toString()
        val todayCounts = allSnoozeEvents
            .filter { it.dateKey == dateKey }
            .associate { it.habitId to it.count }
        if (!snoozeTrackerSeeded) {
            seenSnoozeCountsByHabit.putAll(todayCounts)
            snoozeTrackerSeeded = true
            return@LaunchedEffect
        }
        todayCounts.forEach { (habitId, count) ->
            val prev = seenSnoozeCountsByHabit[habitId] ?: 0
            seenSnoozeCountsByHabit[habitId] = count
            if (count > prev && count >= 3) {
                easterEggEngine.onHabitSnoozed(habitId, count)?.let { handleEasterEggReaction(it) }
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = InhabitBackupManager.exportToUri(
                context = appContext,
                uri = uri,
                database = container.database,
                currentPreferences = preferences,
            )
            result.onSuccess { summary ->
                showBackupRestoreSheet = false
                soundEngine.playHabitComplete()
                pushSnackbar(
                    InhabitSnackbarData(
                        message = "Backup saved (${summary.habitCount} habits, ${summary.logDayCount} log days)",
                        icon = Icons.Rounded.Save,
                    ),
                )
            }.onFailure { err ->
                pushSnackbar(
                    InhabitSnackbarData(
                        message = err.message ?: "Could not save backup file.",
                        icon = Icons.Rounded.Save,
                    ),
                )
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val parsed = InhabitBackupManager.readAndValidateFromUri(appContext, uri)) {
                is BackupParseResult.Success -> {
                    showBackupRestoreSheet = false
                    pendingRestorePayload = parsed.payload
                    pendingRestoreSummary = parsed.summary
                }
                is BackupParseResult.Error -> {
                    soundEngine.playUndoOrDelete()
                    pushSnackbar(
                        InhabitSnackbarData(
                            message = parsed.message,
                            icon = Icons.Rounded.Save,
                        ),
                    )
                }
            }
        }
    }

    suspend fun evaluateRewardsAfterCompletion(
        habit: HabitEntity,
        newCompletedCount: Int,
        actionCompleted: Boolean,
    ): EasterEggId? {
        val dateKey = currentDate.toString()
        val target = habit.targetCount.coerceAtLeast(1)
        val isNowDone = if (habit.resolvedFrequency() == FrequencyType.INTERVAL) {
            actionCompleted || newCompletedCount >= target
        } else {
            actionCompleted
        }
        val syntheticLog = HabitLogEntity(
            habitId = habit.id,
            dateKey = dateKey,
            completedCount = newCompletedCount,
            isCompleted = isNowDone,
        )
        val updatedLogs = allLogs.filterNot { it.habitId == habit.id && it.dateKey == dateKey } + syntheticLog
        val postSummary = StreakAndRewardsEngine.computeSummary(
            habits = allHabits,
            logs = updatedLogs,
            today = currentDate,
            persistedMilestoneKeys = preferences.unlockedMilestones,
            persistedEasterEggKeys = preferences.unlockedEasterEggs,
            shieldKeeperEarned = preferences.shieldKeeperEarned,
        )
        val updatedTodayHabits = todayHabits.map { item ->
            if (item.habit.id == habit.id) {
                item.copy(completedCount = newCompletedCount, isCompleted = isNowDone)
            } else {
                item
            }
        }
        val alreadyPoppedToday = preferences.easterEggDailyKeys.mapNotNull { entry ->
            val parts = entry.split("@")
            if (parts.size == 2 && parts[1] == dateKey) {
                runCatching { EasterEggId.valueOf(parts[0]) }.getOrNull()
            } else {
                null
            }
        }.toSet()
        val snoozedToday = "${habit.id}@$dateKey" in preferences.snoozedHabitTodayKeys
        val eggResult = if (isNowDone || habit.resolvedFrequency() == FrequencyType.INTERVAL) {
            EasterEggDetector.detectOnAction(
                completedHabit = habit,
                newCompletedCount = newCompletedCount,
                todayHabitsAfterAction = updatedTodayHabits,
                habitStreakAfterAction = postSummary.perHabitStreaks[habit.id] ?: 0,
                nowDateTime = LocalDateTime.now(),
                alreadyPoppedToday = alreadyPoppedToday,
                snoozedToday = snoozedToday,
            )
        } else {
            null
        }
        val shieldUnlockEarned = isNowDone && shields.any {
            it.isActive && it.ruleType == ShieldRuleType.HABIT_GATED && it.linkedHabitId == habit.id
        }
        prefsRepo.recordRewardProgress(
            milestoneIds = postSummary.unlockedMilestones.map { it.name }.toSet(),
            easterEggIds = eggResult?.newlyTriggeredEggs?.map { it.name }?.toSet().orEmpty(),
            dateKey = dateKey,
            markShieldKeeper = shieldUnlockEarned,
        )
        return eggResult?.primaryToastEgg
    }

    LaunchedEffect(intentDispatchNonce) {
        val targetTab = requestedTabFromIntent
        val openUpdate = requestedOpenUpdateSheet
        val simulated = requestedSimulatedUpdate
        if (targetTab == null && !openUpdate) return@LaunchedEffect

        if (targetTab != null) {
            selectedTab = targetTab
        }
        highlightedHabitId = requestedLinkedHabitId
        val linkedId = requestedLinkedHabitId
        if (linkedId != null && linkedId > 0L) {
            val matched = allHabits.firstOrNull { it.id == linkedId }
            if (matched != null) {
                pushSnackbar(InhabitSnackbarData(
                    message = "Complete ${matched.title} to unlock shielded apps",
                    icon = Icons.Rounded.Check,
                ))
            }
        }
        if (openUpdate) {
            if (simulated) {
                activeUpdateRelease = updateManager.openSimulatedUpdateSheet()
                showUpdateSheet = true
            } else {
                val existing = pendingUpdateRelease ?: when (val s = updateUiState) {
                    is UpdateUiState.Available -> s.release
                    is UpdateUiState.Downloading -> s.release
                    is UpdateUiState.PermissionRequired -> s.release
                    is UpdateUiState.ReadyToInstall -> s.release
                    else -> null
                }
                if (existing != null) {
                    activeUpdateRelease = existing
                    showUpdateSheet = true
                } else {
                    awaitingManualUpdateFeedback = true
                    updateManager.checkForUpdates(force = true)
                }
            }
        }
        onClearIntentRoute()
    }

    LaunchedEffect(preferences.onboardingCompleted) {
        if (!preferences.onboardingCompleted) {
            isChildSheetOpen = false
            showHabitSheet = false
            showRewardsSheet = false
            showUpdateSheet = false
            showWhatsNewSheet = false
            showFeatureGuideSheet = false
        } else {
            updateManager.checkForUpdates(force = false, silentLaunchCheck = true) { available ->
                activeUpdateRelease = available
            }
        }
    }

    LaunchedEffect(preferences.onboardingCompleted, preferences.lastSeenVersionCode) {
        if (
            UserPreferencesRepository.shouldShowWhatsNew(
                onboardingCompleted = preferences.onboardingCompleted,
                lastSeenVersionCode = preferences.lastSeenVersionCode,
                currentVersionCode = BuildConfig.VERSION_CODE,
            )
        ) {
            showWhatsNewSheet = true
        }
    }

    val navigateToHighlightTarget: (HighlightActionTarget) -> Unit = { target ->
        when (target) {
            HighlightActionTarget.TODAY -> selectedTab = InhabitTab.TODAY
            HighlightActionTarget.ROUTINES -> selectedTab = InhabitTab.ROUTINES
            HighlightActionTarget.ADD_HABIT -> {
                selectedTab = InhabitTab.ROUTINES
                editingHabit = null
                showHabitSheet = true
            }
            HighlightActionTarget.QUIET_WINDOWS -> {
                selectedTab = InhabitTab.SETTINGS
                pendingSettingsModal = SettingsModalRequest.QUIET_WINDOWS
                settingsModalNonce++
            }
            HighlightActionTarget.ROUTINE_RULES -> {
                selectedTab = InhabitTab.SETTINGS
                pendingSettingsModal = SettingsModalRequest.ROUTINE_RULES
                settingsModalNonce++
            }
            HighlightActionTarget.SHIELDS -> selectedTab = InhabitTab.SHIELDS
            HighlightActionTarget.APPEARANCE -> {
                selectedTab = InhabitTab.SETTINGS
                pendingSettingsModal = SettingsModalRequest.APPEARANCE
                settingsModalNonce++
            }
            HighlightActionTarget.UPDATES -> {
                selectedTab = InhabitTab.SETTINGS
                awaitingManualUpdateFeedback = true
                updateManager.checkForUpdates(force = true)
            }
        }
    }

    LaunchedEffect(updateUiState) {
        when (val state = updateUiState) {
            is UpdateUiState.Available -> {
                activeUpdateRelease = state.release
                if (awaitingManualUpdateFeedback) {
                    awaitingManualUpdateFeedback = false
                    showUpdateSheet = true
                }
            }

            is UpdateUiState.PermissionRequired -> {
                activeUpdateRelease = state.release
                if (awaitingManualUpdateFeedback) {
                    awaitingManualUpdateFeedback = false
                    showUpdateSheet = true
                }
            }

            is UpdateUiState.ReadyToInstall -> {
                activeUpdateRelease = state.release
                if (awaitingManualUpdateFeedback) {
                    awaitingManualUpdateFeedback = false
                    showUpdateSheet = true
                }
            }

            is UpdateUiState.UpToDate -> {
                if (awaitingManualUpdateFeedback) {
                    awaitingManualUpdateFeedback = false
                    pushSnackbar(InhabitSnackbarData(
                        message = "Inhabit v${BuildConfig.VERSION_NAME} is up to date",
                        icon = Icons.Rounded.Check,
                    ))
                }
            }

            is UpdateUiState.Error -> {
                if (awaitingManualUpdateFeedback && !showUpdateSheet) {
                    awaitingManualUpdateFeedback = false
                    pushSnackbar(InhabitSnackbarData(
                        message = state.message,
                        icon = Icons.Rounded.NotificationsActive,
                    ))
                }
            }

            else -> Unit
        }
    }

    val isAnySheetOpen = showHabitSheet ||
        isChildSheetOpen ||
        showRewardsSheet ||
        showStorySheet ||
        showUpdateSheet ||
        showWhatsNewSheet ||
        showFeatureGuideSheet ||
        showBackupRestoreSheet ||
        pendingRestoreSummary != null ||
        pendingCrashReport != null

    val reportAnchorDate = remember(reportAnchorDateKey, currentDate) {
        runCatching { LocalDate.parse(reportAnchorDateKey) }.getOrDefault(currentDate)
    }
    val activeReport = remember(
        reportPeriod,
        reportAnchorDate,
        currentDate,
        allHabits,
        allLogs,
        allHydrationEvents,
        allSnoozeEvents,
        rewardsSummary.momentumStreak,
    ) {
        ReportAggregator.buildReport(
            period = reportPeriod,
            anchorDate = reportAnchorDate,
            today = currentDate,
            habits = allHabits,
            logs = allLogs,
            hydrationEvents = allHydrationEvents,
            snoozeEvents = allSnoozeEvents,
            currentStreakDays = rewardsSummary.momentumStreak,
        )
    }
    val demoStoryReport = remember(demoStoryPeriod, currentDate) {
        DemoReportsFactory.buildDemoReport(
            period = demoStoryPeriod,
            anchorDate = currentDate,
        )
    }
    val canStepReportForward = remember(reportPeriod, reportAnchorDate, currentDate) {
        ReportAggregator.canStepForward(reportPeriod, reportAnchorDate, currentDate)
    }

    BackHandler(enabled = showReportsScreen && !isAnySheetOpen) {
        showReportsScreen = false
    }
    val backgroundBlurRadius by animateDpAsState(
        targetValue = if (
            isAnySheetOpen &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            preferences.performanceMode != PerformanceMode.LITE
        ) {
            14.dp
        } else {
            0.dp
        },
        animationSpec = tween(durationMillis = if (preferences.disableAnimations) 0 else 200),
        label = "sheet_backdrop_blur",
    )
    val rootBlurModifier = if (backgroundBlurRadius > 0.dp) {
        Modifier.blur(
            radius = backgroundBlurRadius,
            edgeTreatment = BlurredEdgeTreatment.Rectangle,
        )
    } else {
        Modifier
    }

    // Hoist per-tab scroll states so returning to a tab restores scroll cleanly with zero jump
    val todayListState = rememberLazyListState()
    val routinesListState = rememberLazyListState()
    val shieldsListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        AnimatedContent(
            targetState = preferences.onboardingCompleted,
            modifier = Modifier
                .fillMaxSize()
                .then(rootBlurModifier),
            transitionSpec = {
                if (!motion.themeMorphEnabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                            )
                        ) togetherWith fadeOut(tween(150, easing = LinearOutSlowInEasing))
                }
            },
            label = "onboarding_root_transition",
        ) { onboarded ->
            if (!onboarded) {
                OnboardingScreen(
                    preferences = preferences,
                    soundEngine = soundEngine,
                    hapticsEngine = hapticsEngine,
                    onSelectTheme = { mode ->
                        scope.launch { prefsRepo.setThemeMode(mode) }
                        easterEggEngine.onThemeOrGlassChanged(mode == ThemeMode.OLED)?.let { handleEasterEggReaction(it) }
                    },
                    onCycleGlassStyle = {
                        scope.launch { prefsRepo.cycleGlassStyle() }
                        easterEggEngine.onThemeOrGlassChanged(preferences.themeMode == ThemeMode.OLED)?.let { handleEasterEggReaction(it) }
                    },
                    onSkipOnboarding = {
                        selectedTab = InhabitTab.TODAY
                        scope.launch {
                            prefsRepo.completeOnboarding(
                                showHydrationSpotlight = false,
                                currentVersionCode = BuildConfig.VERSION_CODE,
                            )
                        }
                    },
                    onCompleteOnboarding = {
                        selectedTab = InhabitTab.TODAY
                        scope.launch {
                            prefsRepo.completeOnboarding(
                                showHydrationSpotlight = false,
                                currentVersionCode = BuildConfig.VERSION_CODE,
                            )
                            HydrationGlanceWidget.refreshAll(appContext)
                        }
                    },
                )
            } else {
                val hazeState = remember { HazeState() }
                val liquidBackdropState = rememberLiquidBackdropState()
                CompositionLocalProvider(
                    LocalInhabitHazeState provides hazeState,
                    LocalLiquidBackdropState provides liquidBackdropState,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                if (!motion.themeMorphEnabled) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                                    val enter = fadeIn(tween(170, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) {
                                            (it * 0.05f * direction).toInt()
                                        } +
                                        scaleIn(
                                            initialScale = 0.975f,
                                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                                        )
                                    val exit = fadeOut(tween(110, easing = LinearOutSlowInEasing)) +
                                        slideOutHorizontally(tween(140, easing = FastOutSlowInEasing)) {
                                            (-it * 0.03f * direction).toInt()
                                        }
                                    enter togetherWith exit
                                }
                            },
                            label = "tab_shared_axis",
                        ) { tab ->
                            CompositionLocalProvider(
                                LocalLiquidBackdropCaptureEnabled provides (tab == selectedTab),
                            ) {
                            when (tab) {
                                InhabitTab.TODAY -> TodayScreen(
                                    themeMode = preferences.themeMode,
                                    todayHabits = todayHabits,
                                    allHabits = allHabits,
                                    totalSavedHabitsCount = allHabits.size,
                                    hydrationUnitMl = preferences.hydrationUnitMl,
                                    currentDate = currentDate,
                                    showHydrationSpotlight = preferences.hydrationSpotlightVisible,
                                    highlightedHabitId = highlightedHabitId,
                                    onDismissHydrationSpotlight = {
                                        scope.launch { prefsRepo.setHydrationSpotlightVisible(false) }
                                    },
                                    soundEngine = soundEngine,
                                    rewardsSummary = rewardsSummary,
                                    activeQuietState = activeQuietState,
                                    heldRemindersCount = frozenReminders.size,
                                    onResumeManualPause = {
                                        scope.launch {
                                            QuietWindowEvaluator.setManualPauseState(
                                                context = appContext,
                                                enabled = false,
                                                policy = preferences.resolvedManualPausePolicy(),
                                            )
                                            pushSnackbar(InhabitSnackbarData(
                                                message = "Reminders resumed",
                                                icon = Icons.Rounded.NotificationsActive,
                                            ))
                                        }
                                    },
                                    onOpenRewards = { showRewardsSheet = true },
                                    onOpenReports = {
                                        reportAnchorDateKey = currentDate.toString()
                                        storyDemoMode = false
                                        showReportsScreen = true
                                    },
                                    presencePosture = presencePosture,
                                    presenceWobbleNonce = presenceWobbleNonce,
                                    presencePokeNonce = presencePokeNonce,
                                    presenceStubbornNonce = presenceStubbornNonce,
                                    presenceOrbitNonce = presenceOrbitNonce,
                                    presenceQuietPulseNonce = presenceQuietPulseNonce,
                                    presenceRippleNonce = presenceRippleNonce,
                                    nightOwlGlow = nightOwlGlow,
                                    nightOwlTickerLine = nightOwlTickerLine,
                                    shakeHabitId = shakeHabitId,
                                    shakeNonce = shakeNonce,
                                    hydrationSurgeNonce = hydrationSurgeNonce,
                                    onPokePresence = { posture ->
                                        presencePokeNonce++
                                        val reaction = easterEggEngine.onPresencePoked(posture)
                                        if (reaction != null) {
                                            handleEasterEggReaction(reaction)
                                        } else {
                                            soundEngine.playSoftTap()
                                        }
                                    },
                                    listState = todayListState,
                                    onCycleTheme = {
                                        val nextMode = ThemeMode.entries[(preferences.themeMode.ordinal + 1) % ThemeMode.entries.size]
                                        scope.launch { prefsRepo.cycleThemeMode() }
                                        easterEggEngine.onThemeOrGlassChanged(nextMode == ThemeMode.OLED)?.let { handleEasterEggReaction(it) }
                                    },
                                    onIncrementIntervalHabit = { habit ->
                                        scope.launch {
                                            val nowMs = System.currentTimeMillis()
                                            AlarmNotificationHelper.cancelNotification(appContext, habit.id)
                                            InhabitAlarmService.stop(appContext)
                                            val (prevCount, newCount) = inhabitRepo.incrementIntervalHabit(
                                                habit = habit,
                                                date = currentDate,
                                                eventEpochMs = nowMs,
                                            )
                                            val target = habit.targetCount.coerceAtLeast(1)
                                            val reachedGoal = newCount >= target
                                            val wasAlreadyGoal = prevCount >= target
                                            if (reachedGoal) {
                                                inhabitRepo.removeFrozenReminder(habit.id)
                                                FrozenReminderResumer.stopWatcherIfQueueEmpty(appContext)
                                            }
                                            alarmScheduler.cancelPendingSnooze(habit.id)
                                            alarmScheduler.scheduleRollingIntervalFromAnchor(
                                                habit = habit,
                                                anchorEpochMs = nowMs,
                                            )
                                            if (reachedGoal && !wasAlreadyGoal) {
                                                HabitLinkTriggerEngine.triggerLinkedChildrenOnParentComplete(
                                                    parentHabit = habit,
                                                    completionEpochMs = nowMs,
                                                    today = currentDate,
                                                    inhabitRepository = inhabitRepo,
                                                    habitAlarmScheduler = alarmScheduler,
                                                    isTestTrigger = false,
                                                )
                                            }
                                            HydrationGlanceWidget.refreshAll(appContext)
                                            if (preferences.hydrationSpotlightVisible) {
                                                prefsRepo.setHydrationSpotlightVisible(false)
                                            }
                                            val poppedEgg = evaluateRewardsAfterCompletion(
                                                habit = habit,
                                                newCompletedCount = newCount,
                                                actionCompleted = reachedGoal,
                                            )
                                            val undoHydrationAction: () -> Unit = {
                                                scope.launch {
                                                    val revertedDone = prevCount >= target
                                                    inhabitRepo.setHabitLogState(
                                                        habitId = habit.id,
                                                        completedCount = prevCount,
                                                        isCompleted = revertedDone,
                                                        date = currentDate,
                                                    )
                                                    if (reachedGoal && !revertedDone) {
                                                        HabitLinkTriggerEngine.cancelAndRestoreOnParentUndo(
                                                            parentHabit = habit,
                                                            today = currentDate,
                                                            inhabitRepository = inhabitRepo,
                                                            habitAlarmScheduler = alarmScheduler,
                                                        )
                                                    }
                                                    alarmScheduler.scheduleHabit(habit)
                                                    HydrationGlanceWidget.refreshAll(appContext)
                                                    soundEngine.playUndoOrDelete()
                                                }
                                            }
                                            val floodReaction = easterEggEngine.onHydrationLogged(
                                                todayCount = newCount,
                                                dailyTarget = target,
                                            )
                                            if (floodReaction != null) {
                                                handleEasterEggReaction(floodReaction, undoHydrationAction)
                                            } else if (poppedEgg != null) {
                                                soundEngine.playHabitComplete()
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "${poppedEgg.snackbarTitle} — ${poppedEgg.wittyMessage}",
                                                    icon = Icons.Rounded.EmojiEvents,
                                                ))
                                            } else {
                                                val unitMl = preferences.hydrationUnitMl
                                                val isWater = habit.resolvedIconKey() == HabitIconKey.WATER
                                                val msg = if (isWater) {
                                                    "Logged +$unitMl ml hydration (${newCount * unitMl} ml)"
                                                } else {
                                                    "${habit.title}: $newCount/${habit.targetCount}"
                                                }
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = msg,
                                                    actionLabel = "Undo",
                                                    icon = Icons.Rounded.WaterDrop,
                                                    onAction = undoHydrationAction,
                                                ))
                                            }
                                            evaluateCleanSweepAfterChange(
                                                updatedHabitId = habit.id,
                                                updatedCount = newCount,
                                                updatedCompleted = reachedGoal,
                                            )
                                        }
                                    },
                                    onDecrementIntervalHabit = { habit ->
                                        scope.launch {
                                            val target = habit.targetCount.coerceAtLeast(1)
                                            val (prevCount, newCount) = inhabitRepo.incrementIntervalHabit(habit, delta = -1, date = currentDate)
                                            if (prevCount != newCount) {
                                                if (prevCount >= target && newCount < target) {
                                                    HabitLinkTriggerEngine.cancelAndRestoreOnParentUndo(
                                                        parentHabit = habit,
                                                        today = currentDate,
                                                        inhabitRepository = inhabitRepo,
                                                        habitAlarmScheduler = alarmScheduler,
                                                    )
                                                }
                                                alarmScheduler.scheduleHabit(habit)
                                                HydrationGlanceWidget.refreshAll(appContext)
                                                val unitMl = preferences.hydrationUnitMl
                                                val isWater = habit.resolvedIconKey() == HabitIconKey.WATER
                                                val msg = if (isWater) {
                                                    "Removed $unitMl ml hydration (${newCount * unitMl} ml)"
                                                } else {
                                                    "${habit.title}: $newCount/${habit.targetCount}"
                                                }
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = msg,
                                                    actionLabel = "Undo",
                                                    icon = Icons.Rounded.WaterDrop,
                                                    onAction = {
                                                        scope.launch {
                                                            inhabitRepo.setHabitLogState(
                                                                habitId = habit.id,
                                                                completedCount = prevCount,
                                                                isCompleted = prevCount >= target,
                                                                date = currentDate,
                                                            )
                                                            alarmScheduler.scheduleHabit(habit)
                                                            HydrationGlanceWidget.refreshAll(appContext)
                                                            soundEngine.playHydrationDroplet()
                                                        }
                                                    },
                                                ))
                                            }
                                        }
                                    },
                                    onResetIntervalHabit = { habit ->
                                        val prevCount = todayHabits
                                            .firstOrNull { it.habit.id == habit.id }
                                            ?.completedCount ?: 0
                                        if (prevCount > 0) {
                                            scope.launch {
                                                val target = habit.targetCount.coerceAtLeast(1)
                                                inhabitRepo.setHabitLogState(
                                                    habitId = habit.id,
                                                    completedCount = 0,
                                                    isCompleted = false,
                                                    date = currentDate,
                                                    resetTelemetryOnUncomplete = true,
                                                )
                                                HabitLinkTriggerEngine.cancelAndRestoreOnParentUndo(
                                                    parentHabit = habit,
                                                    today = currentDate,
                                                    inhabitRepository = inhabitRepo,
                                                    habitAlarmScheduler = alarmScheduler,
                                                )
                                                alarmScheduler.scheduleHabit(habit)
                                                HydrationGlanceWidget.refreshAll(appContext)
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "Reset ${habit.title}",
                                                    actionLabel = "Undo",
                                                    icon = Icons.Rounded.Refresh,
                                                    onAction = {
                                                        scope.launch {
                                                            inhabitRepo.setHabitLogState(
                                                                habitId = habit.id,
                                                                completedCount = prevCount,
                                                                isCompleted = prevCount >= target,
                                                                date = currentDate,
                                                            )
                                                            alarmScheduler.scheduleHabit(habit)
                                                            HydrationGlanceWidget.refreshAll(appContext)
                                                            soundEngine.playSoftTap()
                                                        }
                                                    },
                                                ))
                                            }
                                        }
                                    },
                                    onSetHabitCompleted = { habitWithLog, targetCompleted ->
                                        scope.launch {
                                            val nowCompleted = TodayCompletionController.setHabitCompleted(
                                                habit = habitWithLog.habit,
                                                completed = targetCompleted,
                                                date = currentDate,
                                                inhabitRepository = inhabitRepo,
                                                habitAlarmScheduler = alarmScheduler,
                                                cancelNotification = { id ->
                                                    AlarmNotificationHelper.cancelNotification(appContext, id)
                                                },
                                                stopAlarmService = {
                                                    InhabitAlarmService.stop(appContext)
                                                },
                                                stopWatcherIfEmpty = {
                                                    FrozenReminderResumer.stopWatcherIfQueueEmpty(appContext)
                                                },
                                            )
                                            if (highlightedHabitId == habitWithLog.habit.id) {
                                                highlightedHabitId = null
                                            }
                                            val indecisiveReaction = easterEggEngine.onHabitToggled(habitWithLog.habit.id)
                                            if (indecisiveReaction != null) {
                                                handleEasterEggReaction(indecisiveReaction)
                                            }
                                            easterEggEngine.onCheckNightOwl(currentDate, LocalTime.now())?.let {
                                                handleEasterEggReaction(it)
                                            }
                                            if (nowCompleted) {
                                                val poppedEgg = runCatching {
                                                    evaluateRewardsAfterCompletion(
                                                        habit = habitWithLog.habit,
                                                        newCompletedCount = habitWithLog.habit.targetCount.coerceAtLeast(1),
                                                        actionCompleted = true,
                                                    )
                                                }.getOrNull()
                                                if (poppedEgg != null) {
                                                    soundEngine.playHabitComplete()
                                                    pushSnackbar(InhabitSnackbarData(
                                                        message = TodayCompletionController.completionSnackbarMessage(
                                                            habitTitle = habitWithLog.habit.title,
                                                            easterEggBanner = "${poppedEgg.snackbarTitle} — ${poppedEgg.wittyMessage}",
                                                        ),
                                                        icon = Icons.Rounded.EmojiEvents,
                                                    ))
                                                } else if (indecisiveReaction == null) {
                                                    pushSnackbar(InhabitSnackbarData(
                                                        message = TodayCompletionController.completionSnackbarMessage(
                                                            habitTitle = habitWithLog.habit.title,
                                                        ),
                                                        actionLabel = "Undo",
                                                        icon = Icons.Rounded.Check,
                                                        onAction = {
                                                            scope.launch {
                                                                TodayCompletionController.setHabitCompleted(
                                                                    habit = habitWithLog.habit,
                                                                    completed = false,
                                                                    date = currentDate,
                                                                    inhabitRepository = inhabitRepo,
                                                                    habitAlarmScheduler = alarmScheduler,
                                                                )
                                                                soundEngine.playUndoOrDelete()
                                                            }
                                                        },
                                                    ))
                                                }
                                                evaluateCleanSweepAfterChange(
                                                    updatedHabitId = habitWithLog.habit.id,
                                                    updatedCount = habitWithLog.habit.targetCount.coerceAtLeast(1),
                                                    updatedCompleted = true,
                                                )
                                            }
                                        }
                                    },
                                    onAddHabitClick = {
                                        editingHabit = null
                                        showHabitSheet = true
                                    },
                                    onSeedStarterRoutine = {
                                        scope.launch {
                                            inhabitRepo.seedStarterRoutineIfEmpty()
                                            alarmScheduler.rescheduleAllActiveHabits()
                                            HydrationGlanceWidget.refreshAll(appContext)
                                        }
                                    },
                                    onShowSnackbar = { snackbar -> pushSnackbar(snackbar) },
                                )

                                InhabitTab.ROUTINES -> RoutinesScreen(
                                    habits = allHabits,
                                    soundEngine = soundEngine,
                                    listState = routinesListState,
                                    onAddHabit = {
                                        editingHabit = null
                                        showHabitSheet = true
                                    },
                                    onEditHabit = { habit ->
                                        editingHabit = habit
                                        showHabitSheet = true
                                    },
                                    onToggleHabitActive = { habit, active ->
                                        scope.launch {
                                            if (active) {
                                                inhabitRepo.setHabitActive(habit.id, true)
                                                alarmScheduler.scheduleHabit(habit.copy(isActive = true))
                                            } else {
                                                HabitLinkTriggerEngine.onParentRemovedOrDisabled(
                                                    parentHabitId = habit.id,
                                                    inhabitRepository = inhabitRepo,
                                                    habitAlarmScheduler = alarmScheduler,
                                                )
                                                inhabitRepo.setHabitActive(habit.id, false)
                                                alarmScheduler.cancelHabit(habit.id)
                                                AlarmNotificationHelper.cancelNotification(appContext, habit.id)
                                            }
                                            HydrationGlanceWidget.refreshAll(appContext)
                                        }
                                    },
                                    onDeleteHabit = { habit ->
                                        scope.launch {
                                            HabitLinkTriggerEngine.onParentRemovedOrDisabled(
                                                parentHabitId = habit.id,
                                                inhabitRepository = inhabitRepo,
                                                habitAlarmScheduler = alarmScheduler,
                                            )
                                            inhabitRepo.deleteHabit(habit.id)
                                            alarmScheduler.cancelHabit(habit.id)
                                            AlarmNotificationHelper.cancelNotification(appContext, habit.id)
                                            pushSnackbar(InhabitSnackbarData(
                                                message = "Removed ${habit.title}",
                                                actionLabel = "Undo",
                                                icon = Icons.Rounded.DeleteOutline,
                                                onAction = {
                                                    scope.launch {
                                                        val restoredId = inhabitRepo.saveHabit(habit.copy(id = 0L, nextScheduledEpochMs = 0L))
                                                        alarmScheduler.scheduleHabit(habit.copy(id = restoredId, nextScheduledEpochMs = 0L))
                                                        soundEngine.playSoftTap()
                                                    }
                                                },
                                            ))
                                        }
                                    },
                                    onReorderHabits = { orderedIds ->
                                        scope.launch {
                                            inhabitRepo.persistHabitOrder(orderedIds)
                                        }
                                    },
                                    onSeedStarterRoutine = {
                                        scope.launch {
                                            inhabitRepo.seedStarterRoutineIfEmpty()
                                            alarmScheduler.rescheduleAllActiveHabits()
                                            HydrationGlanceWidget.refreshAll(appContext)
                                        }
                                    },
                                    onShowSnackbar = { snackbar -> pushSnackbar(snackbar) },
                                )

                                InhabitTab.SHIELDS -> ShieldsScreen(
                                    rules = shields,
                                    habits = allHabits,
                                    todayLogsByHabitId = todayLogsByHabitId,
                                    installedAppsRepository = appsRepo,
                                    soundEngine = soundEngine,
                                    shieldsIntroDismissed = preferences.shieldsIntroDismissed,
                                    onSetShieldsIntroDismissed = { dismissed ->
                                        scope.launch { prefsRepo.setShieldsIntroDismissed(dismissed) }
                                    },
                                    listState = shieldsListState,
                                    onSheetVisibilityChanged = { isChildSheetOpen = it },
                                    onToggleRule = { rule, active ->
                                        scope.launch {
                                            inhabitRepo.setShieldActive(rule.id, active)
                                            shieldController.reconcile()
                                        }
                                    },
                                    onSaveRule = { rule ->
                                        scope.launch {
                                            inhabitRepo.saveShield(rule)
                                            shieldController.reconcile()
                                            pushSnackbar(InhabitSnackbarData(
                                                message = "Saved ${rule.title}",
                                                icon = Icons.Rounded.Check,
                                            ))
                                        }
                                    },
                                    onDeleteRule = { rule ->
                                        scope.launch {
                                            inhabitRepo.deleteShield(rule.id)
                                            shieldController.reconcile()
                                            pushSnackbar(InhabitSnackbarData(
                                                message = "Removed ${rule.title}",
                                                actionLabel = "Undo",
                                                icon = Icons.Rounded.DeleteOutline,
                                                onAction = {
                                                    scope.launch {
                                                        inhabitRepo.saveShield(rule.copy(id = 0L))
                                                        shieldController.reconcile()
                                                        soundEngine.playSoftTap()
                                                    }
                                                },
                                            ))
                                        }
                                    },
                                    onSeedStarterShields = {
                                        scope.launch {
                                            inhabitRepo.seedStarterShieldsIfEmpty()
                                            shieldController.reconcile()
                                        }
                                    },
                                    onReconcileService = {
                                        scope.launch { shieldController.reconcile() }
                                    },
                                    onPreviewRule = { rule ->
                                        val firstPkg = rule.blockedPackages().firstOrNull().orEmpty()
                                        val appLabel = if (firstPkg.isNotBlank()) {
                                            appsRepo.getAppLabel(firstPkg)
                                        } else {
                                            "Sample App"
                                        }
                                        val linkedTitle = rule.linkedHabitId
                                            ?.let { id -> allHabits.firstOrNull { it.id == id }?.title }
                                        val reason = when (rule.ruleType) {
                                            ShieldRuleType.SCHEDULED ->
                                                "${rule.title} active until ${HabitEntity.formatMinutes(rule.endTimeMinutes)}"
                                            ShieldRuleType.DAILY_LIMIT ->
                                                "${rule.dailyLimitMinutes}m daily limit reached"
                                            ShieldRuleType.HABIT_GATED ->
                                                "Complete ${linkedTitle ?: "Linked Habit"} to unlock"
                                        }
                                        val decision = ShieldBlockDecision(
                                            ruleId = rule.id,
                                            ruleTitle = rule.title,
                                            ruleType = rule.ruleType,
                                            blockedPackage = firstPkg,
                                            reasonSubtitle = reason,
                                            linkedHabitId = rule.linkedHabitId,
                                            linkedHabitTitle = linkedTitle,
                                            gracePassesRemainingToday = rule.remainingGracePassesToday(currentDate.toString()),
                                        )
                                        context.startActivity(
                                            ShieldBlockActivity.createIntent(
                                                context = context,
                                                decision = decision,
                                                appLabel = appLabel,
                                                isPreview = true,
                                            ),
                                        )
                                    },
                                    onShowSnackbar = { snackbar -> pushSnackbar(snackbar) },
                                )

                                InhabitTab.SETTINGS -> SettingsScreen(
                                    preferences = preferences,
                                    soundEngine = soundEngine,
                                    hapticsEngine = hapticsEngine,
                                    rewardsSummary = rewardsSummary,
                                    updateUiState = updateUiState,
                                    pendingUpdateRelease = pendingUpdateRelease,
                                    canInstallPackages = updateManager.canRequestPackageInstalls(),
                                    pendingModalRequest = pendingSettingsModal,
                                    modalRequestNonce = settingsModalNonce,
                                    onConsumeModalRequest = { pendingSettingsModal = null },
                                    onOpenRewards = { showRewardsSheet = true },
                                    onOpenReports = {
                                        reportAnchorDateKey = currentDate.toString()
                                        storyDemoMode = false
                                        showReportsScreen = true
                                    },
                                    onOpenWhatsNew = { showWhatsNewSheet = true },
                                    onOpenFeatureGuide = { showFeatureGuideSheet = true },
                                    onOpenBackupRestore = { showBackupRestoreSheet = true },
                                    onUnlockDeveloperLab = {
                                        scope.launch { prefsRepo.setDeveloperLabUnlocked(true) }
                                    },
                                    onHideDeveloperLab = {
                                        scope.launch {
                                            prefsRepo.setDeveloperLabUnlocked(false)
                                            pushSnackbar(InhabitSnackbarData(
                                                message = "Developer Lab hidden",
                                                icon = Icons.Rounded.Lock,
                                            ))
                                        }
                                    },
                                    listState = settingsListState,
                                    onSheetVisibilityChanged = { isChildSheetOpen = it },
                                    onCycleTheme = {
                                        val nextMode = ThemeMode.entries[(preferences.themeMode.ordinal + 1) % ThemeMode.entries.size]
                                        scope.launch { prefsRepo.cycleThemeMode() }
                                        easterEggEngine.onThemeOrGlassChanged(nextMode == ThemeMode.OLED)?.let { handleEasterEggReaction(it) }
                                    },
                                    onSelectThemeMode = { mode ->
                                        scope.launch { prefsRepo.setThemeMode(mode) }
                                        easterEggEngine.onThemeOrGlassChanged(mode == ThemeMode.OLED)?.let { handleEasterEggReaction(it) }
                                    },
                                    onSelectAccentPalette = { palette ->
                                        scope.launch { prefsRepo.setAccentPalette(palette) }
                                    },
                                    onToggleDynamicColor = { enabled ->
                                        scope.launch { prefsRepo.setUseDynamicColor(enabled) }
                                    },
                                    onSelectAppFont = { font ->
                                        scope.launch { prefsRepo.setAppFont(font) }
                                    },
                                    onSelectGlassStyle = { style ->
                                        scope.launch { prefsRepo.setGlassStyle(style) }
                                        easterEggEngine.onThemeOrGlassChanged(preferences.themeMode == ThemeMode.OLED)?.let { handleEasterEggReaction(it) }
                                    },
                                    onChangeLiquidGlassMicroBlurDp = { blurDp ->
                                        scope.launch { prefsRepo.setLiquidGlassMicroBlurDp(blurDp) }
                                    },
                                    onCycleGlassStyle = {
                                        scope.launch { prefsRepo.cycleGlassStyle() }
                                        easterEggEngine.onThemeOrGlassChanged(preferences.themeMode == ThemeMode.OLED)?.let { handleEasterEggReaction(it) }
                                    },
                                    onSelectDockStyle = { style ->
                                        scope.launch { prefsRepo.setDockStyle(style) }
                                    },
                                    onChangeDockScale = { scale ->
                                        scope.launch { prefsRepo.setDockScale(scale) }
                                    },
                                    onChangeFontScale = { scale ->
                                        scope.launch { prefsRepo.setFontScale(scale) }
                                    },
                                    onToggleSound = { enabled ->
                                        scope.launch { prefsRepo.setSoundEnabled(enabled) }
                                    },
                                    onChangeSoundVolume = { vol ->
                                        soundEngine.soundVolume = vol
                                        scope.launch { prefsRepo.setSoundVolume(vol) }
                                    },
                                    onSelectSoundProfile = { profile ->
                                        scope.launch { prefsRepo.setSoundProfile(profile) }
                                    },
                                    onToggleHaptics = { enabled ->
                                        scope.launch { prefsRepo.setHapticsEnabled(enabled) }
                                    },
                                    onToggleRespectRingerMode = { enabled ->
                                        scope.launch {
                                            prefsRepo.setRespectRingerMode(enabled)
                                            if (!enabled && inhabitRepo.getFrozenReminderCount() > 0) {
                                                FrozenReminderResumer.resumeQueuedReminders(appContext, bypassRingerCheck = true)
                                            }
                                        }
                                    },
                                    frozenQueueCount = frozenReminders.size,
                                    quietWindows = quietWindows,
                                    activeQuietState = activeQuietState,
                                    onToggleManualPauseQuick = {
                                        scope.launch {
                                            val nextEnabled = !preferences.manualPauseEnabled
                                            val policy = preferences.resolvedManualPausePolicy()
                                            QuietWindowEvaluator.setManualPauseState(
                                                context = appContext,
                                                enabled = nextEnabled,
                                                untilEpochMs = 0L,
                                                policy = policy,
                                            )
                                            pushSnackbar(InhabitSnackbarData(
                                                message = if (nextEnabled) {
                                                    "Reminders paused (${policy.label})"
                                                } else {
                                                    "Reminders resumed"
                                                },
                                                icon = Icons.Rounded.NotificationsActive,
                                            ))
                                        }
                                    },
                                    onApplyManualPause = { untilMs, policy ->
                                        scope.launch {
                                            QuietWindowEvaluator.setManualPauseState(
                                                context = appContext,
                                                enabled = true,
                                                untilEpochMs = untilMs,
                                                policy = policy,
                                            )
                                            val untilDesc = if (untilMs > 0L) {
                                                "until ${QuietWindowEvaluator.formatEpochTime(untilMs)}"
                                            } else {
                                                "until turned off"
                                            }
                                            pushSnackbar(InhabitSnackbarData(
                                                message = "Paused $untilDesc (${policy.label})",
                                                icon = Icons.Rounded.NotificationsActive,
                                            ))
                                        }
                                    },
                                    onResumeManualPauseNow = {
                                        scope.launch {
                                            QuietWindowEvaluator.setManualPauseState(
                                                context = appContext,
                                                enabled = false,
                                                policy = preferences.resolvedManualPausePolicy(),
                                            )
                                            pushSnackbar(InhabitSnackbarData(
                                                message = "Reminders resumed",
                                                icon = Icons.Rounded.NotificationsActive,
                                            ))
                                        }
                                    },
                                    onToggleQuietWindow = { windowId, enabled ->
                                        scope.launch {
                                            inhabitRepo.setQuietWindowEnabled(windowId, enabled)
                                            val nextState = QuietWindowEndReceiver.reconcileEndBoundarySchedule(appContext)
                                            if (!enabled && !nextState.isActive && inhabitRepo.getFrozenReminderCount() > 0) {
                                                FrozenReminderResumer.resumeQueuedReminders(appContext)
                                            }
                                        }
                                    },
                                    onSaveQuietWindow = { window ->
                                        scope.launch {
                                            inhabitRepo.saveQuietWindow(window)
                                            QuietWindowEndReceiver.reconcileEndBoundarySchedule(appContext)
                                            pushSnackbar(InhabitSnackbarData(
                                                message = "Saved ${window.name} schedule",
                                                icon = Icons.Rounded.Check,
                                            ))
                                        }
                                    },
                                    onDeleteQuietWindow = { windowId ->
                                        scope.launch {
                                            inhabitRepo.deleteQuietWindow(windowId)
                                            val nextState = QuietWindowEndReceiver.reconcileEndBoundarySchedule(appContext)
                                            if (!nextState.isActive && inhabitRepo.getFrozenReminderCount() > 0) {
                                                FrozenReminderResumer.resumeQueuedReminders(appContext)
                                            }
                                            pushSnackbar(InhabitSnackbarData(
                                                message = "Removed schedule",
                                                icon = Icons.Rounded.DeleteOutline,
                                            ))
                                        }
                                    },
                                    onReorderQuietWindows = { orderedIds ->
                                        scope.launch {
                                            inhabitRepo.persistQuietWindowOrder(orderedIds)
                                        }
                                    },
                                    onSelectPerformanceMode = { mode ->
                                        scope.launch { prefsRepo.setPerformanceMode(mode) }
                                    },
                                    onToggleDisableAnimations = { disabled ->
                                        scope.launch { prefsRepo.setDisableAnimations(disabled) }
                                    },
                                    onToggleAutoUpdateNotifications = { enabled ->
                                        scope.launch { prefsRepo.setAutoUpdateNotificationsEnabled(enabled) }
                                    },
                                    onCheckUpdatesNow = {
                                        awaitingManualUpdateFeedback = true
                                        updateManager.checkForUpdates(force = true)
                                    },
                                    onOpenUpdateSheet = {
                                        val release = pendingUpdateRelease ?: when (val s = updateUiState) {
                                            is UpdateUiState.Available -> s.release
                                            is UpdateUiState.Downloading -> s.release
                                            is UpdateUiState.PermissionRequired -> s.release
                                            is UpdateUiState.ReadyToInstall -> s.release
                                            else -> null
                                        }
                                        if (release != null) {
                                            activeUpdateRelease = release
                                            showUpdateSheet = true
                                        }
                                    },
                                    onSimulateUpdateSheet = {
                                        activeUpdateRelease = updateManager.openSimulatedUpdateSheet()
                                        showUpdateSheet = true
                                    },
                                    onTriggerUpdateNotification = {
                                        val posted = updateManager.triggerTestUpdateNotification()
                                        pushSnackbar(InhabitSnackbarData(
                                            message = if (posted) {
                                                "Update notification posted — tap it to open the update sheet"
                                            } else {
                                                "Allow Notifications to test update alerts"
                                            },
                                            icon = Icons.Rounded.NotificationsActive,
                                        ))
                                    },
                                    developerLabActions = DeveloperLabActions(
                                        onTriggerLockdownNow = {
                                            scope.launch {
                                                val habit = TestTriggerConstants.syntheticHabit(StrictnessTier.LOCKDOWN)
                                                val shouldFreeze = preferences.respectRingerMode &&
                                                    FrozenReminderResumer.isDeviceSilenced(appContext) &&
                                                    !preferences.forceBypassFreeze
                                                if (shouldFreeze) {
                                                    val count = ReminderFreezeWatcherService.enqueueAndWatch(
                                                        context = appContext,
                                                        habit = habit,
                                                        strictness = StrictnessTier.LOCKDOWN,
                                                        isTestTrigger = true,
                                                    )
                                                    pushSnackbar(InhabitSnackbarData(
                                                        message = "Lockdown frozen while muted ($count queued) — switch to Ringing or enable Force Bypass Freeze",
                                                        icon = Icons.Rounded.Lock,
                                                    ))
                                                } else {
                                                    val started = runCatching {
                                                        ContextCompat.startForegroundService(
                                                            appContext,
                                                            InhabitAlarmService.startIntent(
                                                                context = appContext,
                                                                habit = habit,
                                                                isLockdown = true,
                                                                isTestTrigger = true,
                                                            ),
                                                        )
                                                    }.isSuccess
                                                    if (!started || !InhabitPermissions.hasOverlayPermission(appContext)) {
                                                        runCatching {
                                                            context.startActivity(
                                                                LockdownActivity.createIntent(
                                                                    context = context,
                                                                    habitId = TestTriggerConstants.TEST_HABIT_ID,
                                                                    isTestTrigger = true,
                                                                    title = habit.title,
                                                                    subtitle = habit.subtitle,
                                                                    colorTone = habit.colorTone,
                                                                    strictness = StrictnessTier.LOCKDOWN.name,
                                                                    frequencyType = habit.frequencyType,
                                                                ),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        onTriggerLockdownDelayed = {
                                            scope.launch {
                                                val habit = TestTriggerConstants.syntheticHabit(StrictnessTier.LOCKDOWN)
                                                alarmScheduler.scheduleTestTrigger(
                                                    habitId = TestTriggerConstants.TEST_HABIT_ID,
                                                    delaySeconds = 3,
                                                    overrideStrictness = StrictnessTier.LOCKDOWN,
                                                    fallbackHabit = habit,
                                                )
                                                val willFreeze = preferences.respectRingerMode &&
                                                    FrozenReminderResumer.isDeviceSilenced(appContext) &&
                                                    !preferences.forceBypassFreeze
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = if (willFreeze) {
                                                        "Lockdown fires in 3s and will freeze (phone muted)"
                                                    } else {
                                                        "Lockdown triggers in 3s — try switching apps"
                                                    },
                                                    icon = Icons.Rounded.Timer,
                                                ))
                                            }
                                        },
                                        onTriggerAlarmNow = {
                                            scope.launch {
                                                val habit = TestTriggerConstants.syntheticHabit(StrictnessTier.ALARM)
                                                val shouldFreeze = preferences.respectRingerMode &&
                                                    FrozenReminderResumer.isDeviceSilenced(appContext) &&
                                                    !preferences.forceBypassFreeze
                                                if (shouldFreeze) {
                                                    val count = ReminderFreezeWatcherService.enqueueAndWatch(
                                                        context = appContext,
                                                        habit = habit,
                                                        strictness = StrictnessTier.ALARM,
                                                        isTestTrigger = true,
                                                    )
                                                    pushSnackbar(InhabitSnackbarData(
                                                        message = "Alarm frozen while muted ($count queued) — switch to Ringing to auto-resume",
                                                        icon = Icons.Rounded.Alarm,
                                                    ))
                                                } else {
                                                    val started = runCatching {
                                                        ContextCompat.startForegroundService(
                                                            appContext,
                                                            InhabitAlarmService.startIntent(
                                                                context = appContext,
                                                                habit = habit,
                                                                isLockdown = false,
                                                                isTestTrigger = true,
                                                            ),
                                                        )
                                                    }.isSuccess
                                                    pushSnackbar(InhabitSnackbarData(
                                                        message = if (started) {
                                                            "Alarm started — use notification Done or Snooze"
                                                        } else {
                                                            "Grant Notifications & Alarm access to run Alarm test"
                                                        },
                                                        icon = Icons.Rounded.Alarm,
                                                    ))
                                                }
                                            }
                                        },
                                        onTriggerAlarmDelayed = {
                                            scope.launch {
                                                val habit = TestTriggerConstants.syntheticHabit(StrictnessTier.ALARM)
                                                alarmScheduler.scheduleTestTrigger(
                                                    habitId = TestTriggerConstants.TEST_HABIT_ID,
                                                    delaySeconds = 3,
                                                    overrideStrictness = StrictnessTier.ALARM,
                                                    fallbackHabit = habit,
                                                )
                                                val willFreeze = preferences.respectRingerMode &&
                                                    FrozenReminderResumer.isDeviceSilenced(appContext) &&
                                                    !preferences.forceBypassFreeze
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = if (willFreeze) {
                                                        "Alarm fires in 3s and will freeze (phone muted)"
                                                    } else {
                                                        "Alarm scheduled to fire in 3s"
                                                    },
                                                    icon = Icons.Rounded.Timer,
                                                ))
                                            }
                                        },
                                        onTriggerGentleNow = {
                                            scope.launch {
                                                val habit = TestTriggerConstants.syntheticHabit(StrictnessTier.GENTLE)
                                                val shouldFreeze = preferences.respectRingerMode &&
                                                    FrozenReminderResumer.isDeviceSilenced(appContext) &&
                                                    !preferences.forceBypassFreeze
                                                if (shouldFreeze) {
                                                    val count = ReminderFreezeWatcherService.enqueueAndWatch(
                                                        context = appContext,
                                                        habit = habit,
                                                        strictness = StrictnessTier.GENTLE,
                                                        isTestTrigger = true,
                                                    )
                                                    pushSnackbar(InhabitSnackbarData(
                                                        message = "Gentle reminder frozen while muted ($count queued) — switch to Ringing",
                                                        icon = Icons.Rounded.NotificationsNone,
                                                    ))
                                                } else if (!InhabitPermissions.hasNotificationPermission(appContext)) {
                                                    pushSnackbar(InhabitSnackbarData(
                                                        message = "Grant Notifications permission to post alerts",
                                                        icon = Icons.Rounded.NotificationsNone,
                                                    ))
                                                } else {
                                                    AlarmNotificationHelper.showGentleNotification(
                                                        context = appContext,
                                                        habit = habit,
                                                        isTestTrigger = true,
                                                    )
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "Gentle notification posted for ${habit.title}",
                                                    icon = Icons.Rounded.NotificationsNone,
                                                ))
                                                }
                                            }
                                        },
                                        onTestLinkedChain = {
                                            scope.launch {
                                                HabitLinkTriggerEngine.scheduleLinkedChainTest(
                                                    habitAlarmScheduler = alarmScheduler,
                                                    delaySeconds = 5,
                                                )
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "Parent completed (sandbox) — linked test fires in 5s",
                                                    icon = Icons.Rounded.Link,
                                                ))
                                            }
                                        },
                                        onPreviewShieldBlock = { ruleType ->
                                            val matchingRule = shields.firstOrNull { it.ruleType == ruleType }
                                            val firstPkg = matchingRule?.blockedPackages()?.firstOrNull().orEmpty()
                                            val appLabel = if (firstPkg.isNotBlank()) {
                                                appsRepo.getAppLabel(firstPkg)
                                            } else {
                                                "Social App"
                                            }
                                            val linkedHabit = matchingRule?.linkedHabitId
                                                ?.let { id -> allHabits.firstOrNull { it.id == id } }
                                                ?: allHabits.firstOrNull()
                                            val title = matchingRule?.title ?: when (ruleType) {
                                                ShieldRuleType.SCHEDULED -> "Quiet Hours"
                                                ShieldRuleType.HABIT_GATED -> "Earn Unlock"
                                                ShieldRuleType.DAILY_LIMIT -> "Daily Cap"
                                            }
                                            val reason = when (ruleType) {
                                                ShieldRuleType.SCHEDULED ->
                                                    "$title active until ${HabitEntity.formatMinutes(matchingRule?.endTimeMinutes ?: (7 * 60))}"
                                                ShieldRuleType.HABIT_GATED ->
                                                    "Complete ${linkedHabit?.title ?: "your routine"} to unlock"
                                                ShieldRuleType.DAILY_LIMIT ->
                                                    "${matchingRule?.dailyLimitMinutes ?: 30}m daily limit reached"
                                            }
                                            val decision = ShieldBlockDecision(
                                                ruleId = matchingRule?.id ?: -1L,
                                                ruleTitle = title,
                                                ruleType = ruleType,
                                                blockedPackage = firstPkg,
                                                reasonSubtitle = reason,
                                                linkedHabitId = linkedHabit?.id,
                                                linkedHabitTitle = linkedHabit?.title,
                                                gracePassesRemainingToday = 2,
                                            )
                                            context.startActivity(
                                                ShieldBlockActivity.createIntent(
                                                    context = context,
                                                    decision = decision,
                                                    appLabel = appLabel,
                                                    isPreview = true,
                                                ),
                                            )
                                        },
                                        onResetGracePasses = {
                                            scope.launch {
                                                inhabitRepo.resetAllGracePasses()
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "All Shield Grace Passes reset for today",
                                                    icon = Icons.Rounded.RestartAlt,
                                                ))
                                            }
                                        },
                                        onRestartShieldMonitor = {
                                            scope.launch {
                                                FocusShieldService.stop(appContext)
                                                delay(150L)
                                                shieldController.reconcile()
                                                val hasUsage = InhabitPermissions.hasUsageAccessPermission(appContext)
                                                val activeCount = shields.count { it.isActive }
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = when {
                                                        !hasUsage -> "Grant Usage Access before starting Shield Monitor"
                                                        activeCount == 0 -> "Enable at least 1 Shield rule for active monitoring"
                                                        else -> "Focus Shield Monitor restarted ($activeCount active rules)"
                                                    },
                                                    icon = Icons.Rounded.Shield,
                                                ))
                                            }
                                        },
                                        onQueueFrozenReminder = {
                                            scope.launch {
                                                val habit = TestTriggerConstants.syntheticHabit(StrictnessTier.GENTLE)
                                                val count = ReminderFreezeWatcherService.enqueueAndWatch(
                                                    context = appContext,
                                                    habit = habit,
                                                    strictness = StrictnessTier.GENTLE,
                                                    isTestTrigger = true,
                                                )
                                                val silenced = FrozenReminderResumer.isDeviceSilenced(appContext)
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = if (silenced) {
                                                        "Queued ($count) while muted — switch to Ringing to auto-resume"
                                                    } else {
                                                        "Queued ($count) — flip Silent/Vibrate then Ringing, or tap Force Resume"
                                                    },
                                                    icon = Icons.Rounded.NotificationsActive,
                                                ))
                                            }
                                        },
                                        onForceResumeFrozenQueue = {
                                            scope.launch {
                                                val resumedCount = ReminderFreezeWatcherService.forceResumeNow(appContext)
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = if (resumedCount > 0) {
                                                        "Resumed $resumedCount frozen reminder(s)"
                                                    } else {
                                                        "Frozen queue is already empty"
                                                    },
                                                    icon = Icons.Rounded.NotificationsActive,
                                                ))
                                            }
                                        },
                                        onTestDropWindow = {
                                            scope.launch {
                                                if (preferences.forceBypassFreeze) {
                                                    prefsRepo.setForceBypassFreeze(false)
                                                }
                                                inhabitRepo.deleteTestQuietWindows()
                                                val zdt = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(ZoneId.systemDefault())
                                                val durationMin = if (zdt.second >= 45) 2 else 1
                                                val startMin = zdt.hour * 60 + zdt.minute
                                                val endEpochMs = zdt.withSecond(0).withNano(0).plusMinutes(durationMin.toLong()).toInstant().toEpochMilli()
                                                inhabitRepo.saveQuietWindow(
                                                    QuietWindowEntity(
                                                        name = "${QuietWindowEntity.TEST_WINDOW_PREFIX}Drop Window",
                                                        iconKey = QuietWindowEntity.ICON_NOTIFICATIONS_PAUSED,
                                                        startMinuteOfDay = startMin,
                                                        endMinuteOfDay = (startMin + durationMin) % (24 * 60),
                                                        daysOfWeekMask = 127,
                                                        afterWindowPolicy = QuietAfterWindowPolicy.DROP.name,
                                                        isEnabled = true,
                                                    ),
                                                )
                                                QuietWindowEndReceiver.scheduleEndBoundary(appContext, endEpochMs)
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "Drop window active until ${QuietWindowEvaluator.formatEpochTime(endEpochMs)} — fire Lockdown (3s) to test",
                                                    icon = Icons.Rounded.Timer,
                                                ))
                                            }
                                        },
                                        onTestHoldWindow = {
                                            scope.launch {
                                                if (preferences.forceBypassFreeze) {
                                                    prefsRepo.setForceBypassFreeze(false)
                                                }
                                                inhabitRepo.deleteTestQuietWindows()
                                                val zdt = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(ZoneId.systemDefault())
                                                val durationMin = if (zdt.second >= 45) 2 else 1
                                                val startMin = zdt.hour * 60 + zdt.minute
                                                val endEpochMs = zdt.withSecond(0).withNano(0).plusMinutes(durationMin.toLong()).toInstant().toEpochMilli()
                                                inhabitRepo.saveQuietWindow(
                                                    QuietWindowEntity(
                                                        name = "${QuietWindowEntity.TEST_WINDOW_PREFIX}Hold Window",
                                                        iconKey = QuietWindowEntity.ICON_SCHOOL,
                                                        startMinuteOfDay = startMin,
                                                        endMinuteOfDay = (startMin + durationMin) % (24 * 60),
                                                        daysOfWeekMask = 127,
                                                        afterWindowPolicy = QuietAfterWindowPolicy.HOLD_AND_RESUME.name,
                                                        isEnabled = true,
                                                    ),
                                                )
                                                QuietWindowEndReceiver.scheduleEndBoundary(appContext, endEpochMs)
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "Hold window active until ${QuietWindowEvaluator.formatEpochTime(endEpochMs)} — held tests auto-resume then",
                                                    icon = Icons.Rounded.Timer,
                                                ))
                                            }
                                        },
                                        onClearTestWindows = {
                                            scope.launch {
                                                inhabitRepo.deleteTestQuietWindows()
                                                val nextState = QuietWindowEndReceiver.reconcileEndBoundarySchedule(appContext)
                                                if (!nextState.isActive && inhabitRepo.getFrozenReminderCount() > 0) {
                                                    FrozenReminderResumer.resumeQueuedReminders(appContext)
                                                }
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "Sandbox test windows cleared",
                                                    icon = Icons.Rounded.DeleteOutline,
                                                ))
                                            }
                                        },
                                        onPopRandomEasterEgg = {
                                            scope.launch {
                                                val alreadyUnlocked = preferences.unlockedEasterEggs
                                                    .mapNotNull { runCatching { EasterEggId.valueOf(it) }.getOrNull() }
                                                    .toSet()
                                                val pool = EasterEggId.entries.filter { it !in alreadyUnlocked }
                                                    .ifEmpty { EasterEggId.entries }
                                                val egg = pool.random()
                                                prefsRepo.recordRewardProgress(
                                                    milestoneIds = emptySet(),
                                                    easterEggIds = setOf(egg.name),
                                                    dateKey = currentDate.toString(),
                                                    markShieldKeeper = false,
                                                )
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "${egg.snackbarTitle} — ${egg.wittyMessage}",
                                                    icon = Icons.Rounded.EmojiEvents,
                                                ))
                                            }
                                        },
                                        onTriggerHydrationDouble = {
                                            scope.launch {
                                                inhabitRepo.setHydrationDoubleGoal(
                                                    date = currentDate,
                                                    unitMl = preferences.hydrationUnitMl,
                                                )
                                                HydrationGlanceWidget.refreshAll(appContext)
                                                prefsRepo.recordRewardProgress(
                                                    milestoneIds = emptySet(),
                                                    easterEggIds = setOf(EasterEggId.HYDRATION_200.name),
                                                    dateKey = currentDate.toString(),
                                                    markShieldKeeper = false,
                                                )
                                                val egg = EasterEggId.HYDRATION_200
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "${egg.snackbarTitle} — ${egg.wittyMessage}",
                                                    icon = Icons.Rounded.WaterDrop,
                                                ))
                                            }
                                        },
                                        onSimulateSevenDayStreak = {
                                            scope.launch {
                                                val target = inhabitRepo.simulateSevenDayStreak(currentDate)
                                                HydrationGlanceWidget.refreshAll(appContext)
                                                val updatedHabits = inhabitRepo.getAllHabitsOnce()
                                                val updatedLogs = inhabitRepo.getAllLogsOnce()
                                                val post = StreakAndRewardsEngine.computeSummary(
                                                    habits = updatedHabits,
                                                    logs = updatedLogs,
                                                    today = currentDate,
                                                    persistedMilestoneKeys = preferences.unlockedMilestones,
                                                    persistedEasterEggKeys = preferences.unlockedEasterEggs,
                                                    shieldKeeperEarned = preferences.shieldKeeperEarned,
                                                )
                                                prefsRepo.recordRewardProgress(
                                                    milestoneIds = post.unlockedMilestones.map { it.name }.toSet(),
                                                    easterEggIds = emptySet(),
                                                    dateKey = currentDate.toString(),
                                                    markShieldKeeper = false,
                                                )
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "Simulated 7-day streak on ${target.title}",
                                                    icon = Icons.Rounded.LocalFireDepartment,
                                                ))
                                            }
                                        },
                                        onResetTodayLogs = {
                                            scope.launch {
                                                inhabitRepo.resetLogsForDate(currentDate)
                                                alarmScheduler.rescheduleAllActiveHabits()
                                                HydrationGlanceWidget.refreshAll(appContext)
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "Cleared today's habit and hydration logs",
                                                    icon = Icons.Rounded.DeleteOutline,
                                                ))
                                            }
                                        },
                                        onCheckRealGitHubNow = {
                                            awaitingManualUpdateFeedback = true
                                            updateManager.checkForUpdates(force = true)
                                        },
                                        onSimulateUpdateSheet = {
                                            activeUpdateRelease = updateManager.openSimulatedUpdateSheet()
                                            showUpdateSheet = true
                                        },
                                        onPreviewWhatsNewSheet = {
                                            showWhatsNewSheet = true
                                        },
                                        onPreviewDemoStory = {
                                            demoStoryPeriod = ReportPeriod.DAILY
                                            storyDemoMode = true
                                            showStorySheet = true
                                        },
                                        onResetEasterEggCooldowns = {
                                            easterEggEngine.resetCooldowns()
                                            pushSnackbar(
                                                InhabitSnackbarData(
                                                    message = "Easter egg cooldowns reset",
                                                    icon = Icons.Rounded.RestartAlt,
                                                ),
                                            )
                                        },
                                        onTestStackingBanners = {
                                            val base = System.nanoTime()
                                            pushSnackbar(
                                                InhabitSnackbarData(
                                                    id = base + 1L,
                                                    message = "First banner synced",
                                                    icon = Icons.Rounded.Check,
                                                ),
                                            )
                                            pushSnackbar(
                                                InhabitSnackbarData(
                                                    id = base + 2L,
                                                    message = "Second reminder queued",
                                                    icon = Icons.Rounded.NotificationsActive,
                                                ),
                                            )
                                            pushSnackbar(
                                                InhabitSnackbarData(
                                                    id = base + 3L,
                                                    message = "Third banner on top",
                                                    icon = Icons.Rounded.Layers,
                                                ),
                                            )
                                        },
                                        onTriggerUpdateNotification = {
                                            val posted = updateManager.triggerTestUpdateNotification()
                                            pushSnackbar(InhabitSnackbarData(
                                                message = if (posted) {
                                                    "Update notification posted — tap it to open the update sheet"
                                                } else {
                                                    "Allow Notifications to test update alerts"
                                                },
                                                icon = Icons.Rounded.NotificationsActive,
                                            ))
                                        },
                                        onToggleSimulateMissingPermissions = { enabled ->
                                            scope.launch {
                                                prefsRepo.setSimulateMissingPermissions(enabled)
                                            }
                                        },
                                        onToggleForceBypassFreeze = { enabled ->
                                            scope.launch {
                                                prefsRepo.setForceBypassFreeze(enabled)
                                            }
                                        },
                                        onReplayOnboarding = {
                                            snackbarStack = emptyList()
                                            scope.launch { prefsRepo.setOnboardingCompleted(false) }
                                        },
                                        onForceSyncWidget = {
                                            scope.launch {
                                                HydrationGlanceWidget.refreshAll(appContext)
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "Home screen widget refreshed",
                                                    icon = Icons.Rounded.Layers,
                                                ))
                                            }
                                        },
                                        onRebuildSoundCache = {
                                            scope.launch {
                                                val loadedCount = soundEngine.rebuildSoundCache()
                                                soundEngine.playProfileSignaturePreview(preferences.soundProfile)
                                                pushSnackbar(InhabitSnackbarData(
                                                    message = "Rebuilt $loadedCount WAV samples in inhabit_sfx_v5",
                                                    icon = Icons.Rounded.GraphicEq,
                                                ))
                                            }
                                        },
                                        onFullFreshInstallReset = {
                                            snackbarStack = emptyList()
                                            scope.launch {
                                                allHabits.forEach { alarmScheduler.cancelHabit(it.id) }
                                                runCatching { appContext.stopService(Intent(appContext, InhabitAlarmService::class.java)) }
                                                FocusShieldService.stop(appContext)
                                                ReminderFreezeWatcherService.stopWatcherAndClear(appContext)
                                                inhabitRepo.clearAllDatabaseData()
                                                prefsRepo.clearAllForFreshInstall()
                                                HydrationGlanceWidget.refreshAll(appContext)
                                            }
                                        },
                                    ),
                                    onResetPreferences = {
                                        scope.launch { prefsRepo.resetPreferences(keepOnboardingState = true) }
                                    },
                                    onShowSnackbar = { snackbar -> pushSnackbar(snackbar) },
                                )
                            }
                            }
                        }

                        // Detached glass + Action Button on Today & Routines
                        if (selectedTab == InhabitTab.TODAY || selectedTab == InhabitTab.ROUTINES) {
                            val glassStyle = LocalInhabitGlassStyle.current
                            val isDarkBackdrop = MaterialTheme.colorScheme.background.luminance() < 0.5f
                            val fabInteraction = remember { MutableInteractionSource() }
                            val fabLiftState = animateDpAsState(
                                targetValue = if (snackbarStack.isNotEmpty()) 72.dp else 0.dp,
                                animationSpec = motion.snappyDockSpring(),
                                label = "fab_snackbar_dodge",
                            )
                            val fabBaseColor = MaterialTheme.colorScheme.primary
                            val fabTint = when (glassStyle) {
                                GlassStyle.SOLID -> fabBaseColor
                                GlassStyle.TRANSLUCENT -> fabBaseColor.copy(alpha = if (isDarkBackdrop) 0.20f else 0.22f)
                                GlassStyle.LIQUID_GLASS -> Color.Transparent
                            }
                            val fabContentTint = if (glassStyle == GlassStyle.SOLID) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }

                            InhabitGlassSurface(
                                shape = CircleShape,
                                solidColor = fabBaseColor,
                                liquidBlurRadius = 7.dp,
                                tintOverride = fabTint,
                                liquidTintOverride = fabTint,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 20.dp, bottom = 94.dp)
                                    .graphicsLayer {
                                        translationY = -fabLiftState.value.toPx()
                                    }
                                    .tactilePressScale(interactionSource = fabInteraction)
                                    .size(56.dp)
                                    .shadow(elevation = 10.dp, shape = CircleShape, clip = false)
                                    .clickable(
                                        interactionSource = fabInteraction,
                                        indication = null,
                                    ) {
                                        soundEngine.playSoftTap()
                                        editingHabit = null
                                        showHabitSheet = true
                                    },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add Habit",
                                    tint = fabContentTint,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }

                        // Detached Floating Snackbar + Adaptive Dock pinned at bottom
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ExpressiveSnackbarStackHost(
                                banners = snackbarStack,
                                onDismissId = { id -> snackbarStack = snackbarStack.filterNot { it.id == id } },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )

                            FloatingAdaptiveDock(
                                selectedTab = selectedTab,
                                dockStyle = preferences.dockStyle,
                                dockScale = preferences.dockScale,
                                glassStyle = preferences.glassStyle,
                                soundEngine = soundEngine,
                                hasUpdateBadge = pendingUpdateRelease != null,
                                hasActiveShieldBadge = shields.any { it.isActive },
                                onTabSelected = { tab ->
                                    selectedTab = tab
                                },
                            )
                        }

                        AnimatedVisibility(
                            visible = showReportsScreen,
                            enter = fadeIn(tween(if (motion.animationsEnabled) 200 else 0)) +
                                slideInHorizontally(tween(if (motion.animationsEnabled) 240 else 0)) { it / 6 },
                            exit = fadeOut(tween(if (motion.animationsEnabled) 150 else 0)) +
                                slideOutHorizontally(tween(if (motion.animationsEnabled) 180 else 0)) { it / 6 },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            ReportsScreen(
                                report = activeReport,
                                selectedPeriod = reportPeriod,
                                canStepForward = canStepReportForward,
                                soundEngine = soundEngine,
                                onBack = { showReportsScreen = false },
                                onSelectPeriod = { period ->
                                    reportPeriod = period
                                    reportAnchorDateKey = currentDate.toString()
                                },
                                onStepDate = { delta ->
                                    val shifted = ReportAggregator.shiftAnchorDate(
                                        period = reportPeriod,
                                        anchorDate = reportAnchorDate,
                                        delta = delta,
                                    )
                                    val (shiftedStart, _) = ReportAggregator.dateRangeFor(reportPeriod, shifted)
                                    if (!shiftedStart.isAfter(currentDate)) {
                                        reportAnchorDateKey = shifted.toString()
                                    }
                                },
                                onShareStory = {
                                    storyDemoMode = false
                                    showStorySheet = true
                                },
                                onStoryUnavailableHint = {
                                    pushSnackbar(
                                        InhabitSnackbarData(
                                            message = "Log at least one habit to generate a poster",
                                            icon = Icons.Rounded.BarChart,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHabitSheet) {
        AddEditHabitSheet(
            existingHabit = editingHabit,
            allHabits = allHabits,
            hydrationUnitMl = preferences.hydrationUnitMl,
            soundEngine = soundEngine,
            onSave = { habit ->
                scope.launch {
                    val savedId = inhabitRepo.saveHabit(habit)
                    val persisted = habit.copy(id = savedId)
                    if (persisted.isActive) {
                        alarmScheduler.scheduleHabit(persisted)
                    } else {
                        HabitLinkTriggerEngine.onParentRemovedOrDisabled(
                            parentHabitId = savedId,
                            inhabitRepository = inhabitRepo,
                            habitAlarmScheduler = alarmScheduler,
                        )
                        alarmScheduler.cancelHabit(savedId)
                    }
                    HydrationGlanceWidget.refreshAll(appContext)
                    showHabitSheet = false
                    editingHabit = null
                    pushSnackbar(InhabitSnackbarData(
                        message = "Saved ${habit.title}",
                        icon = Icons.Rounded.Check,
                    ))
                }
            },
            onDelete = { habit ->
                scope.launch {
                    HabitLinkTriggerEngine.onParentRemovedOrDisabled(
                        parentHabitId = habit.id,
                        inhabitRepository = inhabitRepo,
                        habitAlarmScheduler = alarmScheduler,
                    )
                    inhabitRepo.deleteHabit(habit.id)
                    alarmScheduler.cancelHabit(habit.id)
                    AlarmNotificationHelper.cancelNotification(appContext, habit.id)
                    HydrationGlanceWidget.refreshAll(appContext)
                    showHabitSheet = false
                    editingHabit = null
                    pushSnackbar(InhabitSnackbarData(
                        message = "Removed ${habit.title}",
                        actionLabel = "Undo",
                        icon = Icons.Rounded.DeleteOutline,
                        onAction = {
                            scope.launch {
                                val restoredId = inhabitRepo.saveHabit(habit.copy(id = 0L, nextScheduledEpochMs = 0L))
                                alarmScheduler.scheduleHabit(habit.copy(id = restoredId, nextScheduledEpochMs = 0L))
                                HydrationGlanceWidget.refreshAll(appContext)
                                soundEngine.playSoftTap()
                            }
                        },
                    ))
                }
            },
            onTestReminder = { draftHabit ->
                scope.launch {
                    val savedId = inhabitRepo.saveHabit(draftHabit)
                    val persisted = draftHabit.copy(id = savedId)
                    if (persisted.isActive) {
                        alarmScheduler.scheduleHabit(persisted)
                    }
                    alarmScheduler.scheduleTestTrigger(
                        habitId = savedId,
                        delaySeconds = 5,
                        fallbackHabit = persisted,
                    )
                    showHabitSheet = false
                    editingHabit = null
                    val tierLabel = persisted.resolvedStrictness().label
                    pushSnackbar(InhabitSnackbarData(
                        message = "Triggering $tierLabel in 5 seconds — lock your phone or switch apps to test",
                        icon = Icons.Rounded.NotificationsActive,
                    ))
                }
            },
            onDismiss = {
                showHabitSheet = false
                editingHabit = null
            },
        )
    }

    if (showRewardsSheet) {
        RewardsSheet(
            summary = rewardsSummary,
            soundEngine = soundEngine,
            onDismiss = { showRewardsSheet = false },
        )
    }

    if (showStorySheet) {
        StoryShareSheet(
            report = if (storyDemoMode) demoStoryReport else activeReport,
            soundEngine = soundEngine,
            appFont = preferences.appFont,
            onSelectDemoPeriod = if (storyDemoMode) {
                { period -> demoStoryPeriod = period }
            } else {
                null
            },
            onShowSnackbar = { snackbar -> pushSnackbar(snackbar) },
            onDismiss = { showStorySheet = false },
        )
    }

    val sheetRelease = activeUpdateRelease
    if (showUpdateSheet && sheetRelease != null) {
        UpdateAvailableSheet(
            release = sheetRelease,
            uiState = updateUiState,
            soundEngine = soundEngine,
            onStartDownload = { release -> updateManager.startDownload(release) },
            onCancelDownload = { updateManager.cancelDownload() },
            onRequestInstallPermission = { updateManager.requestInstallPermissionAndAutoResume() },
            onInstallReady = { apkFile, release ->
                updateManager.launchInstallerOrRequestPermission(apkFile, release)
            },
            onSimulatedInstallComplete = {
                showUpdateSheet = false
                pushSnackbar(InhabitSnackbarData(
                    message = "Simulated update flow completed cleanly",
                    icon = Icons.Rounded.Check,
                ))
            },
            onSkipVersion = { version ->
                updateManager.skipVersion(version)
                showUpdateSheet = false
                pushSnackbar(InhabitSnackbarData(
                    message = "Skipped v$version",
                    icon = Icons.Rounded.Check,
                ))
            },
            onDismiss = { showUpdateSheet = false },
        )
    }

    if (showWhatsNewSheet) {
        WhatsNewSheet(
            entry = ReleaseHighlightsRegistry.highlightsForVersion(BuildConfig.VERSION_CODE),
            soundEngine = soundEngine,
            onActionClick = { target ->
                showWhatsNewSheet = false
                scope.launch { prefsRepo.setLastSeenVersionCode(BuildConfig.VERSION_CODE) }
                navigateToHighlightTarget(target)
            },
            onOpenFullGuide = {
                showWhatsNewSheet = false
                scope.launch { prefsRepo.setLastSeenVersionCode(BuildConfig.VERSION_CODE) }
                showFeatureGuideSheet = true
            },
            onDismiss = {
                showWhatsNewSheet = false
                scope.launch { prefsRepo.setLastSeenVersionCode(BuildConfig.VERSION_CODE) }
            },
        )
    }

    if (showFeatureGuideSheet) {
        FeatureGuideSheet(
            soundEngine = soundEngine,
            discoveredCuriosities = preferences.discoveredCuriosities,
            onNavigateTarget = { target ->
                showFeatureGuideSheet = false
                navigateToHighlightTarget(target)
            },
            onReplayOnboarding = {
                showFeatureGuideSheet = false
                snackbarStack = emptyList()
                scope.launch { prefsRepo.setOnboardingCompleted(false) }
            },
            onDismiss = { showFeatureGuideSheet = false },
        )
    }

    if (showBackupRestoreSheet) {
        val logDayCount = remember(allLogs) { allLogs.map { it.dateKey }.toSet().size }
        BackupRestoreSheet(
            habitCount = allHabits.size,
            logDayCount = logDayCount,
            quietWindowCount = quietWindows.size,
            shieldCount = shields.size,
            soundEngine = soundEngine,
            onExportClick = {
                exportBackupLauncher.launch(InhabitBackupManager.defaultBackupFileName(currentDate))
            },
            onImportClick = {
                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = { showBackupRestoreSheet = false },
        )
    }

    val restoreSummary = pendingRestoreSummary
    val restorePayload = pendingRestorePayload
    if (restoreSummary != null && restorePayload != null) {
        RestoreConfirmDialog(
            summary = restoreSummary,
            soundEngine = soundEngine,
            onConfirmRestore = {
                pendingRestoreSummary = null
                pendingRestorePayload = null
                scope.launch {
                    runCatching {
                        InhabitBackupManager.restoreAtomically(
                            database = container.database,
                            payload = restorePayload,
                            prefsRepo = prefsRepo,
                        )
                        HabitAlarmScheduler.reconcileAllAlarms(appContext)
                        QuietWindowEndReceiver.reconcileEndBoundarySchedule(appContext)
                        shieldController.reconcile()
                        HydrationGlanceWidget.refreshAll(appContext)
                    }.onSuccess {
                        pushSnackbar(
                            InhabitSnackbarData(
                                message = "Backup restored (${restoreSummary.habitCount} habits)",
                                icon = Icons.Rounded.Check,
                            ),
                        )
                    }.onFailure { err ->
                        soundEngine.playUndoOrDelete()
                        pushSnackbar(
                            InhabitSnackbarData(
                                message = err.message ?: "Restore failed; existing data kept.",
                                icon = Icons.Rounded.Save,
                            ),
                        )
                    }
                }
            },
            onDismiss = {
                pendingRestoreSummary = null
                pendingRestorePayload = null
            },
        )
    }

    val crashReportText = pendingCrashReport
    if (crashReportText != null) {
        CrashRecoveryDialog(
            crashReport = crashReportText,
            onCopyDetails = {
                runCatching {
                    val cm = appContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                        as? android.content.ClipboardManager
                    cm?.setPrimaryClip(
                        android.content.ClipData.newPlainText(
                            "Inhabit crash details",
                            crashReportText,
                        ),
                    )
                }
                pushSnackbar(
                    InhabitSnackbarData(
                        message = "Crash details copied to clipboard",
                        icon = Icons.Rounded.Check,
                    ),
                )
            },
            onDismiss = {
                InhabitCrashHandler.clearPendingReport(appContext)
                pendingCrashReport = null
            },
        )
    }
}
