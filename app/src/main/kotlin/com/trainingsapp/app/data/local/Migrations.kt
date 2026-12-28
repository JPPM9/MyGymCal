package com.trainingsapp.app.data.local

import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.domain.equipment.GeraetAbleitung

/**
 * Satz-Typen statt Aufwärmsatz-Flag. Manuell statt AutoMigration, weil bestehende
 * Aufwärmsätze in den neuen Typ übernommen werden müssen (AutoMigration kann keine Daten
 * umschreiben). Die alte Spalte bleibt bestehen — siehe SetEntryEntity.istAufwaermsatz.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE set_entries ADD COLUMN satzTyp TEXT NOT NULL DEFAULT 'NORMAL'")
        db.execSQL("UPDATE set_entries SET satzTyp = 'AUFWAERMSATZ' WHERE istAufwaermsatz = 1")
    }
}

/**
 * v7 → v8: Neue Spalten `exercises.istZeitbasiert` und `training_plans.inRotation` legt Room selbst an.
 * Zusätzlich wird der bisher als Wiederholungsübung angelegte Standard-Plank auf Zeit umgestellt — er konnte
 * vorher nur mit erfundenen Wiederholungen geloggt werden.
 */
class Migration7To8 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE exercises SET istZeitbasiert = 1 WHERE name = 'Plank'")
    }
}

/**
 * v9 → v10: Neue Spalte `exercises.geraet` und Tabelle `locations` legt Room selbst an. Das Gerät der
 * vorhandenen Übungen wird aus Namen und Kategorie abgeleitet; was sich nicht eindeutig sagen lässt, bleibt
 * leer (unbekannt).
 */
class Migration9To10 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        val zeilen = mutableListOf<Triple<Long, String, String>>()
        db.query("SELECT id, name, kategorie FROM exercises").use { cursor ->
            while (cursor.moveToNext()) zeilen += Triple(cursor.getLong(0), cursor.getString(1), cursor.getString(2))
        }
        for ((id, name, kategorie) in zeilen) {
            val kategorieWert = ExerciseCategory.entries.firstOrNull { it.name == kategorie } ?: continue
            val geraet = GeraetAbleitung.ableiten(name, kategorieWert) ?: continue
            db.execSQL("UPDATE exercises SET geraet = ? WHERE id = ?", arrayOf<Any>(geraet.name, id))
        }
    }
}

/** DB v13: Mengen mit Einheit im Tagebuch. Bestehende Einträge behalten ihre Gramm als eingegebene Menge. */
class Migration12To13 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE food_entries SET menge = gramm")
    }
}
