package com.trainingsapp.app.data.importer.renpho

import java.time.format.DateTimeFormatter

/**
 * Isolierte Spalten-Zuordnung für den Renpho-CSV-Export. Spaltennamen sind exakt aus einer
 * echten Renpho-Health-Exportdatei übernommen (deutsche App-Sprache); zusätzliche Kandidaten
 * decken kleinere Schreibweise-Abweichungen zwischen Renpho-Versionen ab.
 */
object RenphoColumnMapping {
    val DATUM_HEADER = listOf("Datum", "Date")
    val ZEIT_HEADER = listOf("Zeitraum", "Zeit", "Time")
    val GEWICHT_HEADER = listOf("Gewicht(kg)", "Gewicht (kg)", "Weight(kg)", "Weight (kg)")
    val KOERPERFETT_HEADER = listOf("Körperfett(%)", "Körperfett (%)", "Body Fat(%)", "Body Fat (%)")
    val MUSKELMASSE_HEADER = listOf("Muskelmasse(kg)", "Muskelmasse (kg)", "Muscle Mass(kg)", "Muscle Mass (kg)")

    val DATUM_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")
    val ZEIT_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    fun findeIndex(header: List<String>, kandidaten: List<String>): Int? {
        val normalisiert = header.map { it.trim().lowercase() }
        for (kandidat in kandidaten) {
            val index = normalisiert.indexOf(kandidat.trim().lowercase())
            if (index != -1) return index
        }
        return null
    }
}
