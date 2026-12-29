package com.inhabit.app.di

import android.content.Context
import com.inhabit.app.core.alarm.HabitAlarmScheduler
import com.inhabit.app.core.alarm.QuietWindowEndReceiver
import com.inhabit.app.core.audio.InhabitSoundEngine
import com.inhabit.app.core.haptics.HapticsEngine
import com.inhabit.app.core.migration.LegacyDataMigrator
import com.inhabit.app.core.shield.InstalledAppsRepository
import com.inhabit.app.core.shield.ShieldServiceController
import com.inhabit.app.core.update.AppUpdateManager
import com.inhabit.app.core.update.GitHubReleaseClient
import com.inhabit.app.core.update.UpdateCheckWorker
import com.inhabit.app.data.local.InhabitDatabase
import com.inhabit.app.data.preferences.UserPreferencesRepository
import com.inhabit.app.data.repository.InhabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Lightweight manual dependency container initialized once in [com.inhabit.app.InhabitApplication].
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val userPreferencesRepository: UserPreferencesRepository =
        UserPreferencesRepository(appContext)

    val database: InhabitDatabase = InhabitDatabase.getInstance(appContext)

    val inhabitRepository: InhabitRepository = InhabitRepository(
        dao = database.inhabitDao(),
        shieldDao = database.shieldRuleDao(),
        frozenDao = database.frozenReminderDao(),
        quietWindowDao = database.quietWindowDao(),
    )

    val habitAlarmScheduler: HabitAlarmScheduler =
        HabitAlarmScheduler(appContext, database.inhabitDao())

    val installedAppsRepository: InstalledAppsRepository =
        InstalledAppsRepository(appContext)

    val shieldServiceController: ShieldServiceController =
        ShieldServiceController(appContext, database.shieldRuleDao())

    val hapticsEngine: HapticsEngine = HapticsEngine(appContext)

    val soundEngine: InhabitSoundEngine = InhabitSoundEngine(appContext, hapticsEngine)

    val gitHubReleaseClient: GitHubReleaseClient = GitHubReleaseClient()

    val appUpdateManager: AppUpdateManager = AppUpdateManager(
        context = appContext,
        prefsRepo = userPreferencesRepository,
        releaseClient = gitHubReleaseClient,
        scope = scope,
    )

    init {
        appUpdateManager.cleanupStaleUpdateFiles()

        userPreferencesRepository.userPreferencesFlow
            .distinctUntilChanged { old, new ->
                old.soundEnabled == new.soundEnabled &&
                    old.soundVolume == new.soundVolume &&
                    old.soundProfile == new.soundProfile &&
                    old.hapticsEnabled == new.hapticsEnabled &&
                    old.respectRingerMode == new.respectRingerMode &&
                    old.autoUpdateNotificationsEnabled == new.autoUpdateNotificationsEnabled
            }
            .onEach { prefs ->
                soundEngine.soundEnabled = prefs.soundEnabled
                soundEngine.soundVolume = prefs.soundVolume
                soundEngine.soundProfile = prefs.soundProfile
                soundEngine.respectRingerMode = prefs.respectRingerMode
                hapticsEngine.hapticsEnabled = prefs.hapticsEnabled
                hapticsEngine.respectRingerMode = prefs.respectRingerMode
                UpdateCheckWorker.scheduleOrCancel(
                    context = appContext,
                    enabled = prefs.autoUpdateNotificationsEnabled,
                )
            }
            .launchIn(scope)

        scope.launch {
            LegacyDataMigrator.migrateIfNeeded(
                context = appContext,
                database = database,
                prefsRepo = userPreferencesRepository,
            )
            habitAlarmScheduler.rescheduleAllActiveHabits()
            QuietWindowEndReceiver.reconcileEndBoundarySchedule(appContext)
            shieldServiceController.reconcile()
        }
    }
}
