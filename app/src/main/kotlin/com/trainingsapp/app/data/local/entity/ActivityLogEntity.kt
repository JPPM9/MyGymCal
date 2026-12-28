package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

/**
 * Eine tatsächlich ausgeführte Aktivität an einem Tag (DB v14) — nicht zu verwechseln mit [ActivityEntryEntity],
 * den regelmäßigen Wochenstunden für den Kalorienrechner. Sportart und Intensität stehen als Text: Ein unbekannter
 * Wert (z. B. aus einer neueren App-Version) wird beim Lesen zu „Sonstiges“/„Moderat“ statt zum Absturz.
 */
@Entity(tableName = "activity_log", indices = [Index("datum")])
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val datum: LocalDate,
    val sportart: String,
    val minuten: Int,
    val distanzKm: Double? = null,
    val intensitaet: String,
    /** Eigene Angabe (z. B. von der Sportuhr); sie hat Vorrang vor der MET-Schätzung. */
    val kcal: Int? = null,
    val notiz: String? = null,
    val erstelltAm: Instant = Instant.now(),
)
