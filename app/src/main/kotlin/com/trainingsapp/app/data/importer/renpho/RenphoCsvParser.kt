package com.trainingsapp.app.data.importer.renpho

import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.model.BodyMetricQuelle
import java.time.LocalDate
import java.time.LocalTime

/** Ergebnis eines Renpho-CSV-Imports, bereit für die Bestätigungs-Zusammenfassung in der UI. */
data class RenphoParseResult(
    val eintraege: List<BodyMetricEntry>,
    val uebersprungen: Int,
    val fehlerZeilen: List<String>,
)

/**
 * Reines Kotlin, kein Android-Bezug. Toleriert unvollständige/kaputte Zeilen (Renpho markiert
 * fehlende Werte mit "--") und wirft nie eine Exception — fehlerhafte Zeilen werden übersprungen
 * und gezählt.
 */
object RenphoCsvParser {

    fun parse(csvText: String): RenphoParseResult {
        // Renpho-Exporte beginnen mit einem UTF-8-BOM (U+FEFF), das String.trim() nicht entfernt
        // (kein Whitespace-Zeichen) — ohne Entfernen würde die erste Spalte ("Datum") nie gefunden.
        val bereinigterText = if (csvText.isNotEmpty() && csvText[0] == '\uFEFF') csvText.substring(1) else csvText
        val zeilen = bereinigterText.lineSequence().map { it.trim('\r', '\n') }.filter { it.isNotBlank() }.toList()
        if (zeilen.isEmpty()) {
            return RenphoParseResult(emptyList(), 0, listOf(tr("Datei ist leer.", "The file is empty.")))
        }

        val header = zeilen.first().split(",").map { it.trim() }
        val datumIndex = RenphoColumnMapping.findeIndex(header, RenphoColumnMapping.DATUM_HEADER)
        val zeitIndex = RenphoColumnMapping.findeIndex(header, RenphoColumnMapping.ZEIT_HEADER)
        val gewichtIndex = RenphoColumnMapping.findeIndex(header, RenphoColumnMapping.GEWICHT_HEADER)
        val koerperfettIndex = RenphoColumnMapping.findeIndex(header, RenphoColumnMapping.KOERPERFETT_HEADER)
        val muskelmasseIndex = RenphoColumnMapping.findeIndex(header, RenphoColumnMapping.MUSKELMASSE_HEADER)

        if (datumIndex == null || gewichtIndex == null) {
            return RenphoParseResult(
                eintraege = emptyList(),
                uebersprungen = zeilen.size - 1,
                fehlerZeilen = listOf(tr("Erwartete Spalten (Datum/Gewicht) nicht gefunden — ist das eine Renpho-Exportdatei?", "Expected columns (date/weight) not found. Is this a Renpho export file?")),
            )
        }

        val fehler = mutableListOf<String>()
        // Renpho exportiert bei mehreren Wiegungen am selben Tag mehrere Zeilen mit gleichem
        // Datum. Wir behalten pro Tag nur die zeitlich späteste Messung.
        val proTag = linkedMapOf<LocalDate, Pair<LocalTime, BodyMetricEntry>>()

        zeilen.drop(1).forEachIndexed { offset, zeile ->
            val zeilenNummer = offset + 2
            val spalten = zeile.split(",")

            val datumRoh = spalten.getOrNull(datumIndex)?.trim()
            val datum = datumRoh?.let { runCatching { LocalDate.parse(it, RenphoColumnMapping.DATUM_FORMAT) }.getOrNull() }
            if (datum == null) {
                fehler.add(tr("Zeile $zeilenNummer: ungültiges Datum \"$datumRoh\", übersprungen", "Row $zeilenNummer: invalid date \"$datumRoh\", skipped"))
                return@forEachIndexed
            }

            val gewicht = spalten.getOrNull(gewichtIndex).renphoDoubleOrNull()
            if (gewicht == null) {
                fehler.add(tr("Zeile $zeilenNummer ($datumRoh): kein Gewicht vorhanden, übersprungen", "Row $zeilenNummer ($datumRoh): no weight, skipped"))
                return@forEachIndexed
            }

            val zeitRoh = zeitIndex?.let { spalten.getOrNull(it)?.trim() }
            val zeit = zeitRoh?.let { runCatching { LocalTime.parse(it, RenphoColumnMapping.ZEIT_FORMAT) }.getOrNull() }
                ?: LocalTime.MIDNIGHT

            val eintrag = BodyMetricEntry(
                datum = datum,
                gewichtKg = gewicht,
                koerperfettProzent = koerperfettIndex?.let { spalten.getOrNull(it).renphoDoubleOrNull() },
                muskelmasseKg = muskelmasseIndex?.let { spalten.getOrNull(it).renphoDoubleOrNull() },
                quelle = BodyMetricQuelle.RENPHO,
            )

            val bestehender = proTag[datum]
            if (bestehender == null || zeit >= bestehender.first) {
                proTag[datum] = zeit to eintrag
            }
        }

        return RenphoParseResult(
            eintraege = proTag.values.map { it.second },
            uebersprungen = fehler.size,
            fehlerZeilen = fehler.take(20),
        )
    }

    // Fehlende Werte ("--") sind keine Zahl; 0 und Negatives sind keine Messung.
    private fun String?.renphoDoubleOrNull(): Double? = this?.parseGermanDouble()?.takeIf { it > 0.0 }
}
