package com.trainingsapp.app.data.local.entity

import com.trainingsapp.app.data.model.Geraet
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup
import java.time.Instant

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muskelgruppe: MuscleGroup,
    val untergruppe: String? = null,
    val kategorie: ExerciseCategory,
    val notizen: String? = null,
    val istArchiviert: Boolean = false,
    val erstelltAm: Instant = Instant.now(),
    /** Haltezeit oder Cardio: Sätze werden in Sekunden statt Wiederholungen erfasst (DB v8). */
    @ColumnInfo(defaultValue = "0") val istZeitbasiert: Boolean = false,
    /** Womit die Übung gemacht wird; null = unbekannt (DB v10). */
    val geraet: Geraet? = null,
    /** Anleitung und Herkunft aus dem Katalog (DB v11). */
    val anleitung: String? = null,
    val katalogId: String? = null,
)
