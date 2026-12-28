package com.trainingsapp.app.data.backup

import com.trainingsapp.app.core.common.tr
import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.room.withTransaction
import com.trainingsapp.app.data.local.AppDatabase
import com.trainingsapp.app.data.local.dao.ActivityEntryDao
import com.trainingsapp.app.data.local.dao.ActivityLogDao
import com.trainingsapp.app.data.local.dao.BodyMetricDao
import com.trainingsapp.app.data.local.dao.ExerciseDao
import com.trainingsapp.app.data.local.dao.FoodEntryDao
import com.trainingsapp.app.data.local.dao.FoodItemDao
import com.trainingsapp.app.data.local.dao.GoalDao
import com.trainingsapp.app.data.local.dao.LocationDao
import com.trainingsapp.app.data.local.dao.PlanExerciseDao
import com.trainingsapp.app.data.local.dao.SetEntryDao
import com.trainingsapp.app.data.local.dao.TrainingPlanDao
import com.trainingsapp.app.data.local.dao.UnlockedAchievementDao
import com.trainingsapp.app.data.local.dao.UserProfileDao
import com.trainingsapp.app.data.local.dao.WaterDayDao
import com.trainingsapp.app.data.local.dao.WochenregelDao
import com.trainingsapp.app.data.local.dao.WorkoutSessionDao
import com.trainingsapp.app.data.model.enumOder
import com.trainingsapp.app.data.preferences.SettingsKeys
import com.trainingsapp.app.data.preferences.Akzent
import com.trainingsapp.app.data.preferences.AppDesign
import com.trainingsapp.app.data.preferences.PROFIL_NAME_MAX
import com.trainingsapp.app.data.preferences.ThemePreference
import com.trainingsapp.app.data.preferences.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import javax.inject.Inject

