package com.trainingsapp.app.domain.nutrition

import com.trainingsapp.app.data.model.TagesSumme
import com.trainingsapp.app.domain.statistics.StatistikZeitraum
import com.trainingsapp.app.domain.statistics.WochenWert
import java.time.DayOfWeek
import java.time.LocalDate

/** Die laufende Woche (Montag bis Sonntag) im Überblick. */
data class WochenUebersicht(
    val wochenStart: LocalDate,
    val summeKcal: Double,
    /** Ø je erfasstem Tag; null, wenn in der Woche noch nichts eingetragen ist. */
    val durchschnittKcal: Double?,
    val erfassteTage: Int,
    /** Ø je erfasstem Tag der Vorwoche — null, wenn dort nichts eingetragen war. */
    val vorwocheDurchschnittKcal: Double?,
)

/** Ø Gramm je erfasstem Tag und der Anteil an den Kalorien, die aus Lebensmitteln mit Nährwerten stammen. */
data class MakroVerteilung(
    val proteinGramm: Double,
    val kohlenhydrateGramm: Double,
    val fettGramm: Double,
    val proteinAnteil: Double,
    val kohlenhydrateAnteil: Double,
    val fettAnteil: Double,
)

/**
 * Auswertung des Ernährungstagebuchs. Grundsatz: **Nur erfasste Tage zählen.** Ein Tag ohne Eintrag heißt „nicht
 * eingetragen“, nicht „0 kcal gegessen“ — sonst würden Lücken den Schnitt drücken und ein falsches Bild von „zu wenig
 * gegessen“ zeichnen. Es gibt keine Wertung und keine Serien; die Zahlen beschreiben nur, was eingetragen wurde.
 */
object KalorienStatistik {

    /** „Alle“ begrenzt das Raster wie in der Trainingsstatistik auf zwei Jahre. */
    private const val MAX_WOCHEN = 104

    private fun LocalDate.wochenStart(): LocalDate = with(DayOfWeek.MONDAY)

    private fun List<TagesSumme>.erfasst() = filter { it.eintraege > 0 }

    private fun durchschnitt(tage: List<TagesSumme>): Double? =
        tage.erfasst().takeIf { it.isNotEmpty() }?.let { erfasste -> erfasste.sumOf { it.naehrwerte.kcal } / erfasste.size }

    fun wochenUebersicht(summen: List<TagesSumme>, heute: LocalDate): WochenUebersicht {
        val start = heute.wochenStart()
        val dieseWoche = summen.filter { it.datum >= start && it.datum < start.plusWeeks(1) }.erfasst()
        val vorwoche = summen.filter { it.datum >= start.minusWeeks(1) && it.datum < start }
        return WochenUebersicht(
            wochenStart = start,
            summeKcal = dieseWoche.sumOf { it.naehrwerte.kcal },
            durchschnittKcal = durchschnitt(dieseWoche),
            erfassteTage = dieseWoche.size,
            vorwocheDurchschnittKcal = durchschnitt(vorwoche),
        )
    }

    /** Ø kcal je erfasstem Tag und Woche; Wochen ohne Eintrag sind 0 (im Diagramm eine leere Säule, keine Wertung). */
    fun wochenDurchschnitt(summen: List<TagesSumme>, zeitraum: StatistikZeitraum, heute: LocalDate): List<WochenWert> {
        val anzahl = zeitraum.wochenAnzahl ?: MAX_WOCHEN
        val letzteWoche = heute.wochenStart()
        val proWoche = summen.erfasst().groupBy { it.datum.wochenStart() }
        return (0 until anzahl).map { index ->
            val woche = letzteWoche.minusWeeks((anzahl - 1 - index).toLong())
            WochenWert(woche, durchschnitt(proWoche[woche].orEmpty()) ?: 0.0)
        }
    }

    /** Die kcal der letzten [tage] Tage, der älteste zuerst; nicht erfasste Tage sind 0. */
    fun tageswerte(summen: List<TagesSumme>, heute: LocalDate, tage: Int = 14): List<WochenWert> {
        val proTag = summen.erfasst().associateBy { it.datum }
        return (0 until tage).map { index ->
            val tag = heute.minusDays((tage - 1 - index).toLong())
            WochenWert(tag, proTag[tag]?.naehrwerte?.kcal ?: 0.0)
        }
    }

    private fun imZeitraum(summen: List<TagesSumme>, zeitraum: StatistikZeitraum, heute: LocalDate): List<TagesSumme> {
        val von = zeitraum.wochenAnzahl?.let { heute.wochenStart().minusWeeks((it - 1).toLong()) }
        return summen.erfasst().filter { (von == null || it.datum >= von) && it.datum <= heute }
    }

    /** Ø kcal je erfasstem Tag im Zeitraum und wie viele Tage dazu zählen. */
    fun durchschnittImZeitraum(summen: List<TagesSumme>, zeitraum: StatistikZeitraum, heute: LocalDate): Pair<Double?, Int> {
        val tage = imZeitraum(summen, zeitraum, heute)
        return durchschnitt(tage) to tage.size
    }

    /**
     * Ø Protein/Kohlenhydrate/Fett je Tag mit Lebensmitteln und ihr Anteil an den Kalorien (4/4/9 kcal je g).
     * „Schnell-Kalorien“ haben keine Nährwerte und zählen hier nicht mit; Tage nur mit Schnell-Kalorien werden übergangen.
     */
    fun makroVerteilung(summen: List<TagesSumme>, zeitraum: StatistikZeitraum, heute: LocalDate): MakroVerteilung? {
        val tage = imZeitraum(summen, zeitraum, heute).filter { it.mitLebensmittel }
        if (tage.isEmpty()) return null
        val protein = tage.sumOf { it.naehrwerte.protein } / tage.size
        val kh = tage.sumOf { it.naehrwerte.kohlenhydrate } / tage.size
        val fett = tage.sumOf { it.naehrwerte.fett } / tage.size
        val kcal = 4 * protein + 4 * kh + 9 * fett
        if (kcal <= 0) return null
        return MakroVerteilung(protein, kh, fett, 4 * protein / kcal, 4 * kh / kcal, 9 * fett / kcal)
    }
}
