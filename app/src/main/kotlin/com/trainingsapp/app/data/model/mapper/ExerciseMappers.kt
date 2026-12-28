package com.trainingsapp.app.data.model.mapper

import com.trainingsapp.app.data.local.entity.ExerciseEntity
import com.trainingsapp.app.data.model.Exercise

fun ExerciseEntity.asExternalModel(): Exercise = Exercise(
    id = id,
    name = name,
    muskelgruppe = muskelgruppe,
    untergruppe = untergruppe,
    kategorie = kategorie,
    notizen = notizen,
    istArchiviert = istArchiviert,
    erstelltAm = erstelltAm,
    istZeitbasiert = istZeitbasiert,
    geraet = geraet,
    anleitung = anleitung,
    katalogId = katalogId,
)

fun Exercise.asEntity(): ExerciseEntity = ExerciseEntity(
    id = id,
    name = name,
    muskelgruppe = muskelgruppe,
    untergruppe = untergruppe,
    kategorie = kategorie,
    notizen = notizen,
    istArchiviert = istArchiviert,
    erstelltAm = erstelltAm,
    istZeitbasiert = istZeitbasiert,
    geraet = geraet,
    anleitung = anleitung,
    katalogId = katalogId,
)
