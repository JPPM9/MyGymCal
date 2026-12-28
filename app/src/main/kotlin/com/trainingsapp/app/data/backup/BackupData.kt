package com.trainingsapp.app.data.backup

import com.trainingsapp.app.data.preferences.STANDARD_PAUSE_SEKUNDEN_VORGABE
import com.trainingsapp.app.data.preferences.ThemePreference
import com.trainingsapp.app.domain.equipment.PlateCalculator
import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    // Standardwert 1: fehlt „formatVersion“ in einer alten Datei, gelten nur v1-Tabellen als sicher vorhanden.
    val formatVersion: Int = 1,
    val exportedAtEpochMillis: Long = System.currentTimeMillis(),
    val exercises: List<ExerciseBackup>,
    val trainingPlans: List<TrainingPlanBackup>,
    val planExercises: List<PlanExerciseBackup>,
    val workoutSessions: List<WorkoutSessionBackup>,
    val setEntries: List<SetEntryBackup>,
    // Ab formatVersion 2; Defaults halten Backups aus Version 1 importierbar.
    val userProfile: UserProfileBackup? = null,
    val activities: List<ActivityEntryBackup> = emptyList(),
    // Ab formatVersion 3; Defaults halten Backups aus Version 1/2 importierbar.
    val bodyMetrics: List<BodyMetricEntryBackup> = emptyList(),
    val goals: List<GoalBackup> = emptyList(),
    // Ab formatVersion 4; Defaults halten Backups aus Version 1–3 importierbar.
    val unlockedAchievements: List<UnlockedAchievementBackup> = emptyList(),
    // Ab formatVersion 7; Default hält ältere Backups importierbar.
    val waterDays: List<WaterDayBackup> = emptyList(),
    // Ab formatVersion 8; Default hält ältere Backups importierbar.
    val locations: List<LocationBackup> = emptyList(),
    // Ab formatVersion 10; Defaults halten ältere Backups importierbar.
    val foodItems: List<FoodItemBackup> = emptyList(),
    val foodEntries: List<FoodEntryBackup> = emptyList(),
    // Ab formatVersion 12; Default hält ältere Backups importierbar.
    val activityLog: List<ActivityLogBackup> = emptyList(),
    // Ab formatVersion 14; Einstellungen aus DataStore.
    val settings: SettingsBackup? = null,
    // Ab formatVersion 15; Default hält ältere Backups importierbar.
    val weekRules: List<WochenregelBackup> = emptyList(),
) {
    companion object {
        const val AKTUELLE_VERSION = 16
    }
}

@Serializable
data class WochenregelBackup(
    /** ISO-Datum des Montags. */
    val wochenStart: String,
    val wochenziel: Int? = null,
    val ziel: String? = null,
    val einheitTage: List<String> = emptyList(),
    val aktivitaetTage: List<String> = emptyList(),
)

@Serializable
data class SettingsBackup(
    val themePreference: String = ThemePreference.SYSTEM.name,
    /** Nur aus Version 0.2.0; neuere Sicherungen schreiben [design]. */
    val glasDesign: Boolean = false,
    val design: String? = null,
    val akzent: String? = null,
    val profilName: String = "",
    val stangenGewichtKg: Double = PlateCalculator.STANDARD_STANGE_KG,
    val standardPauseSekunden: Int = STANDARD_PAUSE_SEKUNDEN_VORGABE,
    val sessionBenachrichtigungAktiv: Boolean = true,
    val profilHinweisAusgeblendet: Boolean = false,
    val aktuellerOrtId: Long? = null,
    val bestaetigteArbeitssaetze: Set<String> = emptySet(),
    val healthConnectAktiv: Boolean = false,
    val healthConnectLetzterAbgleich: String? = null,
)

@Serializable
data class ActivityLogBackup(
    val id: Long,
    /** ISO-Datum, z. B. 2026-10-20. */
    val datum: String,
    val sportart: String,
    val minuten: Int,
    val distanzKm: Double? = null,
    val intensitaet: String,
    val kcal: Int? = null,
    val notiz: String? = null,
    val erstelltAmEpochMillis: Long,
)

@Serializable
data class LocationBackup(
    val id: Long,
    val name: String,
    /** Namen der [com.trainingsapp.app.data.model.Geraet]-Werte. */
    val geraete: List<String>,
)

@Serializable
data class WaterDayBackup(
    /** ISO-Datum, z. B. 2026-10-20. */
    val datum: String,
    val milliliter: Int,
)

@Serializable
data class UserProfileBackup(
    val geschlecht: String,
    val alterJahre: Int?,
    val koerpergroesseCm: Double?,
    val gewichtKg: Double?,
    val zielgewichtKg: Double?,
    val koerperfettProzent: Double?,
    val muskelmasseKg: Double?,
    val bauchumfangCm: Double?,
    val halsumfangCm: Double?,
    val hueftumfangCm: Double?,
    val berufAktivitaet: String,
    val schritteProTag: Int?,
    val schlafstundenProNacht: Double?,
    val aktivesZiel: String? = null,
    // Ab formatVersion 16.
    val kcalAnpassung: Int? = null,
    val kcalAnpassungSeit: String? = null,
    val kcalAnpassungBasis: Int? = null,
    val aktualisiertAmEpochMillis: Long,
    // Trainingsprofil ab formatVersion 5; Defaults halten ältere Backups importierbar.
    val trainingsZiel: String? = null,
    val einheitenProWoche: Int? = null,
    val erfahrung: String? = null,
    val bevorzugteTage: String? = null,
    // Ab formatVersion 13; Default hält ältere Backups importierbar.
    val fussballTage: String? = null,
    val minutenProEinheit: Int? = null,
    val ausruestung: String? = null,
    val fokusMuskelgruppen: String? = null,
)

