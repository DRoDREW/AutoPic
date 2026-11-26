package com.autopic.app

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.autoPicPreferences: DataStore<Preferences> by preferencesDataStore(
    name = "autopic_preferences"
)

data class AppPreferences(
    val onboardingComplete: Boolean = false,
    val darkThemeEnabled: Boolean = false
)

interface AppPreferencesRepository {
    val preferences: Flow<AppPreferences>

    suspend fun completeOnboarding()
    suspend fun setDarkThemeEnabled(enabled: Boolean)
}

class DataStoreAppPreferencesRepository(
    context: Context
) : AppPreferencesRepository {
    private val dataStore = context.applicationContext.autoPicPreferences

    override val preferences: Flow<AppPreferences> = dataStore.data.map { stored ->
        AppPreferences(
            onboardingComplete = stored[ONBOARDING_COMPLETE] ?: false,
            darkThemeEnabled = stored[DARK_THEME_ENABLED] ?: false
        )
    }

    override suspend fun completeOnboarding() {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETE] = true
        }
    }

    override suspend fun setDarkThemeEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[DARK_THEME_ENABLED] = enabled
        }
    }

    private companion object {
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val DARK_THEME_ENABLED = booleanPreferencesKey("dark_theme_enabled")
    }
}
