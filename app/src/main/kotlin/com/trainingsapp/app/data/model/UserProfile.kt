package com.trainingsapp.app.data.model

import java.time.Instant
import java.time.LocalDate

data class UserProfile(
    val geschlecht: Geschlecht = Geschlecht.MANN,
    val alterJahre: Int? = null,
    val koerpergroesseCm: Double? = null,
    val gewichtKg: Double? = null,
    val zielgewichtKg: Double? = null,
    val koerperfettProzent: Double? = null,
    val muskelmasseKg: Double? = null,
    val bauchumfangCm: Double? = null,
    val halsumfangCm: Double? = null,
    val hueftumfangCm: Double? = null,
    val berufAktivitaet: BerufAktivitaet = BerufAktivitaet.SITZEND,
    val schritteProTag: Int? = null,
    val schlafstundenProNacht: Double? = null,
    val aktivesZiel: Ernaehrungsziel? = null,
    /** Übernommene Korrektur des Richtwerts in kcal; wird nur über [com.trainingsapp.app.data.repository.UserProfileRepository.saveKalorienAnpassung] geschrieben. */
    val kcalAnpassung: Int? = null,
    /** Seit wann der Richtwert so gilt: Ältere Messungen zählen für neue Vorschläge nicht. */
    val kcalAnpassungSeit: LocalDate? = null,
    /** Schätzung für Alltag und Schritte, zu der die Korrektur gehört; weicht sie deutlich ab, ruht die Korrektur. */
    val kcalAnpassungBasis: Int? = null,
    val aktualisiertAm: Instant = Instant.now(),
    /** Wird nur über [com.trainingsapp.app.data.repository.UserProfileRepository.saveTrainingProfile] geschrieben. */
    val training: TrainingProfile = TrainingProfile(),
)

data class ActivityEntry(
    val id: Long = 0,
    val sportart: Sportart,
    val stundenProWoche: Double,
    val intensitaet: Intensitaet = Intensitaet.MODERAT,
)
