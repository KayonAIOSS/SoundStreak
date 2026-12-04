package com.kayo.soundstreak

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList

// Dark only. OLED black, light-blue accent.
val Black = Color(0xFF000000)
val Card = Color(0xFF0A0C0D)
val Line = Color(0xFF1C2A31)
val Ink = Color(0xFFEAEEF0)
val Muted = Color(0xFF8B979D)
val Accent = Color(0xFF5CD6FF)
val AccentDeep = Color(0xFF0E3A4A)

val FitSame = Color(0xFF6EE7A8)
val FitClose = Color(0xFFF5C451)
val FitBranch = Color(0xFFFF8FC7)
val FitOdd = Color(0xFFFF6B6B)

fun Fit.color() = when (this) {
    Fit.SAME -> FitSame
    Fit.CLOSE -> FitClose
    Fit.BRANCH -> FitBranch
    Fit.ODD -> FitOdd
}

/** Japanese glyph shapes for kanji (otherwise an English-locale phone may pick Chinese forms). */
private val ja = LocaleList("ja-JP")
private fun TextStyle.jp() = copy(localeList = ja)

@Composable
fun SoundStreakTheme(content: @Composable () -> Unit) {
    val base = Typography()
    val typography = Typography(
        displayLarge = base.displayLarge.jp(), displayMedium = base.displayMedium.jp(), displaySmall = base.displaySmall.jp(),
        headlineLarge = base.headlineLarge.jp(), headlineMedium = base.headlineMedium.jp(), headlineSmall = base.headlineSmall.jp(),
        titleLarge = base.titleLarge.jp(), titleMedium = base.titleMedium.jp(), titleSmall = base.titleSmall.jp(),
        bodyLarge = base.bodyLarge.jp(), bodyMedium = base.bodyMedium.jp(), bodySmall = base.bodySmall.jp(),
        labelLarge = base.labelLarge.jp(), labelMedium = base.labelMedium.jp(), labelSmall = base.labelSmall.jp(),
    )
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent, onPrimary = Black,
            primaryContainer = AccentDeep, onPrimaryContainer = Accent,
            secondary = Accent, onSecondary = Black,
            secondaryContainer = AccentDeep, onSecondaryContainer = Accent,
            background = Black, onBackground = Ink,
            surface = Black, onSurface = Ink,
            surfaceVariant = Card, onSurfaceVariant = Muted,
            surfaceContainer = Black, surfaceContainerLow = Black, surfaceContainerHigh = Card,
            surfaceContainerHighest = Card, surfaceContainerLowest = Black,
            outline = Line, outlineVariant = Line,
            error = FitOdd,
        ),
        typography = typography,
        content = content,
    )
}
