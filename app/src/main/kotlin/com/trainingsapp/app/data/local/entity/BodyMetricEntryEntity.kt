package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.trainingsapp.app.data.model.BodyMetricQuelle
import java.time.Instant
import java.time.LocalDate

/** Eine Zeile pro Kalendertag. Ein Unique-Index auf `datum` sorgt dafür, dass ein
 * erneuter Insert für denselben Tag (z. B. Renpho-Reimport) die Zeile per
 * OnConflictStrategy.REPLACE ersetzt statt zu duplizieren. */
@Entity(
    tableName = "body_metric_entries",
    indices = [Index(value = ["datum"], unique = true)],
)
data class BodyMetricEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val datum: LocalDate,
    val gewichtKg: Double? = null,
    val koerperfettProzent: Double? = null,
    val muskelmasseKg: Double? = null,
    val bauchumfangCm: Double? = null,
    val brustumfangCm: Double? = null,
    val armumfangCm: Double? = null,
    val oberschenkelumfangCm: Double? = null,
    val wadenumfangCm: Double? = null,
    val hueftumfangCm: Double? = null,
    val schulterumfangCm: Double? = null,
    val quelle: BodyMetricQuelle = BodyMetricQuelle.MANUELL,
    val notizen: String? = null,
    val erstelltAm: Instant = Instant.now(),
)
