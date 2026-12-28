package com.trainingsapp.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.trainingsapp.app.data.model.LebensmittelQuelle
import com.trainingsapp.app.data.model.Mahlzeit
import java.time.Instant
import java.time.LocalDate

/** Lebensmittel, die der Nutzer angelegt oder schon einmal gegessen hat. Der Katalog selbst liegt nicht in der Datenbank. */
@Entity(tableName = "food_items")
data class FoodItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kcal100: Double,
    val protein100: Double,
    val fett100: Double,
    val kh100: Double,
    val ballast100: Double? = null,
    val zucker100: Double? = null,
    val portionGramm: Double? = null,
    /** Bezeichnung der Portion („Stück“) und zuletzt benutzte Einheit (DB v13). */
    val portionName: String? = null,
    val standardEinheit: String? = null,
    val quelle: LebensmittelQuelle,
    val katalogId: String? = null,
    val istFavorit: Boolean = false,
)

@Entity(tableName = "food_entries", indices = [Index("datum")])
data class FoodEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val datum: LocalDate,
    val mahlzeit: Mahlzeit,
    val foodId: Long? = null,
    val name: String,
    val gramm: Double,
    /** Eingegebene Menge und Einheit (DB v13); menge 0 = wie [gramm]. */
    @ColumnInfo(defaultValue = "0") val menge: Double = 0.0,
    @ColumnInfo(defaultValue = "'g'") val einheit: String = "g",
    val kcal: Double,
    val protein: Double,
    val fett: Double,
    val kh: Double,
    val erstelltAm: Instant = Instant.now(),
)

/** Ergebnis der Tagessummen-Abfrage (keine Tabelle). */
data class TagesSummeRow(
    val datum: LocalDate,
    val kcal: Double,
    val protein: Double,
    val fett: Double,
    val kh: Double,
    val eintraege: Int,
    val mitLebensmittel: Int,
)
