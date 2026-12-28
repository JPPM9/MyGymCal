package com.trainingsapp.app.domain.nutrition

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.EssensEintrag
import com.trainingsapp.app.data.model.Lebensmittel
import com.trainingsapp.app.data.model.LebensmittelQuelle
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.Menge
import com.trainingsapp.app.data.model.Mengen
import com.trainingsapp.app.data.model.Naehrwerte
import com.trainingsapp.app.domain.calories.kcalOffen
import java.text.Normalizer
import java.time.LocalDate
import kotlin.math.roundToInt

/** Das Tagesziel, gegen das die Bilanz gerechnet wird (Richtwerte aus dem Kalorienrechner). */
data class TagesZiel(
    val kcal: Int,
    val proteinGramm: Int,
    val fettGramm: Int,
    val kohlenhydrateGramm: Int,
)

data class Tagesbilanz(
    val gesamt: Naehrwerte,
    val jeMahlzeit: Map<Mahlzeit, Naehrwerte>,
    val ziel: TagesZiel?,
) {
    /** Noch übrig bis zum Ziel; negativ, wenn schon mehr gegessen wurde. Null ohne Ziel. */
    val verbleibendeKcal: Int? get() = ziel?.let { kcalOffen(it.kcal, gesamt.kcal.roundToInt()) }

    /** Anteil am Ziel von 0 bis über 1 (bei Überschreitung); null ohne Ziel. */
    fun anteilKcal(): Float? = ziel?.takeIf { it.kcal > 0 }?.let { (gesamt.kcal / it.kcal).toFloat() }
}

object Tagebuch {

    /**
     * Welcher Tag nach einer Pause (z. B. über Mitternacht) angezeigt wird: Wer „heute“ offen hatte, springt auf den neuen
     * Tag; wer bewusst einen anderen Tag angesehen hat, bleibt dort.
     */
    fun datumNachPause(angezeigt: LocalDate, zuletztHeute: LocalDate, heute: LocalDate): LocalDate =
        if (angezeigt == zuletztHeute) heute else angezeigt

    fun bilanz(eintraege: List<EssensEintrag>, ziel: TagesZiel?): Tagesbilanz {
        val jeMahlzeit = Mahlzeit.entries.associateWith { mahlzeit ->
            eintraege.filter { it.mahlzeit == mahlzeit }.fold(Naehrwerte.NULL) { summe, e -> summe + e.naehrwerte }
        }
        val gesamt = jeMahlzeit.values.fold(Naehrwerte.NULL) { summe, n -> summe + n }
        return Tagesbilanz(gesamt, jeMahlzeit, ziel)
    }

    /** Nährwerte für [gramm] eines Lebensmittels, dessen Werte je 100 g angegeben sind. */
    fun fuerMenge(je100g: Naehrwerte, gramm: Double): Naehrwerte = je100g * (gramm / 100.0)

    /** Ein Eintrag über [menge] in g, ml oder der Portion des Lebensmittels; null, wenn die Einheit unbekannt ist. */
    fun eintrag(lebensmittel: Lebensmittel, menge: Menge, mahlzeit: Mahlzeit, datum: LocalDate): EssensEintrag? {
        val gramm = Mengen.gramm(menge, lebensmittel) ?: return null
        return EssensEintrag(
            datum = datum,
            mahlzeit = mahlzeit,
            lebensmittelId = lebensmittel.id.takeIf { it != 0L },
            name = lebensmittel.name,
            gramm = gramm,
            menge = menge.wert,
            einheit = menge.einheit,
            naehrwerte = fuerMenge(lebensmittel.je100g, gramm),
        )
    }

    /** „Schnell-Kalorien“: ohne Lebensmittel und Menge; Makros nur, wenn sie angegeben werden. */
    fun schnellKalorien(
        kcal: Double,
        mahlzeit: Mahlzeit,
        datum: LocalDate,
        protein: Double = 0.0,
        kohlenhydrate: Double = 0.0,
        fett: Double = 0.0,
        name: String = "Schnell-Kalorien",
    ) =
        EssensEintrag(
            datum = datum,
            mahlzeit = mahlzeit,
            name = name,
            gramm = 0.0,
            naehrwerte = Naehrwerte(kcal = kcal, protein = protein, fett = fett, kohlenhydrate = kohlenhydrate),
        )

