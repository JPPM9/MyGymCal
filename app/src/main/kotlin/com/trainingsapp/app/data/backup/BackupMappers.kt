package com.trainingsapp.app.data.backup

import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.LebensmittelQuelle
import com.trainingsapp.app.data.local.entity.FoodEntryEntity
import com.trainingsapp.app.data.local.entity.FoodItemEntity
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.data.local.entity.LocationEntity
import com.trainingsapp.app.data.local.entity.WaterDayEntity
import com.trainingsapp.app.data.local.entity.WochenregelEntity
import com.trainingsapp.app.data.local.entity.ActivityLogEntity
import com.trainingsapp.app.data.local.entity.ActivityEntryEntity
import com.trainingsapp.app.data.local.entity.BodyMetricEntryEntity
import com.trainingsapp.app.data.local.entity.ExerciseEntity
import com.trainingsapp.app.data.local.entity.GoalEntity
import com.trainingsapp.app.data.local.entity.PlanExerciseEntity
import com.trainingsapp.app.data.local.entity.SetEntryEntity
import com.trainingsapp.app.data.local.entity.TrainingPlanEntity
import com.trainingsapp.app.data.local.entity.UnlockedAchievementEntity
import com.trainingsapp.app.data.local.entity.UserProfileEntity
import com.trainingsapp.app.data.local.entity.WorkoutSessionEntity
import com.trainingsapp.app.data.model.BerufAktivitaet
import com.trainingsapp.app.data.model.BodyMetricQuelle
import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geschlecht
import com.trainingsapp.app.data.model.GoalRichtung
import com.trainingsapp.app.data.model.GoalTyp
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.model.enumOder
import com.trainingsapp.app.data.model.enumOderNull
import com.trainingsapp.app.core.common.tr
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** XP und Liga gehen jeden Tag ab dem ersten Eintrag durch: Mit einem Jahr weit vor 0 würde die App nie fertig. */
private fun pruefeJahr(jahr: Int) = require(jahr in 1..9999) {
    tr("Die Sicherung enthält ein ungültiges Datum (Jahr $jahr).", "The backup contains an invalid date (year $jahr).")
}

private fun String.alsDatum(): LocalDate = LocalDate.parse(this).also { pruefeJahr(it.year) }

private fun Long.alsZeitpunkt(): Instant = Instant.ofEpochMilli(this).also { pruefeJahr(it.atOffset(ZoneOffset.UTC).year) }

fun LocationEntity.toBackup() = LocationBackup(id = id, name = name, geraete = geraete.map { it.name })

fun LocationBackup.toEntity() = LocationEntity(
    id = id,
    name = name,
    geraete = geraete.mapNotNull { enumOderNull<Geraet>(it) }.toSet(),
)

fun ActivityLogEntity.toBackup() = ActivityLogBackup(
    id = id, datum = datum.toString(), sportart = sportart, minuten = minuten, distanzKm = distanzKm,
    intensitaet = intensitaet, kcal = kcal, notiz = notiz, erstelltAmEpochMillis = erstelltAm.toEpochMilli(),
)

fun ActivityLogBackup.toEntity() = ActivityLogEntity(
    id = id, datum = datum.alsDatum(), sportart = sportart, minuten = minuten, distanzKm = distanzKm,
    intensitaet = intensitaet, kcal = kcal, notiz = notiz, erstelltAm = erstelltAmEpochMillis.alsZeitpunkt(),
)

fun WaterDayEntity.toBackup() = WaterDayBackup(datum = datum.toString(), milliliter = milliliter)

fun WaterDayBackup.toEntity() = WaterDayEntity(datum = datum.alsDatum(), milliliter = milliliter)

fun WochenregelEntity.toBackup() = WochenregelBackup(wochenStart.toString(), wochenziel, ziel, einheitTage.map { it.name }, aktivitaetTage.map { it.name })

fun WochenregelBackup.toEntity() = WochenregelEntity(
    wochenStart = wochenStart.alsDatum(),
    wochenziel = wochenziel,
    ziel = ziel,
    einheitTage = einheitTage.mapNotNull { enumOderNull<Weekday>(it) }.toSet(),
    aktivitaetTage = aktivitaetTage.mapNotNull { enumOderNull<Weekday>(it) }.toSet(),
)

