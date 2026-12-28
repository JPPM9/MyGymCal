package com.trainingsapp.app.domain.history

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.data.model.SetEntry
import kotlin.math.abs

enum class TrendRichtung { HOCH, GLEICH, RUNTER }

/**
 * Vergleich eines Satzes mit demselben Arbeitssatz im letzten Training dieser Übung.
 * Die Richtung kommt aus dem geschätzten 1RM, damit ein Tausch von Gewicht gegen
 * Wiederholungen fair bewertet wird. Mehr Gewicht zählt nie als Rückgang: Bei einer Steigerung sinken die
 * Wiederholungen erst einmal, so wie es der Vorschlag der App auch vorsieht. Der Text nennt die konkreten Änderungen.
 */
data class SatzTrend(
    val richtung: TrendRichtung,
    val gewichtDiffKg: Double,
    val wiederholungenDiff: Int,
    /** Nur bei Zeitsätzen (Plank, Cardio) ungleich 0. */
    val dauerDiffSekunden: Int = 0,
) {
    val hatUnterschied: Boolean get() = abs(gewichtDiffKg) >= 0.01 || wiederholungenDiff != 0 || dauerDiffSekunden != 0

    val text: String
        get() {
            val teile = buildList {
                if (abs(gewichtDiffKg) >= 0.01) add("${vorzeichen(gewichtDiffKg)}${abs(gewichtDiffKg).formatKg()} kg")
                if (wiederholungenDiff != 0) add(tr("${vorzeichen(wiederholungenDiff.toDouble())}${abs(wiederholungenDiff)} Wdh.", "${vorzeichen(wiederholungenDiff.toDouble())}${abs(wiederholungenDiff)} reps"))
                if (dauerDiffSekunden != 0) add("${vorzeichen(dauerDiffSekunden.toDouble())}${abs(dauerDiffSekunden)} s")
            }
            return teile.joinToString(" · ").ifEmpty { tr("wie zuletzt", "same as last time") }
        }

    private fun vorzeichen(wert: Double) = if (wert > 0) "+" else "−"
}

object SatzTrendRechner {

    /** Unterhalb dieser relativen 1RM-Änderung gilt ein Satz als gleich (Rundungsrauschen). */
    const val TOLERANZ = 0.005

    /** Geschätztes Ein-Wiederholungs-Maximum nach Epley. */
    fun geschaetztes1rm(gewichtKg: Double, wiederholungen: Int): Double =
        if (wiederholungen <= 1) gewichtKg else gewichtKg * (1 + wiederholungen / 30.0)

    fun vergleiche(aktuell: SetEntry, vorher: SetEntry): SatzTrend =
        if (aktuell.istZeitsatz && vorher.istZeitsatz) {
            vergleicheDauer(aktuell.dauerSekunden ?: 0, aktuell.gewichtKg, vorher.dauerSekunden ?: 0, vorher.gewichtKg)
        } else {
            vergleiche(aktuell.gewichtKg, aktuell.wiederholungen, vorher.gewichtKg, vorher.wiederholungen)
        }

    /** Zeitsätze: Eine längere Haltezeit bei gleichem Zusatzgewicht ist besser; Zusatzgewicht zählt nur bei gleicher Zeit. */
    fun vergleicheDauer(dauer: Int, gewichtKg: Double, vorherDauer: Int, vorherGewichtKg: Double): SatzTrend {
        val richtung = when {
            vorherDauer <= 0 -> TrendRichtung.GLEICH
            (dauer - vorherDauer).toDouble() / vorherDauer > TOLERANZ -> TrendRichtung.HOCH
            (vorherDauer - dauer).toDouble() / vorherDauer > TOLERANZ -> TrendRichtung.RUNTER
            gewichtKg > vorherGewichtKg -> TrendRichtung.HOCH
            gewichtKg < vorherGewichtKg -> TrendRichtung.RUNTER
            else -> TrendRichtung.GLEICH
        }
        return SatzTrend(
            richtung = richtung,
            gewichtDiffKg = gewichtKg - vorherGewichtKg,
            wiederholungenDiff = 0,
            dauerDiffSekunden = dauer - vorherDauer,
        )
    }

    fun vergleiche(gewichtKg: Double, wiederholungen: Int, vorherKg: Double, vorherWdh: Int): SatzTrend {
        val jetzt = geschaetztes1rm(gewichtKg, wiederholungen)
        val davor = geschaetztes1rm(vorherKg, vorherWdh)
        val gleicheWerte = gewichtKg == vorherKg && wiederholungen == vorherWdh
        val richtung = when {
            gleicheWerte || davor <= 0.0 -> TrendRichtung.GLEICH
            (jetzt - davor) / davor > TOLERANZ -> TrendRichtung.HOCH
            (davor - jetzt) / davor > TOLERANZ && gewichtKg <= vorherKg -> TrendRichtung.RUNTER
            else -> TrendRichtung.GLEICH
        }
        return SatzTrend(
            richtung = richtung,
            gewichtDiffKg = gewichtKg - vorherKg,
            wiederholungenDiff = wiederholungen - vorherWdh,
        )
    }

    /**
     * Trends je Satz-ID einer Übung. Verglichen werden nur Arbeitssätze (Normal, Versagen),
     * jeweils der n-te mit dem n-ten — Aufwärm- und Drop-Sätze bekommen keinen Pfeil, ebenso
     * Sätze, für die es im letzten Training kein Gegenstück gab.
     */
    fun trends(aktuelleSaetze: List<SetEntry>, vorherigeSaetze: List<SetEntry>): Map<Long, SatzTrend> {
        val vorher = vorherigeSaetze.arbeitssaetze()
        return aktuelleSaetze.arbeitssaetze()
            .mapIndexedNotNull { index, satz -> vorher.getOrNull(index)?.let { satz.id to vergleiche(satz, it) } }
            .toMap()
    }

    private fun List<SetEntry>.arbeitssaetze() =
        filter { it.satzTyp.zaehltFuerPr }.sortedWith(compareBy({ it.satzNummer }, { it.timestamp }))
}
