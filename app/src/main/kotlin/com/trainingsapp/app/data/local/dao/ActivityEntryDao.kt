package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trainingsapp.app.data.local.entity.ActivityEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityEntryDao {

    @Query("SELECT * FROM user_activities ORDER BY id ASC")
    fun observeAll(): Flow<List<ActivityEntryEntity>>

    @Query("SELECT * FROM user_activities ORDER BY id ASC")
    suspend fun getAll(): List<ActivityEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ActivityEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<ActivityEntryEntity>)

    @Delete
    suspend fun delete(entry: ActivityEntryEntity)

    @Query("DELETE FROM user_activities")
    suspend fun deleteAll()
}
