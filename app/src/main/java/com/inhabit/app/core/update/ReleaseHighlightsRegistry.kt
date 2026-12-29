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
            ?: entries.maxByOrNull { it.versionCode }!!
    }
}
