package com.inhabit.app.core.easteregg

import com.inhabit.app.data.preferences.UserPreferencesRepository

/**
 * Coordinates persistence of discovered curiosities inside DataStore without
 * exposing any trigger hints in the UI.
 */
class EasterEggPreferences(private val prefsRepo: UserPreferencesRepository) {

    suspend fun recordDiscovered(id: EasterEggId) {
        prefsRepo.recordDiscoveredCuriosity(id.name)
    }

    suspend fun clearAllDiscovered() {
        prefsRepo.clearDiscoveredCuriosities()
    }
}
