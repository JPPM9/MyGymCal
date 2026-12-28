package com.trainingsapp.app.data.model.mapper

import com.trainingsapp.app.data.local.entity.SetEntryEntity
import com.trainingsapp.app.data.local.entity.WorkoutSessionEntity
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSession

fun WorkoutSessionEntity.asExternalModel(): WorkoutSession = WorkoutSession(
    id = id,
    planId = planId,
    planName = planName,
    startZeit = startZeit,
    endZeit = endZeit,
    dauerSekunden = dauerSekunden,
    notizen = notizen,
    istAbgeschlossen = istAbgeschlossen,
)

fun WorkoutSession.asEntity(): WorkoutSessionEntity = WorkoutSessionEntity(
    id = id,
    planId = planId,
    planName = planName,
    startZeit = startZeit,
    endZeit = endZeit,
    dauerSekunden = dauerSekunden,
    notizen = notizen,
    istAbgeschlossen = istAbgeschlossen,
)

fun SetEntryEntity.asExternalModel(): SetEntry = SetEntry(
    id = id,
    sessionId = sessionId,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    satzNummer = satzNummer,
    gewichtKg = gewichtKg,
    wiederholungen = wiederholungen,
    rpe = rpe,
    rir = rir,
    supersatzGruppe = supersatzGruppe,
    timestamp = timestamp,
    dauerSekunden = dauerSekunden,
    satzTyp = SatzTyp.fromStored(satzTyp),
)

fun SetEntry.asEntity(): SetEntryEntity = SetEntryEntity(
    id = id,
    sessionId = sessionId,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    satzNummer = satzNummer,
    gewichtKg = gewichtKg,
    wiederholungen = wiederholungen,
    rpe = rpe,
    rir = rir,
    supersatzGruppe = supersatzGruppe,
    timestamp = timestamp,
    dauerSekunden = dauerSekunden,
    istAufwaermsatz = satzTyp == SatzTyp.AUFWAERMSATZ,
    satzTyp = satzTyp.name,
)
