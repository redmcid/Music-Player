package com.redmcid.musicplayer.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.redmcid.musicplayer.R
import com.redmcid.musicplayer.data.AppPreferences
import com.redmcid.musicplayer.data.PlayerSettings
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.delay

private data class Palette(
    val lightBackground: Color,
    val lightContainer: Color,
    val lightSecondary: Color,
    val lightPrimary: Color,
    val darkBackground: Color,
    val darkContainer: Color,
    val darkSecondary: Color,
    val darkPrimary: Color
)

private val palettes = mapOf(
    "red" to Palette(
        Color(0xFFFEEAEB), Color(0xFFFF969A), Color(0xFFFF7A7B), Color(0xFFD7595A),
        Color(0xFF1F1211), Color(0xFF4C2A29), Color(0xFF8A4847), Color(0xFFE98481)
    ),
    "green" to Palette(
        Color(0xFFEAFDEA), Color(0xFFADE6B0), Color(0xFF73C67A), Color(0xFF41AA50),
        Color(0xFF101910), Color(0xFF213A23), Color(0xFF35673A), Color(0xFF66B26D)
    ),
    "blue" to Palette(
        Color(0xFFE6FFFF), Color(0xFFC0DAFF), Color(0xFF7FB3FF), Color(0xFF4385F5),
        Color(0xFF101620), Color(0xFF25344E), Color(0xFF3E5C8F), Color(0xFF73A2EF)
    ),
    "mono" to Palette(
        Color(0xFFF4F4F4), Color(0xFFD4D4D4), Color(0xFFAAAAAA), Color(0xFF2E2E2E),
        Color(0xFF141414), Color(0xFF333333), Color(0xFF5B5B5B), Color(0xFFE0E0E0)
    )
)

private val GoogleSansFamily = FontFamily(
    Font(R.font.google_sans_regular, FontWeight.Normal),
    Font(R.font.google_sans_bold, FontWeight.Bold)
)

@Composable
fun MusicPlayerTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context) }
    val settings by preferences.settings.collectAsState(initial = PlayerSettings())
    val systemDark = isSystemInDarkTheme()
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    val darkStartMinutes = (if (settings.flexMode) settings.darkStartMinutes else 18 * 60).coerceIn(0, 1439)
    val darkEndMinutes = (if (settings.flexMode) settings.darkEndMinutes else 6 * 60).coerceIn(0, 1439)
    val darkStart = LocalTime.of(darkStartMinutes / 60, darkStartMinutes % 60)
    val darkEnd = LocalTime.of(darkEndMinutes / 60, darkEndMinutes % 60)
    LaunchedEffect(settings.themeMode, settings.flexMode, settings.darkStartMinutes, settings.darkEndMinutes) {
        while (settings.themeMode == "auto") {
            val now = LocalDateTime.now()
            currentTime = now.toLocalTime()
            val nextTransition = if (darkStart == darkEnd) {
                null
            } else {
                listOf(darkStart, darkEnd)
                    .map { time ->
                        LocalDateTime.of(now.toLocalDate(), time)
                            .let { if (it.isAfter(now)) it else it.plusDays(1) }
                    }
                    .minOrNull()
            }
            val untilTransition = nextTransition?.let { Duration.between(now, it).toMillis() }
                ?: 60_000L
            delay(minOf(untilTransition.coerceAtLeast(1L), 60_000L))
        }
    }
    val dark = when (settings.themeMode) {
        "light" -> false
        "dark" -> true
        "auto" -> isDarkTime(currentTime, darkStart, darkEnd)
        else -> systemDark
    }

    val colors = if (settings.palette == "dynamic" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        val palette = palettes[settings.palette] ?: palettes.getValue("blue")
        palette.colorScheme(dark)
    }
    val typography = if (settings.fontMode == "google") Typography().withFamily(GoogleSansFamily) else Typography()
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

private fun Typography.withFamily(family: FontFamily): Typography = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family)
)

private fun Palette.colorScheme(dark: Boolean) = if (dark) {
    val background = darkBackground
    val container = darkContainer
    val onSurface = Color(0xFFF5F5F5)
    val onSurfaceVariant = Color(0xFFD6D6D6)
    darkColorScheme(
        primary = darkPrimary,
        onPrimary = background,
        primaryContainer = container,
        onPrimaryContainer = onSurface,
        inversePrimary = lightPrimary,
        secondary = darkSecondary,
        onSecondary = Color.White,
        secondaryContainer = container,
        onSecondaryContainer = onSurface,
        tertiary = darkSecondary,
        onTertiary = Color.White,
        tertiaryContainer = container,
        onTertiaryContainer = onSurface,
        background = background,
        onBackground = onSurface,
        surface = background,
        onSurface = onSurface,
        surfaceVariant = lerp(background, container, 0.6f),
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = darkPrimary,
        inverseSurface = lightBackground,
        inverseOnSurface = Color(0xFF171717),
        outline = darkSecondary,
        outlineVariant = lerp(background, container, 0.8f),
        surfaceDim = background,
        surfaceBright = lerp(background, container, 0.2f),
        surfaceContainerLowest = background,
        surfaceContainerLow = lerp(background, container, 0.25f),
        surfaceContainer = lerp(background, container, 0.4f),
        surfaceContainerHigh = lerp(background, container, 0.6f),
        surfaceContainerHighest = lerp(background, container, 0.8f)
    )
} else {
    val background = lightBackground
    val container = lightContainer
    val onSurface = Color(0xFF171717)
    val onSurfaceVariant = Color(0xFF454545)
    lightColorScheme(
        primary = lightPrimary,
        onPrimary = if (lightPrimary.luminance() < 0.18f) Color.White else onSurface,
        primaryContainer = container,
        onPrimaryContainer = onSurface,
        inversePrimary = darkPrimary,
        secondary = lightSecondary,
        onSecondary = onSurface,
        secondaryContainer = container,
        onSecondaryContainer = onSurface,
        tertiary = lightSecondary,
        onTertiary = onSurface,
        tertiaryContainer = container,
        onTertiaryContainer = onSurface,
        background = background,
        onBackground = onSurface,
        surface = background,
        onSurface = onSurface,
        surfaceVariant = lerp(background, container, 0.6f),
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = lightPrimary,
        inverseSurface = darkBackground,
        inverseOnSurface = Color.White,
        outline = lightSecondary,
        outlineVariant = lerp(background, container, 0.8f),
        surfaceDim = background,
        surfaceBright = lerp(background, container, 0.1f),
        surfaceContainerLowest = background,
        surfaceContainerLow = lerp(background, container, 0.25f),
        surfaceContainer = lerp(background, container, 0.4f),
        surfaceContainerHigh = lerp(background, container, 0.6f),
        surfaceContainerHighest = lerp(background, container, 0.8f)
    )
}

private fun isDarkTime(time: LocalTime, start: LocalTime, end: LocalTime): Boolean = when {
    start == end -> false
    start.isBefore(end) -> !time.isBefore(start) && time.isBefore(end)
    else -> !time.isBefore(start) || time.isBefore(end)
}
