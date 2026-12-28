package com.trainingsapp.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trainingsapp.app.data.local.AppDatabase
import com.trainingsapp.app.data.local.entity.ActivityEntryEntity
import com.trainingsapp.app.data.local.entity.ActivityLogEntity
import com.trainingsapp.app.data.local.entity.BodyMetricEntryEntity
import com.trainingsapp.app.data.local.entity.ExerciseEntity
import com.trainingsapp.app.data.local.entity.FoodEntryEntity
import com.trainingsapp.app.data.local.entity.FoodItemEntity
import com.trainingsapp.app.data.local.entity.GoalEntity
import com.trainingsapp.app.data.local.entity.LocationEntity
import com.trainingsapp.app.data.local.entity.PlanExerciseEntity
import com.trainingsapp.app.data.local.entity.SetEntryEntity
import com.trainingsapp.app.data.local.entity.TrainingPlanEntity
import com.trainingsapp.app.data.local.entity.UnlockedAchievementEntity
import com.trainingsapp.app.data.local.entity.UserProfileEntity
import com.trainingsapp.app.data.local.entity.WaterDayEntity
import com.trainingsapp.app.data.local.entity.WochenregelEntity
import com.trainingsapp.app.data.local.entity.WorkoutSessionEntity
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.data.model.GoalRichtung
import com.trainingsapp.app.data.model.GoalTyp
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.LebensmittelQuelle
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.preferences.SettingsKeys
import com.trainingsapp.app.data.preferences.ThemePreference
import com.trainingsapp.app.data.preferences.dataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.time.LocalDate

