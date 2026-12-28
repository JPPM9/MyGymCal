package com.trainingsapp.app.data.backup

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.trainingsapp.app.core.notification.SessionNotifier
import com.trainingsapp.app.data.local.AppDatabase
import com.trainingsapp.app.data.local.ExerciseSeeder
import com.trainingsapp.app.data.preferences.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/** Ordner im Cache, aus dem der FileProvider das Monatsbild herausgibt (res/xml/geteilte_dateien.xml). */
const val RUECKBLICK_ORDNER = "rueckblick"

/** Setzt die App auf den Zustand nach der Installation zurück („Recht auf Löschung“): Datenbank (inkl. physischem Freigeben), Einstellungen, Benachrichtigung. */
class AppDatenLoescher @Inject constructor(
    private val database: AppDatabase,
    private val exerciseSeeder: ExerciseSeeder,
    private val sessionNotifier: SessionNotifier,
    private val autoSicherung: AutoSicherung,
    @ApplicationContext private val context: Context,
) {
    suspend fun alleLoeschen() {
        // Zuerst: sonst könnte eine laufende Sicherung die geleerte Datenbank wegschreiben.
        autoSicherung.ausschalten()
        withContext(Dispatchers.IO) {
            database.clearAllTables()
            val db = database.openHelper.writableDatabase
            db.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            db.execSQL("VACUUM")
        }
        context.dataStore.edit { it.clear() }
        File(context.cacheDir, RUECKBLICK_ORDNER).deleteRecursively() // zuletzt geteiltes Monatsbild
        exerciseSeeder.insertMissingDefaults() // wie nach einer Neuinstallation: die Standard-Übungen sind wieder da
        sessionNotifier.beende()
    }
}
