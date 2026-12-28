package com.trainingsapp.app.data.model.mapper

import com.trainingsapp.app.data.local.entity.GoalEntity
import com.trainingsapp.app.data.model.Goal

fun GoalEntity.asExternalModel(): Goal = Goal(
    id = id,
    titel = titel,
    typ = typ,
    zielwert = zielwert,
    startwert = startwert,
    einheit = einheit,
    exerciseId = exerciseId,
    richtung = richtung,
    aktuellerWertManuell = aktuellerWertManuell,
    zieldatum = zieldatum,
    notizen = notizen,
    istArchiviert = istArchiviert,
    erstelltAm = erstelltAm,
    aktualisiertAm = aktualisiertAm,
)

fun Goal.asEntity(): GoalEntity = GoalEntity(
    id = id,
    titel = titel,
    typ = typ,
    zielwert = zielwert,
    startwert = startwert,
    einheit = einheit,
    exerciseId = exerciseId,
    richtung = richtung,
    aktuellerWertManuell = aktuellerWertManuell,
    zieldatum = zieldatum,
    notizen = notizen,
    istArchiviert = istArchiviert,
    erstelltAm = erstelltAm,
    aktualisiertAm = aktualisiertAm,
)
