package com.inhabit.app.core.update

import androidx.compose.runtime.Immutable

enum class HighlightActionTarget {
    TODAY,
    ROUTINES,
    ADD_HABIT,
    QUIET_WINDOWS,
    ROUTINE_RULES,
    SHIELDS,
    APPEARANCE,
    UPDATES,
}

@Immutable
data class ReleaseHighlightItem(
    val id: String,
    val title: String,
    val description: String,
    val actionLabel: String,
    val target: HighlightActionTarget,
)

@Immutable
data class ReleaseHighlightsEntry(
    val versionCode: Int,
    val versionName: String,
    val headline: String,
    val subtitle: String,
    val items: List<ReleaseHighlightItem>,
)

/**
 * Curated, human-friendly release highlights shown automatically in WhatsNewSheet
 * when an existing user opens Inhabit after updating to a newer versionCode.
 */
object ReleaseHighlightsRegistry {

    val entries: List<ReleaseHighlightsEntry> = listOf(
        ReleaseHighlightsEntry(
            versionCode = 7,
            versionName = "1.4.1",
            headline = "What's New in Inhabit 1.4.1",
            subtitle = "Fresh-install fixes, multi-Android hardening, and offline crash recovery.",
            items = listOf(
                ReleaseHighlightItem(
                    id = "fresh_install_fix",
                    title = "Fresh-Install Database Fix",
                    description = "Fixed a missing default sortOrder column when seeding Quiet Windows on brand-new installs.",
                    actionLabel = "Open",
                    target = HighlightActionTarget.QUIET_WINDOWS,
                ),
                ReleaseHighlightItem(
                    id = "alarm_fgs_fallbacks",
                    title = "Resilient Alarms & Services",
                    description = "Exact alarm and foreground service calls now fall back cleanly when permissions are denied or revoked on Android 12 to 15.",
                    actionLabel = "Open",
                    target = HighlightActionTarget.TODAY,
                ),
                ReleaseHighlightItem(
                    id = "graphics_audio_safety",
                    title = "Cross-Device Shader & Audio Safety",
                    description = "Added runtime fallbacks for AGSL Liquid Glass shaders, SoundPool initialization, and hardware haptics across diverse OEM drivers.",
                    actionLabel = "Try it",
                    target = HighlightActionTarget.APPEARANCE,
                ),
                ReleaseHighlightItem(
                    id = "offline_crash_recovery",
                    title = "Offline Crash Recovery",
                    description = "If an unexpected crash ever occurs, Inhabit saves the report locally so you can copy and share details without any cloud SDK.",
                    actionLabel = "Open",
                    target = HighlightActionTarget.UPDATES,
                ),
            ),
        ),
        ReleaseHighlightsEntry(
            versionCode = 6,
            versionName = "1.4.0",
            headline = "What's New in Inhabit 1.4",
            subtitle = "Living presence, full rhythm reports, offline backups, and tactile G2 polish.",
            items = listOf(
                ReleaseHighlightItem(
                    id = "presence_mark",
                    title = "Living Presence Mark",
                    description = "The framed Inhabit mark now mirrors your daily posture, quiet hours, and milestones across Today and Story posters.",
                    actionLabel = "Open",
                    target = HighlightActionTarget.TODAY,
                ),
                ReleaseHighlightItem(
                    id = "reports_story_studio",
                    title = "Reports & Story Studio",
                    description = "Explore Daily, Weekly, and Monthly rhythm reports with interactive sleep bands, hydration pacing, and 9:16 or 4:5 share posters.",
                    actionLabel = "Open",
                    target = HighlightActionTarget.TODAY,
                ),
                ReleaseHighlightItem(
                    id = "linked_rolling_timers",
                    title = "Linked Habits & Rolling Timers",
                    description = "Chain habits together and keep interval spacing aligned cleanly whenever you snooze or log early.",
                    actionLabel = "Set up",
                    target = HighlightActionTarget.ADD_HABIT,
                ),
                ReleaseHighlightItem(
                    id = "quiet_silent_rules",
                    title = "Quiet Windows & Silent Freeze",
                    description = "Use Sleep Drop windows, College Hold & Resume schedules, and automatic silence detection to stop alerts at the wrong moment.",
                    actionLabel = "Set up",
                    target = HighlightActionTarget.QUIET_WINDOWS,
                ),
                ReleaseHighlightItem(
                    id = "offline_backup",
                    title = "Offline Backup & Restore",
                    description = "Export your habits, history, quiet schedules, shields, and preferences to a local JSON file and restore anytime without an account.",
                    actionLabel = "Open",
                    target = HighlightActionTarget.UPDATES,
                ),
                ReleaseHighlightItem(
                    id = "g2_expressive_motion",
                    title = "G2 Continuous Curvature & Motion",
                    description = "Consistent squircle geometry, spring-tuned toggles, morphing icons, drag-to-reorder tilt, and stacking banners across all five themes.",
                    actionLabel = "Try it",
                    target = HighlightActionTarget.APPEARANCE,
                ),
            ),
        ),
        ReleaseHighlightsEntry(
            versionCode = 5,
            versionName = "1.3.0",
            headline = "What's New in Inhabit",
            subtitle = "Smarter timers, chained routines, quieter schedules, and a simpler Settings hub.",
            items = listOf(
                ReleaseHighlightItem(
                    id = "linked_habits",
                    title = "Linked Habits",
                    description = "Chain routines so finishing one habit starts the next timer automatically. For example, completing Wake Up can remind you to drink water 10 minutes later.",
                    actionLabel = "Set up",
                    target = HighlightActionTarget.ADD_HABIT,
                ),
                ReleaseHighlightItem(
                    id = "rolling_timers",
                    title = "Smarter Rolling Timers",
                    description = "Snoozing or logging water shifts the rest of your day cleanly instead of snapping back to an old slot. Unanswered gentle alerts still keep your day on track.",
                    actionLabel = "Open",
                    target = HighlightActionTarget.ROUTINES,
                ),
                ReleaseHighlightItem(
                    id = "quiet_windows",
                    title = "Quiet Windows (Sleep & College)",
                    description = "Block even snoozed alarms during Sleep with Drop mode, or hold reminders during College hours and deliver them once class ends.",
                    actionLabel = "Set up",
                    target = HighlightActionTarget.QUIET_WINDOWS,
                ),
                ReleaseHighlightItem(
                    id = "silent_freeze",
                    title = "Silent & Vibrate Freeze",
                    description = "When your phone is muted or on Vibrate, Inhabit pauses alerts instead of ringing out loud and plays them one by one once Ringing returns.",
                    actionLabel = "Set up",
                    target = HighlightActionTarget.ROUTINE_RULES,
                ),
                ReleaseHighlightItem(
                    id = "glass_themes",
                    title = "Translucent & Liquid Glass",
                    description = "Enjoy crystal edge refraction with adjustable softness across five themes, from pure OLED black to crisp Light mode.",
                    actionLabel = "Try it",
                    target = HighlightActionTarget.APPEARANCE,
                ),
                ReleaseHighlightItem(
                    id = "direct_updates",
                    title = "Direct In-App Updates",
                    description = "Check for releases quietly in the background and install signed updates directly inside Inhabit without opening a browser.",
                    actionLabel = "Open",
                    target = HighlightActionTarget.UPDATES,
                ),
            ),
        ),
    )

    fun highlightsForVersion(versionCode: Int): ReleaseHighlightsEntry {
        return entries.firstOrNull { it.versionCode == versionCode }
            ?: entries.maxByOrNull { it.versionCode }
            ?: entries.first()
    }
}
