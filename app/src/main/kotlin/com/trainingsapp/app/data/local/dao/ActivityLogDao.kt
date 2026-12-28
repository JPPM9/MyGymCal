package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.trainingsapp.app.data.local.entity.ActivityLogEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface ActivityLogDao {

    @Query("SELECT * FROM activity_log ORDER BY datum DESC, erstelltAm DESC, id DESC")
    fun observeAll(): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_log WHERE datum = :datum ORDER BY erstelltAm ASC, id ASC")
    fun observeForDay(datum: LocalDate): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_log ORDER BY id ASC")
    suspend fun getAll(): List<ActivityLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ActivityLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<ActivityLogEntity>)

    @Update
    suspend fun update(entry: ActivityLogEntity)

    @Query("DELETE FROM activity_log WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM activity_log")
    suspend fun deleteAll()
}
