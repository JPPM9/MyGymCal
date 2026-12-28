package com.trainingsapp.app.data.model

import java.time.Instant

data class TrainingPlan(
    val id: Long = 0,
    val name: String,
    val beschreibung: String? = null,
    val notizen: String? = null,
    val wochentage: Set<Weekday> = emptySet(),
    val istArchiviert: Boolean = false,
    val erstelltAm: Instant = Instant.now(),
    val aktualisiertAm: Instant = Instant.now(),
    /** In der Rotation statt an festen Wochentagen; die Reihenfolge ergibt sich aus dem Plannamen. */
    val inRotation: Boolean = false,
)

data class PlanExercise(
    val id: Long = 0,
    val planId: Long,
    val exercise: Exercise,
    val reihenfolge: Int,
    val supersatzGruppe: Int? = null,
    val zielSaetze: Int? = null,
    val zielWiederholungen: String? = null,
    val notizen: String? = null,
    val pausenSekunden: Int? = null,
)

/** Satz- und Pausenvorgabe einer Planübung ohne die Übungsdetails — für Zeitschätzungen. */
data class PlanExerciseSummary(
    val exerciseId: Long,
    val zielSaetze: Int?,
    val pausenSekunden: Int?,
)

data class TrainingPlanDetail(
    val plan: TrainingPlan,
    val exercises: List<PlanExercise>,
)
