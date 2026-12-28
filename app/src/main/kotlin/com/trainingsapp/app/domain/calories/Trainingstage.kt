package com.trainingsapp.app.domain.calories

import com.trainingsapp.app.core.common.toWeekday
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.model.WorkoutSession
import java.time.LocalDate
import java.time.ZoneId

/** Alles, was die Kalorienziele über den Trainingsrhythmus wissen müssen. */
data class Trainingskontext(
    val trainingstageProWoche: Int?,
    /** Heute Trainingstag? null, wenn es sich (noch) nicht sagen lässt. */
    val heuteIstTrainingstag: Boolean?,
)

/** Woher die App weiß, wie viele Tage pro Woche trainiert wird und ob heute einer davon ist. */
object Trainingstage {

    /**
     * Trainingstage pro Woche: bevorzugt die Angabe im Trainingsprofil, sonst die Zahl der verschiedenen
     * Wochentage über alle Pläne. Pläne in der Rotation haben keine festen Tage und zählen nicht — ohne
     * Profil und ohne Wochentage gibt es keine Antwort (null).
     */
    fun proWoche(training: TrainingProfile, plaene: List<TrainingPlan>): Int? =
        training.einheitenProWoche
            ?: plaene.flatMap { it.wochentage }.distinct().size.takeIf { it > 0 }

    /**
     * Ist heute ein Trainingstag? `true` bei bereits abgeschlossener Einheit, eingetragener Aktivität oder einem Plan
     * für den Wochentag, `false`, wenn feste Wochentage existieren und heute keiner ist, sonst `null` (z. B. nur
     * Rotation — dann steht erst nach dem Training fest, dass heute einer war).
     */
    fun heuteIstTrainingstag(
        heute: Weekday,
        plaene: List<TrainingPlan>,
        heuteTrainiert: Boolean,
        heuteAktivitaet: Boolean = false,
    ): Boolean? {
        if (heuteTrainiert || heuteAktivitaet) return true
        val festeTage = plaene.flatMap { it.wochentage }
        return when {
            heute in festeTage -> true
            festeTage.isNotEmpty() -> false
            else -> null
        }
    }

    /** Bündelt beides aus Profil, Plänen, abgeschlossenen Einheiten und eingetragenen Aktivitäten. */
    fun kontext(
        training: TrainingProfile,
        plaene: List<TrainingPlan>,
        abgeschlosseneSessions: List<WorkoutSession>,
        heute: LocalDate = LocalDate.now(),
        aktivitaetstage: Set<LocalDate> = emptySet(),
    ): Trainingskontext {
        val heuteTrainiert = abgeschlosseneSessions.any { it.startZeit.atZone(ZoneId.systemDefault()).toLocalDate() == heute }
        val heuteAktivitaet = heute in aktivitaetstage
        return Trainingskontext(
            trainingstageProWoche = proWoche(training, plaene),
            heuteIstTrainingstag = heuteIstTrainingstag(heute.toWeekday(), plaene, heuteTrainiert, heuteAktivitaet),
        )
    }
}
