package com.trainingsapp.app.data.model.mapper

import com.trainingsapp.app.data.local.entity.PlanExerciseEntity
import com.trainingsapp.app.data.local.entity.TrainingPlanEntity
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.TrainingPlan

fun TrainingPlanEntity.asExternalModel(): TrainingPlan = TrainingPlan(
    id = id,
    name = name,
    beschreibung = beschreibung,
    notizen = notizen,
    wochentage = wochentage,
    istArchiviert = istArchiviert,
    erstelltAm = erstelltAm,
    aktualisiertAm = aktualisiertAm,
    inRotation = inRotation,
)

fun TrainingPlan.asEntity(): TrainingPlanEntity = TrainingPlanEntity(
    id = id,
    name = name,
    beschreibung = beschreibung,
    notizen = notizen,
    wochentage = wochentage,
    istArchiviert = istArchiviert,
    erstelltAm = erstelltAm,
    aktualisiertAm = aktualisiertAm,
    inRotation = inRotation,
)

fun PlanExerciseEntity.asExternalModel(exercise: Exercise): PlanExercise = PlanExercise(
    id = id,
    planId = planId,
    exercise = exercise,
    reihenfolge = reihenfolge,
    supersatzGruppe = supersatzGruppe,
    zielSaetze = zielSaetze,
    zielWiederholungen = zielWiederholungen,
    notizen = notizen,
    pausenSekunden = pausenSekunden,
)

fun PlanExercise.asEntity(): PlanExerciseEntity = PlanExerciseEntity(
    id = id,
    planId = planId,
    exerciseId = exercise.id,
    reihenfolge = reihenfolge,
    supersatzGruppe = supersatzGruppe,
    zielSaetze = zielSaetze,
    zielWiederholungen = zielWiederholungen,
    notizen = notizen,
    pausenSekunden = pausenSekunden,
)
