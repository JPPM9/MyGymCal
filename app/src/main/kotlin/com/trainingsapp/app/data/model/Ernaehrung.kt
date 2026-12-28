package com.trainingsapp.app.data.model

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.common.formatKg
import java.time.Instant
import java.time.LocalDate

enum class Mahlzeit(val anzeigename: String) {
    FRUEHSTUECK(tr("Frühstück", "Breakfast")),
    MITTAGESSEN(tr("Mittagessen", "Lunch")),
    ABENDESSEN(tr("Abendessen", "Dinner")),
    SNACKS("Snacks"),
    ;

    companion object {
        /** Vorschlag für „Essen eintragen“; im Fenster lässt sich die Mahlzeit ändern. */
        fun zurStunde(stunde: Int): Mahlzeit = when (stunde) {
            in 5..10 -> FRUEHSTUECK
            in 11..14 -> MITTAGESSEN
            in 17..21 -> ABENDESSEN
            else -> SNACKS
        }
    }
}

enum class LebensmittelQuelle(val anzeigename: String) {
    EIGEN(tr("Eigenes Lebensmittel", "Custom food")),
    BLS(tr("Bundeslebensmittelschlüssel", "German food database (BLS)")),
    SCHWEIZ(tr("Schweizer Nährwertdatenbank", "Swiss food database")),
    OPEN_FOOD_FACTS("Open Food Facts"),
    GERICHT(tr("Gericht, aus Zutaten berechnet", "Dish, calculated from ingredients")),
    ;

    /** Reihenfolge in der Suche: Gerichte stehen vor Markenprodukten, auch wenn sie später dazukamen. */
    val suchRang: Int get() = if (this == GERICHT) SCHWEIZ.ordinal else ordinal
}

/** Nährwerte einer Menge — Energie in kcal, der Rest in Gramm. */
data class Naehrwerte(
    val kcal: Double = 0.0,
    val protein: Double = 0.0,
    val fett: Double = 0.0,
    val kohlenhydrate: Double = 0.0,
) {
    operator fun plus(other: Naehrwerte) = Naehrwerte(
        kcal + other.kcal,
        protein + other.protein,
        fett + other.fett,
        kohlenhydrate + other.kohlenhydrate,
    )

    operator fun times(faktor: Double) = Naehrwerte(kcal * faktor, protein * faktor, fett * faktor, kohlenhydrate * faktor)

    companion object {
        val NULL = Naehrwerte()
    }
}

/** Ein Lebensmittel mit Nährwerten je 100 g — eigenes oder aus dem Bundeslebensmittelschlüssel. */
data class Lebensmittel(
    val id: Long = 0,
    val name: String,
    val je100g: Naehrwerte,
    val ballaststoffe100g: Double? = null,
    val zucker100g: Double? = null,
    /** Übliche Portion in Gramm (z. B. 1 Ei = 55 g), falls bekannt; [portionName] ist ihre Bezeichnung („Stück“). */
    val portionGramm: Double? = null,
    val portionName: String? = null,
    /** Zuletzt benutzte Einheit („g“, „ml“ oder der Portionsname); null = Gramm. */
    val standardEinheit: String? = null,
    val quelle: LebensmittelQuelle = LebensmittelQuelle.EIGEN,
    /** Schlüssel im mitgelieferten Katalog (BLS-Code); verhindert doppeltes Anlegen. */
    val katalogId: String? = null,
    val istFavorit: Boolean = false,
)

/**
 * Ein Eintrag im Tagebuch. Die Nährwerte sind zum Zeitpunkt des Eintrags festgehalten: Wer ein Lebensmittel später
 * ändert oder löscht, verändert damit nicht rückwirkend die Bilanz vergangener Tage.
 */
