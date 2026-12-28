package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(
    tableName = "workout_sessions",
    foreignKeys = [
        ForeignKey(
            entity = TrainingPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["planId"]), Index(value = ["startZeit"])],
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long? = null,
    val planName: String? = null,
    val startZeit: Instant,
    val endZeit: Instant? = null,
    val dauerSekunden: Int? = null,
    val notizen: String? = null,
    val istAbgeschlossen: Boolean = false,
)
