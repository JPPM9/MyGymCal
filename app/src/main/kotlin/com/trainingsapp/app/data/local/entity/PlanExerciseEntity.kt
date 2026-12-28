package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "plan_exercises",
    foreignKeys = [
        ForeignKey(
            entity = TrainingPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["planId", "reihenfolge"]),
        Index(value = ["planId", "supersatzGruppe"]),
        Index(value = ["exerciseId"]),
    ],
)
data class PlanExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val exerciseId: Long,
    val reihenfolge: Int,
    val supersatzGruppe: Int? = null,
    val zielSaetze: Int? = null,
    val zielWiederholungen: String? = null,
    val notizen: String? = null,
    /** Pausenzeit nach jedem Satz dieser Übung; `null` = kein Pausen-Timer. */
    val pausenSekunden: Int? = null,
)
