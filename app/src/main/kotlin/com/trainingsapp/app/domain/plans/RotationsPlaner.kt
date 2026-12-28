package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.WorkoutSession

/**
 * Rotation statt fester Wochentage: Pläne wie „Ganzkörper A/B/C“ laufen der Reihe nach, egal an welchem
 * Tag trainiert wird. Die Reihenfolge ergibt sich aus dem Plannamen (A → B → C); nach dem letzten Plan
 * beginnt die Rotation von vorn.
 */
object RotationsPlaner {

    fun reihenfolge(plaene: List<TrainingPlan>): List<TrainingPlan> =
        plaene.filter { it.inRotation && !it.istArchiviert }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name.trim() })

    /**
     * Der Plan, der als Nächstes dran ist: derjenige nach dem zuletzt abgeschlossenen Rotationsplan.
     * Wurde noch keiner trainiert (oder wurde dessen Plan gelöscht), ist es der erste. Trainings mit
     * anderen Plänen oder ohne Plan verschieben die Rotation nicht.
     */
    fun naechster(plaene: List<TrainingPlan>, abgeschlosseneSessions: List<WorkoutSession>): TrainingPlan? {
        val rotation = reihenfolge(plaene)
        if (rotation.isEmpty()) return null
        val ids = rotation.map { it.id }.toSet()
        val letzte = abgeschlosseneSessions
            .filter { it.istAbgeschlossen && it.planId in ids }
            .maxByOrNull { it.startZeit }
            ?: return rotation.first()
        val index = rotation.indexOfFirst { it.id == letzte.planId }
        return rotation[(index + 1) % rotation.size]
    }
}
