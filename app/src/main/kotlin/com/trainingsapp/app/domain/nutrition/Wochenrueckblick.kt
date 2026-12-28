package com.trainingsapp.app.domain.nutrition

import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.TagesSumme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import kotlin.math.abs
import kotlin.math.roundToInt

/** Ein Makronährstoff der Woche: Durchschnitt je Tag mit Lebensmitteln, Richtwert und wie oft er getroffen wurde. */
data class MakroBilanz(
    val name: String,
    val durchschnittGramm: Double,
    val richtwertGramm: Int?,
    /** Tage im Bereich Richtwert ±10 %; null ohne Richtwert. */
    val tageImBereich: Int?,
    val tageUnter: Int?,
    val tageMitWerten: Int,
)

data class Vorwochenvergleich(
    val kcal: Double?,
    val protein: Double?,
    val kohlenhydrate: Double?,
    val fett: Double?,
)

data class Wochenrueckblick(
    val wochenStart: LocalDate,
    val kalenderwoche: Int,
    /** Sonntag: Rückblick auf die gerade endende Woche, sonst auf die zuletzt abgeschlossene. */
    val laufend: Boolean,
    val erfassteTage: Int,
    val kcalDurchschnitt: Double?,
    val kcalRichtwert: Int?,
    val makros: List<MakroBilanz>,
    /** Ø Protein je kg Körpergewicht; null ohne Gewicht oder ohne Tage mit Lebensmitteln. */
    val proteinJeKg: Double?,
    /** Unterschiede der Durchschnitte zur Woche davor; null, wenn dort nichts eingetragen war. */
    val vorwoche: Vorwochenvergleich?,
    /** Bis zu drei sachliche Hinweise. */
    val hinweise: List<String>,
)

/**
 * Wochenrückblick auf Kalorien und Makros. Wie die Statistik zählt er nur Tage mit Einträgen; Makros nur Tage mit
 * Lebensmitteln (nicht reine „Schnell-Kalorien“). Die Hinweise beschreiben, sie bewerten nicht.
 */
object WochenrueckblickRechner {

    /** Abweichung vom Richtwert, die noch als „im Bereich“ gilt. */
    const val TOLERANZ = 0.10

    /** Häufig genannter Bereich für die Proteinzufuhr bei Krafttraining (g je kg Körpergewicht und Tag). */
    val PROTEIN_BEREICH_G_JE_KG = 1.6..2.2

    /** Ab wie vielen erfassten Tagen der Rückblick nicht mehr als „grober Eindruck“ gekennzeichnet wird. */
    const val MIN_TAGE_FUER_AUSSAGE = 3

    fun rueckblickWoche(heute: LocalDate): LocalDate {
        val dieseWoche = heute.with(DayOfWeek.MONDAY)
        return if (heute.dayOfWeek == DayOfWeek.SUNDAY) dieseWoche else dieseWoche.minusWeeks(1)
    }

    /** Auf der Startseite erscheint der Rückblick am Sonntag und am Montag. */
    fun zeigeAufStartseite(heute: LocalDate): Boolean =
        heute.dayOfWeek == DayOfWeek.SUNDAY || heute.dayOfWeek == DayOfWeek.MONDAY

    private fun inWoche(summen: List<TagesSumme>, start: LocalDate) =
        summen.filter { it.eintraege > 0 && it.datum >= start && it.datum < start.plusWeeks(1) }

    private fun Iterable<Double>.schnitt(): Double? = toList().takeIf { it.isNotEmpty() }?.average()

    private fun zaehle(werte: List<Double>, richtwert: Int?): Pair<Int?, Int?> {
        if (richtwert == null || richtwert <= 0) return null to null
        val unten = richtwert * (1 - TOLERANZ)
        val oben = richtwert * (1 + TOLERANZ)
        return werte.count { it in unten..oben } to werte.count { it < unten }
    }

