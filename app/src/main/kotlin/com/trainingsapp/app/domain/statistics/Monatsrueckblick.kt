package com.trainingsapp.app.domain.statistics

import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.model.totalVolume
import com.trainingsapp.app.domain.records.SessionRecords
import java.time.YearMonth
import java.time.ZoneId

/** Die Zahlen eines Kalendermonats für die teilbare Karte — nur Trainingswerte, nichts Persönliches. */
data class Monatsrueckblick(
    val monat: YearMonth,
    val trainings: Int,
    val minuten: Int,
    val saetze: Int,
    val volumenKg: Double,
    /** Übungen mit Rekord, je Einheit gezählt (wie im Verlauf). */
    val rekorde: Int,
    /** Übung mit den meisten Sätzen, deutscher Datenbankname. */
    val haeufigsteUebung: String?,
    /** Zählende Sätze je Muskelgruppe, ohne Ganzkörper. */
    val saetzeJeMuskel: Map<MuscleGroup, Int>,
)

object MonatsrueckblickRechner {

    /** Alle Monate mit abgeschlossenem Training, der neueste zuerst. */
    fun berechne(
        sessions: List<WorkoutSession>,
        sets: List<SetEntry>,
        uebungen: Map<Long, Exercise>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Monatsrueckblick> {
        val rekordeJeSession = SessionRecords.anzahlJeSession(sets)
        val saetzeJeSession = sets.groupBy { it.sessionId }
        return sessions.groupBy { YearMonth.from(it.startZeit.atZone(zone)) }
            .map { (monat, imMonat) ->
                val alle = imMonat.flatMap { saetzeJeSession[it.id].orEmpty() }
                // Aufwärmsätze zählen nicht, wie beim Volumen.
                val gezaehlt = alle.filter { it.satzTyp.zaehltFuerVolumen }
                Monatsrueckblick(
                    monat = monat,
                    trainings = imMonat.size,
                    minuten = imMonat.sumOf { it.dauerSekunden ?: 0 } / 60,
                    saetze = gezaehlt.size,
                    volumenKg = alle.totalVolume(),
                    rekorde = imMonat.sumOf { rekordeJeSession[it.id] ?: 0 },
                    // Nach ID, damit eine umbenannte Übung nicht in zwei zerfällt.
                    haeufigsteUebung = gezaehlt.groupBy { it.exerciseId }.maxByOrNull { it.value.size }
                        ?.let { (id, saetze) -> uebungen[id]?.name ?: saetze.last().exerciseName },
                    saetzeJeMuskel = gezaehlt
                        .mapNotNull { uebungen[it.exerciseId]?.muskelgruppe }
                        .filter { it != MuscleGroup.GANZKOERPER }
                        .groupingBy { it }
                        .eachCount(),
                )
            }
            .sortedByDescending { it.monat }
    }
}
