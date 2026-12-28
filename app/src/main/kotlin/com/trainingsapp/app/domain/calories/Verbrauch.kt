package com.trainingsapp.app.domain.calories

import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.domain.statistics.WochenWert
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/** Eingetragene Aktivitäten eines Zeitraums: Anzahl, Minuten und kcal (eigene Angabe oder Schätzung). */
data class AktivitaetsSumme(val anzahl: Int, val minuten: Int, val kcal: Int)

/** Vergleich des Tagesverbrauchs an Trainings- und freien Tagen (Ø nur über Tage mit berechenbarem Wert). */
data class VerbrauchsVergleich(
    val trainingstage: Int,
    val trainingstagKcal: Int?,
    val freieTage: Int,
    val freierTagKcal: Int?,
)

/**
 * Tagesverbrauch aus dem Profil und dem, was an dem Tag wirklich passiert ist. Eingetragene Aktivitäten **ersetzen**
 * die Wochenschätzung des Kalorienrechners (kein Doppelzählen).
 *
 * shortcut: MET-Schätzung statt Pulsmessung (grob ±20 %), Gewicht = aktuelles Profilgewicht auch für alte Tage;
 * Health-Connect-Workouts werden nicht importiert. Upgrade, wenn es Sensordaten geben soll.
 */
object Verbrauch {

    /** Tage, über die der Trainingstag-/Freier-Tag-Vergleich gebildet wird. */
    const val VERGLEICH_TAGE = 28

    /** (MET × Intensitätsfaktor − 1) × kg × Stunden, also nur der Mehrverbrauch gegenüber Ruhe. */
    fun kcalSchaetzung(sportart: Sportart, intensitaet: Intensitaet, minuten: Int, gewichtKg: Double): Int =
        (sportart.kcalJeKgUndStunde(intensitaet) * gewichtKg * minuten / 60.0).roundToInt()

    /** Die eigene kcal-Angabe hat Vorrang vor der Schätzung; null, wenn weder Angabe noch Gewicht vorliegen. */
    fun kcalAktivitaet(aktivitaet: Aktivitaet, gewichtKg: Double?): Int? =
        aktivitaet.kcal ?: gewichtKg?.let { kcalSchaetzung(aktivitaet.sportart, aktivitaet.intensitaet, aktivitaet.minuten, it) }

    /** Mehrverbrauch durch Krafttraining (MET 5,0 − 1) aus der Dauer; null für unabgeschlossene Einheiten oder ohne Dauer. */
    fun kcalKrafttraining(session: WorkoutSession, gewichtKg: Double): Int? {
        val sekunden = session.dauerSekunden?.takeIf { session.istAbgeschlossen && it > 0 } ?: return null
        return (Sportart.GYM.kcalJeKgUndStunde() * gewichtKg * sekunden / 3600.0).roundToInt()
    }

    /**
     * Grundumsatz + Alltag + Schritte + Krafttraining des Tages + eingetragene Aktivitäten des Tages. Der Alltagsumsatz
     * enthält den Grundumsatz bereits (BMR × Berufsfaktor), er wird deshalb nicht zusätzlich addiert.
     * null ohne Profil oder ohne Alter, Größe und Gewicht.
     */
    fun tagesverbrauch(
        datum: LocalDate,
        profil: UserProfile?,
        sessions: List<WorkoutSession>,
        aktivitaeten: List<Aktivitaet>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Int? {
        val gewicht = profil?.gewichtKg ?: return null
        // Die Wochenaktivitäten bleiben bewusst draußen: Eingetragenes ersetzt die Schätzung.
        val tdee = CalorieCalculator.calculate(profil, emptyList())?.tdee ?: return null
        val kraft = sessions.filter { it.tag(zone) == datum }.sumOf { kcalKrafttraining(it, gewicht) ?: 0 }
        val aktiv = aktivitaeten.filter { it.datum == datum }.sumOf { kcalAktivitaet(it, gewicht) ?: 0 }
        return tdee.alltagsUmsatz + tdee.schritteZuschlag + kraft + aktiv
    }

    /** Summe der Aktivitäten von [von] bis [bis] (beide einschließlich). */
    fun summe(aktivitaeten: List<Aktivitaet>, von: LocalDate, bis: LocalDate, gewichtKg: Double?): AktivitaetsSumme {
        val imZeitraum = aktivitaeten.filter { it.datum in von..bis }
        return AktivitaetsSumme(
            anzahl = imZeitraum.size,
            minuten = imZeitraum.sumOf { it.minuten },
            kcal = imZeitraum.sumOf { kcalAktivitaet(it, gewichtKg) ?: 0 },
        )
    }

    /** Der Tagesverbrauch der letzten [tage] Tage bis [heute], der älteste zuerst; 0, wo er sich nicht berechnen lässt. */
    fun tageswerte(
        heute: LocalDate,
        tage: Int,
        profil: UserProfile?,
        sessions: List<WorkoutSession>,
        aktivitaeten: List<Aktivitaet>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<WochenWert> = (tage - 1 downTo 0).map { zurueck ->
        val tag = heute.minusDays(zurueck.toLong())
        WochenWert(tag, (tagesverbrauch(tag, profil, sessions, aktivitaeten, zone) ?: 0).toDouble())
    }

    /**
     * Trainingstag = abgeschlossene Einheit oder eingetragene Aktivität an dem Tag. Für heute zählt zusätzlich der
     * Plan ([heuteGeplant], siehe [Trainingstage.heuteIstTrainingstag]); null, wenn er sich noch nicht sagen lässt.
     */
    fun istTrainingstag(
        datum: LocalDate,
        heute: LocalDate,
        sessions: List<WorkoutSession>,
        aktivitaeten: List<Aktivitaet>,
        heuteGeplant: Boolean? = null,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Boolean? {
        val hatGemacht = sessions.any { it.istAbgeschlossen && it.tag(zone) == datum } || aktivitaeten.any { it.datum == datum }
        return when {
            hatGemacht -> true
            datum == heute -> heuteGeplant
            else -> false
        }
    }

    /**
     * Ø Verbrauch an Trainings- und an freien Tagen der letzten [VERGLEICH_TAGE] Tage vor heute. Tage vor [ab] (dem
     * ersten Tag mit Daten) zählen nicht — sonst wären sie lauter „freie Tage“ der Zeit vor der Nutzung.
     */
    fun vergleich(
        heute: LocalDate,
        ab: LocalDate?,
        profil: UserProfile?,
        sessions: List<WorkoutSession>,
        aktivitaeten: List<Aktivitaet>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): VerbrauchsVergleich {
        val tage = (1..VERGLEICH_TAGE).map { heute.minusDays(it.toLong()) }.filter { ab != null && it >= ab }
        val training = mutableListOf<Int>()
        val frei = mutableListOf<Int>()
        for (tag in tage) {
            val kcal = tagesverbrauch(tag, profil, sessions, aktivitaeten, zone) ?: continue
            if (istTrainingstag(tag, heute, sessions, aktivitaeten, zone = zone) == true) training += kcal else frei += kcal
        }
        return VerbrauchsVergleich(training.size, training.averageOrNull(), frei.size, frei.averageOrNull())
    }

    private fun List<Int>.averageOrNull(): Int? = takeIf { it.isNotEmpty() }?.average()?.roundToInt()

    private fun WorkoutSession.tag(zone: ZoneId): LocalDate = startZeit.atZone(zone).toLocalDate()
}
