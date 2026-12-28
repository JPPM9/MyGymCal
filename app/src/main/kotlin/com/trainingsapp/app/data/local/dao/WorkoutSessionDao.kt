package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.trainingsapp.app.data.local.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutSessionDao {

    @Query("SELECT * FROM workout_sessions WHERE istAbgeschlossen = 1 ORDER BY startZeit DESC")
    fun observeCompleted(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE istAbgeschlossen = 1 ORDER BY startZeit DESC LIMIT 1")
    fun observeMostRecentCompleted(): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE istAbgeschlossen = 0 ORDER BY startZeit DESC LIMIT 1")
    fun observeActiveSession(): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    fun observeById(id: Long): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getById(id: Long): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions")
    suspend fun getAll(): List<WorkoutSessionEntity>

    // Nur für NEUE Zeilen (id = 0) sicher — siehe ExerciseDao.upsert-Kommentar. Für eine
    // existierende Session (z. B. beim Beenden) würde REPLACE per FK-CASCADE ALLE geloggten
    // Sätze dieser Session löschen; update() ändert nur die Spalten, ohne die Zeile zu löschen.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: WorkoutSessionEntity): Long

    @Update
    suspend fun update(session: WorkoutSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<WorkoutSessionEntity>)

    @Delete
    suspend fun delete(session: WorkoutSessionEntity)

    // Sätze hängen per FK-CASCADE an der Session und werden mitgelöscht.
    @Query("DELETE FROM workout_sessions WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAll()
}
