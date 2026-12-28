package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trainingsapp.app.data.local.entity.SetEntryEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface SetEntryDao {

    @Query("SELECT * FROM set_entries WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun observeForSession(sessionId: Long): Flow<List<SetEntryEntity>>

    // Vergleichsbasis für die PR-Erkennung: abgeschlossene Trainings plus die laufende Session.
    // Sätze aus nie beendeten (abgebrochenen) Trainings zählen bewusst nicht.
    @Query(
        "SELECT * FROM set_entries WHERE exerciseId = :exerciseId AND (sessionId = :aktuelleSessionId OR sessionId IN " +
            "(SELECT id FROM workout_sessions WHERE istAbgeschlossen = 1))",
    )
    suspend fun getForExerciseInklusiveSession(exerciseId: Long, aktuelleSessionId: Long): List<SetEntryEntity>

    @Query(
        "SELECT * FROM set_entries WHERE sessionId IN " +
            "(SELECT id FROM workout_sessions WHERE istAbgeschlossen = 1) ORDER BY timestamp DESC",
    )
    fun observeAllForCompletedSessions(): Flow<List<SetEntryEntity>>

    @Query("SELECT * FROM set_entries")
    suspend fun getAll(): List<SetEntryEntity>

    // "Letztes Gewicht"-Vorschlag: nur abgeschlossene Trainings und nur Arbeitssätze —
    // ein Aufwärm- oder Drop-Satz am Ende wäre ein irreführender Startwert.
    @Query(
        "SELECT * FROM set_entries WHERE exerciseId = :exerciseId AND satzTyp IN ('NORMAL', 'VERSAGEN') " +
            "AND sessionId IN (SELECT id FROM workout_sessions WHERE istAbgeschlossen = 1) " +
            "ORDER BY timestamp DESC LIMIT 1",
    )
    suspend fun getLastForExercise(exerciseId: Long): SetEntryEntity?

    // Satz-Typen mit zaehltFuerPr (siehe SatzTyp) — Aufwärm- und Drop-Sätze zählen nicht.
    // Abgeschlossene Trainings plus die laufende Session (relevant beim Fortsetzen).
    @Query(
        "SELECT MAX(gewichtKg) FROM set_entries WHERE exerciseId = :exerciseId AND satzTyp IN ('NORMAL', 'VERSAGEN') " +
            "AND (sessionId = :aktuelleSessionId OR sessionId IN (SELECT id FROM workout_sessions WHERE istAbgeschlossen = 1))",
    )
    suspend fun getMaxGewicht(exerciseId: Long, aktuelleSessionId: Long): Double?

    // Alle Sätze der Übung aus dem letzten abgeschlossenen Training VOR dem Zeitpunkt —
    // Vergleichsbasis für die Trend-Pfeile der Satzzeile.
    @Query(
        "SELECT * FROM set_entries WHERE exerciseId = :exerciseId AND sessionId = (" +
            "SELECT s.id FROM workout_sessions s WHERE s.istAbgeschlossen = 1 AND s.startZeit < :vor " +
            "AND s.id != :ausserSessionId AND EXISTS (SELECT 1 FROM set_entries e " +
            "WHERE e.sessionId = s.id AND e.exerciseId = :exerciseId) ORDER BY s.startZeit DESC LIMIT 1) " +
            "ORDER BY satzNummer, timestamp",
    )
    suspend fun getPreviousSessionSets(exerciseId: Long, vor: Instant, ausserSessionId: Long): List<SetEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SetEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<SetEntryEntity>)

    @Delete
    suspend fun delete(entry: SetEntryEntity)

    @Query("DELETE FROM set_entries")
    suspend fun deleteAll()
}
