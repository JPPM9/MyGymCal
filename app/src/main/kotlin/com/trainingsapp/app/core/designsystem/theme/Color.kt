package com.trainingsapp.app.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Design-System „Gedecktes Amber“ (Mockup Etappe 3): neutrale, leicht warme Steingrau-Flächen,
// Amber nur für Aktionen, Auswahl und Fortschritt. Alle Textkombinationen ≥ 4,5:1 (WCAG AA).
// Flächenstufen: background → surfaceContainerLow (Karten) → surfaceContainerHigh (erhöht/Eingaben).

internal val LightColors = lightColorScheme(
    primary = Color(0xFF8A5A00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFBE4BC),
    onPrimaryContainer = Color(0xFF4A3000),
    inversePrimary = Color(0xFFF0B65A),
    secondary = Color(0xFF6B5D4B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE4BC),
    onSecondaryContainer = Color(0xFF4A3000),
    tertiary = Color(0xFF2B7A4B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE3F2E8),
    onTertiaryContainer = Color(0xFF0E3B22),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF5F3EF),
    onBackground = Color(0xFF1D1B18),
    surface = Color(0xFFF5F3EF),
    onSurface = Color(0xFF1D1B18),
    surfaceVariant = Color(0xFFEEEBE6),
    onSurfaceVariant = Color(0xFF615B53),
    surfaceTint = Color(0xFF8A5A00),
    inverseSurface = Color(0xFF32302D),
    inverseOnSurface = Color(0xFFF5F0EA),
    outline = Color(0xFF8C857C),
    outlineVariant = Color(0xFFE3DED7),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFBFAF8),
    surfaceDim = Color(0xFFE6E2DC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF0EDE8),
    surfaceContainerHigh = Color(0xFFEEEBE6),
    surfaceContainerHighest = Color(0xFFE7E3DD),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFF0B65A),
    onPrimary = Color(0xFF3A2700),
    primaryContainer = Color(0xFF4D3510),
    onPrimaryContainer = Color(0xFFFDDDA6),
    inversePrimary = Color(0xFF8A5A00),
    secondary = Color(0xFFD6C4AC),
    onSecondary = Color(0xFF3A2F20),
    secondaryContainer = Color(0xFF4D3510),
    onSecondaryContainer = Color(0xFFFDDDA6),
    tertiary = Color(0xFF7BD39C),
    onTertiary = Color(0xFF0E3B22),
    tertiaryContainer = Color(0xFF1E3A2A),
    onTertiaryContainer = Color(0xFFB7F0CB),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF141311),
    onBackground = Color(0xFFEDE8E2),
    surface = Color(0xFF141311),
    onSurface = Color(0xFFEDE8E2),
    surfaceVariant = Color(0xFF282624),
    onSurfaceVariant = Color(0xFFB3ABA2),
    surfaceTint = Color(0xFFF0B65A),
    inverseSurface = Color(0xFFEDE8E2),
    inverseOnSurface = Color(0xFF32302D),
    outline = Color(0xFF8A837B),
    outlineVariant = Color(0xFF34302D),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3A3734),
    surfaceDim = Color(0xFF141311),
    surfaceContainerLowest = Color(0xFF0F0E0D),
    surfaceContainerLow = Color(0xFF1D1B19),
    surfaceContainer = Color(0xFF211F1D),
    surfaceContainerHigh = Color(0xFF282624),
    surfaceContainerHighest = Color(0xFF322F2C),
)

// Glas-Design: dieselben Rollen, nur Text, Linien und Hintergrund auf die durchscheinenden Flächen abgestimmt.
// Die surface…-Rollen bleiben deckend, weil Dialoge, Menüs und Sheets sie benutzen.

internal val LightGlasColors = LightColors.copy(
    primary = Color(0xFF7A4F00),
    background = Color(0xFFECE6DC),
    surface = Color(0xFFECE6DC),
    onSurfaceVariant = Color(0xFF524C45),
    outline = Color(0xFF7A736A),
    // Sheets: nicht weiß wie sonst, damit sich die halbtransparent weißen Felder darauf abheben.
    surfaceContainerLow = Color(0xFFEFE9DF),
    outlineVariant = Color(0x211D1B18),
)

internal val DarkGlasColors = DarkColors.copy(
    background = Color(0xFF12100E),
    onBackground = Color(0xFFF6F1EA),
    surface = Color(0xFF12100E),
    onSurface = Color(0xFFF6F1EA),
    onSurfaceVariant = Color(0xFFCFC6BB),
    outline = Color(0xFFA59C91),
    outlineVariant = Color(0x24FFFFFF),
)
