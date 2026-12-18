package com.redmcid.musicplayer.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "player_settings")

data class PlayerSettings(
    val themeMode: String = "system",
    val palette: String = "blue",
    val appIcon: String = "blue",
    val fontMode: String = "system",
    val flexMode: Boolean = false,
    val darkStartMinutes: Int = 18 * 60,
    val darkEndMinutes: Int = 6 * 60,
    val enableGifBanner: Boolean = true,
    val enableRosetteSpin: Boolean = true,
    val enableReactiveWave: Boolean = true
)

class AppPreferences(private val context: Context) {
    val settings = context.settingsStore.data.map { preferences ->
        PlayerSettings(
            themeMode = preferences[stringPreferencesKey("theme_mode")] ?: "system",
            palette = preferences[stringPreferencesKey("palette")] ?: "blue",
            appIcon = preferences[stringPreferencesKey("app_icon")] ?: "blue",
            fontMode = preferences[stringPreferencesKey("font_mode")] ?: "system",
            flexMode = preferences[booleanPreferencesKey("flex_mode")] ?: false,
            darkStartMinutes = preferences[intPreferencesKey("dark_start_minutes")] ?: 18 * 60,
            darkEndMinutes = preferences[intPreferencesKey("dark_end_minutes")] ?: 6 * 60,
            enableGifBanner = preferences[booleanPreferencesKey("enable_gif_banner")] ?: true,
            enableRosetteSpin = preferences[booleanPreferencesKey("enable_rosette_spin")] ?: true,
            enableReactiveWave = preferences[booleanPreferencesKey("enable_reactive_wave")] ?: true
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

    suspend fun setFontMode(value: String) {
        context.settingsStore.edit { it[stringPreferencesKey("font_mode")] = value }
    }

    suspend fun setFlexMode(value: Boolean) {
        context.settingsStore.edit { it[booleanPreferencesKey("flex_mode")] = value }
    }

    suspend fun setDarkStartMinutes(value: Int) {
        context.settingsStore.edit { it[intPreferencesKey("dark_start_minutes")] = value }
    }

    suspend fun setDarkEndMinutes(value: Int) {
        context.settingsStore.edit { it[intPreferencesKey("dark_end_minutes")] = value }
    }

    suspend fun setEnableGifBanner(value: Boolean) {
        context.settingsStore.edit { it[booleanPreferencesKey("enable_gif_banner")] = value }
    }

    suspend fun setEnableRosetteSpin(value: Boolean) {
        context.settingsStore.edit { it[booleanPreferencesKey("enable_rosette_spin")] = value }
    }

    suspend fun setEnableReactiveWave(value: Boolean) {
        context.settingsStore.edit { it[booleanPreferencesKey("enable_reactive_wave")] = value }
    }
}
