package com.trainingsapp.app.domain.statistics

import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.SetEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil

data class KalenderTag(
    val datum: LocalDate,
    /** Zählende Sätze an diesem Tag (ohne Aufwärmsätze). */
    val saetze: Int,
    /** Eingetragene Aktivitäten (Joggen, Fußball …) an diesem Tag; jede zählt für die Farbstufe wie ein Satz. */
    val aktivitaeten: Int = 0,
    /** 0 = kein Training, 1–4 = Intensität relativ zum fleißigsten Tag im Zeitraum. */
    val stufe: Int,
    val inZukunft: Boolean,
)

/** Raster: [wochen] Spalten (älteste links, aktuelle Woche rechts) zu je 7 Tagen (Mo–So). */
data class TrainingsKalender(
    val wochen: List<List<KalenderTag>>,
    /** Tage mit mindestens einem Satz oder einer Aktivität, bis einschließlich heute. */
    val trainingstage: Int,
    /** Alle Tage des Zeitraums bis einschließlich heute. */
    val tageBisHeute: Int,
    val maxSaetzeProTag: Int,
)

/** Aktivitäts-Raster der letzten Kalenderwochen — jeder Tag so dunkel, wie viele Sätze er hatte. */
object TrainingsKalenderRechner {

    const val STANDARD_WOCHEN = 12
    const val STUFEN = 4

    fun berechne(
        sets: List<SetEntry>,
        heute: LocalDate = LocalDate.now(),
        wochen: Int = STANDARD_WOCHEN,
        zone: ZoneId = ZoneId.systemDefault(),
        aktivitaeten: List<Aktivitaet> = emptyList(),
    ): TrainingsKalender {
        val saetzeJeTag = sets.filter { it.satzTyp.zaehltFuerVolumen }
            .groupingBy { it.timestamp.atZone(zone).toLocalDate() }
            .eachCount()
        val aktivitaetenJeTag = aktivitaeten.groupingBy { it.datum }.eachCount()
        // Aktivitäten zählen je eine Einheit: ein Tag nur mit Joggen ist sichtbar, aber nie dunkler als ein langes Training.
        fun einheiten(tag: LocalDate) = (saetzeJeTag[tag] ?: 0) + (aktivitaetenJeTag[tag] ?: 0)
        val erstesDatum = heute.with(DayOfWeek.MONDAY).minusWeeks((wochen - 1).toLong())
        val tage = (0 until wochen * 7).map { erstesDatum.plusDays(it.toLong()) }
        val maximum = tage.filter { !it.isAfter(heute) }.maxOfOrNull { einheiten(it) } ?: 0

        val spalten = tage.chunked(7).map { woche ->
            woche.map { datum ->
                val zukunft = datum.isAfter(heute)
                val einheiten = if (zukunft) 0 else einheiten(datum)
                KalenderTag(
                    datum, if (zukunft) 0 else saetzeJeTag[datum] ?: 0, if (zukunft) 0 else aktivitaetenJeTag[datum] ?: 0,
                    stufe(einheiten, maximum), inZukunft = zukunft,
                )
            }
        }
        val bisHeute = tage.filter { !it.isAfter(heute) }
        return TrainingsKalender(
            wochen = spalten,
            trainingstage = bisHeute.count { einheiten(it) > 0 },
            tageBisHeute = bisHeute.size,
            maxSaetzeProTag = maximum,
        )
    }

    private fun stufe(saetze: Int, maximum: Int): Int {
        if (saetze <= 0 || maximum <= 0) return 0
        return ceil(saetze * STUFEN.toDouble() / maximum).toInt().coerceIn(1, STUFEN)
    }
}
