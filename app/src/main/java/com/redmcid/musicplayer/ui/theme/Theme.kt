package com.redmcid.musicplayer.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.redmcid.musicplayer.data.AppPreferences
import com.redmcid.musicplayer.data.PlayerSettings

private data class Palette(val lightPrimary: Color, val lightContainer: Color, val darkPrimary: Color, val darkContainer: Color)

private val palettes = mapOf(
    "blue" to Palette(Color(0xFF416887), Color(0xFFD4E8FA), Color(0xFFA8C9E8), Color(0xFF294863)),
    "red" to Palette(Color(0xFF98565A), Color(0xFFFFDAD9), Color(0xFFFFB3B2), Color(0xFF633B3E)),
    "green" to Palette(Color(0xFF496653), Color(0xFFD1E8D4), Color(0xFFB5D3B9), Color(0xFF304B39)),
    "mono" to Palette(Color(0xFF45464A), Color(0xFFE2E2E6), Color(0xFFC6C6CA), Color(0xFF45464A))
)

@Composable
fun MusicPlayerTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context) }
    val settings by preferences.settings.collectAsState(initial = PlayerSettings())
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }

    val colors = if (settings.palette == "dynamic" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        val palette = palettes[settings.palette] ?: palettes.getValue("blue")
        if (dark) {
            darkColorScheme(
                primary = palette.darkPrimary,
                onPrimary = Color(0xFF10202D),
                primaryContainer = palette.darkContainer,
                secondary = palette.darkPrimary,
                tertiary = palette.darkPrimary
            )
        } else {
            lightColorScheme(
                primary = palette.lightPrimary,
                onPrimary = Color.White,
                primaryContainer = palette.lightContainer,
                secondary = palette.lightPrimary,
                tertiary = palette.lightPrimary
            )
        }
    }
    MaterialTheme(colorScheme = colors, content = content)
}
