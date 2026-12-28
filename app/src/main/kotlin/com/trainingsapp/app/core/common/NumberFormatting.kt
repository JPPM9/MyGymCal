package com.trainingsapp.app.core.common

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToLong

private val ZAHL_MUSTER = Regex("[+-]?(\\d+([.,]\\d*)?|[.,]\\d+)")

/**
 * Für Textfelder mit freier Zahleneingabe (Komma oder Punkt als Dezimaltrennzeichen).
 * Lehnt nicht-endliche Werte („NaN“, „Infinity“) sowie wissenschaftliche Notation („1e9“) ab.
 */
fun String.parseGermanDouble(): Double? {
    val bereinigt = trim()
    if (!ZAHL_MUSTER.matches(bereinigt)) return null
    return bereinigt.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

/** Filtert Zahleneingaben auf Ziffern sowie optional ein Komma/Punkt (für Dezimalfelder). */
fun filterDezimalEingabe(eingabe: String, maxLaenge: Int = 8): String =
    eingabe.filter { it.isDigit() || it == ',' || it == '.' }.take(maxLaenge)

/** Filtert Ganzzahl-Eingaben auf Ziffern. */
fun filterGanzzahlEingabe(eingabe: String, maxLaenge: Int = 4): String =
    eingabe.filter(Char::isDigit).take(maxLaenge)

/** Für vorbefüllte Eingabefelder: leer statt "null", sonst wie formatKg (82.5 → "82,5"). */
fun Double?.formatOrEmpty(): String = this?.formatKg() ?: ""

/** Anzeigeformat für Gewichte und Dezimalwerte: deutsches Komma, keine ".0" (90.0 → "90", 82.5 → "82,5"). */
fun Double.formatKg(): String =
    // Auf 2 Stellen gerundet, damit Rechenreste wie 82.49999999 nicht durchschlagen.
    BigDecimal(this).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        .let { if (Sprache.aktuell == Sprache.DEUTSCH) it.replace('.', ',') else it }

/** Große Summen wie Trainingsvolumen: ganze Kilo mit Tausenderpunkt (12400.0 → "12.400"). */
fun Double.formatVolumen(): String = String.format(Sprache.locale, "%,d", roundToLong())

/** Ganze Zahlen wie Kalorien mit Tausenderpunkt (3756 → "3.756") — gleiches Format auf allen Screens. */
fun Int.formatTausend(): String = String.format(Sprache.locale, "%,d", this)

/** „45 s“ bzw. ab einer Minute „1:30 min“. */
fun Int.formatSekunden(): String =
    if (this < 60) "$this s" else "${this / 60}:${(this % 60).toString().padStart(2, '0')} min"

/** Milliliter als Liter mit deutschem Komma: 1250 → „1,25 l“, 2000 → „2 l“. */
fun Int.formatLiter(): String = "${(this / 1000.0).formatKg()} l"
