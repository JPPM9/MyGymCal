package com.trainingsapp.app.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Farben, für die Material 3 keine Rolle hat. [action] ist die gefüllte Hauptaktion: im hellen
 * Modus eine Amber-Fläche mit dunkler Schrift (weiße Schrift auf Amber wäre nicht lesbar),
 * während `primary` dort das dunklere Bronze für Text und Icons bleibt.
 */
@Immutable
data class ExtendedColors(
    val action: Color,
    val onAction: Color,
    /** Mehr als zuletzt (↑), Rekorde. */
    val success: Color,
    val successContainer: Color,
    /** Weniger als zuletzt (↓) — bewusst kein Fehler-Rot, ein leichterer Satz ist kein Fehler. */
    val decline: Color,
    val declineContainer: Color,
    /** Hero-Fläche („Heute“): im ruhigen Design einfarbig, im Glas-Design ein durchscheinender Verlauf. */
    val heroFarben: List<Color>,
    val onHero: Color,
    val onHeroVariant: Color,
    val heroAction: Color,
    val onHeroAction: Color,
    /** Kategorische Farben für Diagramme, Muskelgruppen und Supersätze. */
    val chart: List<Color>,
    /** Karten und Gruppen; im Glas-Design durchscheinend. */
    val flaecheFarben: List<Color>,
    /** Deckende Entsprechung von [flaecheFarben], wo etwas darunter verdeckt werden muss (Wischzeilen). */
    val flaecheDicht: Color,
    /** Eingabefelder, Chips und neutrale Knöpfe, auf dem Hintergrund und auf Karten. */
    val feld: Color,
    /** Feiner Rand der Flächen; durchsichtig = keiner (ruhiges Design). */
    val rand: Color = Color.Transparent,
    /** Lichter hinter den Glasflächen (oben rechts, Mitte links, unten rechts); leer = ruhiges Design. */
    val lichter: List<Color> = emptyList(),
) {
    val istGlas: Boolean get() = lichter.isNotEmpty()
    val heroBrush: Brush = Brush.linearGradient(heroFarben)
    val flaecheBrush: Brush = Brush.linearGradient(flaecheFarben)
}

internal val LightExtendedColors = ExtendedColors(
    action = Color(0xFFEFB04A),
    onAction = Color(0xFF2B1A00),
    success = Color(0xFF2B7A4B),
    successContainer = Color(0xFFE3F2E8),
    decline = Color(0xFFA8475A),
    declineContainer = Color(0xFFF8E4E8),
    heroFarben = List(2) { Color(0xFFF7D38E) },
    onHero = Color(0xFF2B1A00),
    onHeroVariant = Color(0xFF5A3E10),
    heroAction = Color(0xFF2B1A00),
    onHeroAction = Color(0xFFFFF1DC),
    chart = listOf(
        Color(0xFFD08A18),
        Color(0xFF3B6FD4),
        Color(0xFF1E9488),
        Color(0xFFC2557A),
        Color(0xFF7A5CC7),
        Color(0xFF7D8B2E),
        Color(0xFF8C857C),
    ),
    flaecheFarben = List(2) { Color(0xFFFFFFFF) },
    flaecheDicht = Color(0xFFFFFFFF),
    feld = Color(0xFFF0EDE8),
)

internal val DarkExtendedColors = ExtendedColors(
    action = Color(0xFFF0B65A),
    onAction = Color(0xFF3A2700),
    success = Color(0xFF7BD39C),
    successContainer = Color(0xFF1E3A2A),
    decline = Color(0xFFF09AAA),
    declineContainer = Color(0xFF43232A),
    heroFarben = List(2) { Color(0xFF7A4E12) },
    onHero = Color(0xFFFFF1DC),
    onHeroVariant = Color(0xFFE9CFA6),
    heroAction = Color(0xFFF0B65A),
    onHeroAction = Color(0xFF3A2700),
    chart = listOf(
        Color(0xFFF0B65A),
        Color(0xFF8FB0F5),
        Color(0xFF5CC8BA),
        Color(0xFFEF8FAE),
        Color(0xFFB39DF0),
        Color(0xFFC2CF6E),
        Color(0xFFA8A19A),
    ),
    flaecheFarben = List(2) { Color(0xFF211F1D) },
    flaecheDicht = Color(0xFF211F1D),
    feld = Color(0xFF2C2927),
)

internal val LightGlasExtendedColors = LightExtendedColors.copy(
    success = Color(0xFF1A5E36),
    heroFarben = listOf(Color(0xE0FBDFA9), Color(0xB3F7CF84)),
    onHeroVariant = Color(0xFF543A0E),
    flaecheFarben = listOf(Color(0xB8FFFFFF), Color(0x80FFFFFF)),
    flaecheDicht = Color(0xFFF6F3EE),
    feld = Color(0x99FFFFFF),
    rand = Color(0xD9FFFFFF),
    lichter = listOf(Color(0xFFF5CD86), Color(0xFFC5D3DA), Color(0xFFEFD3A0)),
)

internal val DarkGlasExtendedColors = DarkExtendedColors.copy(
    success = Color(0xFF8BE0AA),
    heroFarben = listOf(Color(0x38F0B65A), Color(0x1AF0B65A)),
    onHero = Color(0xFFFFF4E2),
    onHeroVariant = Color(0xFFECD9BA),
    flaecheFarben = listOf(Color(0x1FFFF3E0), Color(0x0DFFF3E0)),
    flaecheDicht = Color(0xFF2A2622),
    feld = Color(0x0DFFF3E0),
    rand = Color(0x2EFFF0DC),
    lichter = listOf(Color(0xFF472D0B), Color(0xFF27343C), Color(0xFF3D280D)),
)

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/** Zugriff analog zu `MaterialTheme.colorScheme`: `MaterialTheme.extendedColors.success`. */
val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current
