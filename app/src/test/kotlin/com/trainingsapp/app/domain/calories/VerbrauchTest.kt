package com.trainingsapp.app.domain.calories

import com.trainingsapp.app.data.model.ActivityEntry
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class VerbrauchTest {

    private val zone = ZoneOffset.UTC
    private val heute = LocalDate.of(2026, 11, 25)

    // Mifflin: 10·80 + 6,25·180 − 5·30 + 5 = 1780, mal Büro-Faktor 1,25 = 2225 kcal Alltag.
    private val profil = UserProfile(alterJahre = 30, koerpergroesseCm = 180.0, gewichtKg = 80.0)
    private val alltag = 2225

    private fun einheit(tag: LocalDate, minuten: Int?, fertig: Boolean = true) = WorkoutSession(
        startZeit = tag.atTime(12, 0).toInstant(zone),
        dauerSekunden = minuten?.let { it * 60 },
        istAbgeschlossen = fertig,
    )

    private fun aktivitaet(tag: LocalDate, sportart: Sportart = Sportart.JOGGEN, minuten: Int = 30, kcal: Int? = null) =
        Aktivitaet(datum = tag, sportart = sportart, minuten = minuten, kcal = kcal)

    private fun verbrauch(tag: LocalDate, sessions: List<WorkoutSession> = emptyList(), aktivitaeten: List<Aktivitaet> = emptyList(), p: UserProfile? = profil) =
        Verbrauch.tagesverbrauch(tag, p, sessions, aktivitaeten, zone)

    @Test
    fun `Aktivitaet ist MET mal Intensitaet ohne Ruheanteil mal Gewicht mal Stunden`() {
        assertEquals(320, Verbrauch.kcalSchaetzung(Sportart.JOGGEN, Intensitaet.MODERAT, 30, 80.0)) // (9 · 1 − 1) · 80 · 0,5
        assertEquals(410, Verbrauch.kcalSchaetzung(Sportart.JOGGEN, Intensitaet.INTENSIV, 30, 80.0)) // · 1,25
        assertEquals(248, Verbrauch.kcalSchaetzung(Sportart.JOGGEN, Intensitaet.LOCKER, 30, 80.0)) // · 0,8
    }

    @Test
    fun `Kalorienrechner zaehlt Sport ebenso ohne Ruheanteil`() {
        val gym = ActivityEntry(sportart = Sportart.GYM, stundenProWoche = 7.0, intensitaet = Intensitaet.MODERAT)
        assertEquals(320, CalorieCalculator.calculate(profil, listOf(gym))!!.tdee.sportUmsatz) // (5 − 1) · 80 · 1 h am Tag
    }

    @Test
    fun `eigene kcal-Angabe hat Vorrang, ohne Gewicht bleibt nur sie`() {
        assertEquals(500, Verbrauch.kcalAktivitaet(aktivitaet(heute, kcal = 500), 80.0))
        assertEquals(500, Verbrauch.kcalAktivitaet(aktivitaet(heute, kcal = 500), null))
        assertEquals(320, Verbrauch.kcalAktivitaet(aktivitaet(heute), 80.0))
        assertNull(Verbrauch.kcalAktivitaet(aktivitaet(heute), null))
    }

    @Test
    fun `Krafttraining rechnet MET 5 ohne Ruheanteil ueber die Dauer, nur abgeschlossen und mit Dauer`() {
        assertEquals(320, Verbrauch.kcalKrafttraining(einheit(heute, 60), 80.0)) // (5 − 1) · 80 · 1 h
        assertNull(Verbrauch.kcalKrafttraining(einheit(heute, 60, fertig = false), 80.0))
        assertNull(Verbrauch.kcalKrafttraining(einheit(heute, null), 80.0))
    }

    @Test
    fun `Tag ohne Training verbraucht nur Alltag plus Schritte`() {
        assertEquals(alltag, verbrauch(heute))
        // 8000 Schritte: 3000 über dem Sockel · 0,035 · 80/70 = 120 kcal Zuschlag
        assertEquals(alltag + 120, verbrauch(heute, p = profil.copy(schritteProTag = 8000)))
    }

    @Test
    fun `Krafttraining und Aktivitaeten des Tages kommen dazu, andere Tage nicht`() {
        val sessions = listOf(einheit(heute, 60), einheit(heute.minusDays(1), 90))
        val aktivitaeten = listOf(aktivitaet(heute), aktivitaet(heute, kcal = 200), aktivitaet(heute.minusDays(2)))

        assertEquals(alltag + 320 + 320 + 200, verbrauch(heute, sessions, aktivitaeten))
        assertEquals(alltag + 480, verbrauch(heute.minusDays(1), sessions, aktivitaeten))
    }

    @Test
    fun `Wochenaktivitaeten aus dem Rechner zaehlen nicht mit`() {
        // Die Wochenstunden fließen nur über CalorieCalculator.calculate(profil, aktivitaeten) ein — der Tagesverbrauch
        // ruft ohne sie auf, ein Tag ohne Eintrag bleibt also beim reinen Alltag.
        assertEquals(alltag, verbrauch(heute, aktivitaeten = listOf(aktivitaet(heute.minusDays(1)))))
    }

    @Test
    fun `ohne Profil oder Gewicht gibt es keinen Verbrauch`() {
        assertNull(verbrauch(heute, p = null))
        assertNull(verbrauch(heute, p = UserProfile(alterJahre = 30, koerpergroesseCm = 180.0)))
        assertNull(verbrauch(heute, p = UserProfile(gewichtKg = 80.0)))
    }

    @Test
    fun `Trainingstag ist abgeschlossene Einheit oder Aktivitaet, heute zusaetzlich der Plan`() {
        val gestern = heute.minusDays(1)
        val sessions = listOf(einheit(gestern, 45), einheit(heute.minusDays(3), 45, fertig = false))
        val aktivitaeten = listOf(aktivitaet(heute.minusDays(2)))

        fun tag(d: LocalDate, plan: Boolean? = null) = Verbrauch.istTrainingstag(d, heute, sessions, aktivitaeten, plan, zone)

        assertEquals(true, tag(gestern))
        assertEquals(true, tag(heute.minusDays(2)))
        assertEquals(false, tag(heute.minusDays(3))) // nicht abgeschlossen
        assertEquals(false, tag(heute.minusDays(4)))
        assertNull(tag(heute))
        assertEquals(true, tag(heute, plan = true))
        assertEquals(false, tag(heute, plan = false))
        assertEquals(true, Verbrauch.istTrainingstag(heute, heute, sessions, listOf(aktivitaet(heute)), false, zone))
    }

    @Test
    fun `Vergleich mittelt Trainingstage und freie Tage getrennt und beginnt am ersten Datentag`() {
        val aktivitaeten = listOf(aktivitaet(heute.minusDays(1)), aktivitaet(heute.minusDays(2), kcal = 600))
        val ersterTag = heute.minusDays(4) // Tage -4, -3 sind frei, -2 und -1 Trainingstage; ältere zählen nicht

        val v = Verbrauch.vergleich(heute, ersterTag, profil, emptyList(), aktivitaeten, zone)

        assertEquals(2, v.trainingstage)
        assertEquals(alltag + (320 + 600) / 2, v.trainingstagKcal)
        assertEquals(2, v.freieTage)
        assertEquals(alltag, v.freierTagKcal)
    }

    @Test
    fun `Vergleich ohne Daten oder Profil zeigt nichts`() {
        val ohneDaten = Verbrauch.vergleich(heute, null, profil, emptyList(), emptyList(), zone)
        assertEquals(VerbrauchsVergleich(0, null, 0, null), ohneDaten)
        val ohneProfil = Verbrauch.vergleich(heute, heute.minusDays(5), null, emptyList(), emptyList(), zone)
        assertEquals(VerbrauchsVergleich(0, null, 0, null), ohneProfil)
    }

    @Test
    fun `Summe zaehlt nur den Zeitraum und nimmt eigene kcal vor der Schaetzung`() {
        val aktivitaeten = listOf(
            aktivitaet(heute, minuten = 30), // 320
            aktivitaet(heute.minusDays(2), Sportart.FUSSBALL, 90, kcal = 700),
            aktivitaet(heute.minusDays(9)),
        )

        val summe = Verbrauch.summe(aktivitaeten, heute.minusDays(6), heute, 80.0)

        assertEquals(AktivitaetsSumme(anzahl = 2, minuten = 120, kcal = 1020), summe)
        assertEquals(AktivitaetsSumme(0, 0, 0), Verbrauch.summe(emptyList(), heute.minusDays(6), heute, 80.0))
    }

    @Test
    fun `Tageswerte laufen vom aeltesten zum neuesten Tag`() {
        val werte = Verbrauch.tageswerte(heute, 3, profil, emptyList(), listOf(aktivitaet(heute, kcal = 100)), zone)

        assertEquals(listOf(heute.minusDays(2), heute.minusDays(1), heute), werte.map { it.wochenStart })
        assertEquals(listOf(alltag.toDouble(), alltag.toDouble(), alltag + 100.0), werte.map { it.wert })
    }
}