fun ExerciseEntity.toBackup() = ExerciseBackup(
    id = id,
    name = name,
    muskelgruppe = muskelgruppe.name,
    untergruppe = untergruppe,
    kategorie = kategorie.name,
    notizen = notizen,
    istArchiviert = istArchiviert,
    erstelltAmEpochMillis = erstelltAm.toEpochMilli(),
    istZeitbasiert = istZeitbasiert,
    geraet = geraet?.name,
    anleitung = anleitung,
    katalogId = katalogId,
)

fun ExerciseBackup.toEntity() = ExerciseEntity(
    id = id,
    name = name,
    muskelgruppe = enumOder(muskelgruppe, MuscleGroup.GANZKOERPER),
    untergruppe = untergruppe,
    kategorie = enumOder(kategorie, ExerciseCategory.SONSTIGES),
    notizen = notizen,
    istArchiviert = istArchiviert,
    erstelltAm = erstelltAmEpochMillis.alsZeitpunkt(),
    istZeitbasiert = istZeitbasiert,
    geraet = enumOderNull<Geraet>(geraet),
    anleitung = anleitung,
    katalogId = katalogId,
)

fun TrainingPlanEntity.toBackup() = TrainingPlanBackup(
    id = id,
    name = name,
    beschreibung = beschreibung,
    notizen = notizen,
    wochentage = wochentage.map { it.name },
    istArchiviert = istArchiviert,
    erstelltAmEpochMillis = erstelltAm.toEpochMilli(),
    aktualisiertAmEpochMillis = aktualisiertAm.toEpochMilli(),
    inRotation = inRotation,
)

fun TrainingPlanBackup.toEntity() = TrainingPlanEntity(
    id = id,
    name = name,
    beschreibung = beschreibung,
    notizen = notizen,
    wochentage = wochentage.mapNotNull { enumOderNull<Weekday>(it) }.toSet(),
    istArchiviert = istArchiviert,
    erstelltAm = erstelltAmEpochMillis.alsZeitpunkt(),
    aktualisiertAm = aktualisiertAmEpochMillis.alsZeitpunkt(),
    inRotation = inRotation,
)

fun PlanExerciseEntity.toBackup() = PlanExerciseBackup(
    id = id,
    planId = planId,
    exerciseId = exerciseId,
    reihenfolge = reihenfolge,
    supersatzGruppe = supersatzGruppe,
    zielSaetze = zielSaetze,
    zielWiederholungen = zielWiederholungen,
    notizen = notizen,
    pausenSekunden = pausenSekunden,
)

fun PlanExerciseBackup.toEntity() = PlanExerciseEntity(
    id = id,
    planId = planId,
    exerciseId = exerciseId,
    reihenfolge = reihenfolge,
    supersatzGruppe = supersatzGruppe,
    zielSaetze = zielSaetze,
    zielWiederholungen = zielWiederholungen,
    notizen = notizen,
    pausenSekunden = pausenSekunden,
)

fun WorkoutSessionEntity.toBackup() = WorkoutSessionBackup(
    id = id,
    planId = planId,
    planName = planName,
    startZeitEpochMillis = startZeit.toEpochMilli(),
    endZeitEpochMillis = endZeit?.toEpochMilli(),
    dauerSekunden = dauerSekunden,
    notizen = notizen,
    istAbgeschlossen = istAbgeschlossen,
)

fun WorkoutSessionBackup.toEntity() = WorkoutSessionEntity(
    id = id,
    planId = planId,
    planName = planName,
    startZeit = startZeitEpochMillis.alsZeitpunkt(),
    endZeit = endZeitEpochMillis?.alsZeitpunkt(),
    dauerSekunden = dauerSekunden,
    notizen = notizen,
    istAbgeschlossen = istAbgeschlossen,
)

fun SetEntryEntity.toBackup() = SetEntryBackup(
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
    timestampEpochMillis = timestamp.toEpochMilli(),
    dauerSekunden = dauerSekunden,
    istAufwaermsatz = istAufwaermsatz,
    satzTyp = satzTyp,
)

