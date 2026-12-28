package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.trainingsapp.app.data.local.entity.PlanExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanExerciseDao {

    @Query("SELECT * FROM plan_exercises WHERE planId = :planId ORDER BY reihenfolge ASC")
    fun observeForPlan(planId: Long): Flow<List<PlanExerciseEntity>>

    @Query("SELECT * FROM plan_exercises WHERE planId = :planId ORDER BY reihenfolge ASC")
    suspend fun getForPlan(planId: Long): List<PlanExerciseEntity>

    @Query("SELECT * FROM plan_exercises ORDER BY planId, reihenfolge ASC")
    fun observeAll(): Flow<List<PlanExerciseEntity>>

    @Query("SELECT * FROM plan_exercises")
    suspend fun getAll(): List<PlanExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(planExercise: PlanExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PlanExerciseEntity>): List<Long>

    @Update
    suspend fun updateAll(items: List<PlanExerciseEntity>)

    @Delete
    suspend fun delete(planExercise: PlanExerciseEntity)

    /** Ändert die Satzzahl nur, wenn noch [vorher] eingetragen ist, und meldet die Zahl der geänderten Zeilen. */
    @Query("UPDATE plan_exercises SET zielSaetze = :nachher WHERE planId = :planId AND exerciseId = :exerciseId AND zielSaetze = :vorher")
    suspend fun aendereZielSaetze(planId: Long, exerciseId: Long, vorher: Int, nachher: Int): Int

    @Query("DELETE FROM plan_exercises WHERE planId = :planId")
    suspend fun deleteAllForPlan(planId: Long)

    @Query("DELETE FROM plan_exercises")
    suspend fun deleteAll()
}