data class EssensEintrag(
    val id: Long = 0,
    val datum: LocalDate,
    val mahlzeit: Mahlzeit,
    /** Das Lebensmittel, falls es noch existiert; null bei „Schnell-Kalorien“. */
    val lebensmittelId: Long? = null,
    val name: String,
    /** Die Menge in Gramm — Grundlage der Nährwerte (1 ml zählt wie 1 g). */
    val gramm: Double,
    /** Die Menge so, wie sie eingegeben wurde, z. B. 2 und „Stück“ oder 250 und „ml“. */
    val menge: Double = gramm,
    val einheit: String = Mengen.GRAMM,
    val naehrwerte: Naehrwerte,
    val erstelltAm: Instant = Instant.now(),
) {
    /** „120 g“, „250 ml“ oder „2 Stück · 110 g“. */
    val mengeText: String get() = Mengen.text(menge, einheit, gramm)
}

/** Eine Menge in einer Einheit: „g“, „ml“ oder die Portionsbezeichnung des Lebensmittels („Stück“, „Scheibe“ …). */
data class Menge(val wert: Double, val einheit: String)

object Mengen {
    const val GRAMM = "g"
    const val MILLILITER = "ml"

    private val MEHRZAHL = mapOf(
        "Scheibe" to "Scheiben", "Portion" to "Portionen", "Glas" to "Gläser", "Tasse" to "Tassen", "Dose" to "Dosen",
    )

    /**
     * Gramm für eine Menge. Milliliter zählen wie Gramm (bei Wasser, Milch und Saft auf wenige Prozent genau;
     * bei Öl etwa 8 % zu viel). Null, wenn die Einheit weder g, ml noch die Portion des Lebensmittels ist.
     */
    fun gramm(menge: Menge, lebensmittel: Lebensmittel): Double? = when {
        menge.einheit == GRAMM || menge.einheit == MILLILITER -> menge.wert
        menge.einheit == lebensmittel.portionName && lebensmittel.portionGramm != null -> menge.wert * lebensmittel.portionGramm
        else -> null
    }

    /** Die Menge, mit der ein Lebensmittel beim Eintragen vorbelegt wird: zuletzt benutzte Einheit, sonst Portion, sonst 100 g. */
    fun vorschlag(lebensmittel: Lebensmittel): Menge {
        val portion = lebensmittel.portionName?.takeIf { lebensmittel.portionGramm != null }
        return when {
            lebensmittel.standardEinheit == MILLILITER -> Menge(100.0, MILLILITER)
            lebensmittel.standardEinheit == GRAMM -> Menge(100.0, GRAMM)
            portion != null && (lebensmittel.standardEinheit == null || lebensmittel.standardEinheit == portion) -> Menge(1.0, portion)
            else -> Menge(100.0, GRAMM)
        }
    }

    fun text(wert: Double, einheit: String, gramm: Double): String {
        val einzahl = standardText(einheit)
        // Stück, Handvoll, Becher: im Deutschen ohne eigene Mehrzahl, im Englischen mit „s“.
        val name = if (wert == 1.0) einzahl else MEHRZAHL[einheit]?.let(::standardText) ?: if (einzahl == einheit) einheit else "${einzahl}s"
        return when (einheit) {
            GRAMM, MILLILITER -> "${wert.formatKg()} $einheit"
            else -> "${wert.formatKg()} $name · ${gramm.formatKg()} g"
        }
    }
}

/**
 * Alles, was an einem Tag eingetragen wurde, zusammengerechnet — für die Statistik. [naehrwerte] enthält die kcal
 * aller Einträge (auch „Schnell-Kalorien“); Protein, Kohlenhydrate und Fett stammen nur aus Einträgen mit Lebensmittel.
 */
data class TagesSumme(
    val datum: LocalDate,
    val naehrwerte: Naehrwerte,
    val eintraege: Int,
    /** Mindestens ein Eintrag stammt von einem Lebensmittel (und hat damit Nährwerte), nicht nur aus „Schnell-Kalorien“. */
    val mitLebensmittel: Boolean,
)
