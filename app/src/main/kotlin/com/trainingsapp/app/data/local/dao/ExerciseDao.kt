package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.trainingsapp.app.data.local.entity.ExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {

    @Query("SELECT * FROM exercises WHERE istArchiviert = 0 ORDER BY name ASC")
    fun observeActive(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY name ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises")
    suspend fun getAll(): List<ExerciseEntity>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getById(id: Long): ExerciseEntity?

    @Query("SELECT * FROM exercises WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<ExerciseEntity>

    // Nur für NEUE Zeilen (id = 0) sicher. Für existierende Übungen (Bearbeiten) muss
    // update() verwendet werden — REPLACE führt bei einer Primärschlüssel-Kollision intern
    // ein DELETE+INSERT aus, was wegen der FK-RESTRICT-Regeln von plan_exercises/set_entries
    // eine SQLiteConstraintException wirft, sobald die Übung schon irgendwo verwendet wird.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(exercise: ExerciseEntity): Long

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Delete
    suspend fun delete(exercise: ExerciseEntity)

    @Query("DELETE FROM exercises")
    suspend fun deleteAll()

    @Query(
        "SELECT EXISTS(SELECT 1 FROM plan_exercises WHERE exerciseId = :exerciseId) " +
            "OR EXISTS(SELECT 1 FROM set_entries WHERE exerciseId = :exerciseId)",
    )
    suspend fun isReferenced(exerciseId: Long): Boolean

    @Query("UPDATE exercises SET istArchiviert = 1 WHERE id = :exerciseId")
    suspend fun archive(exerciseId: Long)
}
