package com.trainingsapp.app.domain.goals

import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.model.Goal
import com.trainingsapp.app.data.model.GoalRichtung
import com.trainingsapp.app.data.model.GoalTyp
import com.trainingsapp.app.data.model.SetEntry
import kotlin.math.roundToInt

data class GoalProgress(
    val aktuellerWert: Double?,
    /** 0..100+ (kann bei Zielüberschreitung über 100 liegen), null wenn noch keine Daten vorliegen. */
    val fortschrittProzent: Int?,
    val istErreicht: Boolean,
)

object GoalProgressCalculator {

    /** Der Wert aus dem neuesten Eintrag, der ihn hat: der letzte Eintrag enthält oft nur Maße. */
    fun neuesterWert(bodyMetrics: List<BodyMetricEntry>, wert: (BodyMetricEntry) -> Double?): Double? =
        bodyMetrics.filter { wert(it) != null }.maxByOrNull { it.datum }?.let(wert)

    fun calculate(
        goal: Goal,
        bodyMetrics: List<BodyMetricEntry>,
        setEntries: List<SetEntry>,
    ): GoalProgress {
        val aktuellerWert = when (goal.typ) {
            GoalTyp.KOERPERGEWICHT -> neuesterWert(bodyMetrics) { it.gewichtKg }

            GoalTyp.KOERPERFETT -> neuesterWert(bodyMetrics) { it.koerperfettProzent }

            GoalTyp.UEBUNGS_PR -> setEntries
                .filter { it.satzTyp.zaehltFuerPr && it.exerciseId == goal.exerciseId }
                .maxByOrNull { it.gewichtKg }
                ?.gewichtKg

            GoalTyp.MANUELL -> goal.aktuellerWertManuell
        }
        return progressFrom(goal, aktuellerWert)
    }

    internal fun progressFrom(goal: Goal, aktuellerWert: Double?): GoalProgress {
        if (aktuellerWert == null) return GoalProgress(null, null, false)

        val gesamtstrecke = goal.zielwert - goal.startwert
        val fortschritt = if (gesamtstrecke == 0.0) {
            1.0
        } else {
            (aktuellerWert - goal.startwert) / gesamtstrecke
        }
        val erreicht = when (goal.richtung) {
            GoalRichtung.AUFWAERTS -> aktuellerWert >= goal.zielwert
            GoalRichtung.ABWAERTS -> aktuellerWert <= goal.zielwert
        }
        // Ohne Messung beim Anlegen steht der Start auf 0; 0 kg oder 0 % ist aber kein Ausgangspunkt.
        val ohneStart = goal.startwert <= 0.0 && (goal.typ == GoalTyp.KOERPERGEWICHT || goal.typ == GoalTyp.KOERPERFETT)
        val prozent = if (ohneStart) {
            100.takeIf { erreicht }
        } else {
            (fortschritt * 100).roundToInt().coerceAtLeast(0)
        }
        return GoalProgress(aktuellerWert, prozent, erreicht)
    }
}