@Serializable
data class ActivityEntryBackup(
    val id: Long,
    val sportart: String,
    val stundenProWoche: Double,
    val intensitaet: String,
)

@Serializable
data class BodyMetricEntryBackup(
    val id: Long,
    // ISO-8601 (LocalDate.toString()), bewusst keine Epoch-Millis: ein Datum ohne
    // Uhrzeit/Zeitzone würde bei Epoch-Millis eine willkürliche Zeitzone festlegen
    // und bei Geräte-Zeitzonenwechsel subtile Fehler riskieren.
    val datum: String,
    val gewichtKg: Double?,
    val koerperfettProzent: Double?,
    val muskelmasseKg: Double?,
    val bauchumfangCm: Double?,
    val brustumfangCm: Double?,
    val armumfangCm: Double?,
    val oberschenkelumfangCm: Double?,
    val wadenumfangCm: Double?,
    val hueftumfangCm: Double?,
    val schulterumfangCm: Double?,
    val quelle: String,
    val notizen: String?,
    val erstelltAmEpochMillis: Long,
)

@Serializable
data class GoalBackup(
    val id: Long,
    val titel: String,
    val typ: String,
    val zielwert: Double,
    val startwert: Double,
    val einheit: String,
    val exerciseId: Long?,
    val richtung: String,
    val aktuellerWertManuell: Double?,
    val zieldatumIso: String?,
    val notizen: String?,
    val istArchiviert: Boolean,
    val erstelltAmEpochMillis: Long,
    val aktualisiertAmEpochMillis: Long,
)

@Serializable
data class ExerciseBackup(
    val id: Long,
    val name: String,
    val muskelgruppe: String,
    val untergruppe: String?,
    val kategorie: String,
    val notizen: String?,
    val istArchiviert: Boolean,
    val erstelltAmEpochMillis: Long,
    // Ab formatVersion 6; Default hält ältere Backups importierbar.
    val istZeitbasiert: Boolean = false,
    // Ab formatVersion 8.
    val geraet: String? = null,
    // Ab formatVersion 9.
    val anleitung: String? = null,
    val katalogId: String? = null,
)

@Serializable
data class TrainingPlanBackup(
    val id: Long,
    val name: String,
    val beschreibung: String?,
    val notizen: String?,
    val wochentage: List<String>,
    val istArchiviert: Boolean,
    val erstelltAmEpochMillis: Long,
    val aktualisiertAmEpochMillis: Long,
    // Ab formatVersion 6; Default hält ältere Backups importierbar.
    val inRotation: Boolean = false,
)

@Serializable
data class PlanExerciseBackup(
    val id: Long,
    val planId: Long,
    val exerciseId: Long,
    val reihenfolge: Int,
    val supersatzGruppe: Int?,
    val zielSaetze: Int?,
    val zielWiederholungen: String?,
    val notizen: String?,
    // Ab formatVersion 4; Default hält ältere Backups importierbar.
    val pausenSekunden: Int? = null,
)

@Serializable
data class WorkoutSessionBackup(
    val id: Long,
    val planId: Long?,
    val planName: String?,
    val startZeitEpochMillis: Long,
    val endZeitEpochMillis: Long?,
    val dauerSekunden: Int?,
    val notizen: String?,
    val istAbgeschlossen: Boolean,
)

@Serializable
data class SetEntryBackup(
    val id: Long,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val satzNummer: Int,
    val gewichtKg: Double,
    val wiederholungen: Int,
    val rpe: Double?,
    val rir: Int?,
    val supersatzGruppe: Int?,
    val timestampEpochMillis: Long,
    val dauerSekunden: Int?,
    val istAufwaermsatz: Boolean,
    // Ab formatVersion 4; bei älteren Backups aus istAufwaermsatz abgeleitet.
    val satzTyp: String? = null,
)

@Serializable
data class UnlockedAchievementBackup(
    val achievementId: String,
    val freigeschaltetAmEpochMillis: Long,
)

@Serializable
data class FoodItemBackup(
    val id: Long,
    val name: String,
    val kcal100: Double,
    val protein100: Double,
    val fett100: Double,
    val kh100: Double,
    val ballast100: Double? = null,
    val zucker100: Double? = null,
    val portionGramm: Double? = null,
    // Ab formatVersion 11.
    val portionName: String? = null,
    val standardEinheit: String? = null,
    val quelle: String,
    val katalogId: String? = null,
    val istFavorit: Boolean = false,
)

@Serializable
data class FoodEntryBackup(
    val id: Long,
    val datum: String,
    val mahlzeit: String,
    val foodId: Long? = null,
    val name: String,
    val gramm: Double,
    // Ab formatVersion 11; ohne Angabe gilt die Menge als Gramm.
    val menge: Double = 0.0,
    val einheit: String = "g",
    val kcal: Double,
    val protein: Double,
    val fett: Double,
    val kh: Double,
    val erstelltAmEpochMillis: Long,
)
