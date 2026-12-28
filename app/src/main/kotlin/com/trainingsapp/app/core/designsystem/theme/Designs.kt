package com.trainingsapp.app.core.designsystem.theme

import com.trainingsapp.app.R
import androidx.annotation.DrawableRes
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.trainingsapp.app.data.preferences.Akzent
import com.trainingsapp.app.data.preferences.AppDesign
import com.trainingsapp.app.data.preferences.Aussehen

/** Alles an einem Design außer den Farben. */
@Immutable
data class Stil(
    /** Faktor auf alle Radien aus [Dimens]. */
    val ecken: Float = 1f,
    /** Knöpfe und Chips als Pille, sonst mit kleinen Ecken. */
    val pillen: Boolean = true,
    val titelSchrift: FontFamily = BarlowSemiCondensed,
    val titelGewicht: FontWeight = FontWeight.SemiBold,
    /** Gleicht breitere Schriften aus, damit Zahlen in ihre Spalten passen. */
    val titelFaktor: Float = 1f,
    /** Foto hinter der Hero-Fläche (CC0, siehe licenses/Fotos-CC0.txt); darüber liegt [FotoSchleier]. */
    @DrawableRes val heroBild: Int? = null,
)

/** Abdunklung über dem Foto: so stark, dass weiße Schrift auch auf weißen Bildstellen 4,5:1 erreicht. */
val FotoSchleier = Color.Black.copy(alpha = 0.6f)

internal val LocalStil = staticCompositionLocalOf { Stil() }

internal fun stilVon(design: AppDesign): Stil = when (design) {
    AppDesign.RUHIG, AppDesign.GLAS -> Stil()
    // Fette Systemschrift für Titel und Zahlen.
    AppDesign.SPORT -> Stil(ecken = 0.45f, pillen = false, titelSchrift = FontFamily.SansSerif, titelGewicht = FontWeight.Black, titelFaktor = 0.9f, heroBild = R.drawable.hero_sport)
    AppDesign.NATUR -> Stil(ecken = 1.35f, heroBild = R.drawable.hero_natur)
    AppDesign.NATUREFIT -> Stil(ecken = 1.15f, heroBild = R.drawable.hero_natur_fit)
    AppDesign.MONOFIT -> Stil(ecken = 0.85f, titelSchrift = Barlow, titelFaktor = 0.95f, heroBild = R.drawable.hero_mono)
}

/** Farben eines Designs samt Akzent. Kontraste prüft KontrastTest für alle Kombinationen. */
internal fun farbenVon(aussehen: Aussehen, dunkel: Boolean): Pair<ColorScheme, ExtendedColors> {
    val (farben, ext) = when (aussehen.design) {
        AppDesign.RUHIG -> if (dunkel) DarkColors to DarkExtendedColors else LightColors to LightExtendedColors
        AppDesign.GLAS -> if (dunkel) DarkGlasColors to DarkGlasExtendedColors else LightGlasColors to LightGlasExtendedColors
        AppDesign.SPORT -> if (dunkel) SportDunkel else SportHell
        AppDesign.NATUR -> if (dunkel) NaturDunkel else NaturHell
        AppDesign.NATUREFIT -> if (dunkel) NatureFitDunkel else NatureFitHell
        AppDesign.MONOFIT -> if (dunkel) MonoFitDunkel else MonoFitHell
    }
    val toene = toeneVon(aussehen.akzent) ?: return farben to ext
    return mitAkzent(farben, ext, toene, dunkel)
}

