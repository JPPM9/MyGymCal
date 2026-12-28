package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.local.dao.LocationDao
import com.trainingsapp.app.data.local.entity.LocationEntity
import com.trainingsapp.app.data.model.Location
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

interface LocationRepository {
    fun observeAll(): Flow<List<Location>>
    suspend fun getById(id: Long): Location?

    /** Legt einen neuen Ort an (id = 0) oder ändert den vorhandenen; liefert die ID. */
    suspend fun save(ort: Location): Long
    suspend fun delete(ort: Location)
}

class OfflineLocationRepository @Inject constructor(
    private val locationDao: LocationDao,
) : LocationRepository {

    override fun observeAll(): Flow<List<Location>> =
        locationDao.observeAll().map { orte -> orte.map { Location(it.id, it.name, it.geraete) } }

    override suspend fun getById(id: Long): Location? =
        locationDao.getById(id)?.let { Location(it.id, it.name, it.geraete) }

    override suspend fun save(ort: Location): Long {
        val entity = LocationEntity(id = ort.id, name = ort.name, geraete = ort.geraete)
        return if (ort.id == 0L) {
            locationDao.insert(entity)
        } else {
            locationDao.update(entity)
            ort.id
        }
    }

    override suspend fun delete(ort: Location) =
        locationDao.delete(LocationEntity(id = ort.id, name = ort.name, geraete = ort.geraete))
}
