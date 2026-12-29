package com.inhabit.app

import com.inhabit.app.core.update.ReleaseHighlightsRegistry
import com.inhabit.app.data.preferences.UserPreferencesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewAndDevLabTest {

    @Test
    fun whatsNewTrigger_skipsFreshInstall_showsOnUpgrade_hidesAfterDismiss() {
        val currentVersion = 5

        // Not onboarded yet -> never show What's New
        assertFalse(
            UserPreferencesRepository.shouldShowWhatsNew(
                onboardingCompleted = false,
                lastSeenVersionCode = 0,
                currentVersionCode = currentVersion,
            ),
        )

        // Fresh install after onboarding saves lastSeenVersionCode = currentVersion -> false
        assertFalse(
            UserPreferencesRepository.shouldShowWhatsNew(
                onboardingCompleted = true,
                lastSeenVersionCode = currentVersion,
                currentVersionCode = currentVersion,
            ),
        )

        // Existing user upgrading from version 4 -> 5 -> true
        assertTrue(
            UserPreferencesRepository.shouldShowWhatsNew(
                onboardingCompleted = true,
                lastSeenVersionCode = 4,
                currentVersionCode = currentVersion,
            ),
        )

        // Existing user with default 0 upgrading to 5 -> true
        assertTrue(
            UserPreferencesRepository.shouldShowWhatsNew(
                onboardingCompleted = true,
                lastSeenVersionCode = 0,
                currentVersionCode = currentVersion,
            ),
        )

        // After dismissing (lastSeenVersionCode updated to currentVersion) -> false
        assertFalse(
            UserPreferencesRepository.shouldShowWhatsNew(
                onboardingCompleted = true,
                lastSeenVersionCode = currentVersion,
                currentVersionCode = currentVersion,
            ),
        )
    }

    @Test
    fun fiveTapDeveloperLabUnlock_tracksTapsAndFeedbackAccurately() {
        var taps = 0
        var unlocked = false

        val tap1 = UserPreferencesRepository.evaluateDevLabTap(taps, unlocked)
        taps = tap1.newTapCount
        unlocked = tap1.unlocked
        assertEquals(1, taps)
        assertFalse(unlocked)
        assertNull(tap1.feedbackMessage)

        val tap2 = UserPreferencesRepository.evaluateDevLabTap(taps, unlocked)
        taps = tap2.newTapCount
        unlocked = tap2.unlocked
        assertEquals(2, taps)
        assertFalse(unlocked)
        assertNull(tap2.feedbackMessage)

        val tap3 = UserPreferencesRepository.evaluateDevLabTap(taps, unlocked)
        taps = tap3.newTapCount
        unlocked = tap3.unlocked
        assertEquals(3, taps)
        assertFalse(unlocked)
        assertEquals("2 more taps for Developer Lab", tap3.feedbackMessage)

        val tap4 = UserPreferencesRepository.evaluateDevLabTap(taps, unlocked)
        taps = tap4.newTapCount
        unlocked = tap4.unlocked
        assertEquals(4, taps)
        assertFalse(unlocked)
        assertEquals("1 more tap for Developer Lab", tap4.feedbackMessage)

        val tap5 = UserPreferencesRepository.evaluateDevLabTap(taps, unlocked)
        assertEquals(5, tap5.newTapCount)
        assertTrue(tap5.unlocked)
        assertTrue(tap5.justUnlocked)
        assertEquals("Developer Lab unlocked", tap5.feedbackMessage)

        val extraTap = UserPreferencesRepository.evaluateDevLabTap(tap5.newTapCount, alreadyUnlocked = true)
        assertTrue(extraTap.unlocked)
        assertFalse(extraTap.justUnlocked)
        assertEquals("Developer Lab is already unlocked", extraTap.feedbackMessage)
    }

    @Test
    fun releaseHighlightsRegistry_containsSixCuratedItemsForCurrentVersion() {
        val entry = ReleaseHighlightsRegistry.highlightsForVersion(5)
        assertEquals(5, entry.versionCode)
        assertEquals("1.3.0", entry.versionName)
        assertEquals(6, entry.items.size)
        assertTrue(entry.items.any { it.title == "Linked Habits" })
        assertTrue(entry.items.any { it.title == "Quiet Windows (Sleep & College)" })
        assertTrue(entry.items.any { it.title == "Direct In-App Updates" })
    }
}
