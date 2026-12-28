package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.Sportart

/** Eine regelmäßige sportliche Aktivität für die TDEE-Berechnung. */
@Entity(tableName = "user_activities")
data class ActivityEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sportart: Sportart,
    val stundenProWoche: Double,
    val intensitaet: Intensitaet = Intensitaet.MODERAT,
)
