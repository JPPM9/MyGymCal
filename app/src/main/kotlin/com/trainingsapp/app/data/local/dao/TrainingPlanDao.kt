package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.trainingsapp.app.data.local.entity.TrainingPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrainingPlanDao {

    @Query("SELECT * FROM training_plans WHERE istArchiviert = 0 ORDER BY name ASC")
    fun observeActive(): Flow<List<TrainingPlanEntity>>

    @Query("SELECT * FROM training_plans WHERE istArchiviert = 1 ORDER BY name ASC")
    fun observeArchived(): Flow<List<TrainingPlanEntity>>

    @Query("UPDATE training_plans SET istArchiviert = :archiviert WHERE id IN (:ids)")
    suspend fun setArchiviert(ids: List<Long>, archiviert: Boolean)

    @Query("SELECT * FROM training_plans WHERE id = :id")
    fun observeById(id: Long): Flow<TrainingPlanEntity?>

    @Query("SELECT * FROM training_plans WHERE id = :id")
    suspend fun getById(id: Long): TrainingPlanEntity?

    @Query("SELECT * FROM training_plans")
    suspend fun getAll(): List<TrainingPlanEntity>

    // Nur für NEUE Zeilen (id = 0) sicher — siehe ExerciseDao.upsert-Kommentar. Für einen
    // existierenden Plan (Bearbeiten) würde REPLACE per FK-CASCADE alle plan_exercises-Zeilen
    // löschen; update() ändert nur die Spalten, ohne die Zeile zu löschen.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plan: TrainingPlanEntity): Long

    @Update
    suspend fun update(plan: TrainingPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(plans: List<TrainingPlanEntity>)

    @Delete
    suspend fun delete(plan: TrainingPlanEntity)

    @Query("DELETE FROM training_plans")
    suspend fun deleteAll()
}
