package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trainingsapp.app.data.local.entity.BodyMetricEntryEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface BodyMetricDao {

    @Query("SELECT * FROM body_metric_entries ORDER BY datum ASC")
    fun observeAll(): Flow<List<BodyMetricEntryEntity>>

    @Query("SELECT * FROM body_metric_entries ORDER BY datum ASC")
    suspend fun getAll(): List<BodyMetricEntryEntity>

    @Query("SELECT * FROM body_metric_entries ORDER BY datum DESC LIMIT 1")
    fun observeLatest(): Flow<BodyMetricEntryEntity?>

    @Query("SELECT * FROM body_metric_entries WHERE datum = :datum LIMIT 1")
    suspend fun getForDate(datum: LocalDate): BodyMetricEntryEntity?

    @Query("SELECT * FROM body_metric_entries WHERE id = :id")
    suspend fun getById(id: Long): BodyMetricEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: BodyMetricEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<BodyMetricEntryEntity>): List<Long>

    @Delete
    suspend fun delete(entry: BodyMetricEntryEntity)

    @Query("DELETE FROM body_metric_entries")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM body_metric_entries")
    suspend fun count(): Int
}
