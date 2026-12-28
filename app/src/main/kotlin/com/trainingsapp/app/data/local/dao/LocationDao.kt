package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.trainingsapp.app.data.local.entity.LocationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {

    @Query("SELECT * FROM locations ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations ORDER BY id ASC")
    suspend fun getAll(): List<LocationEntity>

    @Query("SELECT * FROM locations WHERE id = :id")
    suspend fun getById(id: Long): LocationEntity?

    // Nur für neue Orte (id = 0); bestehende ändert update().
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(ort: LocationEntity): Long

    @Update
    suspend fun update(ort: LocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orte: List<LocationEntity>)

    @Delete
    suspend fun delete(ort: LocationEntity)

    @Query("DELETE FROM locations")
    suspend fun deleteAll()
}