private fun design(
    dunkel: Boolean,
    grund: Long, karte: Long, erhoeht: Long, text: Long, neben: Long, linie: Long, umriss: Long,
    akzent: Long, aufAkzent: Long, behaelter: Long, aufBehaelter: Long,
    aktion: Long, aufAktion: Long, hero: Long, aufHero: Long, aufHeroNeben: Long, knopf: Long, aufKnopf: Long,
    rand: Long? = null,
): Pair<ColorScheme, ExtendedColors> {
    val basis = if (dunkel) DarkColors else LightColors
    val farben = basis.copy(
        primary = Color(akzent), onPrimary = Color(aufAkzent), surfaceTint = Color(akzent),
        primaryContainer = Color(behaelter), onPrimaryContainer = Color(aufBehaelter),
        secondaryContainer = Color(behaelter), onSecondaryContainer = Color(aufBehaelter),
        background = Color(grund), onBackground = Color(text), surface = Color(grund), onSurface = Color(text),
        surfaceVariant = Color(erhoeht), onSurfaceVariant = Color(neben), outline = Color(umriss), outlineVariant = Color(linie),
        surfaceBright = Color(karte), surfaceDim = Color(grund), surfaceContainerLowest = Color(grund), surfaceContainerLow = Color(karte),
        surfaceContainer = Color(karte), surfaceContainerHigh = Color(karte), surfaceContainerHighest = Color(erhoeht),
        inverseSurface = Color(text), inverseOnSurface = Color(grund), inversePrimary = Color(behaelter),
    )
    val extBasis = if (dunkel) DarkExtendedColors else LightExtendedColors
    val ext = extBasis.copy(
        action = Color(aktion), onAction = Color(aufAktion),
        success = if (dunkel) Color(0xFF8BE0AA) else Color(0xFF1A5E36),
        heroFarben = List(2) { Color(hero) }, onHero = Color(aufHero), onHeroVariant = Color(aufHeroNeben),
        heroAction = Color(knopf), onHeroAction = Color(aufKnopf),
        chart = listOf(Color(aktion)) + extBasis.chart.drop(1),
        flaecheFarben = List(2) { Color(karte) }, flaecheDicht = Color(karte), feld = Color(erhoeht),
        rand = rand?.let { Color(it) } ?: Color.Transparent,
    )
    return farben to ext
}

private val SportHell = design(
    dunkel = false,
    grund = 0xFFF4F4EF, karte = 0xFFFFFFFF, erhoeht = 0xFFE8E8E0, text = 0xFF101208, neben = 0xFF50543F, linie = 0xFFD8D9CC, umriss = 0xFF7E8270,
    akzent = 0xFF465A00, aufAkzent = 0xFFFFFFFF, behaelter = 0xFFE2F79A, aufBehaelter = 0xFF242E00,
    aktion = 0xFFC8F12C, aufAktion = 0xFF1A2200, hero = 0xFF14160E, aufHero = 0xFFF6F8E8, aufHeroNeben = 0xFFC9CDB4,
    knopf = 0xFF465A00, aufKnopf = 0xFFFFFFFF,
)

private val SportDunkel = design(
    dunkel = true,
    grund = 0xFF08090A, karte = 0xFF141611, erhoeht = 0xFF22251B, text = 0xFFF4F6EA, neben = 0xFFADB39A, linie = 0xFF2C3022, umriss = 0xFF7F8669,
    akzent = 0xFFD4FA3A, aufAkzent = 0xFF1A2200, behaelter = 0xFF37440A, aufBehaelter = 0xFFE9FF9C,
    aktion = 0xFFD4FA3A, aufAktion = 0xFF1A2200, hero = 0xFF1E2410, aufHero = 0xFFF8FCE6, aufHeroNeben = 0xFFD2DCA8,
    knopf = 0xFFD4FA3A, aufKnopf = 0xFF1A2200,
)

private val NaturHell = design(
    dunkel = false,
    grund = 0xFFEDF2E8, karte = 0xFFFBFDF8, erhoeht = 0xFFE0E9D8, text = 0xFF17240F, neben = 0xFF485B3C, linie = 0xFFCEDAC3, umriss = 0xFF728566,
    akzent = 0xFF2E5B1F, aufAkzent = 0xFFFFFFFF, behaelter = 0xFFCDE5BC, aufBehaelter = 0xFF14300A,
    aktion = 0xFF8FC46F, aufAktion = 0xFF10260A, hero = 0xFFCFE3BF, aufHero = 0xFF14300A, aufHeroNeben = 0xFF35512A,
    knopf = 0xFF2E5B1F, aufKnopf = 0xFFFFFFFF,
)

