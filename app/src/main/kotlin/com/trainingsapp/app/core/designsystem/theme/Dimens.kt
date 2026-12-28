package com.trainingsapp.app.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Abstands- und Radien-Skala. Neue Werte bitte hierauf abbilden statt frei zu wählen. */
object Dimens {
    val SpaceXxs = 4.dp
    val SpaceXs = 8.dp
    val SpaceS = 12.dp
    val SpaceM = 16.dp
    val SpaceL = 24.dp
    val SpaceXl = 32.dp

    /** Seitlicher Rand der Screens. */
    val ScreenPadding = 20.dp

    // Radien hängen am gewählten Design (siehe Stil.ecken).
    val RadiusS: Dp @Composable @ReadOnlyComposable get() = 12.dp * LocalStil.current.ecken
    val RadiusM: Dp @Composable @ReadOnlyComposable get() = 16.dp * LocalStil.current.ecken
    val RadiusL: Dp @Composable @ReadOnlyComposable get() = 20.dp * LocalStil.current.ecken
    val RadiusXl: Dp @Composable @ReadOnlyComposable get() = 24.dp * LocalStil.current.ecken

    /** Mindestgröße für Tippziele (Material/WCAG). */
    val TouchTarget = 48.dp
    val ButtonHeight = 52.dp

    /** Maße der ruhigen Darstellung (--bar-h, --dot, --dot-ring). */
    val BarHeight = 6.dp
    val DotSize = 28.dp
    val DotRing = 2.dp
}
