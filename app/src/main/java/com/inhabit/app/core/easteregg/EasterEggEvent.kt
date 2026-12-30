package com.inhabit.app.core.easteregg

import androidx.compose.runtime.Immutable

enum class EasterEggSoundCue {
    INVERTED_WOOD_BLIP,
    HYDRATION_FLOOD_ARPEGGIO,
    PRESENCE_PING,
    LOW_WOOD_THUD,
    CLEAN_SWEEP_BLOOM,
    SOFT_TAP,
}

@Immutable
enum class PresencePosture(val label: String) {
    THRIVING("Locked In"),
    STEADY("Steady"),
    SLIPPING("Building"),
    WILTING("Resetting"),
    RESTING("Quiet"),
}

@Immutable
data class EasterEggReaction(
    val id: EasterEggId,
    val message: String,
    val soundCue: EasterEggSoundCue,
    val hasUndoAction: Boolean = false,
    val shakeHabitId: Long? = null,
    val wobblePresence: Boolean = false,
    val surgeHydrationWave: Boolean = false,
    val presenceStubbornUpright: Boolean = false,
    val presenceDotOrbit: Boolean = false,
    val presenceQuietPulse: Boolean = false,
    val nightOwlGlow: Boolean = false,
    val cleanSweepRipple: Boolean = false,
    val useAmbientBadge: Boolean = false,
    val newlyDiscovered: Boolean = false,
)
