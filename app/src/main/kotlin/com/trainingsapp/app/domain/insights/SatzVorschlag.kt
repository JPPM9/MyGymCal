package com.trainingsapp.app.domain.insights

import com.trainingsapp.app.data.model.PlanExerciseSummary
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.WorkoutSession
import java.time.Duration

/** „Ein Satz mehr“ für eine stagnierende Übung in dem Plan, mit dem sie zuletzt trainiert wurde. */
data class SatzVorschlag(val planId: Long, val planName: String, val exerciseId: Long, val uebung: String, val vorher: Int) {
    val nachher: Int get() = vorher + 1
}

object SatzVorschlagRechner {

    const val MAX_SAETZE = 5
    /** Liegen die Einheiten weiter auseinander, war es eine Pause und keine Stagnation. */
    private const val MAX_SPANNE_TAGE = 42L

    /**
     * Nur wenn in allen Einheiten der Stagnation genau die Vorgabe trainiert wurde: Wer weniger schafft, ohnehin mehr
     * macht oder gerade erst erhöht hat, bekommt keinen Vorschlag — so kann er sich nicht aufschaukeln.
     */
    fun berechne(
        exerciseId: Long,
        sessions: List<WorkoutSession>,
        sets: List<SetEntry>,
        plaene: List<TrainingPlan>,
        vorgaben: Map<Long, List<PlanExerciseSummary>>,
    ): SatzVorschlag? {
        // Dieselben Einheiten wie beim Stagnations-Hinweis, gezählt aber wie im Training: auch Dropsätze erfüllen die Vorgabe.
        val einheiten = sets.filter { it.exerciseId == exerciseId && it.satzTyp.zaehltFuerVolumen }
            .groupBy { it.sessionId }.values
            .filter { saetze -> saetze.any { it.satzTyp.zaehltFuerPr } }
            .sortedBy { saetze -> saetze.minOf { it.timestamp } }
            .takeLast(InsightEngine.PLATEAU_EINHEITEN)
        if (einheiten.size < InsightEngine.PLATEAU_EINHEITEN) return null
        val letzte = einheiten.last().first()
        val planId = sessions.firstOrNull { it.id == letzte.sessionId }?.planId ?: return null
        val plan = plaene.firstOrNull { it.id == planId } ?: return null
        // Alle aus demselben Plan, sonst wird seine Vorgabe an fremden Trainings gemessen.
        val planJeEinheit = sessions.associate { it.id to it.planId }
        if (einheiten.any { planJeEinheit[it.first().sessionId] != planId }) return null
        // Steht die Übung doppelt im Plan, ist nicht klar, welche Zeile gemeint ist.
        val ziel = vorgaben[planId]?.singleOrNull { it.exerciseId == exerciseId }?.zielSaetze ?: return null
        if (ziel !in 1 until MAX_SAETZE || einheiten.any { it.size != ziel }) return null
        // Mehr Volumen bei gleichem Bestsatz ist Fortschritt.
        fun volumen(saetze: List<SetEntry>) = saetze.sumOf { it.gewichtKg * it.wiederholungen }
        if (volumen(einheiten.last()) > volumen(einheiten.first())) return null
        if (Duration.between(einheiten.first().first().timestamp, letzte.timestamp).toDays() > MAX_SPANNE_TAGE) return null
        return SatzVorschlag(planId, plan.name, exerciseId, letzte.exerciseName, ziel)
    }
}
