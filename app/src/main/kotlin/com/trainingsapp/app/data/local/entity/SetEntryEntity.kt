package com.trainingsapp.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(
    tableName = "set_entries",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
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
        Index(value = ["sessionId"]),
        Index(value = ["exerciseId", "timestamp"]),
    ],
)
data class SetEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val satzNummer: Int,
    val gewichtKg: Double,
    val wiederholungen: Int,
    val rpe: Double? = null,
    val rir: Int? = null,
    val supersatzGruppe: Int? = null,
    val timestamp: Instant,
    val dauerSekunden: Int? = null,
    /** Veraltet, nur noch Spiegel von [satzTyp] (geschrieben im Mapper). Bleibt in der Tabelle,
     * weil ein Entfernen auf minSdk 26 einen riskanten Tabellen-Neubau erfordern würde. */
    val istAufwaermsatz: Boolean = false,
    @ColumnInfo(defaultValue = "NORMAL")
    val satzTyp: String = "NORMAL",
)