private val NaturDunkel = design(
    dunkel = true,
    grund = 0xFF0E1A10, karte = 0xFF172719, erhoeht = 0xFF233526, text = 0xFFEAF3E2, neben = 0xFFAEC2A2, linie = 0xFF2C4130, umriss = 0xFF7C9473,
    akzent = 0xFFA9D98A, aufAkzent = 0xFF12300A, behaelter = 0xFF2E4A24, aufBehaelter = 0xFFD2EEBE,
    aktion = 0xFFA9D98A, aufAktion = 0xFF12300A, hero = 0xFF27432A, aufHero = 0xFFF0F9E8, aufHeroNeben = 0xFFC5DDB6,
    knopf = 0xFFA9D98A, aufKnopf = 0xFF12300A,
)

// Cremefarbener Grund, Waldgrün als Hero (hinter dem Landschaftsfoto).
private val NatureFitHell = design(
    dunkel = false,
    grund = 0xFFF6F3EA, karte = 0xFFFFFEFA, erhoeht = 0xFFECE7D8, text = 0xFF1D2A24, neben = 0xFF4F5C54, linie = 0xFFDDD7C4, umriss = 0xFF7F8A80,
    akzent = 0xFF1F5C4A, aufAkzent = 0xFFFFFFFF, behaelter = 0xFFCBE4D9, aufBehaelter = 0xFF0B3126,
    aktion = 0xFF2F6B52, aufAktion = 0xFFFFFFFF, hero = 0xFF2F5747, aufHero = 0xFFF7F4E9, aufHeroNeben = 0xFFD9E6DC,
    knopf = 0xFF1F5C4A, aufKnopf = 0xFFFFFFFF, rand = 0xFFE4DECB,
)

private val NatureFitDunkel = design(
    dunkel = true,
    grund = 0xFF0C1618, karte = 0xFF142327, erhoeht = 0xFF1F3236, text = 0xFFE9F1EE, neben = 0xFFA5BBB6, linie = 0xFF27403F, umriss = 0xFF6F8E89,
    akzent = 0xFF8FD0BC, aufAkzent = 0xFF063127, behaelter = 0xFF1E463C, aufBehaelter = 0xFFC0EBDD,
    aktion = 0xFF8FD0BC, aufAktion = 0xFF063127, hero = 0xFF1F3F39, aufHero = 0xFFF1F7F3, aufHeroNeben = 0xFFC0D8CF,
    knopf = 0xFFE8DFC2, aufKnopf = 0xFF25301F, rand = 0xFF25403E,
)

private val MonoFitHell = design(
    dunkel = false,
    grund = 0xFFF2F2F0, karte = 0xFFFFFFFF, erhoeht = 0xFFE9E9E6, text = 0xFF0C0C0C, neben = 0xFF565656, linie = 0xFFDFDFDB, umriss = 0xFF858585,
    akzent = 0xFF0C0C0C, aufAkzent = 0xFFFFFFFF, behaelter = 0xFFDEDEDA, aufBehaelter = 0xFF0C0C0C,
    aktion = 0xFF0C0C0C, aufAktion = 0xFFFFFFFF, hero = 0xFF111111, aufHero = 0xFFFFFFFF, aufHeroNeben = 0xFFC4C4C4,
    knopf = 0xFF0C0C0C, aufKnopf = 0xFFFFFFFF,
)

