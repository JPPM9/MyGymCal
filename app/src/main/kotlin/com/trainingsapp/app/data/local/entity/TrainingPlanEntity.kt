package com.trainingsapp.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.trainingsapp.app.data.model.Weekday
import java.time.Instant

@Entity(tableName = "training_plans")
data class TrainingPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val beschreibung: String? = null,
    val notizen: String? = null,
    val wochentage: Set<Weekday> = emptySet(),
    val istArchiviert: Boolean = false,
    val erstelltAm: Instant = Instant.now(),
    val aktualisiertAm: Instant = Instant.now(),
    /** Teil der Rotation (A, B, C …) statt fester Wochentage (DB v8). */
    @ColumnInfo(defaultValue = "0") val inRotation: Boolean = false,
)
