package com.inhabit.app.core.easteregg

import java.time.LocalDate
import java.time.LocalTime
import kotlin.collections.ArrayDeque

/**
 * Pure JVM, unit-testable Easter egg detector with rolling burst windows,
 * strict anti-spam cooldowns, and restart-safe discovery tracking.
 */
class EasterEggEngine(
    initialDiscovered: Set<String> = emptySet(),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    companion object {
        const val BURST_COOLDOWN_MS = 45_000L
        const val INDECISIVE_WINDOW_MS = 60_000L
        const val INDECISIVE_THRESHOLD = 3
        const val HYDRATION_BURST_WINDOW_MS = 12_000L
        const val HYDRATION_BURST_THRESHOLD = 4
        const val HYDRATION_EXTREME_MIN = 16
        const val POKE_WINDOW_MS = 3_000L
        const val POKE_THRESHOLD = 5
        const val THEME_DJ_WINDOW_MS = 10_000L
        const val THEME_DJ_THRESHOLD = 6
    }

    private val discovered = initialDiscovered.mapNotNull { raw ->
        runCatching { EasterEggId.valueOf(raw) }.getOrNull()
    }.toMutableSet()

    private val lastTriggeredMs = HashMap<EasterEggId, Long>()
    private val lastNightOwlKey = HashSet<String>()
    private val lastCleanSweepKey = HashSet<String>()

    private val toggleWindows = HashMap<Long, ArrayDeque<Long>>()
    private val toggleCounts = HashMap<Long, Int>()
    private val hydrationTimestamps = ArrayDeque<Long>()
    private val pokeTimestamps = ArrayDeque<Long>()
    private val themeSwitchTimestamps = ArrayDeque<Long>()
    private var hydrationFloodBurstCount = 0

    fun getDiscoveredIds(): Set<EasterEggId> = discovered.toSet()

    fun getDiscoveredNames(): Set<String> = discovered.map { it.name }.toSet()

    fun syncDiscoveredFromStorage(names: Set<String>) {
        names.forEach { raw ->
            runCatching { EasterEggId.valueOf(raw) }.getOrNull()?.let { discovered.add(it) }
        }
    }

    fun resetCooldowns() {
        lastTriggeredMs.clear()
        lastNightOwlKey.clear()
        lastCleanSweepKey.clear()
        toggleWindows.clear()
        toggleCounts.clear()
        hydrationTimestamps.clear()
        pokeTimestamps.clear()
        themeSwitchTimestamps.clear()
        hydrationFloodBurstCount = 0
    }

    /**
     * Trigger 1: Repeatedly completing and uncompleting the same habit.
     */
    fun onHabitToggled(habitId: Long): EasterEggReaction? {
        if (habitId <= 0L) return null
        val now = clockMs()
        val dq = toggleWindows.getOrPut(habitId) { ArrayDeque() }
        pruneOld(dq, now, INDECISIVE_WINDOW_MS)
        dq.addLast(now)
        val count = dq.size
        toggleCounts[habitId] = count

        if (count < INDECISIVE_THRESHOLD) return null
        if (!canFireBurst(EasterEggId.INDECISIVE_LOOP, now)) return null

        val message = when {
            count >= 7 -> "Your streak counter is filing a complaint."
            count >= 5 -> "Schrodinger's habit: done and undone."
            else -> "Make up your mind."
        }
        return recordAndEmit(
            now = now,
            id = EasterEggId.INDECISIVE_LOOP,
            message = message,
            soundCue = EasterEggSoundCue.INVERTED_WOOD_BLIP,
            shakeHabitId = habitId,
            wobblePresence = true,
        )
    }

    /**
     * Trigger 2: Rapidly tapping `+1 Glass` or hitting >= 2x target (min 16 glasses).
     */
    fun onHydrationLogged(
        todayCount: Int,
        dailyTarget: Int,
    ): EasterEggReaction? {
        val now = clockMs()
        pruneOld(hydrationTimestamps, now, HYDRATION_BURST_WINDOW_MS)
        hydrationTimestamps.addLast(now)

        val isExtremeTotal = dailyTarget > 0 && todayCount >= maxOf(dailyTarget * 2, HYDRATION_EXTREME_MIN)
        val isRapidBurst = hydrationTimestamps.size >= HYDRATION_BURST_THRESHOLD
        if (!isExtremeTotal && !isRapidBurst) return null
        if (!canFireBurst(EasterEggId.HYDRATION_FLOOD, now)) return null

        hydrationFloodBurstCount++
        val message = when {
            isExtremeTotal -> "At this point you are legally an aquarium."
            hydrationFloodBurstCount % 2 == 0 -> "Hydration logged. Remember to breathe between glasses."
            else -> "Slow down. You are not a houseplant."
        }
        return recordAndEmit(
            now = now,
            id = EasterEggId.HYDRATION_FLOOD,
            message = message,
            soundCue = EasterEggSoundCue.HYDRATION_FLOOD_ARPEGGIO,
            hasUndoAction = true,
            surgeHydrationWave = true,
        )
    }

    /**
     * Trigger 3: Directly poking the living Presence mark 5 times within 3s.
     */
    fun onPresencePoked(posture: PresencePosture): EasterEggReaction? {
        val now = clockMs()
        pruneOld(pokeTimestamps, now, POKE_WINDOW_MS)
        pokeTimestamps.addLast(now)
        if (pokeTimestamps.size < POKE_THRESHOLD) return null
        if (!canFireBurst(EasterEggId.POKE_THE_PRESENCE, now)) return null

        pokeTimestamps.clear()
        val message = when (posture) {
            PresencePosture.WILTING, PresencePosture.SLIPPING ->
                "Nice try. Finish a habit to actually revive it."
            PresencePosture.THRIVING, PresencePosture.STEADY ->
                "Still locked in. Stop poking the architecture."
            PresencePosture.RESTING ->
                "Quiet hours. Even the icon is off duty."
        }
        return recordAndEmit(
            now = now,
            id = EasterEggId.POKE_THE_PRESENCE,
            message = message,
            soundCue = EasterEggSoundCue.PRESENCE_PING,
            presenceStubbornUpright = posture == PresencePosture.WILTING || posture == PresencePosture.SLIPPING,
            presenceDotOrbit = posture == PresencePosture.THRIVING || posture == PresencePosture.STEADY,
            presenceQuietPulse = posture == PresencePosture.RESTING,
        )
    }

    /**
     * Trigger 4: Snoozing the same habit 3+ or 5+ times in one day.
     */
    fun onHabitSnoozed(habitId: Long, snoozeCountToday: Int): EasterEggReaction? {
        if (habitId <= 0L) return null
        if (snoozeCountToday < 3) return null
        val now = clockMs()
        if (!canFireBurst(EasterEggId.CHRONIC_SNOOZER, now)) return null

        val message = when {
            snoozeCountToday >= 5 -> "At this point the alarm is just background music."
            else -> "Third snooze. This is now a negotiation."
        }
        return recordAndEmit(
            now = now,
            id = EasterEggId.CHRONIC_SNOOZER,
            message = message,
            soundCue = EasterEggSoundCue.LOW_WOOD_THUD,
        )
    }

    /**
     * Trigger 5: Active between 02:00 and 04:30 local time (once per night).
     */
    fun onCheckNightOwl(
        localDate: LocalDate,
        localTime: LocalTime,
    ): EasterEggReaction? {
        val minuteOfDay = localTime.hour * 60 + localTime.minute
        if (minuteOfDay !in 120..270) return null
        val nightKey = localDate.toString()
        if (!lastNightOwlKey.add(nightKey)) return null

        return recordAndEmit(
            now = clockMs(),
            id = EasterEggId.NIGHT_OWL,
            message = "Nothing good happens to sleep scores at this hour.",
            soundCue = EasterEggSoundCue.SOFT_TAP,
            nightOwlGlow = true,
        )
    }

    /**
     * Trigger 6: Rapidly cycling themes or glass styles >= 6 times within 10s.
     */
    fun onThemeOrGlassChanged(isOledTheme: Boolean): EasterEggReaction? {
        val now = clockMs()
        pruneOld(themeSwitchTimestamps, now, THEME_DJ_WINDOW_MS)
        themeSwitchTimestamps.addLast(now)
        if (themeSwitchTimestamps.size < THEME_DJ_THRESHOLD) return null
        if (!canFireBurst(EasterEggId.THEME_DJ, now)) return null

        themeSwitchTimestamps.clear()
        val message = if (isOledTheme) {
            "Still OLED. Let's be honest."
        } else {
            "Interior decorator mode active."
        }
        return recordAndEmit(
            now = now,
            id = EasterEggId.THEME_DJ,
            message = message,
            soundCue = EasterEggSoundCue.SOFT_TAP,
        )
    }

    /**
     * Trigger 7: 100% completion + full hydration goal + zero snoozes today (once per day).
     */
    fun onEvaluateCleanSweep(
        dateKey: String,
        completedScheduledCount: Int,
        totalScheduledCount: Int,
        hydrationLogged: Int,
        hydrationTarget: Int,
        totalSnoozesToday: Int,
    ): EasterEggReaction? {
        if (totalScheduledCount <= 0) return null
        if (completedScheduledCount < totalScheduledCount) return null
        if (hydrationTarget > 0 && hydrationLogged < hydrationTarget) return null
        if (totalSnoozesToday > 0) return null
        if (!lastCleanSweepKey.add(dateKey)) return null

        return recordAndEmit(
            now = clockMs(),
            id = EasterEggId.CLEAN_SWEEP,
            message = "Clean sweep. Zero snoozes.",
            soundCue = EasterEggSoundCue.CLEAN_SWEEP_BLOOM,
            cleanSweepRipple = true,
            useAmbientBadge = true,
        )
    }

    private fun canFireBurst(id: EasterEggId, now: Long): Boolean {
        val last = lastTriggeredMs[id] ?: return true
        return now - last >= BURST_COOLDOWN_MS
    }

    private fun recordAndEmit(
        now: Long,
        id: EasterEggId,
        message: String,
        soundCue: EasterEggSoundCue,
        hasUndoAction: Boolean = false,
        shakeHabitId: Long? = null,
        wobblePresence: Boolean = false,
        surgeHydrationWave: Boolean = false,
        presenceStubbornUpright: Boolean = false,
        presenceDotOrbit: Boolean = false,
        presenceQuietPulse: Boolean = false,
        nightOwlGlow: Boolean = false,
        cleanSweepRipple: Boolean = false,
        useAmbientBadge: Boolean = false,
    ): EasterEggReaction {
        lastTriggeredMs[id] = now
        val isNew = discovered.add(id)
        return EasterEggReaction(
            id = id,
            message = message,
            soundCue = soundCue,
            hasUndoAction = hasUndoAction,
            shakeHabitId = shakeHabitId,
            wobblePresence = wobblePresence,
            surgeHydrationWave = surgeHydrationWave,
            presenceStubbornUpright = presenceStubbornUpright,
            presenceDotOrbit = presenceDotOrbit,
            presenceQuietPulse = presenceQuietPulse,
            nightOwlGlow = nightOwlGlow,
            cleanSweepRipple = cleanSweepRipple,
            useAmbientBadge = useAmbientBadge,
            newlyDiscovered = isNew,
        )
    }

    private fun pruneOld(queue: ArrayDeque<Long>, now: Long, windowMs: Long) {
        while (queue.isNotEmpty() && now - queue.first() > windowMs) {
            queue.removeFirst()
        }
    }
}
