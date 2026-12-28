package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.local.dao.ActivityLogDao
import com.trainingsapp.app.data.local.entity.ActivityLogEntity
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.Sportart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

interface ActivityLogRepository {
    /** Alle Aktivitäten, neueste zuerst. */
    fun observeAll(): Flow<List<Aktivitaet>>
    fun observeForDay(datum: LocalDate): Flow<List<Aktivitaet>>

    /** Legt an (ID 0) oder ersetzt (gleiche ID). */
    suspend fun speichere(aktivitaet: Aktivitaet): Long
    suspend fun loesche(id: Long)
}

class OfflineActivityLogRepository @Inject constructor(
    private val dao: ActivityLogDao,
) : ActivityLogRepository {

    override fun observeAll() = dao.observeAll().map { liste -> liste.map { it.asModel() } }

    override fun observeForDay(datum: LocalDate) = dao.observeForDay(datum).map { liste -> liste.map { it.asModel() } }

    override suspend fun speichere(aktivitaet: Aktivitaet): Long =
        if (aktivitaet.id == 0L) {
            dao.insert(aktivitaet.asEntity())
        } else {
            dao.update(aktivitaet.asEntity())
            aktivitaet.id
        }

    override suspend fun loesche(id: Long) = dao.delete(id)
}

internal fun ActivityLogEntity.asModel() = Aktivitaet(
    id = id,
    datum = datum,
    sportart = Sportart.entries.firstOrNull { it.name == sportart } ?: Sportart.SONSTIGES,
    minuten = minuten,
    distanzKm = distanzKm,
    intensitaet = Intensitaet.entries.firstOrNull { it.name == intensitaet } ?: Intensitaet.MODERAT,
    kcal = kcal,
    notiz = notiz,
    erstelltAm = erstelltAm,
)

internal fun Aktivitaet.asEntity() = ActivityLogEntity(
    id = id,
    datum = datum,
    sportart = sportart.name,
    minuten = minuten,
    distanzKm = distanzKm,
    intensitaet = intensitaet.name,
    kcal = kcal,
    notiz = notiz,
    erstelltAm = erstelltAm,
)
