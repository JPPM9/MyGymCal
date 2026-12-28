package com.trainingsapp.app.domain.statistics

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.model.totalVolume
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class StatistikZeitraum(val anzeigename: String, val wochenAnzahl: Int?) {
    VIER_WOCHEN(tr("4 Wochen", "4 weeks"), 4),
    ZWOELF_WOCHEN(tr("12 Wochen", "12 weeks"), 12),
    EIN_JAHR(tr("52 Wochen", "52 weeks"), 52),
    ALLE(tr("Alle", "All"), null),
}

data class WochenWert(val wochenStart: LocalDate, val wert: Double)

object StatisticsCalculator {

    private fun Instant.toLocalDate(): LocalDate = atZone(ZoneId.systemDefault()).toLocalDate()
    private fun LocalDate.wochenStart(): LocalDate = with(DayOfWeek.MONDAY)

    private fun cutoff(zeitraum: StatistikZeitraum, heute: LocalDate): LocalDate? =
        zeitraum.wochenAnzahl?.let { heute.minusWeeks(it.toLong()) }

    /** Wochenraster für die X-Achse — auch Wochen ohne Training werden als 0 angezeigt.
     * "Alle" begrenzt das Raster auf max. 104 Wochen (2 Jahre), damit der Chart nicht
     * bei sehr alten Daten unbegrenzt breit wird. */
    private fun wochenRaster(zeitraum: StatistikZeitraum, heute: LocalDate): List<LocalDate> {
        val anzahl = zeitraum.wochenAnzahl ?: 104
        val letzteWoche = heute.wochenStart()
        return (0 until anzahl).map { index -> letzteWoche.minusWeeks((anzahl - 1 - index).toLong()) }
    }

    private fun <T> bucketByWeek(
        items: List<T>,
        zeitraum: StatistikZeitraum,
        heute: LocalDate,
        datumVon: (T) -> LocalDate,
        aggregat: (List<T>) -> Double,
    ): List<WochenWert> {
        val grenze = cutoff(zeitraum, heute)
        val gefiltert = if (grenze == null) items else items.filter { datumVon(it) >= grenze }
        val proWoche = gefiltert.groupBy { datumVon(it).wochenStart() }
        return wochenRaster(zeitraum, heute).map { woche -> WochenWert(woche, proWoche[woche]?.let(aggregat) ?: 0.0) }
    }

    fun trainingshaeufigkeit(
        sessions: List<WorkoutSession>,
        zeitraum: StatistikZeitraum,
        heute: LocalDate = LocalDate.now(),
    ): List<WochenWert> =
        bucketByWeek(sessions, zeitraum, heute, { it.startZeit.toLocalDate() }) { it.size.toDouble() }

    fun gesamtvolumenProWoche(
        sessions: List<WorkoutSession>,
        setsBySessionId: Map<Long, List<SetEntry>>,
        zeitraum: StatistikZeitraum,
        heute: LocalDate = LocalDate.now(),
    ): List<WochenWert> =
        bucketByWeek(sessions, zeitraum, heute, { it.startZeit.toLocalDate() }) { sessionsInWoche ->
            sessionsInWoche.sumOf { (setsBySessionId[it.id] ?: emptyList()).totalVolume() }
        }

    fun trainingszeitMinutenProWoche(
        sessions: List<WorkoutSession>,
        zeitraum: StatistikZeitraum,
        heute: LocalDate = LocalDate.now(),
    ): List<WochenWert> =
        bucketByWeek(sessions, zeitraum, heute, { it.startZeit.toLocalDate() }) { sessionsInWoche ->
            sessionsInWoche.sumOf { (it.dauerSekunden ?: 0) / 60.0 }
        }

    /** Durchschnittsgewicht über ALLE Übungen hinweg (grober Anhaltspunkt für die
     * Trainingsintensität insgesamt) — nicht zu verwechseln mit der Entwicklung
     * pro Übung, die gezielt eine einzelne Übung betrachtet. */
    fun durchschnittsgewichtProWoche(
        sets: List<SetEntry>,
        zeitraum: StatistikZeitraum,
        heute: LocalDate = LocalDate.now(),
    ): List<WochenWert> =
        bucketByWeek(sets.filter { it.satzTyp.zaehltFuerVolumen && !it.istZeitsatz }, zeitraum, heute, { it.timestamp.toLocalDate() }) { setsInWoche ->
            setsInWoche.map { it.gewichtKg }.average()
        }


    fun muskelgruppenVerteilung(
        sets: List<SetEntry>,
        exercisesById: Map<Long, Exercise>,
        zeitraum: StatistikZeitraum,
        heute: LocalDate = LocalDate.now(),
    ): Map<MuscleGroup, Double> {
        val grenze = cutoff(zeitraum, heute)
        val gefiltert = sets.filter { it.satzTyp.zaehltFuerVolumen }
            .filter { grenze == null || it.timestamp.toLocalDate() >= grenze }
        return gefiltert
            .mapNotNull { set -> exercisesById[set.exerciseId]?.muskelgruppe?.let { it to set } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, setsForGroup) -> setsForGroup.sumOf { it.gewichtKg * it.wiederholungen } }
    }
}
