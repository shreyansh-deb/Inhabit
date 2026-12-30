package com.inhabit.app.core.easteregg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class EasterEggEngineTest {

    @Test
    fun indecisiveLoopTriggersOnThirdToggleAndRespectsBurstCooldown() {
        var nowMs = 1_000L
        val engine = EasterEggEngine(clockMs = { nowMs })

        assertNull(engine.onHabitToggled(1L))
        nowMs += 2_000L
        assertNull(engine.onHabitToggled(1L))
        nowMs += 2_000L
        val first = engine.onHabitToggled(1L)
        assertNotNull(first)
        assertEquals(EasterEggId.INDECISIVE_LOOP, first!!.id)
        assertEquals("Make up your mind.", first.message)
        assertEquals(1L, first.shakeHabitId)
        assertTrue(first.wobblePresence)
        assertTrue(first.newlyDiscovered)
        assertEquals(EasterEggSoundCue.INVERTED_WOOD_BLIP, first.soundCue)

        // Within 45s cooldown: stays silent
        nowMs += 10_000L
        assertNull(engine.onHabitToggled(1L))

        // After 45s cooldown and still inside 60s window for prior toggles: escalates
        nowMs += 40_000L
        val second = engine.onHabitToggled(1L)
        assertNotNull(second)
        assertFalse(second!!.newlyDiscovered)
    }

    @Test
    fun hydrationFloodTriggersOnRapidBurstAndExtremeTotalWithUndo() {
        var nowMs = 10_000L
        val engine = EasterEggEngine(clockMs = { nowMs })

        assertNull(engine.onHydrationLogged(todayCount = 1, dailyTarget = 8))
        nowMs += 1_000L
        assertNull(engine.onHydrationLogged(todayCount = 2, dailyTarget = 8))
        nowMs += 1_000L
        assertNull(engine.onHydrationLogged(todayCount = 3, dailyTarget = 8))
        nowMs += 1_000L
        val burst = engine.onHydrationLogged(todayCount = 4, dailyTarget = 8)
        assertNotNull(burst)
        assertEquals(EasterEggId.HYDRATION_FLOOD, burst!!.id)
        assertTrue(burst.hasUndoAction)
        assertTrue(burst.surgeHydrationWave)
        assertEquals(EasterEggSoundCue.HYDRATION_FLOOD_ARPEGGIO, burst.soundCue)

        // After cooldown, extreme total >= max(2x target, 16) fires aquarium line
        nowMs += EasterEggEngine.BURST_COOLDOWN_MS + 1_000L
        val extreme = engine.onHydrationLogged(todayCount = 16, dailyTarget = 8)
        assertNotNull(extreme)
        assertEquals("At this point you are legally an aquarium.", extreme!!.message)
    }

    @Test
    fun pokeThePresenceMatchesPostureAndEnforcesWindow() {
        var nowMs = 5_000L
        val engine = EasterEggEngine(clockMs = { nowMs })

        repeat(4) {
            assertNull(engine.onPresencePoked(PresencePosture.WILTING))
            nowMs += 500L
        }
        val wiltingHit = engine.onPresencePoked(PresencePosture.WILTING)
        assertNotNull(wiltingHit)
        assertEquals(EasterEggId.POKE_THE_PRESENCE, wiltingHit!!.id)
        assertTrue(wiltingHit.presenceStubbornUpright)
        assertEquals("Nice try. Finish a habit to actually revive it.", wiltingHit.message)

        // Reset cooldown and verify THRIVING orbit response
        engine.resetCooldowns()
        repeat(4) {
            assertNull(engine.onPresencePoked(PresencePosture.THRIVING))
            nowMs += 200L
        }
        val thrivingHit = engine.onPresencePoked(PresencePosture.THRIVING)
        assertNotNull(thrivingHit)
        assertTrue(thrivingHit!!.presenceDotOrbit)
        assertEquals("Still locked in. Stop poking the architecture.", thrivingHit.message)

        // Slow pokes exceeding 3s window do not trigger
        engine.resetCooldowns()
        repeat(6) {
            assertNull(engine.onPresencePoked(PresencePosture.RESTING))
            nowMs += 1_000L
        }
    }

    @Test
    fun chronicSnoozerEscalatesAtThreeAndFive() {
        var nowMs = 0L
        val engine = EasterEggEngine(clockMs = { nowMs })

        assertNull(engine.onHabitSnoozed(habitId = 2L, snoozeCountToday = 2))
        val third = engine.onHabitSnoozed(habitId = 2L, snoozeCountToday = 3)
        assertNotNull(third)
        assertEquals("Third snooze. This is now a negotiation.", third!!.message)
        assertEquals(EasterEggSoundCue.LOW_WOOD_THUD, third.soundCue)

        assertNull(engine.onHabitSnoozed(habitId = 2L, snoozeCountToday = 5))
        nowMs += EasterEggEngine.BURST_COOLDOWN_MS + 100L
        val fifth = engine.onHabitSnoozed(habitId = 2L, snoozeCountToday = 5)
        assertNotNull(fifth)
        assertEquals("At this point the alarm is just background music.", fifth!!.message)
    }

    @Test
    fun nightOwlFiresOnlyOncePerNightInsideWindow() {
        val engine = EasterEggEngine()
        val nightDate = LocalDate.of(2026, 12, 30)

        assertNull(engine.onCheckNightOwl(nightDate, LocalTime.of(1, 59)))
        assertNull(engine.onCheckNightOwl(nightDate, LocalTime.of(4, 31)))

        val hit = engine.onCheckNightOwl(nightDate, LocalTime.of(2, 15))
        assertNotNull(hit)
        assertEquals(EasterEggId.NIGHT_OWL, hit!!.id)
        assertTrue(hit.nightOwlGlow)
        assertNull(engine.onCheckNightOwl(nightDate, LocalTime.of(3, 10)))

        // Next night triggers again
        assertNotNull(engine.onCheckNightOwl(nightDate.plusDays(1), LocalTime.of(2, 0)))
    }

    @Test
    fun themeDjBranchesForOledAndNonOled() {
        var nowMs = 0L
        val engine = EasterEggEngine(clockMs = { nowMs })

        repeat(5) {
            assertNull(engine.onThemeOrGlassChanged(isOledTheme = true))
            nowMs += 800L
        }
        val oledHit = engine.onThemeOrGlassChanged(isOledTheme = true)
        assertNotNull(oledHit)
        assertEquals("Still OLED. Let's be honest.", oledHit!!.message)

        nowMs += EasterEggEngine.BURST_COOLDOWN_MS + 500L
        repeat(5) {
            assertNull(engine.onThemeOrGlassChanged(isOledTheme = false))
            nowMs += 800L
        }
        val otherHit = engine.onThemeOrGlassChanged(isOledTheme = false)
        assertNotNull(otherHit)
        assertEquals("Interior decorator mode active.", otherHit!!.message)
    }

    @Test
    fun cleanSweepRequiresZeroSnoozesAndFiresOncePerDay() {
        val engine = EasterEggEngine()

        assertNull(
            engine.onEvaluateCleanSweep(
                dateKey = "2026-12-30",
                completedScheduledCount = 4,
                totalScheduledCount = 4,
                hydrationLogged = 8,
                hydrationTarget = 8,
                totalSnoozesToday = 1,
            ),
        )
        assertNull(
            engine.onEvaluateCleanSweep(
                dateKey = "2026-12-30",
                completedScheduledCount = 3,
                totalScheduledCount = 4,
                hydrationLogged = 8,
                hydrationTarget = 8,
                totalSnoozesToday = 0,
            ),
        )

        val sweep = engine.onEvaluateCleanSweep(
            dateKey = "2026-12-30",
            completedScheduledCount = 4,
            totalScheduledCount = 4,
            hydrationLogged = 8,
            hydrationTarget = 8,
            totalSnoozesToday = 0,
        )
        assertNotNull(sweep)
        assertEquals(EasterEggId.CLEAN_SWEEP, sweep!!.id)
        assertTrue(sweep.cleanSweepRipple)
        assertTrue(sweep.useAmbientBadge)
        assertEquals(EasterEggSoundCue.CLEAN_SWEEP_BLOOM, sweep.soundCue)

        // Same day: suppressed
        assertNull(
            engine.onEvaluateCleanSweep(
                dateKey = "2026-12-30",
                completedScheduledCount = 4,
                totalScheduledCount = 4,
                hydrationLogged = 8,
                hydrationTarget = 8,
                totalSnoozesToday = 0,
            ),
        )
        // Reset cooldowns unlocks it immediately
        engine.resetCooldowns()
        assertNotNull(
            engine.onEvaluateCleanSweep(
                dateKey = "2026-12-30",
                completedScheduledCount = 4,
                totalScheduledCount = 4,
                hydrationLogged = 8,
                hydrationTarget = 8,
                totalSnoozesToday = 0,
            ),
        )
    }

    @Test
    fun discoveryPersistsWithoutDuplicateNewFlag() {
        val engine = EasterEggEngine(initialDiscovered = setOf(EasterEggId.NIGHT_OWL.name))
        assertEquals(setOf(EasterEggId.NIGHT_OWL), engine.getDiscoveredIds())
        val repeat = engine.onCheckNightOwl(LocalDate.of(2026, 12, 30), LocalTime.of(2, 30))
        assertNotNull(repeat)
        assertFalse(repeat!!.newlyDiscovered)
    }
}
