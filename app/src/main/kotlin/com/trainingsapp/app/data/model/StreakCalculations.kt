package com.trainingsapp.app.data.model

import java.time.DayOfWeek
import java.time.LocalDate

/** Wochen in Folge mit erreichtem Trainingsziel. */
data class Wochenserie(val aktuell: Int, val laengste: Int)

/**
 * [trainingsTage]: je abgeschlossener Einheit ein Eintrag (zwei Einheiten am selben Tag zählen doppelt, wie beim
 * Wochenziel). Ohne [wochenziel] reicht eine Einheit pro Woche. Die laufende Woche zählt, sobald das Ziel erreicht
 * ist, und bricht die Serie vorher nicht. Frühere Wochen werden am heutigen Ziel gemessen, alte Ziele sind nicht gespeichert.
 */
fun wochenserie(trainingsTage: Collection<LocalDate>, wochenziel: Int?, heute: LocalDate = LocalDate.now()): Wochenserie {
    val ziel = (wochenziel ?: 1).coerceAtLeast(1)
    val geschafft = trainingsTage.groupingBy { it.with(DayOfWeek.MONDAY) }.eachCount().filterValues { it >= ziel }.keys
    fun laengeBis(woche: LocalDate) = generateSequence(woche) { it.minusWeeks(1) }.takeWhile { it in geschafft }.count()

    val dieseWoche = heute.with(DayOfWeek.MONDAY)
    return Wochenserie(
        aktuell = laengeBis(if (dieseWoche in geschafft) dieseWoche else dieseWoche.minusWeeks(1)),
        laengste = geschafft.filter { it.plusWeeks(1) !in geschafft }.maxOfOrNull(::laengeBis) ?: 0,
    )
}
