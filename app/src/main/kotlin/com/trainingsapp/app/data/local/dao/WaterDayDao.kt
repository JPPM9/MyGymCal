package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trainingsapp.app.data.local.entity.WaterDayEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface WaterDayDao {

    @Query("SELECT milliliter FROM water_days WHERE datum = :datum")
    fun observeMilliliter(datum: LocalDate): Flow<Int?>

    @Query("SELECT milliliter FROM water_days WHERE datum = :datum")
    suspend fun getMilliliter(datum: LocalDate): Int?

    @Query("SELECT * FROM water_days ORDER BY datum ASC")
    suspend fun getAll(): List<WaterDayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tag: WaterDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tage: List<WaterDayEntity>)

    @Query("DELETE FROM water_days")
    suspend fun deleteAll()
}
