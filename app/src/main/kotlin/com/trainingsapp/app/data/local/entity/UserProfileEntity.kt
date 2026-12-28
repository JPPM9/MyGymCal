package com.trainingsapp.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.trainingsapp.app.data.model.BerufAktivitaet
import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.Geschlecht
import java.time.Instant
import java.time.LocalDate

/** Einzeiliges Nutzerprofil (id ist immer 1) für den Kalorienrechner. */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Long = 1,
    val geschlecht: Geschlecht = Geschlecht.MANN,
    val alterJahre: Int? = null,
    val koerpergroesseCm: Double? = null,
    val gewichtKg: Double? = null,
    val zielgewichtKg: Double? = null,
    val koerperfettProzent: Double? = null,
    val muskelmasseKg: Double? = null,
    val bauchumfangCm: Double? = null,
    val halsumfangCm: Double? = null,
    val hueftumfangCm: Double? = null,
    val berufAktivitaet: BerufAktivitaet = BerufAktivitaet.SITZEND,
    val schritteProTag: Int? = null,
    val schlafstundenProNacht: Double? = null,
    /** Vom Nutzer gewähltes Ziel, dessen kcal/Makros oben in der Ergebnis-Karte
     * angezeigt werden; null = noch keine Auswahl getroffen (zeigt TDEE). */
    val aktivesZiel: Ernaehrungsziel? = null,
    // Trainingsprofil (ab DB v7). Enums und Mengen als Text: unbekannte Werte nach einem
    // Downgrade/Backup-Import werden beim Lesen ignoriert statt die App abstürzen zu lassen.
    val trainingsZiel: String? = null,
    val einheitenProWoche: Int? = null,
    val erfahrung: String? = null,
    val bevorzugteTage: String? = null,
    /** Fußballtage (DB v15), als Text wie [bevorzugteTage]. */
    val fussballTage: String? = null,
    val minutenProEinheit: Int? = null,
    val ausruestung: String? = null,
    val fokusMuskelgruppen: String? = null,
    val aktualisiertAm: Instant = Instant.now(),
    /** Übernommene Kalorien-Korrektur (DB v17). */
    val kcalAnpassung: Int? = null,
    val kcalAnpassungSeit: LocalDate? = null,
    val kcalAnpassungBasis: Int? = null,
)
