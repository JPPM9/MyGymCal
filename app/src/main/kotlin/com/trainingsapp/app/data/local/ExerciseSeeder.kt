package com.trainingsapp.app.data.local

import com.trainingsapp.app.data.local.dao.ExerciseDao
import com.trainingsapp.app.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExerciseSeeder @Inject constructor(
    private val exerciseDao: ExerciseDao,
    @ApplicationScope private val applicationScope: CoroutineScope,
) {

    /** Beim App-Start: Standard-Katalog einspielen, falls noch gar keine Übungen existieren.
     * Greift damit auch auf Installationen, deren Datenbank vor dem Seed-Feature entstand. */
    fun seedIfEmpty() {
        applicationScope.launch {
            if (exerciseDao.count() == 0) {
                exerciseDao.insertAll(SeedData.exercises)
            }
        }
    }

    /** Fügt alle Katalog-Übungen hinzu, die (nach Name) noch nicht existieren.
     * @return Anzahl der neu hinzugefügten Übungen. */
    suspend fun insertMissingDefaults(): Int {
        val existingNames = exerciseDao.getAll().map { it.name.trim().lowercase() }.toSet()
        val missing = SeedData.exercises.filter { it.name.trim().lowercase() !in existingNames }
        if (missing.isNotEmpty()) exerciseDao.insertAll(missing)
        return missing.size
    }
}
