package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appPreferencesStore: DataStore<Preferences> by preferencesDataStore(
    name = "batch_renamer_prefs"
)

class ThemePreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")

    // Light mode is the default
    val isDarkMode: Flow<Boolean> = context.appPreferencesStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.appPreferencesStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }
}
