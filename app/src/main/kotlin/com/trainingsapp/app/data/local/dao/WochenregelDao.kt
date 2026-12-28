package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trainingsapp.app.data.local.entity.WochenregelEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WochenregelDao {

    @Query("SELECT * FROM week_rules ORDER BY wochenStart ASC")
    fun observeAll(): Flow<List<WochenregelEntity>>

    @Query("SELECT * FROM week_rules ORDER BY wochenStart ASC")
    suspend fun getAll(): List<WochenregelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(regel: WochenregelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(regeln: List<WochenregelEntity>)

    @Query("DELETE FROM week_rules")
    suspend fun deleteAll()
}
