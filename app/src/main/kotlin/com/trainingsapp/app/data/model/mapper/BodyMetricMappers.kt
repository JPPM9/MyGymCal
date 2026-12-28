package com.trainingsapp.app.data.model.mapper

import com.trainingsapp.app.data.local.entity.BodyMetricEntryEntity
import com.trainingsapp.app.data.model.BodyMetricEntry

fun BodyMetricEntryEntity.asExternalModel(): BodyMetricEntry = BodyMetricEntry(
    id = id,
    datum = datum,
    gewichtKg = gewichtKg,
    koerperfettProzent = koerperfettProzent,
    muskelmasseKg = muskelmasseKg,
    bauchumfangCm = bauchumfangCm,
    brustumfangCm = brustumfangCm,
    armumfangCm = armumfangCm,
    oberschenkelumfangCm = oberschenkelumfangCm,
    wadenumfangCm = wadenumfangCm,
    hueftumfangCm = hueftumfangCm,
    schulterumfangCm = schulterumfangCm,
    quelle = quelle,
    notizen = notizen,
    erstelltAm = erstelltAm,
)

fun BodyMetricEntry.asEntity(): BodyMetricEntryEntity = BodyMetricEntryEntity(
    id = id,
    datum = datum,
    gewichtKg = gewichtKg,
    koerperfettProzent = koerperfettProzent,
    muskelmasseKg = muskelmasseKg,
    bauchumfangCm = bauchumfangCm,
    brustumfangCm = brustumfangCm,
    armumfangCm = armumfangCm,
    oberschenkelumfangCm = oberschenkelumfangCm,
    wadenumfangCm = wadenumfangCm,
    hueftumfangCm = hueftumfangCm,
    schulterumfangCm = schulterumfangCm,
    quelle = quelle,
    notizen = notizen,
    erstelltAm = erstelltAm,
)
