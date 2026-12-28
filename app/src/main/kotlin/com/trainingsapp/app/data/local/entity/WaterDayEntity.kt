package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Getrunkene Wassermenge eines Tages — eine Zeile pro Datum. */
@Entity(tableName = "water_days")
data class WaterDayEntity(
    @PrimaryKey val datum: LocalDate,
    val milliliter: Int,
)
