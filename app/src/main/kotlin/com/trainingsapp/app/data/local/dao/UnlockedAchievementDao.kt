package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trainingsapp.app.data.local.entity.UnlockedAchievementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UnlockedAchievementDao {

    @Query("SELECT * FROM unlocked_achievements")
    fun observeAll(): Flow<List<UnlockedAchievementEntity>>

    @Query("SELECT achievementId FROM unlocked_achievements")
    suspend fun getUnlockedIds(): List<String>

    // IGNORE statt REPLACE: ein bereits freigeschaltetes Achievement behält sein
    // ursprüngliches Freischalt-Datum, auch wenn checkNewUnlocks es versehentlich erneut liefert.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entries: List<UnlockedAchievementEntity>)

    @Query("SELECT * FROM unlocked_achievements")
    suspend fun getAll(): List<UnlockedAchievementEntity>

    @Query("DELETE FROM unlocked_achievements WHERE achievementId IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM unlocked_achievements")
    suspend fun deleteAll()
}