fun SetEntryBackup.toEntity() = SetEntryEntity(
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
    timestamp = timestampEpochMillis.alsZeitpunkt(),
    dauerSekunden = dauerSekunden,
    istAufwaermsatz = istAufwaermsatz,
    // Backups vor formatVersion 4 kennen nur das Aufwärmsatz-Flag.
    satzTyp = satzTyp ?: if (istAufwaermsatz) SatzTyp.AUFWAERMSATZ.name else SatzTyp.NORMAL.name,
)

fun UnlockedAchievementEntity.toBackup() = UnlockedAchievementBackup(
    achievementId = achievementId,
    freigeschaltetAmEpochMillis = freigeschaltetAm.toEpochMilli(),
)

fun UnlockedAchievementBackup.toEntity() = UnlockedAchievementEntity(
    achievementId = achievementId,
    freigeschaltetAm = freigeschaltetAmEpochMillis.alsZeitpunkt(),
)

fun UserProfileEntity.toBackup() = UserProfileBackup(
    geschlecht = geschlecht.name,
    alterJahre = alterJahre,
    koerpergroesseCm = koerpergroesseCm,
    gewichtKg = gewichtKg,
    zielgewichtKg = zielgewichtKg,
    koerperfettProzent = koerperfettProzent,
    muskelmasseKg = muskelmasseKg,
    bauchumfangCm = bauchumfangCm,
    halsumfangCm = halsumfangCm,
    hueftumfangCm = hueftumfangCm,
    berufAktivitaet = berufAktivitaet.name,
    schritteProTag = schritteProTag,
    schlafstundenProNacht = schlafstundenProNacht,
    aktivesZiel = aktivesZiel?.name,
    kcalAnpassung = kcalAnpassung,
    kcalAnpassungSeit = kcalAnpassungSeit?.toString(),
    kcalAnpassungBasis = kcalAnpassungBasis,
    aktualisiertAmEpochMillis = aktualisiertAm.toEpochMilli(),
    trainingsZiel = trainingsZiel,
    einheitenProWoche = einheitenProWoche,
    erfahrung = erfahrung,
    bevorzugteTage = bevorzugteTage,
    fussballTage = fussballTage,
    minutenProEinheit = minutenProEinheit,
    ausruestung = ausruestung,
    fokusMuskelgruppen = fokusMuskelgruppen,
)

fun UserProfileBackup.toEntity() = UserProfileEntity(
    id = 1,
    geschlecht = enumOder(geschlecht, Geschlecht.MANN),
    alterJahre = alterJahre,
    koerpergroesseCm = koerpergroesseCm,
    gewichtKg = gewichtKg,
    zielgewichtKg = zielgewichtKg,
    koerperfettProzent = koerperfettProzent,
    muskelmasseKg = muskelmasseKg,
    bauchumfangCm = bauchumfangCm,
    halsumfangCm = halsumfangCm,
    hueftumfangCm = hueftumfangCm,
    berufAktivitaet = enumOder(berufAktivitaet, BerufAktivitaet.SITZEND),
    schritteProTag = schritteProTag,
    schlafstundenProNacht = schlafstundenProNacht,
    aktivesZiel = enumOderNull<Ernaehrungsziel>(aktivesZiel),
    kcalAnpassung = kcalAnpassung,
    kcalAnpassungSeit = kcalAnpassungSeit?.alsDatum(),
    kcalAnpassungBasis = kcalAnpassungBasis,
    aktualisiertAm = aktualisiertAmEpochMillis.alsZeitpunkt(),
    trainingsZiel = trainingsZiel,
    einheitenProWoche = einheitenProWoche,
    erfahrung = erfahrung,
    bevorzugteTage = bevorzugteTage,
    fussballTage = fussballTage,
    minutenProEinheit = minutenProEinheit,
    ausruestung = ausruestung,
    fokusMuskelgruppen = fokusMuskelgruppen,
)

fun ActivityEntryEntity.toBackup() = ActivityEntryBackup(
    id = id,
    sportart = sportart.name,
    stundenProWoche = stundenProWoche,
    intensitaet = intensitaet.name,
)

