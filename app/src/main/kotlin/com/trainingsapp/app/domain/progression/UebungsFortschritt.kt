package com.trainingsapp.app.domain.progression

import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.data.model.SetEntry
import java.time.LocalDate
import java.time.ZoneId

/** Bester Arbeitssatz eines Trainings: höchstes Gewicht, bei Gleichstand die meisten Wiederholungen. */
data class BesterSatz(val datum: LocalDate, val gewichtKg: Double, val wiederholungen: Int, val dauerSekunden: Int? = null) {
    /** Bei Zeitübungen zählt die Dauer, sonst das Gewicht — der Wert, der im Verlaufsdiagramm steht. */
    val diagrammWert: Double get() = dauerSekunden?.toDouble() ?: gewichtKg
}

private val GEWICHT_REIHENFOLGE = compareBy<BesterSatz>({ it.gewichtKg }, { it.wiederholungen })
private val DAUER_REIHENFOLGE = compareBy<BesterSatz>({ it.dauerSekunden ?: 0 }, { it.gewichtKg })

data class UebungsFortschritt(
    /** Letztes Training, das mindestens 4 Wochen zurückliegt. */
    val vorVierWochen: BesterSatz?,
    val letztes: BesterSatz?,
    val bestwert: BesterSatz?,
    /** Ein Punkt pro Training, chronologisch — Grundlage des Verlaufsdiagramms. */
    val verlauf: List<BesterSatz>,
)

object UebungsFortschrittRechner {

    const val VERGLEICH_TAGE = 28L

    /** Ab so vielen Trainings lohnt ein Diagramm; darunter wäre es nur ein Strich. */
    const val MIN_PUNKTE_FUER_DIAGRAMM = 3

    fun berechne(sets: List<SetEntry>, exerciseId: Long, heute: LocalDate = LocalDate.now()): UebungsFortschritt {
        val verlauf = sets
            .filter { it.exerciseId == exerciseId && it.satzTyp.zaehltFuerPr }
            .groupBy { it.sessionId }
            .values
            .map { saetze ->
                val zeitsaetze = saetze.filter { it.istZeitsatz }
                val bester = if (zeitsaetze.isNotEmpty()) {
                    zeitsaetze.maxWith(compareBy({ it.dauerSekunden ?: 0 }, { it.gewichtKg }))
                } else {
                    saetze.maxWith(compareBy({ it.gewichtKg }, { it.wiederholungen }))
                }
                BesterSatz(
                    datum = saetze.minOf { it.timestamp }.atZone(ZoneId.systemDefault()).toLocalDate(),
                    gewichtKg = bester.gewichtKg,
                    wiederholungen = bester.wiederholungen,
                    dauerSekunden = bester.dauerSekunden,
                )
            }
            .sortedBy { it.datum }
        val grenze = heute.minusDays(VERGLEICH_TAGE)
        return UebungsFortschritt(
            vorVierWochen = verlauf.lastOrNull { !it.datum.isAfter(grenze) },
            letztes = verlauf.lastOrNull(),
            bestwert = verlauf.maxWithOrNull { a, b ->
                if (a.dauerSekunden != null || b.dauerSekunden != null) DAUER_REIHENFOLGE.compare(a, b) else GEWICHT_REIHENFOLGE.compare(a, b)
            },
            verlauf = verlauf,
        )
    }
}
