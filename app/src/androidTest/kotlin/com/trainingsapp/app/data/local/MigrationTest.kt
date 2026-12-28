package com.trainingsapp.app.data.local

import androidx.room.migration.AutoMigrationSpec
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prüft die Datenbank-Migrationen gegen die exportierten Schemas (app/schemas). Läuft auf
 * Gerät/Emulator: ./gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val dbName = "migration-test"

    @get:Rule
    // Die Auto-Migration 7→8 hat eine Spezifikation (Plank auf Zeit umstellen) — der Helfer muss sie kennen.
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        listOf<AutoMigrationSpec>(Migration7To8(), Migration9To10(), Migration12To13()),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun migration5zu6_uebernimmtAufwaermsaetzeAlsSatzTyp() {
        helper.createDatabase(dbName, 5).apply {
            execSQL("INSERT INTO exercises (id, name, muskelgruppe, kategorie, istArchiviert, erstelltAm) VALUES (1, 'Bankdrücken', 'BRUST', 'FREIHANTEL', 0, 0)")
            execSQL("INSERT INTO workout_sessions (id, startZeit, istAbgeschlossen) VALUES (1, 0, 1)")
            execSQL(
                "INSERT INTO set_entries (id, sessionId, exerciseId, exerciseName, satzNummer, gewichtKg, wiederholungen, timestamp, istAufwaermsatz) " +
                    "VALUES (1, 1, 1, 'Bankdrücken', 1, 40.0, 10, 0, 1), (2, 1, 1, 'Bankdrücken', 2, 80.0, 8, 1, 0)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 6, true, MIGRATION_5_6)

        db.query("SELECT id, satzTyp, istAufwaermsatz FROM set_entries ORDER BY id").use { cursor ->
            cursor.moveToFirst()
            assertEquals("AUFWAERMSATZ", cursor.getString(1))
            assertEquals(1, cursor.getInt(2))
            cursor.moveToNext()
            assertEquals("NORMAL", cursor.getString(1))
        }
        db.close()
    }

    @Test
    fun migration6zu7_ergaenztLeeresTrainingsprofilOhneDatenverlust() {
        helper.createDatabase(dbName, 6).apply {
            execSQL(
                "INSERT INTO user_profile (id, geschlecht, alterJahre, gewichtKg, berufAktivitaet, aktualisiertAm) " +
                    "VALUES (1, 'MANN', 26, 80.7, 'SITZEND', 0)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 7, true)

        db.query("SELECT alterJahre, gewichtKg, trainingsZiel, einheitenProWoche FROM user_profile").use { cursor ->
            cursor.moveToFirst()
            assertEquals(26, cursor.getInt(0))
            assertEquals(80.7, cursor.getDouble(1), 0.0)
            assertNull(cursor.getString(2))
            assertEquals(true, cursor.isNull(3))
        }
        db.close()
    }

    @Test
    fun migration7zu8_stelltPlankAufZeitUmUndLaesstAllesAndereUnveraendert() {
        helper.createDatabase(dbName, 7).apply {
            execSQL("INSERT INTO exercises (id, name, muskelgruppe, kategorie, istArchiviert, erstelltAm) VALUES (1, 'Plank', 'BAUCH', 'EIGENGEWICHT', 0, 0), (2, 'Bankdrücken', 'BRUST', 'FREIHANTEL', 0, 0)")
            execSQL("INSERT INTO training_plans (id, name, wochentage, istArchiviert, erstelltAm, aktualisiertAm) VALUES (1, 'Tag1', 'DIENSTAG', 0, 0, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 8, true)

        db.query("SELECT name, istZeitbasiert FROM exercises ORDER BY id").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Plank", cursor.getString(0))
            assertEquals(1, cursor.getInt(1))
            cursor.moveToNext()
            assertEquals("Bankdrücken", cursor.getString(0))
            assertEquals(0, cursor.getInt(1))
        }
        db.query("SELECT name, wochentage, inRotation FROM training_plans").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Tag1", cursor.getString(0))
            assertEquals("DIENSTAG", cursor.getString(1))
            assertEquals(0, cursor.getInt(2))
        }
        db.close()
    }

    @Test
    fun migration8zu9_legtWasserTabelleAnUndBehaeltDieDaten() {
        helper.createDatabase(dbName, 8).apply {
            execSQL("INSERT INTO exercises (id, name, muskelgruppe, kategorie, istArchiviert, erstelltAm, istZeitbasiert) VALUES (1, 'Plank', 'BAUCH', 'EIGENGEWICHT', 0, 0, 1)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 9, true)

        db.query("SELECT name, istZeitbasiert FROM exercises").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Plank", cursor.getString(0))
            assertEquals(1, cursor.getInt(1))
        }
        db.execSQL("INSERT INTO water_days (datum, milliliter) VALUES ('2026-10-20', 750)")
        db.query("SELECT milliliter FROM water_days WHERE datum = '2026-10-20'").use { cursor ->
            cursor.moveToFirst()
            assertEquals(750, cursor.getInt(0))
        }
        db.close()
    }

    @Test
    fun migration9zu10_leitetGeraeteAbUndLegtOrteAn() {
        helper.createDatabase(dbName, 9).apply {
            execSQL(
                "INSERT INTO exercises (id, name, muskelgruppe, kategorie, istArchiviert, erstelltAm, istZeitbasiert) VALUES " +
                    "(1, 'Bankdrücken (Langhantel)', 'BRUST', 'FREIHANTEL', 0, 0, 0), " +
                    "(2, 'Seitheben', 'SCHULTERN', 'FREIHANTEL', 0, 0, 0), " +
                    "(3, 'Beinpresse', 'BEINE', 'MASCHINE', 0, 0, 0), " +
                    "(4, 'Meine Spezialübung', 'BRUST', 'FREIHANTEL', 0, 0, 0)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 10, true)

        val geraete = mutableMapOf<Long, String?>()
        db.query("SELECT id, geraet FROM exercises").use { cursor ->
            while (cursor.moveToNext()) geraete[cursor.getLong(0)] = if (cursor.isNull(1)) null else cursor.getString(1)
        }
        assertEquals("LANGHANTEL", geraete[1])
        assertEquals("KURZHANTEL", geraete[2])
        assertEquals("MASCHINE", geraete[3])
        assertNull(geraete[4])

        db.execSQL("INSERT INTO locations (name, geraete) VALUES ('Studio', 'LANGHANTEL,MASCHINE')")
        db.query("SELECT name, geraete FROM locations").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Studio", cursor.getString(0))
            assertEquals("LANGHANTEL,MASCHINE", cursor.getString(1))
        }
        db.close()
    }

    @Test
    fun migration10zu11_ergaenztKatalogSpaltenOhneDatenverlust() {
        helper.createDatabase(dbName, 10).apply {
            execSQL("INSERT INTO exercises (id, name, muskelgruppe, kategorie, istArchiviert, erstelltAm, istZeitbasiert) VALUES (1, 'Kniebeugen', 'BEINE', 'FREIHANTEL', 0, 0, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 11, true)

        db.query("SELECT name, anleitung, katalogId FROM exercises").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Kniebeugen", cursor.getString(0))
            assertNull(cursor.getString(1))
            assertNull(cursor.getString(2))
        }
        db.execSQL("UPDATE exercises SET katalogId = 'Barbell_Squat', anleitung = '1. Stand.' WHERE id = 1")
        db.query("SELECT katalogId FROM exercises WHERE id = 1").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Barbell_Squat", cursor.getString(0))
        }
        db.close()
    }

    @Test
    fun migration11zu12_legtTagebuchTabellenAnUndBehaeltDieDaten() {
        helper.createDatabase(dbName, 11).apply {
            execSQL("INSERT INTO exercises (id, name, muskelgruppe, kategorie, istArchiviert, erstelltAm, istZeitbasiert) VALUES (1, 'Kniebeugen', 'BEINE', 'FREIHANTEL', 0, 0, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 12, true)

        db.query("SELECT name FROM exercises").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Kniebeugen", cursor.getString(0))
        }
        db.execSQL("INSERT INTO food_items (name, kcal100, protein100, fett100, kh100, quelle, istFavorit) VALUES ('Haferflocken', 370, 13, 7, 59, 'BLS', 1)")
        db.execSQL("INSERT INTO food_entries (datum, mahlzeit, foodId, name, gramm, kcal, protein, fett, kh, erstelltAm) VALUES ('2026-10-20', 'FRUEHSTUECK', 1, 'Haferflocken', 60, 222, 7.8, 4.2, 35.4, 0)")
        db.query("SELECT kcal FROM food_entries WHERE datum = '2026-10-20'").use { cursor ->
            cursor.moveToFirst()
            assertEquals(222.0, cursor.getDouble(0), 0.001)
        }
        db.close()
    }

    @Test
    fun migration12zu13_uebernimmtGrammAlsMengeUndErgaenztPortion() {
        helper.createDatabase(dbName, 12).apply {
            execSQL("INSERT INTO food_items (name, kcal100, protein100, fett100, kh100, quelle, istFavorit) VALUES ('Haferflocken', 370, 13, 7, 59, 'BLS', 0)")
            execSQL("INSERT INTO food_entries (datum, mahlzeit, foodId, name, gramm, kcal, protein, fett, kh, erstelltAm) VALUES ('2026-10-20', 'FRUEHSTUECK', 1, 'Haferflocken', 60, 222, 7.8, 4.2, 35.4, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 13, true)

        db.query("SELECT gramm, menge, einheit FROM food_entries").use { cursor ->
            cursor.moveToFirst()
            assertEquals(60.0, cursor.getDouble(0), 0.001)
            assertEquals(60.0, cursor.getDouble(1), 0.001)
            assertEquals("g", cursor.getString(2))
        }
        db.query("SELECT portionName, standardEinheit FROM food_items").use { cursor ->
            cursor.moveToFirst()
            assertNull(cursor.getString(0))
            assertNull(cursor.getString(1))
        }
        db.close()
    }

    @Test
    fun migration13zu14_legtAktivitaetenTabelleAnUndBehaeltDieDaten() {
        helper.createDatabase(dbName, 13).apply {
            execSQL("INSERT INTO food_items (name, kcal100, protein100, fett100, kh100, quelle, istFavorit) VALUES ('Haferflocken', 370, 13, 7, 59, 'BLS', 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 14, true)

        db.query("SELECT name FROM food_items").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Haferflocken", cursor.getString(0))
        }
        db.execSQL("INSERT INTO activity_log (datum, sportart, minuten, distanzKm, intensitaet, kcal, notiz, erstelltAm) VALUES ('2026-10-20', 'JOGGEN', 30, 5.2, 'MODERAT', NULL, NULL, 0)")
        db.query("SELECT sportart, minuten, distanzKm, kcal FROM activity_log WHERE datum = '2026-10-20'").use { cursor ->
            cursor.moveToFirst()
            assertEquals("JOGGEN", cursor.getString(0))
            assertEquals(30, cursor.getInt(1))
            assertEquals(5.2, cursor.getDouble(2), 0.001)
            assertNull(cursor.getString(3))
        }
        db.close()
    }

    @Test
    fun migration14zu15_ergaenztFussballtageUndBehaeltDasTrainingsprofil() {
        helper.createDatabase(dbName, 14).apply {
            execSQL("INSERT INTO user_profile (id, geschlecht, berufAktivitaet, aktualisiertAm, trainingsZiel, einheitenProWoche, bevorzugteTage) VALUES (1, 'MANN', 'SITZEND', 0, 'MUSKELAUFBAU', 4, 'MONTAG,FREITAG')")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 15, true)

        db.query("SELECT trainingsZiel, einheitenProWoche, bevorzugteTage, fussballTage FROM user_profile").use { cursor ->
            cursor.moveToFirst()
            assertEquals("MUSKELAUFBAU", cursor.getString(0))
            assertEquals(4, cursor.getInt(1))
            assertEquals("MONTAG,FREITAG", cursor.getString(2))
            assertNull(cursor.getString(3))
        }
        db.execSQL("UPDATE user_profile SET trainingsZiel = 'FUSSBALL_ATHLETIK', fussballTage = 'DIENSTAG,DONNERSTAG'")
        db.query("SELECT fussballTage FROM user_profile").use { cursor ->
            cursor.moveToFirst()
            assertEquals("DIENSTAG,DONNERSTAG", cursor.getString(0))
        }
        db.close()
    }

    @Test
    fun migration15zu16_legtWochenregelnAnUndBehaeltDasTrainingsprofil() {
        helper.createDatabase(dbName, 15).apply {
            execSQL("INSERT INTO user_profile (id, geschlecht, berufAktivitaet, aktualisiertAm, einheitenProWoche) VALUES (1, 'MANN', 'SITZEND', 0, 4)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 16, true)

        db.query("SELECT einheitenProWoche FROM user_profile").use { cursor ->
            cursor.moveToFirst()
            assertEquals(4, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM week_rules").use { cursor ->
            cursor.moveToFirst()
            assertEquals(0, cursor.getInt(0))
        }
        db.close()
    }

    @Test
    fun migration16zu17_ergaenztDieKalorienKorrekturUndBehaeltDasProfil() {
        helper.createDatabase(dbName, 16).apply {
            execSQL("INSERT INTO user_profile (id, geschlecht, berufAktivitaet, aktualisiertAm, gewichtKg) VALUES (1, 'MANN', 'SITZEND', 0, 80.0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 17, true)

        db.query("SELECT gewichtKg, kcalAnpassung, kcalAnpassungSeit, kcalAnpassungBasis FROM user_profile").use { cursor ->
            cursor.moveToFirst()
            assertEquals(80.0, cursor.getDouble(0), 0.0)
            assertTrue(cursor.isNull(1))
            assertTrue(cursor.isNull(2))
            assertTrue(cursor.isNull(3))
        }
        db.close()
    }

    @Test
    fun alleMigrationen_von1bisAktuell_ergebenDasErwarteteSchema() {
        helper.createDatabase(dbName, 1).close()
        helper.runMigrationsAndValidate(dbName, 17, true, MIGRATION_5_6).close()
    }
}
