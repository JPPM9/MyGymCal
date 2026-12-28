package com.trainingsapp.app.domain.records

import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.model.totalVolume
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ExercisePersonalRecord(
    val exerciseId: Long,
    val exerciseName: String,
    val hoechstesGewichtKg: Double?,
    val hoechstesGewichtDatum: LocalDate?,
    /** Satz mit dem höchsten geschätzten 1RM (bei reinen Körpergewichtsübungen: meiste Wdh.). */
    val staerksterSatz: SetEntry?,
    val staerksterSatzDatum: LocalDate?,
    /** Größtes Volumen dieser Übung INNERHALB EINER Trainingseinheit. */
    val groesstesVolumenKg: Double?,
    val groesstesVolumenDatum: LocalDate?,
)

data class GlobaleRekorde(
    val groesstesSessionVolumenKg: Double?,
    val groesstesSessionVolumenDatum: LocalDate?,
    val laengstesTrainingSekunden: Int?,
    val laengstesTrainingDatum: LocalDate?,
)

object PersonalRecordsCalculator {

    private fun Instant.toLocalDate(): LocalDate = atZone(ZoneId.systemDefault()).toLocalDate()

    /** Automatisch erkannte Bestleistungen je Übung. Aufwärmsätze zählen bewusst nicht
     * mit — sonst könnte ein leichter Einwärmsatz eine echte Bestleistung verfälschen. */
    fun proUebung(sets: List<SetEntry>): List<ExercisePersonalRecord> {
        val relevanteSaetze = sets.filter { it.satzTyp.zaehltFuerPr }
        return relevanteSaetze.groupBy { it.exerciseId }.map { (exerciseId, saetze) ->
            val hoechstesGewicht = saetze.maxByOrNull { it.gewichtKg }
            val staerksterSatz = Rekordregel.staerksterSatz(saetze)
            val groesstesVolumen = saetze.groupBy { it.sessionId }
                .map { (_, saetzeInSession) ->
                    saetzeInSession.totalVolume() to saetzeInSession.first().timestamp
                }
                .maxByOrNull { it.first }

            ExercisePersonalRecord(
                exerciseId = exerciseId,
                exerciseName = saetze.first().exerciseName,
                hoechstesGewichtKg = hoechstesGewicht?.gewichtKg,
                hoechstesGewichtDatum = hoechstesGewicht?.timestamp?.toLocalDate(),
                staerksterSatz = staerksterSatz,
                staerksterSatzDatum = staerksterSatz?.timestamp?.toLocalDate(),
                groesstesVolumenKg = groesstesVolumen?.first,
                groesstesVolumenDatum = groesstesVolumen?.second?.toLocalDate(),
            )
        }.sortedBy { it.exerciseName }
    }

    fun global(
        sessions: List<WorkoutSession>,
        setsBySessionId: Map<Long, List<SetEntry>>,
    ): GlobaleRekorde {
        val sessionVolumen = sessions.map { session -> session to (setsBySessionId[session.id] ?: emptyList()).totalVolume() }
        val groessteSession = sessionVolumen.maxByOrNull { it.second }
        val laengstesTraining = sessions.filter { it.dauerSekunden != null }.maxByOrNull { it.dauerSekunden!! }

        return GlobaleRekorde(
            groesstesSessionVolumenKg = groessteSession?.second,
            groesstesSessionVolumenDatum = groessteSession?.first?.startZeit?.toLocalDate(),
            laengstesTrainingSekunden = laengstesTraining?.dauerSekunden,
            laengstesTrainingDatum = laengstesTraining?.startZeit?.toLocalDate(),
        )
    }
}