fun ActivityEntryBackup.toEntity() = ActivityEntryEntity(
    id = id,
    sportart = enumOder(sportart, Sportart.SONSTIGES),
    stundenProWoche = stundenProWoche,
    intensitaet = enumOder(intensitaet, Intensitaet.MODERAT),
)

fun BodyMetricEntryEntity.toBackup() = BodyMetricEntryBackup(
    id = id,
    datum = datum.toString(),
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
    quelle = quelle.name,
    notizen = notizen,
    erstelltAmEpochMillis = erstelltAm.toEpochMilli(),
)

fun BodyMetricEntryBackup.toEntity() = BodyMetricEntryEntity(
    id = id,
    datum = datum.alsDatum(),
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
    quelle = enumOder(quelle, BodyMetricQuelle.MANUELL),
    notizen = notizen,
    erstelltAm = erstelltAmEpochMillis.alsZeitpunkt(),
)

fun GoalEntity.toBackup() = GoalBackup(
    id = id,
    titel = titel,
    typ = typ.name,
    zielwert = zielwert,
    startwert = startwert,
    einheit = einheit,
    exerciseId = exerciseId,
    richtung = richtung.name,
    aktuellerWertManuell = aktuellerWertManuell,
    zieldatumIso = zieldatum?.toString(),
    notizen = notizen,
    istArchiviert = istArchiviert,
    erstelltAmEpochMillis = erstelltAm.toEpochMilli(),
    aktualisiertAmEpochMillis = aktualisiertAm.toEpochMilli(),
)

fun GoalBackup.toEntity() = GoalEntity(
    id = id,
    titel = titel,
    typ = enumOder(typ, GoalTyp.MANUELL),
    zielwert = zielwert,
    startwert = startwert,
    einheit = einheit,
    exerciseId = exerciseId,
    richtung = enumOder(richtung, GoalRichtung.AUFWAERTS),
    aktuellerWertManuell = aktuellerWertManuell,
    zieldatum = zieldatumIso?.alsDatum(),
    notizen = notizen,
    istArchiviert = istArchiviert,
    erstelltAm = erstelltAmEpochMillis.alsZeitpunkt(),
    aktualisiertAm = aktualisiertAmEpochMillis.alsZeitpunkt(),
)

fun FoodItemEntity.toBackup() = FoodItemBackup(
    id = id, name = name, kcal100 = kcal100, protein100 = protein100, fett100 = fett100, kh100 = kh100,
    ballast100 = ballast100, zucker100 = zucker100, portionGramm = portionGramm, portionName = portionName,
    standardEinheit = standardEinheit, quelle = quelle.name,
    katalogId = katalogId, istFavorit = istFavorit,
)

fun FoodItemBackup.toEntity() = FoodItemEntity(
    id = id, name = name, kcal100 = kcal100, protein100 = protein100, fett100 = fett100, kh100 = kh100,
    ballast100 = ballast100, zucker100 = zucker100, portionGramm = portionGramm, portionName = portionName,
    standardEinheit = standardEinheit,
    quelle = LebensmittelQuelle.entries.firstOrNull { it.name == quelle } ?: LebensmittelQuelle.EIGEN,
    katalogId = katalogId, istFavorit = istFavorit,
)

fun FoodEntryEntity.toBackup() = FoodEntryBackup(
    id = id, datum = datum.toString(), mahlzeit = mahlzeit.name, foodId = foodId, name = name, gramm = gramm,
    menge = menge, einheit = einheit, kcal = kcal, protein = protein, fett = fett, kh = kh, erstelltAmEpochMillis = erstelltAm.toEpochMilli(),
)

fun FoodEntryBackup.toEntity() = FoodEntryEntity(
    id = id, datum = datum.alsDatum(),
    mahlzeit = Mahlzeit.entries.firstOrNull { it.name == mahlzeit } ?: Mahlzeit.SNACKS,
    foodId = foodId, name = name, gramm = gramm, menge = menge, einheit = einheit, kcal = kcal, protein = protein,
    fett = fett, kh = kh,
    erstelltAm = erstelltAmEpochMillis.alsZeitpunkt(),
)
