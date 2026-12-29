package com.inhabit.app

import com.inhabit.app.data.preferences.AccentPalette
import com.inhabit.app.data.preferences.GlassStyle
import com.inhabit.app.data.preferences.UserPreferences
import com.inhabit.app.data.preferences.UserPreferencesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class GlassStyleMigrationTest {

    @Test
    fun legacyFrostedAndClearMigrateToTranslucent() {
        assertEquals(GlassStyle.TRANSLUCENT, UserPreferencesRepository.parseGlassStyle("FROSTED"))
        assertEquals(GlassStyle.TRANSLUCENT, UserPreferencesRepository.parseGlassStyle("CLEAR"))
    }

    @Test
    fun legacyTransparentMigratesToLiquidGlass() {
        assertEquals(GlassStyle.LIQUID_GLASS, UserPreferencesRepository.parseGlassStyle("TRANSPARENT"))
    }

    @Test
    fun currentGlassValuesAndFallbackParseCleanly() {
        assertEquals(GlassStyle.SOLID, UserPreferencesRepository.parseGlassStyle("SOLID"))
        assertEquals(GlassStyle.TRANSLUCENT, UserPreferencesRepository.parseGlassStyle("TRANSLUCENT"))
        assertEquals(GlassStyle.LIQUID_GLASS, UserPreferencesRepository.parseGlassStyle("LIQUID_GLASS"))
        assertEquals(GlassStyle.TRANSLUCENT, UserPreferencesRepository.parseGlassStyle(null))
        assertEquals(GlassStyle.TRANSLUCENT, UserPreferencesRepository.parseGlassStyle("UNKNOWN"))
    }

    @Test
    fun legacyOrionPaletteMigratesToIris() {
        assertEquals(AccentPalette.IRIS, UserPreferencesRepository.parseAccentPalette("ORION"))
        assertEquals(AccentPalette.IRIS, UserPreferencesRepository.parseAccentPalette("IRIS"))
        assertEquals(AccentPalette.OCEAN, UserPreferencesRepository.parseAccentPalette("OCEAN"))
        assertEquals(AccentPalette.IRIS, UserPreferencesRepository.parseAccentPalette(null))
        assertEquals(AccentPalette.IRIS, UserPreferencesRepository.parseAccentPalette("UNKNOWN"))
    }

    @Test
    fun liquidGlassMicroBlurDefaultsAreConservativeAndSafe() {
        val defaults = UserPreferences()
        assertFalse(defaults.liquidGlassMicroBlurEnabled)
        assertEquals(2.5f, defaults.liquidGlassMicroBlurDp, 0.001f)

        val (offEnabled, offDp) = UserPreferencesRepository.resolveMicroBlurUpdate(0.0f)
        assertFalse(offEnabled)
        assertEquals(0.0f, offDp, 0.001f)

        val (onEnabled, onDp) = UserPreferencesRepository.resolveMicroBlurUpdate(2.5f)
        assertEquals(true, onEnabled)
        assertEquals(2.5f, onDp, 0.001f)

        val (clampedEnabled, clampedDp) = UserPreferencesRepository.resolveMicroBlurUpdate(12.0f)
        assertEquals(true, clampedEnabled)
        assertEquals(6.0f, clampedDp, 0.001f)
    }
}
