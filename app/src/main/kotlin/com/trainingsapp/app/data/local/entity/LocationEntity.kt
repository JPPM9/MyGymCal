package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.trainingsapp.app.data.model.Geraet

/** Ein Trainingsort („Studio“, „Zuhause“) mit den dort vorhandenen Geräten. */
@Entity(tableName = "locations")
data class LocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val geraete: Set<Geraet> = emptySet(),
)
