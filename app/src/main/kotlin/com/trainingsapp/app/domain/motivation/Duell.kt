package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.domain.history.SatzTrendRechner
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

/** Die Wochenpunkte bis heute gegen dieselben Tage vor 4 Wochen. */
data class WochenDuell(val jetztXp: Int, val damalsXp: Int) {
    val hatVergleich: Boolean get() = damalsXp > 0

    /** Abweichung in Prozent, null ohne Vergleichsdaten. */
    val prozent: Int? get() = if (hatVergleich) ((jetztXp - damalsXp) * 100.0 / damalsXp).roundToInt() else null

    val text: String
        get() = if (hatVergleich && jetztXp == 0) {
            // Ein Minus von 100 % wäre bloß der Wochenanfang: lieber die Zahlen nennen.
            tr("Diese Woche noch keine Punkte; vor 4 Wochen waren es bis heute $damalsXp XP", "No points this week yet; 4 weeks ago you had $damalsXp XP by this point")
        } else when (val p = prozent) {
            null -> tr("Noch keine Vergleichsdaten", "Nothing to compare yet")
            in -2..2 -> tr("Du bist auf Augenhöhe mit deinem Stand von vor 4 Wochen", "You are level with where you were 4 weeks ago")
            else -> tr("Du liegst ${abs(p)} % ${if (p > 0) "vor" else "hinter"} deinem Stand von vor 4 Wochen", "You are ${abs(p)} % ${if (p > 0) "ahead of" else "behind"} where you were 4 weeks ago")
        }
}

/** Bester Satz (geschätztes 1RM nach Epley) einer Übung: jetzt gegen den Stand mindestens 4 Wochen davor. */
data class UebungsDuell(val uebung: String, val jetztKg: Int, val damalsKg: Int) {
    val prozent: Int get() = ((jetztKg - damalsKg) * 100.0 / damalsKg).roundToInt()

    /** „≈ 108 kg 1RM, vor 4 Wochen ≈ 93 kg (+16 %)“ */
    val text: String
        get() = tr("≈ $jetztKg kg 1RM, vor 4 Wochen ≈ $damalsKg kg (${prozentText(prozent)})", "≈ $jetztKg kg 1RM, 4 weeks ago ≈ $damalsKg kg (${prozentText(prozent)})")
}

fun prozentText(prozent: Int): String = when {
    prozent > 0 -> "+$prozent %"
    prozent < 0 -> "−${abs(prozent)} %"
    else -> "±0 %"
}

/** „Geist“: Du gegen dich vor 4 Wochen. */
object Duell {
    const val VERGLEICH_TAGE = 28L

    private class Stand(val datum: LocalDate, val einsRm: Double)

    /**
     * Die Übungen der Einheit [sessionId] gegen ihren letzten Stand mindestens [VERGLEICH_TAGE] Tage vor dieser Einheit.
     * Nur Arbeitssätze mit Zusatzgewicht; Zeitübungen und reines Körpergewicht haben kein 1RM.
     */
    // shortcut: Datum einer Einheit aus ihrem ersten Satz (wie UebungsFortschrittRechner), keine Session-Liste nötig.
    fun uebungen(sets: List<SetEntry>, sessionId: Long): List<UebungsDuell> =
        sets.filter { it.satzTyp.zaehltFuerPr && !it.istZeitsatz && it.gewichtKg > 0.0 }
            .groupBy { it.exerciseId }
            .mapNotNull { (_, saetze) ->
                val jeEinheit = saetze.groupBy { it.sessionId }.mapValues { (_, s) ->
                    Stand(
                        s.minOf { it.timestamp }.atZone(ZoneId.systemDefault()).toLocalDate(),
                        s.maxOf { SatzTrendRechner.geschaetztes1rm(it.gewichtKg, it.wiederholungen) },
                    )
                }
                val jetzt = jeEinheit[sessionId] ?: return@mapNotNull null
                val grenze = jetzt.datum.minusDays(VERGLEICH_TAGE)
                val damals = jeEinheit.filterKeys { it != sessionId }.values
                    .filter { !it.datum.isAfter(grenze) }.maxByOrNull { it.datum } ?: return@mapNotNull null
                UebungsDuell(standardText(saetze.first().exerciseName), jetzt.einsRm.roundToInt(), damals.einsRm.roundToInt())
            }
            .filter { it.damalsKg > 0 }
            .sortedBy { it.uebung }
}
