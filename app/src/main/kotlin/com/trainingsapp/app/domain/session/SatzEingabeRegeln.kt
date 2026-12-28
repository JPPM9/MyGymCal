package com.trainingsapp.app.domain.session

import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.parseGermanDouble

data class GepruefteSatzEingabe(
    val gewichtKg: Double,
    val wiederholungen: Int,
    val dauerSekunden: Int?,
    val rpe: Double?,
    val rir: Int?,
)

/** Grenzen und Prüfung für Satz-Eingaben (laufendes Training und Detail-Bearbeitung). */
object SatzEingabeRegeln {
    const val MAX_GEWICHT_KG = 1000.0
    const val MIN_WDH = 1
    const val MAX_WDH = 999
    const val MIN_DAUER_SEK = 1
    const val MAX_DAUER_SEK = 86_400
    const val MIN_RPE = 1.0
    const val MAX_RPE = 10.0
    const val MAX_RIR = 20

    fun gewicht(eingabe: String, zeitbasiert: Boolean): Double? {
        val text = if (zeitbasiert && eingabe.isBlank()) "0" else eingabe
        return text.parseGermanDouble()?.takeIf { it in 0.0..MAX_GEWICHT_KG }
    }

    fun wiederholungen(eingabe: String): Int? =
        eingabe.trim().toIntOrNull()?.takeIf { it in MIN_WDH..MAX_WDH }

    fun dauerSekunden(eingabe: String): Int? =
        eingabe.trim().toIntOrNull()?.takeIf { it in MIN_DAUER_SEK..MAX_DAUER_SEK }

    fun rpe(eingabe: String): Double? =
        if (eingabe.isBlank()) null else eingabe.parseGermanDouble()?.takeIf { it in MIN_RPE..MAX_RPE }

    fun rpeGueltig(eingabe: String): Boolean = eingabe.isBlank() || rpe(eingabe) != null

    fun rir(eingabe: String): Int? =
        if (eingabe.isBlank()) null else eingabe.trim().toIntOrNull()?.takeIf { it in 0..MAX_RIR }

    fun rirGueltig(eingabe: String): Boolean = eingabe.isBlank() || rir(eingabe) != null

    /** Stepper: Eingabe ± [schritt], in den erlaubten Grenzen; Leeres oder Ungültiges zählt als 0. Ergebnis als Eingabetext. */
    fun gewichtMit(eingabe: String, schritt: Double): String =
        ((eingabe.parseGermanDouble() ?: 0.0) + schritt).coerceIn(0.0, MAX_GEWICHT_KG).formatKg()

    fun wiederholungenMit(eingabe: String, schritt: Int): String =
        ((eingabe.trim().toIntOrNull() ?: 0) + schritt).coerceIn(MIN_WDH, MAX_WDH).toString()

    fun dauerMit(eingabe: String, schritt: Int): String =
        ((eingabe.trim().toIntOrNull() ?: 0) + schritt).coerceIn(MIN_DAUER_SEK, MAX_DAUER_SEK).toString()

    fun pruefe(
        gewichtText: String,
        wiederholungenText: String,
        dauerText: String,
        rpeText: String,
        rirText: String,
        zeitbasiert: Boolean,
    ): GepruefteSatzEingabe? {
        val g = gewicht(gewichtText, zeitbasiert) ?: return null
        val w = if (zeitbasiert) 0 else wiederholungen(wiederholungenText) ?: return null
        val d = if (zeitbasiert) dauerSekunden(dauerText) ?: return null else null
        if (!rpeGueltig(rpeText) || !rirGueltig(rirText)) return null
        return GepruefteSatzEingabe(g, w, d, rpe(rpeText), rir(rirText))
    }
}