/**
 * Sicherung und Wiederherstellung: ein Rundlauf (Export → alles löschen → Import) muss alle Daten unverändert
 * zurückbringen, und ein Backup im alten Format darf neuere Daten nicht löschen. Läuft auf Gerät/Emulator:
 * ./gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class BackupManagerTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var manager: BackupManager
    private lateinit var datei: File

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        manager = BackupManager(
            db, db.exerciseDao(), db.trainingPlanDao(), db.planExerciseDao(), db.workoutSessionDao(), db.setEntryDao(),
            db.userProfileDao(), db.activityEntryDao(), db.bodyMetricDao(), db.goalDao(), db.unlockedAchievementDao(),
            db.waterDayDao(), db.locationDao(), db.foodItemDao(), db.foodEntryDao(), db.activityLogDao(), db.wochenregelDao(), context,
        )
        datei = File.createTempFile("backup-test", ".json", context.cacheDir)
    }

    @After
    fun tearDown() {
        db.close()
        datei.delete()
    }

    private suspend fun fuelleDatenbank() {
        val uebung = db.exerciseDao().upsert(
            ExerciseEntity(
                name = "Bankdrücken", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.FREIHANTEL,
                geraet = Geraet.LANGHANTEL, anleitung = "Stange senken, drücken",
            ),
        )
        val plan = db.trainingPlanDao().upsert(TrainingPlanEntity(name = "Push", wochentage = setOf(Weekday.MONTAG)))
        db.planExerciseDao().upsert(PlanExerciseEntity(planId = plan, exerciseId = uebung, reihenfolge = 0, zielSaetze = 3, pausenSekunden = 90))
        val einheit = db.workoutSessionDao().upsert(
            WorkoutSessionEntity(planId = plan, planName = "Push", startZeit = Instant.ofEpochMilli(1_700_000_000_000), istAbgeschlossen = true),
        )
        db.setEntryDao().upsert(
            SetEntryEntity(
                sessionId = einheit, exerciseId = uebung, exerciseName = "Bankdrücken", satzNummer = 1, gewichtKg = 82.5,
                wiederholungen = 8, rpe = 8.5, timestamp = Instant.ofEpochMilli(1_700_000_100_000), satzTyp = "DROPSATZ",
            ),
        )
        db.bodyMetricDao().upsert(BodyMetricEntryEntity(datum = LocalDate.of(2026, 10, 20), gewichtKg = 80.4))
        db.activityEntryDao().upsert(ActivityEntryEntity(sportart = Sportart.JOGGEN, stundenProWoche = 2.0, intensitaet = Intensitaet.MODERAT))
        db.goalDao().upsert(
            GoalEntity(
                titel = "100 kg Bankdrücken", typ = GoalTyp.UEBUNGS_PR, zielwert = 100.0, startwert = 80.0,
                einheit = "kg", exerciseId = uebung, richtung = GoalRichtung.AUFWAERTS,
                erstelltAm = Instant.ofEpochMilli(1_700_000_000_000), aktualisiertAm = Instant.ofEpochMilli(1_700_000_000_000),
            ),
        )
        db.unlockedAchievementDao().insertAll(listOf(UnlockedAchievementEntity("erste_einheit", Instant.ofEpochMilli(1_700_000_050_000))))
        db.activityLogDao().insert(
            ActivityLogEntity(
                datum = LocalDate.of(2026, 10, 20), sportart = "JOGGEN", minuten = 30, distanzKm = 5.2, intensitaet = "MODERAT",
                kcal = 360, notiz = "Runde am Fluss", erstelltAm = Instant.ofEpochMilli(1_700_000_200_000),
            ),
        )
        db.userProfileDao().upsert(
            UserProfileEntity(
                trainingsZiel = "FUSSBALL_ATHLETIK", einheitenProWoche = 3, bevorzugteTage = "MONTAG,FREITAG",
                fussballTage = "DIENSTAG,DONNERSTAG", aktualisiertAm = Instant.ofEpochMilli(1_700_000_300_000),
                kcalAnpassung = -150, kcalAnpassungSeit = LocalDate.of(2026, 10, 6), kcalAnpassungBasis = 2200,
            ),
        )
        db.waterDayDao().insertAll(listOf(WaterDayEntity(LocalDate.of(2026, 10, 20), 1750)))
        db.wochenregelDao().upsert(
            WochenregelEntity(LocalDate.of(2026, 10, 19), 3, "FUSSBALL_ATHLETIK", setOf(Weekday.MONTAG), setOf(Weekday.DIENSTAG)),
        )
        db.locationDao().insert(LocationEntity(name = "Studio", geraete = setOf(Geraet.LANGHANTEL, Geraet.KABELZUG)))
        val essen = db.foodItemDao().insert(
            FoodItemEntity(
                name = "Skyr", kcal100 = 63.0, protein100 = 11.0, fett100 = 0.2, kh100 = 4.0, portionGramm = 150.0,
                portionName = "Becher", quelle = LebensmittelQuelle.EIGEN,
            ),
        )
        db.foodEntryDao().insert(
            FoodEntryEntity(
                datum = LocalDate.of(2026, 10, 20), mahlzeit = Mahlzeit.FRUEHSTUECK, foodId = essen, name = "Skyr", gramm = 150.0,
                menge = 1.0, einheit = "Becher", kcal = 94.5, protein = 16.5, fett = 0.3, kh = 6.0,
            ),
        )
        context.dataStore.edit {
            it[SettingsKeys.THEME_PREFERENCE] = ThemePreference.DARK.name
            it[SettingsKeys.GLAS_DESIGN] = true
            it[SettingsKeys.AKZENT] = "BLAU"
            it[SettingsKeys.PROFIL_NAME] = "Alex"
            it[SettingsKeys.BAR_WEIGHT] = 17.5
            it[SettingsKeys.SESSION_NOTIFICATION] = false
        }
    }

    /** Alles, was ein Backup enthält, in vergleichbarer Form. */
    private suspend fun zustand() = listOf(
        db.exerciseDao().getAll(), db.trainingPlanDao().getAll(), db.planExerciseDao().getAll(), db.workoutSessionDao().getAll(),
        db.setEntryDao().getAll(), db.activityEntryDao().getAll(), db.goalDao().getAll(), db.unlockedAchievementDao().getAll(),
        db.bodyMetricDao().getAll(), db.waterDayDao().getAll(), db.locationDao().getAll(),
        db.foodItemDao().getAll(), db.foodEntryDao().getAll(), db.activityLogDao().getAll(), listOfNotNull(db.userProfileDao().getProfile()),
        db.wochenregelDao().getAll(),
    )

    @Test
    fun exportWipeImportBringtAllesZurueck() = runBlocking {
        fuelleDatenbank()
        val vorher = zustand()
        assertTrue("Testdaten sind leer", vorher.all { it.isNotEmpty() })

        manager.exportTo(Uri.fromFile(datei))
        assertTrue("Export muss formatVersion schreiben", datei.readText().contains("\"formatVersion\": ${BackupData.AKTUELLE_VERSION}"))
        db.clearAllTables()
        context.dataStore.edit { it.clear() }
        assertTrue(zustand().all { it.isEmpty() })
        manager.importFrom(Uri.fromFile(datei))

        assertEquals(vorher, zustand())
        assertEquals("DIENSTAG,DONNERSTAG", db.userProfileDao().getProfile()?.fussballTage)
        val prefs = context.dataStore.data.first()
        assertEquals(ThemePreference.DARK.name, prefs[SettingsKeys.THEME_PREFERENCE])
        // Der alte Schalter „Glas-Design“ (0.2.0) wird beim Sichern zum Design.
        assertEquals("GLAS", prefs[SettingsKeys.DESIGN])
        assertEquals("BLAU", prefs[SettingsKeys.AKZENT])
        assertEquals("Alex", prefs[SettingsKeys.PROFIL_NAME])
        assertEquals(17.5, prefs[SettingsKeys.BAR_WEIGHT]!!, 0.0)
        assertEquals(false, prefs[SettingsKeys.SESSION_NOTIFICATION])
    }

    @Test
    fun altesBackupVerknuepftBehalteneZieleWiederMitDerUebung() = runBlocking {
        fuelleDatenbank()
        datei.writeText(
            """
            {"formatVersion":1,"exportedAtEpochMillis":0,
             "exercises":[{"id":42,"name":"Bankdrücken","muskelgruppe":"BRUST","untergruppe":null,"kategorie":"FREIHANTEL","notizen":null,"istArchiviert":false,"erstelltAmEpochMillis":0}],
             "trainingPlans":[],"planExercises":[],"workoutSessions":[],"setEntries":[]}
            """.trimIndent(),
        )

        manager.importFrom(Uri.fromFile(datei))

        assertEquals(listOf<Long?>(42L), db.goalDao().getAll().map { it.exerciseId })
    }

    @Test
    fun altesBackupOhneNeuereAbschnitteLaesstNeueDatenStehen() = runBlocking {
        fuelleDatenbank()
        // Der Import ersetzt die Übungen; ein Ziel behält sich, verliert aber die Verknüpfung zur gelöschten Übung (FK SET NULL).
        val ohneBackupTeile = listOf(
            db.activityEntryDao().getAll(), db.goalDao().getAll().map { it.copy(exerciseId = null) }, db.unlockedAchievementDao().getAll(),
            db.bodyMetricDao().getAll(), db.waterDayDao().getAll(), db.locationDao().getAll(),
            db.foodItemDao().getAll(), db.foodEntryDao().getAll(), db.activityLogDao().getAll(),
        )
        // Format 1: nur Übungen, Pläne und Trainings — neuere Tabellen kannte die App noch nicht.
        datei.writeText(
            """
            {"formatVersion":1,"exportedAtEpochMillis":0,
             "exercises":[{"id":7,"name":"Kniebeuge","muskelgruppe":"BEINE","untergruppe":null,"kategorie":"FREIHANTEL","notizen":null,"istArchiviert":false,"erstelltAmEpochMillis":0}],
             "trainingPlans":[],"planExercises":[],"workoutSessions":[],"setEntries":[]}
            """.trimIndent(),
        )

        manager.importFrom(Uri.fromFile(datei))

        assertEquals(listOf("Kniebeuge"), db.exerciseDao().getAll().map { it.name })
        // Wochenregeln gehören zur ersetzten Historie.
        assertTrue(db.wochenregelDao().getAll().isEmpty())
        assertEquals(
            ohneBackupTeile,
            listOf(
                db.activityEntryDao().getAll(), db.goalDao().getAll(), db.unlockedAchievementDao().getAll(),
                db.bodyMetricDao().getAll(), db.waterDayDao().getAll(), db.locationDao().getAll(),
                db.foodItemDao().getAll(), db.foodEntryDao().getAll(), db.activityLogDao().getAll(),
            ),
        )
    }

    /**
     * Jede Datei unter assets/sicherungen hat die Form, in der die App dieses Format geschrieben hat (aus der
     * Git-Historie; 1 bis 3 nachgestellt). Alles darin muss ankommen, alles andere muss bleiben.
     * Bei einem neuen Format kommt hier eine Datei des bisherigen dazu, sonst schlägt der Test fehl.
     */
    @Test
    fun jedesAlteFormatKommtVollstaendigAn() = runBlocking {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val namen = assets.list("sicherungen")!!.sorted()
        assertEquals((1 until BackupData.AKTUELLE_VERSION).map { "format_%02d.json".format(it) }, namen)
        for (name in namen) {
            db.clearAllTables()
            context.dataStore.edit { it.clear() }
            fuelleDatenbank()
            val vorher = exportiere()
            val alt = Json.parseToJsonElement(assets.open("sicherungen/$name").reader().use { it.readText() }).jsonObject
            datei.writeText(alt.toString())

            manager.importFrom(Uri.fromFile(datei))

            val nachher = exportiere()
            // Auch die Abschnitte der alten Datei: Fällt einer beim Export ganz weg, soll das auffallen.
            for (abschnitt in alt.keys + nachher.keys - setOf("formatVersion", "exportedAtEpochMillis")) {
                val soll = alt[abschnitt]
                val ist = nachher[abschnitt]
                when {
                    soll != null -> pruefeEnthalten("$name $abschnitt", soll, ist)
                    // Wochenregeln gehören zur ersetzten Historie.
                    abschnitt == "weekRules" -> assertEquals("$name $abschnitt", JsonArray(emptyList()), ist)
                    // Behaltene Ziele werden an die gleichnamige Übung der Sicherung gehängt.
                    abschnitt == "goals" -> assertEquals("$name $abschnitt", ohneUebung(vorher.getValue(abschnitt)), ohneUebung(nachher.getValue(abschnitt)))
                    else -> assertEquals("$name $abschnitt", vorher[abschnitt], ist)
                }
            }
        }
    }

    /** Version 0.2.0 kannte statt der Designauswahl nur den Schalter „Glas-Design“. */
    @Test
    fun alterGlasSchalterWirdZumDesign() = runBlocking {
        datei.writeText(
            """
            {"formatVersion":14,"exportedAtEpochMillis":0,"settings":{"glasDesign":true},
             "exercises":[],"trainingPlans":[],"planExercises":[],"workoutSessions":[],"setEntries":[]}
            """.trimIndent(),
        )

        manager.importFrom(Uri.fromFile(datei))

        assertEquals("GLAS", context.dataStore.data.first()[SettingsKeys.DESIGN])
    }

    private suspend fun exportiere(): JsonObject {
        manager.exportTo(Uri.fromFile(datei))
        return Json.parseToJsonElement(datei.readText()).jsonObject
    }

    private fun ohneUebung(ziele: JsonElement) = (ziele as JsonArray).map { JsonObject((it as JsonObject) - "exerciseId") }

    /** Jeder Wert aus [soll] steht auch in [ist]; neuere Felder in [ist] stören nicht. */
    private fun pruefeEnthalten(pfad: String, soll: JsonElement, ist: JsonElement?) {
        when (soll) {
            is JsonObject -> soll.forEach { (feld, wert) -> pruefeEnthalten("$pfad.$feld", wert, (ist as? JsonObject)?.get(feld)) }
            is JsonArray -> {
                assertEquals("$pfad Anzahl", soll.size, (ist as? JsonArray)?.size)
                soll.forEachIndexed { i, wert -> pruefeEnthalten("$pfad[$i]", wert, (ist as JsonArray)[i]) }
            }
            else -> assertEquals(pfad, soll, ist)
        }
    }

    @Test
    fun backupAusNeuererAppVersionWirdAbgelehnt() = runBlocking {
        fuelleDatenbank()
        val vorher = zustand()
        datei.writeText(
            """
            {"formatVersion":99,"exportedAtEpochMillis":0,"exercises":[],"trainingPlans":[],"planExercises":[],"workoutSessions":[],"setEntries":[]}
            """.trimIndent(),
        )

        val fehler = runCatching { manager.importFrom(Uri.fromFile(datei)) }.exceptionOrNull()

        assertTrue("Import einer neueren Version hätte scheitern müssen", fehler != null)
        assertEquals(vorher, zustand())
    }

    @Test
    fun unsinnigesDatumAendertNichts() = runBlocking {
        fuelleDatenbank()
        val vorher = zustand()
        datei.writeText(
            """
            {"formatVersion":16,"exportedAtEpochMillis":0,"exercises":[],"trainingPlans":[],"planExercises":[],
             "workoutSessions":[],"setEntries":[],"waterDays":[{"datum":"-999999999-01-01","milliliter":500}]}
            """.trimIndent(),
        )

        val fehler = runCatching { manager.importFrom(Uri.fromFile(datei)) }.exceptionOrNull()

        assertTrue("Import hätte scheitern müssen", fehler is IllegalArgumentException)
        assertEquals(vorher, zustand())
    }

    @Test
    fun kaputteDateiAendertNichts() = runBlocking {
        fuelleDatenbank()
        val vorher = zustand()
        datei.writeText("{ das ist kein Backup")

        val fehler = runCatching { manager.importFrom(Uri.fromFile(datei)) }.exceptionOrNull()

        assertTrue("Import hätte scheitern müssen", fehler != null)
        assertEquals(vorher, zustand())
    }
}