    /** „Wie am Vortag“: dieselben Einträge als neue Einträge für [datum]. */
    fun kopie(eintraege: List<EssensEintrag>, datum: LocalDate): List<EssensEintrag> {
        val jetzt = java.time.Instant.now()
        // Die Millisekunden halten die Reihenfolge der Vorlage.
        return eintraege.mapIndexed { i, e -> e.copy(id = 0, datum = datum, erstelltAm = jetzt.plusMillis(i.toLong())) }
    }

    /**
     * Eine Mahlzeit als eigenes Gericht: Werte je 100 g aus der Summe, eine Portion = die ganze Mahlzeit.
     * Null, sobald ein Eintrag keine Menge hat (Schnell-Kalorien), sonst wären die Werte je 100 g zu hoch.
     */
    fun alsGericht(name: String, eintraege: List<EssensEintrag>): Lebensmittel? {
        if (name.isBlank() || eintraege.isEmpty() || eintraege.any { it.gramm <= 0 }) return null
        val gramm = eintraege.sumOf { it.gramm }
        if (gramm > 5000) return null // größte Portion, die sich bearbeiten lässt
        val summe = eintraege.fold(Naehrwerte.NULL) { s, e -> s + e.naehrwerte }
        return Lebensmittel(
            name = name.trim(),
            je100g = summe * (100.0 / gramm),
            portionName = "Portion",
            portionGramm = gramm,
            standardEinheit = "Portion",
            istFavorit = true,
        )
    }

    /** Protein je Mahlzeit, ab dem sie als proteinreich zählt: 0,4 g je kg Körpergewicht. */
    fun proteinSchwelle(gewichtKg: Double): Int = (gewichtKg * 0.4).roundToInt()

    fun proteinMahlzeiten(bilanz: Tagesbilanz, schwelleGramm: Int): Int =
        bilanz.jeMahlzeit.values.count { it.protein.roundToInt() >= schwelleGramm && it.protein > 0 }

    /** Anteil der Kalorien aus Protein (4 kcal je g) — zum Sortieren „viel Protein“. */
    fun proteinAnteil(je100g: Naehrwerte): Double = if (je100g.kcal > 0) je100g.protein * 4.0 / je100g.kcal else 0.0

    /** Zuletzt gegessene Lebensmittel: je Name nur der jüngste Eintrag, ohne Schnell-Kalorien. Neueste zuerst erwartet. */
    fun zuletztGegessen(eintraege: List<EssensEintrag>, max: Int = 20): List<EssensEintrag> =
        eintraege.filter { it.gramm > 0 }.distinctBy { it.name.lowercase() }.take(max)
}

/** Suche in Lebensmittelnamen: ohne Umlaute und Groß-/Kleinschreibung, alle Suchwörter müssen vorkommen. */
object LebensmittelSuche {

    private val AKZENTE = Regex("\\p{M}+")

    fun normalisiere(text: String): String {
        val ersetzt = text.lowercase()
            .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
        return Normalizer.normalize(ersetzt, Normalizer.Form.NFD).replace(AKZENTE, "")
    }

    /** Bequemer Einzelaufruf für kleine Listen; bei großen Listen und vielen Anfragen einen [SuchIndex] verwenden. */
    fun <T> suche(anfrage: String, kandidaten: List<T>, name: (T) -> String, max: Int = 50): List<T> =
        SuchIndex(kandidaten, name = name).suche(anfrage, max)
}

/**
 * Die Namen einmal normalisiert vorhalten: Das Normalisieren (Umlaute, Akzente) ist das Teuerste an der Suche und
 * würde sonst bei jedem Tastendruck für alle Einträge wiederholt. Der Index ist unveränderlich und darf von
 * jedem Thread benutzt werden.
 */
