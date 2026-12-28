package com.trainingsapp.app.data.model.mapper

import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.Trainingserfahrung
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.Ausruestung
import com.trainingsapp.app.data.local.entity.ActivityEntryEntity
import com.trainingsapp.app.data.local.entity.UserProfileEntity
import com.trainingsapp.app.data.model.ActivityEntry
import com.trainingsapp.app.data.model.UserProfile

fun UserProfileEntity.asExternalModel(): UserProfile = UserProfile(
    geschlecht = geschlecht,
    alterJahre = alterJahre,
    koerpergroesseCm = koerpergroesseCm,
    gewichtKg = gewichtKg,
    zielgewichtKg = zielgewichtKg,
    koerperfettProzent = koerperfettProzent,
    muskelmasseKg = muskelmasseKg,
    bauchumfangCm = bauchumfangCm,
    halsumfangCm = halsumfangCm,
    hueftumfangCm = hueftumfangCm,
    berufAktivitaet = berufAktivitaet,
    schritteProTag = schritteProTag,
    schlafstundenProNacht = schlafstundenProNacht,
    aktivesZiel = aktivesZiel,
    kcalAnpassung = kcalAnpassung,
    kcalAnpassungSeit = kcalAnpassungSeit,
    kcalAnpassungBasis = kcalAnpassungBasis,
    aktualisiertAm = aktualisiertAm,
    training = trainingProfile(),
)

fun UserProfileEntity.trainingProfile(): TrainingProfile = TrainingProfile(
    ziel = enumOrNull<TrainingsZiel>(trainingsZiel),
    einheitenProWoche = einheitenProWoche,
    erfahrung = enumOrNull<Trainingserfahrung>(erfahrung),
    bevorzugteTage = enumSet<Weekday>(bevorzugteTage),
    fussballTage = enumSet<Weekday>(fussballTage),
    minutenProEinheit = minutenProEinheit,
    ausruestung = enumOrNull<Ausruestung>(ausruestung),
    fokus = enumSet<MuscleGroup>(fokusMuskelgruppen),
)

/** Überträgt nur die Trainingsprofil-Spalten, alle übrigen Profilwerte bleiben unverändert. */
fun UserProfileEntity.withTraining(training: TrainingProfile): UserProfileEntity = copy(
    trainingsZiel = training.ziel?.name,
    einheitenProWoche = training.einheitenProWoche,
    erfahrung = training.erfahrung?.name,
    bevorzugteTage = training.bevorzugteTage.joinNames(),
    fussballTage = training.fussballTage.joinNames(),
    minutenProEinheit = training.minutenProEinheit,
    ausruestung = training.ausruestung?.name,
    fokusMuskelgruppen = training.fokus.joinNames(),
)

private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
    name?.let { n -> enumValues<E>().firstOrNull { it.name == n } }

private inline fun <reified E : Enum<E>> enumSet(names: String?): Set<E> =
    names.orEmpty().split(',').mapNotNull { enumOrNull<E>(it.trim()) }.toSet()

private fun Set<Enum<*>>.joinNames(): String? = if (isEmpty()) null else sortedBy { it.ordinal }.joinToString(",") { it.name }

fun UserProfile.asEntity(): UserProfileEntity = UserProfileEntity(
    id = 1,
    geschlecht = geschlecht,
    alterJahre = alterJahre,
    koerpergroesseCm = koerpergroesseCm,
    gewichtKg = gewichtKg,
    zielgewichtKg = zielgewichtKg,
    koerperfettProzent = koerperfettProzent,
    muskelmasseKg = muskelmasseKg,
    bauchumfangCm = bauchumfangCm,
    halsumfangCm = halsumfangCm,
    hueftumfangCm = hueftumfangCm,
    berufAktivitaet = berufAktivitaet,
    schritteProTag = schritteProTag,
    schlafstundenProNacht = schlafstundenProNacht,
    aktivesZiel = aktivesZiel,
    kcalAnpassung = kcalAnpassung,
    kcalAnpassungSeit = kcalAnpassungSeit,
    kcalAnpassungBasis = kcalAnpassungBasis,
    aktualisiertAm = aktualisiertAm,
)

fun ActivityEntryEntity.asExternalModel(): ActivityEntry = ActivityEntry(
    id = id,
    sportart = sportart,
    stundenProWoche = stundenProWoche,
    intensitaet = intensitaet,
)

fun ActivityEntry.asEntity(): ActivityEntryEntity = ActivityEntryEntity(
    id = id,
    sportart = sportart,
    stundenProWoche = stundenProWoche,
    intensitaet = intensitaet,
)
