package com.trainingsapp.app.data.local.dao

import com.trainingsapp.app.data.local.entity.TagesSummeRow
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.trainingsapp.app.data.local.entity.FoodEntryEntity
import com.trainingsapp.app.data.local.entity.FoodItemEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface FoodItemDao {

    @Query("SELECT * FROM food_items ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items")
    suspend fun getAll(): List<FoodItemEntity>

    @Query("SELECT * FROM food_items WHERE id = :id")
    suspend fun getById(id: Long): FoodItemEntity?

    @Query("SELECT * FROM food_items WHERE katalogId = :katalogId LIMIT 1")
    suspend fun getByKatalogId(katalogId: String): FoodItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FoodItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FoodItemEntity>)

    @Update
    suspend fun update(item: FoodItemEntity)

    @Query("UPDATE food_items SET portionName = :portionName, portionGramm = :portionGramm, standardEinheit = :standardEinheit WHERE id = :id")
    suspend fun aktualisiereEinheiten(id: Long, portionName: String?, portionGramm: Double?, standardEinheit: String?)

    @Query("DELETE FROM food_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE food_items SET istFavorit = :favorit WHERE id = :id")
    suspend fun setFavorit(id: Long, favorit: Boolean)

    @Query("DELETE FROM food_items")
    suspend fun deleteAll()
}

@Dao
interface FoodEntryDao {

    @Query("SELECT * FROM food_entries WHERE datum = :datum ORDER BY erstelltAm ASC, id ASC")
    fun observeForDate(datum: LocalDate): Flow<List<FoodEntryEntity>>

    /** Die zuletzt gegessenen Einträge — Grundlage von „Zuletzt gegessen“; Duplikate filtert die Domäne. */
    @Query("SELECT * FROM food_entries ORDER BY erstelltAm DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<FoodEntryEntity>>

    /** Eine Zeile je Tag mit Eintrag — leicht genug für die Statistik, ohne alle Einträge zu laden. */
    @Query(
        "SELECT datum, SUM(kcal) AS kcal, SUM(protein) AS protein, SUM(fett) AS fett, SUM(kh) AS kh, " +
            "COUNT(*) AS eintraege, SUM(CASE WHEN gramm > 0 OR protein > 0 OR fett > 0 OR kh > 0 THEN 1 ELSE 0 END) AS mitLebensmittel " +
            "FROM food_entries GROUP BY datum ORDER BY datum ASC",
    )
    fun observeTagessummen(): Flow<List<TagesSummeRow>>

    @Query("SELECT * FROM food_entries")
    suspend fun getAll(): List<FoodEntryEntity>

    @Query("SELECT * FROM food_entries WHERE foodId = :foodId")
    suspend fun getForFood(foodId: Long): List<FoodEntryEntity>

    @Query("SELECT COUNT(*) FROM food_entries WHERE foodId = :foodId")
    suspend fun countForFood(foodId: Long): Int

    @Update
    suspend fun update(entry: FoodEntryEntity)

    @Update
    suspend fun updateAll(entries: List<FoodEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FoodEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<FoodEntryEntity>)

    @Query("DELETE FROM food_entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM food_entries")
    suspend fun deleteAll()
}
