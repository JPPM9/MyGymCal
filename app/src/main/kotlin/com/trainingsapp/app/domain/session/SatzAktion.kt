package com.trainingsapp.app.domain.session

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.SetEntry

/** Was zuletzt mit einem Satz passiert ist — Grundlage der „Rückgängig“-Leiste. */
data class SatzAktion(
    /** Fortlaufend, damit zwei gleiche Aktionen nacheinander je eine eigene Leiste auslösen. */
    val nummer: Long,
    val art: Art,
    /** Der gelöschte Satz (mit seiner alten ID) bzw. der neu angelegte Duplikat-Satz. */
    val satz: SetEntry,
) {
    enum class Art { GELOESCHT, DUPLIZIERT }

    val text: String
        get() = when (art) {
            Art.GELOESCHT -> tr("Satz ${satz.satzNummer} gelöscht", "Set ${satz.satzNummer} deleted")
            Art.DUPLIZIERT -> tr("Satz ${satz.satzNummer} dupliziert", "Set ${satz.satzNummer} duplicated")
        }
}

object SatzNummern {

    /**
     * Nummer für einen neuen Satz einer Übung: größte vorhandene + 1. Die Anzahl wäre falsch, sobald
     * ein mittlerer Satz gelöscht wurde — dann gäbe es doppelte Nummern.
     */
    fun naechste(vorhandeneSaetze: List<SetEntry>): Int = (vorhandeneSaetze.maxOfOrNull { it.satzNummer } ?: 0) + 1
}
