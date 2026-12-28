package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.local.dao.BodyMetricDao
import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.model.mapper.asEntity
import com.trainingsapp.app.data.model.mapper.asExternalModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

interface BodyMetricRepository {
    fun observeAll(): Flow<List<BodyMetricEntry>>
    fun observeLatest(): Flow<BodyMetricEntry?>
    suspend fun getForDate(datum: LocalDate): BodyMetricEntry?
    suspend fun getById(id: Long): BodyMetricEntry?
    suspend fun upsert(entry: BodyMetricEntry): Long
    suspend fun delete(entry: BodyMetricEntry)

    /** Für den Renpho-Import: schreibt einen Batch importierter Einträge.
     * @return Anzahl tatsächlich geschriebener Einträge. */
    suspend fun importBatch(entries: List<BodyMetricEntry>): Int
}

class OfflineBodyMetricRepository @Inject constructor(
    private val bodyMetricDao: BodyMetricDao,
) : BodyMetricRepository {

    override fun observeAll(): Flow<List<BodyMetricEntry>> =
        bodyMetricDao.observeAll().map { entities -> entities.map { it.asExternalModel() } }

    override fun observeLatest(): Flow<BodyMetricEntry?> =
        bodyMetricDao.observeLatest().map { it?.asExternalModel() }

    override suspend fun getForDate(datum: LocalDate): BodyMetricEntry? =
        bodyMetricDao.getForDate(datum)?.asExternalModel()

    override suspend fun getById(id: Long): BodyMetricEntry? = bodyMetricDao.getById(id)?.asExternalModel()

    override suspend fun upsert(entry: BodyMetricEntry): Long = bodyMetricDao.upsert(entry.asEntity())

    override suspend fun delete(entry: BodyMetricEntry) = bodyMetricDao.delete(entry.asEntity())

    override suspend fun importBatch(entries: List<BodyMetricEntry>): Int {
        if (entries.isEmpty()) return 0
        bodyMetricDao.insertAll(entries.map { neu -> (getForDate(neu.datum)?.ergaenztUm(neu) ?: neu).asEntity() })
        return entries.size
    }
}

/** Die Messwerte der Waage gelten; Umfänge, Notizen und fehlende Werte bleiben vom vorhandenen Eintrag des Tages. */
internal fun BodyMetricEntry.ergaenztUm(waage: BodyMetricEntry) = copy(
    gewichtKg = waage.gewichtKg ?: gewichtKg,
    koerperfettProzent = waage.koerperfettProzent ?: koerperfettProzent,
    muskelmasseKg = waage.muskelmasseKg ?: muskelmasseKg,
    quelle = waage.quelle,
)
