package com.inhabit.app

import com.inhabit.app.core.designsystem.motion.MotionMath
import com.inhabit.app.data.local.FrequencyType
import com.inhabit.app.data.local.HabitEntity
import com.inhabit.app.data.local.entity.QuietWindowEntity
import com.inhabit.app.data.preferences.PerformanceMode
import com.inhabit.app.data.repository.InhabitRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InhabitMotionTest {

    @Test
    fun velocityToTiltDegreesClampsAndRejectsNonFinite() {
        assertEquals(0f, MotionMath.velocityToTiltDegrees(0f), 0.0001f)
        assertEquals(MotionMath.MAX_TILT_DEG, MotionMath.velocityToTiltDegrees(99_999f), 0.0001f)
        assertEquals(-MotionMath.MAX_TILT_DEG, MotionMath.velocityToTiltDegrees(-99_999f), 0.0001f)
        assertEquals(9f, MotionMath.velocityToTiltDegrees(500f), 0.0001f)
        assertEquals(0f, MotionMath.velocityToTiltDegrees(Float.NaN), 0.0001f)
        assertEquals(0f, MotionMath.velocityToTiltDegrees(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0f, MotionMath.velocityToTiltDegrees(Float.NEGATIVE_INFINITY), 0.0001f)
        // Collapses to zero under reduced motion
        assertEquals(0f, MotionMath.velocityToTiltDegrees(5_000f, reducedMotion = true), 0.0001f)
        assertTrue(MotionMath.isZeroTilt(MotionMath.velocityToTiltDegrees(5_000f, reducedMotion = true)))
    }

    @Test
    fun stackingBannersCapAtThreeAndCompressDepth() {
        val capped = MotionMath.capVisibleBanners(listOf("b1", "b2", "b3", "b4", "b5"))
        assertEquals(listOf("b3", "b4", "b5"), capped)

        val front = MotionMath.bannerTransformForIndex(index = 2, totalCount = 3, reducedMotion = false)
        val mid = MotionMath.bannerTransformForIndex(index = 1, totalCount = 3, reducedMotion = false)
        val back = MotionMath.bannerTransformForIndex(index = 0, totalCount = 3, reducedMotion = false)

        assertEquals(0, front.depth)
        assertEquals(1.0f, front.scale, 0.0001f)
        assertEquals(0f, front.translationYDp, 0.0001f)
        assertEquals(1.0f, front.alpha, 0.0001f)

        assertEquals(1, mid.depth)
        assertEquals(0.92f, mid.scale, 0.0001f)
        assertEquals(-14f, mid.translationYDp, 0.0001f)
        assertEquals(0.78f, mid.alpha, 0.0001f)

        assertEquals(2, back.depth)
        assertEquals(0.84f, back.scale, 0.0001f)
        assertEquals(-26f, back.translationYDp, 0.0001f)
        assertEquals(0.52f, back.alpha, 0.0001f)

        // Reduced motion disables scale compression while preserving alpha/stack ordering
        val midReduced = MotionMath.bannerTransformForIndex(index = 1, totalCount = 3, reducedMotion = true)
        assertEquals(1.0f, midReduced.scale, 0.0001f)
    }

    @Test
    fun reducedMotionDisablesContinuousLoopsAndSwitchStretch() {
        assertTrue(MotionMath.isReducedMotion(disableAnimations = true, PerformanceMode.AUTO, 1.0f))
        assertTrue(MotionMath.isReducedMotion(disableAnimations = false, PerformanceMode.LITE, 1.0f))
        assertTrue(MotionMath.isReducedMotion(disableAnimations = false, PerformanceMode.AUTO, 0.0f))
        assertFalse(MotionMath.isReducedMotion(disableAnimations = false, PerformanceMode.AUTO, 1.0f))
        assertFalse(MotionMath.isReducedMotion(disableAnimations = false, PerformanceMode.BALANCED, Float.NaN))

        assertTrue(MotionMath.shouldRunContinuousLoop(reducedMotion = false))
        assertFalse(MotionMath.shouldRunContinuousLoop(reducedMotion = true))

        assertEquals(1.0f, MotionMath.safeSwitchStretch(0f), 0.0001f)
        assertEquals(1.18f, MotionMath.safeSwitchStretch(0.5f), 0.0001f)
        assertEquals(1.0f, MotionMath.safeSwitchStretch(1f), 0.0001f)
        assertEquals(1.0f, MotionMath.safeSwitchStretch(0.5f, reducedMotion = true), 0.0001f)
        assertEquals(1.0f, MotionMath.safeSwitchStretch(Float.NaN), 0.0001f)

        assertEquals(1.0f, MotionMath.safeSwitchSquashY(0f), 0.0001f)
        assertEquals(0.90f, MotionMath.safeSwitchSquashY(0.5f), 0.0001f)
        assertEquals(1.0f, MotionMath.safeSwitchSquashY(1f), 0.0001f)
        assertEquals(1.0f, MotionMath.safeSwitchSquashY(0.5f, reducedMotion = true), 0.0001f)
    }

    @Test
    fun persistHabitAndQuietWindowOrderUpdatesSortOrder() = runTest {
        val dao = InMemoryInhabitDao()
        val repo = InhabitRepository(
            dao = dao,
            shieldDao = InMemoryShieldRuleDao(),
            frozenDao = InMemoryFrozenReminderDao(),
            quietWindowDao = InMemoryQuietWindowDao(),
        )

        val h1 = repo.saveHabit(HabitEntity(title = "Wake Up", frequencyType = FrequencyType.DAILY.name, sortOrder = 0))
        val h2 = repo.saveHabit(HabitEntity(title = "Stretch", frequencyType = FrequencyType.DAILY.name, sortOrder = 1))
        val h3 = repo.saveHabit(HabitEntity(title = "Journal", frequencyType = FrequencyType.DAILY.name, sortOrder = 2))

        repo.persistHabitOrder(listOf(h3, h1, h2))

        val reloaded = repo.getAllHabitsOnce()
        assertEquals(listOf(h3, h1, h2), reloaded.map { it.id })
        assertEquals(listOf(0, 1, 2), reloaded.map { it.sortOrder })

        val q1 = repo.saveQuietWindow(QuietWindowEntity(name = "Sleep", startMinuteOfDay = 1410, endMinuteOfDay = 420, sortOrder = 0))
        val q2 = repo.saveQuietWindow(QuietWindowEntity(name = "College", startMinuteOfDay = 540, endMinuteOfDay = 960, sortOrder = 1))
        repo.persistQuietWindowOrder(listOf(q2, q1))

        val reloadedQuiet = repo.getAllQuietWindowsOnce()
        assertEquals(listOf(q2, q1), reloadedQuiet.map { it.id })
        assertEquals(listOf(0, 1), reloadedQuiet.map { it.sortOrder })
    }
}
