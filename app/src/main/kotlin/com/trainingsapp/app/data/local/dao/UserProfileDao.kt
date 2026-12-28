package com.trainingsapp.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.trainingsapp.app.data.local.entity.UserProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {

    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    /** Lesen und Schreiben am Stück, damit gleichzeitige Speichervorgänge sich nicht überschreiben. */
    @Transaction
    suspend fun aendere(aenderung: (UserProfileEntity?) -> UserProfileEntity?) {
        aenderung(getProfile())?.let { upsert(it) }
    }

    @Query("DELETE FROM user_profile")
    suspend fun deleteAll()
}