    /** Null, wenn in der Rückblick-Woche nichts eingetragen ist. */
    fun berechne(summen: List<TagesSumme>, heute: LocalDate, ziel: TagesZiel?, gewichtKg: Double?): Wochenrueckblick? {
        val start = rueckblickWoche(heute)
        val tage = inWoche(summen, start)
        if (tage.isEmpty()) return null
        val mitLebensmitteln = tage.filter { it.mitLebensmittel }

        fun bilanz(name: String, wert: (TagesSumme) -> Double, richtwert: Int?): MakroBilanz {
            val werte = mitLebensmitteln.map(wert)
            val (imBereich, unter) = zaehle(werte, richtwert)
            return MakroBilanz(name, werte.schnitt() ?: 0.0, richtwert, imBereich, unter, werte.size)
        }

        val protein = bilanz("Protein", { it.naehrwerte.protein }, ziel?.proteinGramm)
        val kh = bilanz(tr("Kohlenhydrate", "Carbs"), { it.naehrwerte.kohlenhydrate }, ziel?.kohlenhydrateGramm)
        val fett = bilanz(tr("Fett", "Fat"), { it.naehrwerte.fett }, ziel?.fettGramm)
        val proteinJeKg = gewichtKg?.takeIf { it > 0 && mitLebensmitteln.isNotEmpty() }?.let { protein.durchschnittGramm / it }

        val vorher = inWoche(summen, start.minusWeeks(1))
        val vorherMit = vorher.filter { it.mitLebensmittel }
        val kcal = tage.map { it.naehrwerte.kcal }.schnitt()
        val vorwoche = if (vorher.isEmpty()) {
            null
        } else {
            fun diff(jetzt: Double?, davor: Double?) = if (jetzt != null && davor != null) jetzt - davor else null
            Vorwochenvergleich(
                kcal = diff(kcal, vorher.map { it.naehrwerte.kcal }.schnitt()),
                protein = diff(mitLebensmitteln.map { it.naehrwerte.protein }.schnitt(), vorherMit.map { it.naehrwerte.protein }.schnitt()),
                kohlenhydrate = diff(mitLebensmitteln.map { it.naehrwerte.kohlenhydrate }.schnitt(), vorherMit.map { it.naehrwerte.kohlenhydrate }.schnitt()),
                fett = diff(mitLebensmitteln.map { it.naehrwerte.fett }.schnitt(), vorherMit.map { it.naehrwerte.fett }.schnitt()),
            )
        }

        return Wochenrueckblick(
            wochenStart = start,
            kalenderwoche = start.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
            laufend = start == heute.with(DayOfWeek.MONDAY),
            erfassteTage = tage.size,
            kcalDurchschnitt = kcal,
            kcalRichtwert = ziel?.kcal,
            makros = listOf(protein, kh, fett),
            proteinJeKg = proteinJeKg,
            vorwoche = vorwoche,
            hinweise = hinweise(tage.size, protein, proteinJeKg),
        )
    }

    private fun Double.einStelle(): String = "%.1f".format(Sprache.locale, this)

    private fun hinweise(erfassteTage: Int, protein: MakroBilanz, proteinJeKg: Double?): List<String> = buildList {
        if (erfassteTage < MIN_TAGE_FUER_AUSSAGE) {
            add(tr("Nur an $erfassteTage ${if (erfassteTage == 1) "Tag" else "Tagen"} eingetragen — die Werte geben nur einen groben Eindruck.", "Logged on $erfassteTage ${if (erfassteTage == 1) "day" else "days"} only, so the values are only a rough guide."))
        }
        if (proteinJeKg != null) {
            val bereich = "${PROTEIN_BEREICH_G_JE_KG.start.einStelle()}–${PROTEIN_BEREICH_G_JE_KG.endInclusive.einStelle()} g/kg"
            add(
                when {
                    proteinJeKg < PROTEIN_BEREICH_G_JE_KG.start ->
                        tr("Ø ${proteinJeKg.einStelle()} g Protein je kg Körpergewicht — unter dem für Krafttraining oft genannten Bereich von $bereich.", "avg ${proteinJeKg.einStelle()} g protein per kg of body weight, below the $bereich range often cited for strength training.")
                    proteinJeKg > PROTEIN_BEREICH_G_JE_KG.endInclusive ->
                        tr("Ø ${proteinJeKg.einStelle()} g Protein je kg Körpergewicht — über dem oft genannten Bereich von $bereich.", "avg ${proteinJeKg.einStelle()} g protein per kg of body weight, above the often cited $bereich range.")
                    else -> tr("Ø ${proteinJeKg.einStelle()} g Protein je kg Körpergewicht — im oft genannten Bereich von $bereich.", "avg ${proteinJeKg.einStelle()} g protein per kg of body weight, within the often cited $bereich range.")
                },
            )
        }
        val unter = protein.tageUnter
        if (unter != null && protein.tageMitWerten > 0 && unter * 2 >= protein.tageMitWerten && unter > 0) {
            add(tr("Protein lag an $unter von ${protein.tageMitWerten} Tagen mehr als ${(TOLERANZ * 100).roundToInt()} % unter dem Richtwert.", "Protein was more than ${(TOLERANZ * 100).roundToInt()} % below the target on $unter of ${protein.tageMitWerten} days."))
        }
    }.take(3)

    /** „+120“, „−45“, „±0“ — für Vergleichswerte. */
    fun vorzeichen(wert: Double): String {
        val gerundet = wert.roundToInt()
        return when {
            gerundet > 0 -> "+$gerundet"
            gerundet < 0 -> "−${abs(gerundet)}"
            else -> "±0"
        }
    }
}
