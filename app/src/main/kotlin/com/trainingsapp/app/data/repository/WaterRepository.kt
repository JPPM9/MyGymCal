package com.trainingsapp.app.data.repository

import androidx.room.withTransaction
import com.trainingsapp.app.data.local.AppDatabase
import com.trainingsapp.app.data.local.dao.WaterDayDao
import com.trainingsapp.app.data.local.entity.WaterDayEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

interface WaterRepository {
    /** Getrunkene Menge des Tages in ml, 0 ohne Eintrag. */
    fun observeMilliliter(datum: LocalDate): Flow<Int>

    /** Verändert die Tagesmenge um [deltaMilliliter] (auch negativ), nie unter 0. */
    suspend fun addMilliliter(datum: LocalDate, deltaMilliliter: Int)
}

class OfflineWaterRepository @Inject constructor(
    private val database: AppDatabase,
    private val waterDayDao: WaterDayDao,
) : WaterRepository {

    override fun observeMilliliter(datum: LocalDate): Flow<Int> =
        waterDayDao.observeMilliliter(datum).map { it ?: 0 }

    // Lesen und Schreiben in einer Transaktion: Zwei schnelle Taps dürfen sich nicht überschreiben.
    // (Ein SQL-Upsert wäre kürzer, wird aber erst ab SQLite 3.24 / Android 11 durchgängig unterstützt.)
    override suspend fun addMilliliter(datum: LocalDate, deltaMilliliter: Int) {
        database.withTransaction {
            val aktuell = waterDayDao.getMilliliter(datum) ?: 0
            waterDayDao.upsert(WaterDayEntity(datum, (aktuell + deltaMilliliter).coerceAtLeast(0)))
        }
    }
}
