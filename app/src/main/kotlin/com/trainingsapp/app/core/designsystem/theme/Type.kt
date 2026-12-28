package com.trainingsapp.app.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.trainingsapp.app.R

// Barlow für Fließtext, Barlow Semi Condensed für Titel und große Zahlen (sportlich, schmal).
// Gebündelt unter res/font (Lizenz: licenses/Barlow-OFL.txt). Medium fehlt bewusst —
// Regular und SemiBold decken alles ab und sparen ~100 KB.
val Barlow = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_regular, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
)

val BarlowSemiCondensed = FontFamily(
    Font(R.font.barlow_semi_condensed_semibold, FontWeight.Medium),
    Font(R.font.barlow_semi_condensed_semibold, FontWeight.SemiBold),
)

/** Gleich breite Ziffern, damit Gewichte und Wiederholungen untereinander fluchten. */
private const val TABULAR = "tnum"

/**
 * Eine Skala für alle Screens; Schrift und Gewicht kommen vom [Stil].
 * labelSmall ist das Abschnitts-Label („Heute“, „Diese Woche“) — normal geschrieben, ohne Sperrung.
 */
internal fun typografieVon(stil: Stil): Typography {
    fun display(size: Int, lineHeight: Int) = TextStyle(
        fontFamily = stil.titelSchrift,
        fontWeight = stil.titelGewicht,
        fontSize = (size * stil.titelFaktor).sp,
        lineHeight = lineHeight.sp,
        fontFeatureSettings = TABULAR,
    )
    fun text(size: Int, weight: FontWeight, lineHeight: Int) = TextStyle(
        fontFamily = Barlow,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = TABULAR,
    )
    return Typography(
        displayLarge = display(48, 52),
        displayMedium = display(40, 44),
        displaySmall = display(34, 38),
        headlineLarge = display(32, 36),
        headlineMedium = display(28, 32),
        headlineSmall = display(24, 28),
        titleLarge = display(22, 26),
        titleMedium = text(16, FontWeight.SemiBold, 22),
        titleSmall = text(14, FontWeight.SemiBold, 20),
        bodyLarge = text(16, FontWeight.Normal, 22),
        bodyMedium = text(14, FontWeight.Normal, 20),
        bodySmall = text(13, FontWeight.Normal, 18),
        labelLarge = text(14, FontWeight.SemiBold, 20),
        labelMedium = text(12, FontWeight.SemiBold, 16),
        labelSmall = text(12, FontWeight.SemiBold, 16),
    )
}

private fun Typography.zahl(size: Int, lineHeight: Int): TextStyle =
    displayLarge.copy(fontSize = displayLarge.fontSize * (size / 48f), lineHeight = lineHeight.sp)

/** Große Kennzahl in Karten und Satzzeilen („82,5“, „3 Tage“). */
val Typography.numberLarge: TextStyle
    get() = zahl(28, 32)

/** Die eine Kennzahl eines Screens („2.410 kcal“, „5 Tage“): das größte Textelement. */
val Typography.numberHero: TextStyle
    get() = zahl(56, 56)

/** Mittlere Zahl, z. B. Gewicht × Wiederholungen in der Satzzeile. */
val Typography.numberMedium: TextStyle
    get() = zahl(22, 26)

/** Zahl in Zeilen („296 kcal“, „142 / 180 g“): Zahl-Schrift 16. */
val Typography.numberSmall: TextStyle
    get() = zahl(16, 22)