class SuchIndex<T>(
    private val eintraege: List<T>,
    /** Rang der Quelle (kleiner = zuerst): bei gleicher Trefferqualität stehen generische Lebensmittel vor Markenprodukten. */
    private val rang: (T) -> Int = { 0 },
    name: (T) -> String,
) {

    private val normalisiert: Array<String> = Array(eintraege.size) { LebensmittelSuche.normalisiere(name(eintraege[it])) }

    /**
     * Treffer nach Güte: Name beginnt mit dem Suchwort (0), ein Wort im Namen beginnt damit (1), sonst enthalten (2);
     * danach nach Rang der Quelle, dann kürzere Namen zuerst — „Banane“ vor „Bananenkuchen mit Schokoguss“.
     * Jeder Treffer wird zu einem einzigen Long-Schlüssel (Güte, Rang, Länge, Position); das Sortieren von Zahlen
     * statt Objekten hält auch Anfragen mit tausenden Treffern („ha“) im Millisekundenbereich.
     */
    fun erstes(bedingung: (T) -> Boolean): T? = eintraege.firstOrNull(bedingung)

    fun suche(anfrage: String, max: Int = 50): List<T> {
        val woerter = LebensmittelSuche.normalisiere(anfrage).split(' ', ',').filter { it.isNotBlank() }
        if (woerter.isEmpty()) return emptyList()
        val erstes = woerter.first()
        var schluessel = LongArray(64)
        var anzahl = 0
        for (i in normalisiert.indices) {
            val n = normalisiert[i]
            if (!woerter.all { it in n }) continue
            if (anzahl == schluessel.size) schluessel = schluessel.copyOf(anzahl * 2)
            val gueteWert = when {
                n.startsWith(erstes) -> 0L
                wortBeginnt(n, erstes) -> 1L
                else -> 2L
            }
            val rangWert = rang(eintraege[i]).coerceIn(0, 255).toLong()
            val laenge = n.length.coerceAtMost(0xFFFF).toLong()
            schluessel[anzahl++] = (gueteWert shl 56) or (rangWert shl 48) or (laenge shl 32) or i.toLong()
        }
        schluessel.sort(0, anzahl)
        return List(minOf(max, anzahl)) { eintraege[(schluessel[it] and 0xFFFFFFFFL).toInt()] }
    }

    /** Beginnt irgendein Wort des Namens mit [teil]? (Trenner wie beim Aufteilen: Leerzeichen, Komma, Klammern, Bindestrich.) */
    private fun wortBeginnt(name: String, teil: String): Boolean {
        var i = name.indexOf(teil)
        while (i >= 0) {
            if (i == 0 || name[i - 1] == ' ' || name[i - 1] == ',' || name[i - 1] == '(' || name[i - 1] == ')' || name[i - 1] == '-') return true
            i = name.indexOf(teil, i + 1)
        }
        return false
    }
}

/** Ein Eintrag des mitgelieferten Katalogs (BLS) — Werte je 100 g. */
@kotlinx.serialization.Serializable
data class KatalogLebensmittel(
    val id: String,
    val name: String,
    val kcal: Double,
    val protein: Double,
    val fett: Double,
    val kh: Double,
    val ballast: Double? = null,
    val zucker: Double? = null,
    /** Übliche Portion („Stück“, „Scheibe“ …) mit Gramm, soweit hinterlegt. */
    val portionName: String? = null,
    val portionGramm: Double? = null,
    /** Getränke, Milch, Öle: wird standardmäßig in Milliliter gemessen. */
    val fluessig: Boolean = false,
    /** Aus welcher Datenbank der Eintrag stammt; ohne Angabe im JSON gilt der BLS. */
    val quelle: LebensmittelQuelle = LebensmittelQuelle.BLS,
) {
    fun alsLebensmittel() = Lebensmittel(
        name = name,
        je100g = Naehrwerte(kcal, protein, fett, kh),
        ballaststoffe100g = ballast,
        zucker100g = zucker,
        portionName = portionName,
        portionGramm = portionGramm,
        // Mit Portion (Glas, Tasse …) beginnt der Dialog bei der Portion, ohne bei Milliliter.
        standardEinheit = if (fluessig && portionName == null) Mengen.MILLILITER else null,
        quelle = quelle,
        katalogId = id,
    )
}
