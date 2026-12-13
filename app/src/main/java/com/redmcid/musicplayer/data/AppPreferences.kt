package com.redmcid.musicplayer.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "player_settings")

data class PlayerSettings(
    val themeMode: String = "system",
    val palette: String = "blue",
    val appIcon: String = "blue"
)

class AppPreferences(private val context: Context) {
    val settings = context.settingsStore.data.map { preferences ->
        PlayerSettings(
            themeMode = preferences[stringPreferencesKey("theme_mode")] ?: "system",
            palette = preferences[stringPreferencesKey("palette")] ?: "blue",
            appIcon = preferences[stringPreferencesKey("app_icon")] ?: "blue"
        )
    }

    suspend fun setThemeMode(value: String) {
        context.settingsStore.edit { it[stringPreferencesKey("theme_mode")] = value }
    }

    suspend fun setPalette(value: String) {
        context.settingsStore.edit { it[stringPreferencesKey("palette")] = value }
    }

    suspend fun setAppIcon(value: String) {
        context.settingsStore.edit { it[stringPreferencesKey("app_icon")] = value }
    }
}