private val MonoFitDunkel = design(
    dunkel = true,
    grund = 0xFF0D0D0D, karte = 0xFF181818, erhoeht = 0xFF262626, text = 0xFFF7F7F5, neben = 0xFFADADAB, linie = 0xFF2F2F2F, umriss = 0xFF808080,
    akzent = 0xFFF7F7F5, aufAkzent = 0xFF0C0C0C, behaelter = 0xFF333333, aufBehaelter = 0xFFF7F7F5,
    aktion = 0xFFF7F7F5, aufAktion = 0xFF0C0C0C, hero = 0xFFF2F2F0, aufHero = 0xFF0C0C0C, aufHeroNeben = 0xFF4A4A4A,
    knopf = 0xFFF7F7F5, aufKnopf = 0xFF0C0C0C,
)

/** Drei Stufen einer Akzentfarbe: Text auf Hell, Fläche, Text auf Dunkel. */
internal class Toene(val tief: Color, val satt: Color, val hell: Color)

internal fun toeneVon(akzent: Akzent): Toene? = when (akzent) {
    Akzent.STANDARD -> null
    Akzent.ORANGE -> Toene(Color(0xFF853800), Color(0xFFF08A3C), Color(0xFFFFB98A))
    Akzent.GRUEN -> Toene(Color(0xFF1D5B2C), Color(0xFF58B368), Color(0xFF9FDDAA))
    Akzent.TUERKIS -> Toene(Color(0xFF00575D), Color(0xFF2BB5BE), Color(0xFF8AE3E8))
    Akzent.BLAU -> Toene(Color(0xFF174A9C), Color(0xFF5B97F2), Color(0xFFA9C8FF))
    Akzent.VIOLETT -> Toene(Color(0xFF5A2CA0), Color(0xFFA47BEE), Color(0xFFD0B5FF))
    Akzent.PINK -> Toene(Color(0xFF8C1D52), Color(0xFFE8659F), Color(0xFFFFB0CF))
}

private fun mitAkzent(farben: ColorScheme, ext: ExtendedColors, t: Toene, dunkel: Boolean): Pair<ColorScheme, ExtendedColors> {
    val schwarz = Color.Black
    val weiss = Color.White
    val sehrTief = lerp(t.tief, schwarz, 0.6f)
    val akzent = if (dunkel) t.hell else t.tief
    val aufAkzent = if (dunkel) sehrTief else weiss
    val behaelter = if (dunkel) lerp(t.tief, schwarz, 0.4f) else lerp(weiss, t.hell, 0.6f)
    val aufBehaelter = if (dunkel) lerp(t.hell, weiss, 0.5f) else lerp(t.tief, schwarz, 0.4f)
    val hero = if (dunkel) lerp(t.tief, schwarz, 0.25f) else lerp(weiss, t.hell, 0.8f)
    val knopf = if (dunkel) t.satt else t.tief
    return farben.copy(
        primary = akzent, onPrimary = aufAkzent, surfaceTint = akzent, inversePrimary = if (dunkel) t.tief else t.hell,
        primaryContainer = behaelter, onPrimaryContainer = aufBehaelter, secondaryContainer = behaelter, onSecondaryContainer = aufBehaelter,
    ) to ext.copy(
        action = t.satt, onAction = sehrTief,
        // Im Glas-Design bleibt die Hero-Fläche so durchscheinend wie zuvor.
        heroFarben = ext.heroFarben.map { (if (dunkel && it.alpha < 1f) t.satt else hero).copy(alpha = it.alpha) },
        onHero = if (dunkel) lerp(t.hell, weiss, 0.85f) else sehrTief,
        onHeroVariant = if (dunkel) lerp(t.hell, weiss, 0.6f) else lerp(t.tief, schwarz, 0.35f),
        heroAction = knopf, onHeroAction = if (dunkel) sehrTief else weiss,
        chart = listOf(t.satt) + ext.chart.drop(1),
        lichter = ext.lichter.mapIndexed { i, licht ->
            if (i == 1) licht else if (dunkel) lerp(farben.background, t.tief, 0.5f) else lerp(weiss, t.hell, 0.75f)
        },
    )
}
