package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.trainingsapp.app.data.model.GoalRichtung
import com.trainingsapp.app.data.model.GoalTyp
import java.time.Instant
import java.time.LocalDate

/** Ein Ziel, z. B. "100 kg Bankdrücken" oder "80 kg Körpergewicht". Ein Tabellen-Design
 * für alle vier Zieltypen (siehe [GoalTyp]) statt vier Tabellen, analog zum
 * denormalisierten Stil von [SetEntryEntity]. `exerciseId` nutzt SET NULL (nicht
 * RESTRICT wie bei Sätzen) — das Löschen einer Übung soll ein Ziel nicht blockieren,
 * es verliert dann nur die automatische Fortschrittsberechnung. */
@Entity(
    tableName = "goals",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["exerciseId"])],
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titel: String,
    val typ: GoalTyp,
    val zielwert: Double,
    /** Bei Erstellung automatisch aus der aktuellen Datenlage erfasst, nicht eingetippt. */
    val startwert: Double,
    val einheit: String,
    val exerciseId: Long? = null,
    val richtung: GoalRichtung = GoalRichtung.AUFWAERTS,
    /** Nur für Typ MANUELL gepflegt (z. B. "10 km laufen" — keine andere Datenquelle). */
    val aktuellerWertManuell: Double? = null,
    val zieldatum: LocalDate? = null,
    val notizen: String? = null,
    val istArchiviert: Boolean = false,
    val erstelltAm: Instant = Instant.now(),
    val aktualisiertAm: Instant = Instant.now(),
)
