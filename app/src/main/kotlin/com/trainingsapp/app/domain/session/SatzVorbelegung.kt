package com.trainingsapp.app.domain.session

import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.domain.progression.NaechsterSchritt

/** Werte, mit denen der Hauptknopf „Satz loggen“ startet. */
data class SatzVorgabe(val gewichtKg: Double, val wiederholungen: Int, val dauerSekunden: Int)

/**
 * Vorbelegung des nächsten Satzes. Hat die Übung heute schon einen Arbeitssatz, wird er wiederholt (ein Tipp für
 * den gleichen Satz). Sonst: Steigerungsvorschlag, erster Arbeitssatz vom letzten Mal, letzter bekannter Satz,
 * zuletzt [standardWdh] ohne Gewicht. Aufwärm- und Drop-Sätze zählen nicht als Bezug, damit der erste Arbeitssatz
 * den Vorschlag bekommt.
 */
fun satzVorbelegung(
    heute: List<SetEntry>,
    vorschlag: NaechsterSchritt?,
    letztesMal: SetEntry?,
    standardWdh: Int = 10,
    standardDauerSekunden: Int = 30,
): SatzVorgabe {
    val bezug = heute.lastOrNull { it.satzTyp.zaehltFuerPr }
    return when {
        bezug != null -> bezug.vorgabe(standardWdh, standardDauerSekunden)
        vorschlag != null -> SatzVorgabe(vorschlag.gewichtKg, vorschlag.wiederholungen, standardDauerSekunden)
        letztesMal != null -> letztesMal.vorgabe(standardWdh, standardDauerSekunden)
        else -> SatzVorgabe(0.0, standardWdh, standardDauerSekunden)
    }.let {
        it.copy(
            gewichtKg = it.gewichtKg.coerceIn(0.0, SatzEingabeRegeln.MAX_GEWICHT_KG),
            wiederholungen = it.wiederholungen.coerceIn(SatzEingabeRegeln.MIN_WDH, SatzEingabeRegeln.MAX_WDH),
            dauerSekunden = it.dauerSekunden.coerceIn(SatzEingabeRegeln.MIN_DAUER_SEK, SatzEingabeRegeln.MAX_DAUER_SEK),
        )
    }
}

private fun SetEntry.vorgabe(standardWdh: Int, standardDauer: Int) =
    SatzVorgabe(gewichtKg, wiederholungen.takeIf { it > 0 } ?: standardWdh, dauerSekunden ?: standardDauer)