class BackupManager @Inject constructor(
    private val database: AppDatabase,
    private val exerciseDao: ExerciseDao,
    private val trainingPlanDao: TrainingPlanDao,
    private val planExerciseDao: PlanExerciseDao,
    private val workoutSessionDao: WorkoutSessionDao,
    private val setEntryDao: SetEntryDao,
    private val userProfileDao: UserProfileDao,
    private val activityEntryDao: ActivityEntryDao,
    private val bodyMetricDao: BodyMetricDao,
    private val goalDao: GoalDao,
    private val unlockedAchievementDao: UnlockedAchievementDao,
    private val waterDayDao: WaterDayDao,
    private val locationDao: LocationDao,
    private val foodItemDao: FoodItemDao,
    private val foodEntryDao: FoodEntryDao,
    private val activityLogDao: ActivityLogDao,
    private val wochenregelDao: WochenregelDao,
    @ApplicationContext private val context: Context,
) {
    // encodeDefaults = true stellt sicher, dass auch Default-Felder wie formatVersion immer im JSON landen.
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun exportTo(uri: Uri) = withContext(Dispatchers.IO) {
        val prefs = context.dataStore.data.first()
        val settings = SettingsBackup(
            themePreference = SettingsKeys.leseTheme(prefs).name,
            design = SettingsKeys.leseAussehen(prefs).design.name,
            akzent = SettingsKeys.leseAussehen(prefs).akzent.name,
            profilName = prefs[SettingsKeys.PROFIL_NAME].orEmpty(),
            stangenGewichtKg = SettingsKeys.leseStangengewicht(prefs),
            standardPauseSekunden = SettingsKeys.leseStandardPause(prefs),
            sessionBenachrichtigungAktiv = prefs[SettingsKeys.SESSION_NOTIFICATION] ?: true,
            profilHinweisAusgeblendet = prefs[SettingsKeys.PROFILE_HINT_DISMISSED] ?: false,
            aktuellerOrtId = prefs[SettingsKeys.CURRENT_LOCATION],
            bestaetigteArbeitssaetze = prefs[SettingsKeys.CONFIRMED_WORKING_SETS].orEmpty(),
            healthConnectAktiv = prefs[SettingsKeys.HEALTH_CONNECT_AKTIV] ?: false,
            healthConnectLetzterAbgleich = prefs[SettingsKeys.HEALTH_CONNECT_LETZTER_ABGLEICH],
        )
        // Alle Tabellen in einer Transaktion lesen, damit kein halb-geloggter Zustand exportiert wird.
        val backupData = database.withTransaction {
            BackupData(
                formatVersion = BackupData.AKTUELLE_VERSION,
                exercises = exerciseDao.getAll().map { it.toBackup() },
                trainingPlans = trainingPlanDao.getAll().map { it.toBackup() },
                planExercises = planExerciseDao.getAll().map { it.toBackup() },
                workoutSessions = workoutSessionDao.getAll().map { it.toBackup() },
                setEntries = setEntryDao.getAll().map { it.toBackup() },
                userProfile = userProfileDao.getProfile()?.toBackup(),
                activities = activityEntryDao.getAll().map { it.toBackup() },
                bodyMetrics = bodyMetricDao.getAll().map { it.toBackup() },
                goals = goalDao.getAll().map { it.toBackup() },
                unlockedAchievements = unlockedAchievementDao.getAll().map { it.toBackup() },
                waterDays = waterDayDao.getAll().map { it.toBackup() },
                locations = locationDao.getAll().map { it.toBackup() },
                foodItems = foodItemDao.getAll().map { it.toBackup() },
                foodEntries = foodEntryDao.getAll().map { it.toBackup() },
                activityLog = activityLogDao.getAll().map { it.toBackup() },
                settings = settings,
                weekRules = wochenregelDao.getAll().map { it.toBackup() },
            )
        }
        val jsonString = json.encodeToString(backupData)
        // "wt": mit "w" bliebe beim Überschreiben einer längeren Datei deren Rest stehen.
        // Manche Cloud-Anbieter kennen nur "w".
        val ziel = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: context.contentResolver.openOutputStream(uri)
        ziel?.use { output ->
            output.write(jsonString.toByteArray(Charsets.UTF_8))
        } ?: error(tr("Konnte Ausgabedatei nicht öffnen", "Could not open the output file"))
    }

    suspend fun importFrom(uri: Uri) = withContext(Dispatchers.IO) {
        val jsonString = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        } ?: error(tr("Konnte Datei nicht lesen", "Could not read the file"))
        val element = json.parseToJsonElement(jsonString).jsonObject
        val backupData = json.decodeFromJsonElement<BackupData>(element)
        val hatFormatVersion = "formatVersion" in element
        if (hatFormatVersion) {
            require(backupData.formatVersion in 1..BackupData.AKTUELLE_VERSION) {
                tr("Sicherung aus neuerer App-Version (Format ${backupData.formatVersion}, unterstützt bis ${BackupData.AKTUELLE_VERSION}).", "Backup from a newer app version (format ${backupData.formatVersion}, supported up to ${BackupData.AKTUELLE_VERSION}).")
            }
        }
        // Ältere Exporte ohne geschriebenes formatVersion-Feld erkennen ihren Umfang anhand der vorhandenen JSON-Schlüssel.
        fun hatAbschnitt(abVersion: Int, vararg schluessel: String): Boolean =
            if (hatFormatVersion) backupData.formatVersion >= abVersion else schluessel.any { it in element }

        database.withTransaction {
            if (hatAbschnitt(3, "bodyMetrics", "goals")) {
                goalDao.deleteAll()
                bodyMetricDao.deleteAll()
            }
            // Alte Backups ohne Ziele: Die behaltenen Ziele verlieren beim Löschen der Übungen ihre Verknüpfung.
            val uebungsNamen = exerciseDao.getAll().associate { it.id to it.name }
            val behalteneZiele = goalDao.getAll().filter { it.exerciseId != null }
            setEntryDao.deleteAll()
            planExerciseDao.deleteAll()
            workoutSessionDao.deleteAll()
            trainingPlanDao.deleteAll()
            exerciseDao.deleteAll()
            if (hatAbschnitt(2, "userProfile", "activities")) {
                activityEntryDao.deleteAll()
                userProfileDao.deleteAll()
            }

            // Einfügereihenfolge beachtet Fremdschlüssel: Übungen vor Zielen/Plan-Übungen.
            exerciseDao.insertAll(backupData.exercises.map { it.toEntity() })
            val neueIds = backupData.exercises.associate { it.name to it.id }
            behalteneZiele.forEach { ziel -> neueIds[uebungsNamen[ziel.exerciseId]]?.let { goalDao.upsert(ziel.copy(exerciseId = it)) } }
            trainingPlanDao.insertAll(backupData.trainingPlans.map { it.toEntity() })
            planExerciseDao.insertAll(backupData.planExercises.map { it.toEntity() })
            workoutSessionDao.insertAll(backupData.workoutSessions.map { it.toEntity() })
            setEntryDao.insertAll(backupData.setEntries.map { it.toEntity() })

            if (hatAbschnitt(2, "userProfile", "activities")) {
                backupData.userProfile?.let { userProfileDao.upsert(it.toEntity()) }
                activityEntryDao.insertAll(backupData.activities.map { it.toEntity() })
            }
            if (hatAbschnitt(3, "bodyMetrics", "goals")) {
                bodyMetricDao.insertAll(backupData.bodyMetrics.map { it.toEntity() })
                goalDao.insertAll(backupData.goals.map { it.toEntity() })
            }
            if (hatAbschnitt(4, "unlockedAchievements")) {
                unlockedAchievementDao.deleteAll()
                unlockedAchievementDao.insertAll(backupData.unlockedAchievements.map { it.toEntity() })
            }
            if (hatAbschnitt(7, "waterDays")) {
                waterDayDao.deleteAll()
                waterDayDao.insertAll(backupData.waterDays.map { it.toEntity() })
            }
            if (hatAbschnitt(8, "locations")) {
                locationDao.deleteAll()
                locationDao.insertAll(backupData.locations.map { it.toEntity() })
            }
            if (hatAbschnitt(10, "foodItems", "foodEntries")) {
                foodEntryDao.deleteAll()
                foodItemDao.deleteAll()
                foodItemDao.insertAll(backupData.foodItems.map { it.toEntity() })
                foodEntryDao.insertAll(backupData.foodEntries.map { it.toEntity() })
            }
            if (hatAbschnitt(12, "activityLog")) {
                activityLogDao.deleteAll()
                activityLogDao.insertAll(backupData.activityLog.map { it.toEntity() })
            }
            // Immer leeren: Die Regeln gehören zur ersetzten Historie, ältere Sicherungen kannten noch keine.
            wochenregelDao.deleteAll()
            wochenregelDao.insertAll(backupData.weekRules.map { it.toEntity() })
        }

        val settings = backupData.settings
        if (hatAbschnitt(14, "settings") && settings != null) {
            context.dataStore.edit { prefs ->
                prefs[SettingsKeys.THEME_PREFERENCE] = enumOder(settings.themePreference, ThemePreference.SYSTEM).name
                prefs[SettingsKeys.DESIGN] =
                    enumOder(settings.design, if (settings.glasDesign) AppDesign.GLAS else AppDesign.RUHIG).name
                prefs[SettingsKeys.AKZENT] = enumOder(settings.akzent, Akzent.STANDARD).name
                prefs[SettingsKeys.PROFIL_NAME] = settings.profilName.take(PROFIL_NAME_MAX)
                prefs[SettingsKeys.BAR_WEIGHT] = settings.stangenGewichtKg
                prefs[SettingsKeys.STANDARD_PAUSE_SEKUNDEN] = settings.standardPauseSekunden.coerceIn(0, 600)
                prefs[SettingsKeys.SESSION_NOTIFICATION] = settings.sessionBenachrichtigungAktiv
                prefs[SettingsKeys.PROFILE_HINT_DISMISSED] = settings.profilHinweisAusgeblendet
                if (settings.aktuellerOrtId == null) {
                    prefs.remove(SettingsKeys.CURRENT_LOCATION)
                } else {
                    prefs[SettingsKeys.CURRENT_LOCATION] = settings.aktuellerOrtId
                }
                prefs[SettingsKeys.CONFIRMED_WORKING_SETS] = settings.bestaetigteArbeitssaetze
                prefs[SettingsKeys.HEALTH_CONNECT_AKTIV] = settings.healthConnectAktiv
                if (settings.healthConnectLetzterAbgleich == null) {
                    prefs.remove(SettingsKeys.HEALTH_CONNECT_LETZTER_ABGLEICH)
                } else {
                    prefs[SettingsKeys.HEALTH_CONNECT_LETZTER_ABGLEICH] = settings.healthConnectLetzterAbgleich
                }
            }
        }
        // Gehört zu den Trainings vor dem Import: Übungsliste, Pause und leichtere Woche.
        context.dataStore.edit {
            it.remove(SettingsKeys.SESSION_UEBUNGEN)
            it.remove(SettingsKeys.SESSION_PAUSE)
            it.remove(SettingsKeys.LEICHTE_WOCHE)
        }
    }
}
