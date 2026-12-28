package com.trainingsapp.app.domain.health

import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.model.BodyMetricQuelle
import com.trainingsapp.app.data.model.UserProfile
import java.time.LocalDate

/** Tageswerte aus Health Connect, bereits je Tag zusammengefasst. */
data class GesundheitsDaten(
    /** Schritte je abgeschlossenem Tag (heute fehlt bewusst: er ist noch nicht vorbei). */
    val schritteProTag: Map<LocalDate, Long> = emptyMap(),
    /** Schlafdauer in Stunden je Nacht (dem Tag des Aufwachens zugeordnet). */
    val schlafStundenProNacht: Map<LocalDate, Double> = emptyMap(),
    /** Gewichtsmessungen (kg) mit Tag; mehrere pro Tag möglich → nur die jeweils letzte zählt der Aufrufer. */
    val gewichte: Map<LocalDate, Double> = emptyMap(),
)

/** Was nach dem Abgleich ins Profil und in die Körperdaten soll. */
data class AbgleichErgebnis(
    val profil: UserProfile,
    val neuerGewichtsEintrag: BodyMetricEntry?,
    val profilGeaendert: Boolean,
)

object GesundheitsAbgleich {
    /** Nächte unter 3 h sind meist Nickerchen oder Messlücken und würden den Schnitt verfälschen. */
    const val MIN_NACHT_STUNDEN = 3.0

    /** Weniger als 3 Tage Schrittdaten sind kein belastbarer Schnitt. */
    const val MIN_TAGE = 3

    const val MAX_SCHRITTE_TAG = 100_000L

    fun durchschnittSchritte(daten: GesundheitsDaten): Int? {
        val werte = daten.schritteProTag.values.filter { it in 1..MAX_SCHRITTE_TAG }
        if (werte.size < MIN_TAGE) return null
        return werte.average().toInt()
    }

    /**
     * Stunden je Nacht aus (Nacht, App, Minuten). Uhr und Handy melden oft dieselbe Nacht, darum zählt je Nacht nur
     * die App mit der größten Summe.
     */
    fun schlafStunden(sitzungen: List<Triple<LocalDate, String, Long>>): Map<LocalDate, Double> =
        sitzungen.groupBy { it.first }.mapValues { (_, nacht) ->
            nacht.groupBy { it.second }.values.maxOf { app -> app.sumOf { it.third } } / 60.0
        }

    fun durchschnittSchlaf(daten: GesundheitsDaten): Double? {
        val werte = daten.schlafStundenProNacht.values.filter { it >= MIN_NACHT_STUNDEN && it <= 16.0 }
        if (werte.size < MIN_TAGE) return null
        return Math.round(werte.average() * 10) / 10.0
    }

    /**
     * Übernimmt Schnitte ins Profil und das neueste Gewicht als Körperdaten-Eintrag.
     * Ein Eintrag für denselben Tag (egal von wem) wird nie überschrieben.
     */
    fun uebernehmen(
        profil: UserProfile,
        daten: GesundheitsDaten,
        bestehendeEintraege: List<BodyMetricEntry>,
    ): AbgleichErgebnis {
        var neu = profil
        val schritte = durchschnittSchritte(daten)
        if (schritte != null) neu = neu.copy(schritteProTag = schritte)
        val schlaf = durchschnittSchlaf(daten)
        if (schlaf != null) neu = neu.copy(schlafstundenProNacht = schlaf)

        var eintrag: BodyMetricEntry? = null
        val (tag, kg) = daten.gewichte.entries
            .filter { it.value in 20.0..400.0 }
            .maxByOrNull { it.key }
            ?.let { it.key to it.value } ?: (null to null)
        if (tag != null && kg != null && bestehendeEintraege.none { it.datum == tag }) {
            eintrag = BodyMetricEntry(datum = tag, gewichtKg = kg, quelle = BodyMetricQuelle.HEALTH_CONNECT)
            // Profilgewicht nur nachziehen, wenn die Messung neuer ist als alles Bestehende mit Gewicht.
            val neuesterBestand = bestehendeEintraege.filter { it.gewichtKg != null }.maxOfOrNull { it.datum }
            if (neuesterBestand == null || tag.isAfter(neuesterBestand)) neu = neu.copy(gewichtKg = kg)
        }
        return AbgleichErgebnis(neu, eintrag, profilGeaendert = neu != profil)
    }
}
