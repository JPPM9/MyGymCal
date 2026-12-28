package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.Weekday
import com.trainingsapp.app.data.model.Wochenserie
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MotivationTest {

    // Donnerstag der Woche ab Mo 28.09.2026
    private val heute = LocalDate.of(2026, 10, 1)
    private val montag = LocalDate.of(2026, 9, 28)

    private fun einheit(id: Long, tag: LocalDate) = WorkoutSession(
        id = id,
        startZeit = tag.atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant(),
        istAbgeschlossen = true,
    )

    private fun saetze(session: Long, tag: LocalDate, arbeit: Int, aufwaerm: Int = 0) =
        List(arbeit) { satz(session, tag, SatzTyp.NORMAL) } + List(aufwaerm) { satz(session, tag, SatzTyp.AUFWAERMSATZ) }

    private fun satz(session: Long, tag: LocalDate, typ: SatzTyp) = SetEntry(
        sessionId = session,
        exerciseId = 1,
        exerciseName = "Bankdrücken",
        satzNummer = 1,
        gewichtKg = 50.0,
        wiederholungen = 10,
        timestamp = tag.atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant(),
        satzTyp = typ,
    )

    private fun rechne(
        sessions: List<WorkoutSession>,
        sets: List<SetEntry>,
        aktivitaeten: List<Aktivitaet> = emptyList(),
        tag: LocalDate = heute,
    ) = MotivationRechner.berechne(sessions, sets, aktivitaeten, emptyList(), null, tag)

    @Test
    fun `ohne Historie ist alles bei null und die Liga startet in Bronze mit sechs Plaetzen`() {
        val m = rechne(emptyList(), emptyList())
        assertEquals(0, m.fortschritt.xp)
        assertEquals(1, m.fortschritt.level)
        assertEquals(0, m.wochenXp)
        assertEquals(LigaStufe.BRONZE, m.liga.stufe)
        assertEquals(6, m.liga.plaetze.size)
        assertEquals(3, m.challenges.size)
        assertFalse(m.duell.hatVergleich)
        assertTrue(m.uebungsDuelle.isEmpty())
    }

    @Test
    fun `XP einer Einheit aus Pauschale, Arbeitssaetzen und Tagesziel, Aufwaermsaetze zaehlen nicht`() {
        val m = rechne(listOf(einheit(1, montag)), saetze(1, montag, arbeit = 3, aufwaerm = 1))
        // 50 + 3 · 2 + 10 (Tagesziel am Trainingstag)
        assertEquals(66, m.fortschritt.xp)
        assertEquals(66, m.wochenXp)
    }

    @Test
    fun `Aktivitaet gibt XP und erfuellt das Ruhetag-Ziel`() {
        val joggen = Aktivitaet(datum = montag, sportart = Sportart.JOGGEN, minuten = 40)
        val m = rechne(emptyList(), emptyList(), listOf(joggen))
        // 40 Min. = 20 XP, dazu 10 für das Ruhetag-Ziel
        assertEquals(30, m.fortschritt.xp)
    }

    @Test
    fun `erledigte Herausforderung bringt 30 XP`() {
        val di = montag.plusDays(1)
        val sessions = listOf(einheit(1, montag), einheit(2, di))
        val sets = saetze(1, montag, 2) + saetze(2, di, 2)
        val m = rechne(sessions, sets)
        // 2 · (50 + 4) + 2 · 10 Tagesziel + 30 für „2 Einheiten trainieren“
        assertEquals(158, m.fortschritt.xp)
        assertTrue(m.challenges.first { it.art == ChallengeArt.PLAN_EINHEITEN }.erledigt)
        assertEquals(1, m.challengesErledigt)
    }

    @Test
    fun `geloeschte Einheit nimmt ihre XP mit`() {
        val mit = rechne(listOf(einheit(1, montag), einheit(2, montag.plusDays(1))), saetze(1, montag, 2) + saetze(2, montag.plusDays(1), 2))
        val ohne = rechne(listOf(einheit(1, montag)), saetze(1, montag, 2))
        assertTrue(ohne.fortschritt.xp < mit.fortschritt.xp)
        assertEquals(64, ohne.fortschritt.xp) // 50 + 4 + 10
    }

    @Test
    fun `Duell vergleicht die Woche bis heute mit denselben Tagen vor 4 Wochen`() {
        val damals = montag.minusDays(28)
        val sessions = listOf(einheit(1, damals), einheit(2, montag))
        val sets = saetze(1, damals, 3) + saetze(2, montag, 5)
        val m = rechne(sessions, sets)
        assertEquals(66, m.duell.damalsXp) // 50 + 6 + 10
        assertEquals(70, m.duell.jetztXp) // 50 + 10 + 10
        assertEquals("Du liegst 6 % vor deinem Stand von vor 4 Wochen", m.duell.text)
        // Dieselbe Übung, gleiche Last: 1RM unverändert.
        assertEquals(0, m.uebungsDuelle.single().prozent)
    }

    @Test
    fun `Liga rechnet mit dem Schnitt der letzten Wochen, Gegner wachsen mit`() {
        fun profiXp(satzeJeEinheit: Int): Int {
            val tage = (1..4).map { montag.minusWeeks(it.toLong()) }
            val sessions = tage.mapIndexed { i, t -> einheit(i + 1L, t) }
            val sets = tage.flatMapIndexed { i, t -> saetze(i + 1L, t, satzeJeEinheit) }
            return rechne(sessions, sets).liga.plaetze.first { it.name == "Profi" }.xp
        }
        val kalt = rechne(emptyList(), emptyList()).liga.plaetze.first { it.name == "Profi" }.xp
        // 150 Sätze = 360 XP je Woche (über dem Kaltstart von 300), 2 Sätze = 64 XP (Untergrenze 100).
        assertTrue(profiXp(150) > kalt)
        assertTrue(profiXp(2) < kalt)
    }

    @Test
    fun `Serie zaehlt Wochen mit Einheiten, Aktivitaeten nicht`() {
        val m = rechne(
            listOf(einheit(1, montag), einheit(2, montag.minusWeeks(1))), emptyList(),
            listOf(Aktivitaet(datum = montag.minusWeeks(2), sportart = Sportart.JOGGEN, minuten = 30)),
        )
        assertEquals(Wochenserie(2, 2), m.serie)
    }

    @Test
    fun `XP bleiben beim Wochenwechsel gleich, wenn die Regel der Woche gespeichert ist`() {
        val profil = TrainingProfile(ziel = TrainingsZiel.FUSSBALL_ATHLETIK, einheitenProWoche = 1, fussballTage = setOf(Weekday.DIENSTAG))
        val dienstag = montag.plusDays(1)
        val sessions = listOf(einheit(1, montag))
        val sets = saetze(1, montag, arbeit = 3)
        // 10 Minuten reichen am Fußballtag, nach Standardregeln wären es 20.
        val aktiv = listOf(Aktivitaet(datum = dienstag, sportart = Sportart.FUSSBALL, minuten = 10))
        val regeln = mapOf(montag to Wochenregel.aus(emptyList(), profil))
        fun xp(tag: LocalDate, gespeichert: Map<LocalDate, Wochenregel>) =
            MotivationRechner.berechne(sessions, sets, aktiv, emptyList(), profil, tag, gespeichert).fortschritt.xp

        val sonntag = xp(montag.plusDays(6), emptyMap())

        assertEquals(sonntag, xp(montag.plusWeeks(1), regeln))
        assertTrue("ohne gespeicherte Regel gingen Punkte verloren", xp(montag.plusWeeks(1), emptyMap()) < sonntag)
        // Ein späterer Planwechsel ändert die abgeschlossene Woche nicht.
        val spaeter = MotivationRechner.berechne(sessions, sets, aktiv, emptyList(), null, montag.plusWeeks(1), regeln)
        assertEquals(sonntag, spaeter.fortschritt.xp)
    }

    @Test
    fun `eine Woche ohne eigenen Stand uebernimmt den letzten davor`() {
        val alt = Wochenregel(wochenziel = 1)
        val neu = Wochenregel(wochenziel = 4)
        val regeln = mapOf(montag to alt, montag.plusWeeks(2) to neu)

        assertEquals(Wochenregel(), regeln.gueltigIn(montag.minusWeeks(1)))
        assertEquals(alt, regeln.gueltigIn(montag.plusWeeks(1)))
        assertEquals(neu, regeln.gueltigIn(montag.plusWeeks(3)))
    }

    @Test
    fun `abgeschlossene Vorwochen bleiben bei Plan- und Profilwechsel stabil`() {
        val vorwoche = montag.minusWeeks(1)
        val sessions = listOf(einheit(1, vorwoche), einheit(2, vorwoche.plusDays(2)))
        val sets = saetze(1, vorwoche, 3) + saetze(2, vorwoche.plusDays(2), 3)

        val vorher = MotivationRechner.berechne(sessions, sets, emptyList(), emptyList(), null, heute)
        val plan = TrainingPlan(
            id = 1,
            name = "Neuer 5er Split",
            wochentage = setOf(Weekday.MONTAG, Weekday.DIENSTAG, Weekday.MITTWOCH, Weekday.DONNERSTAG, Weekday.FREITAG),
        )
        val profil = TrainingProfile(
            ziel = TrainingsZiel.FUSSBALL_ATHLETIK,
            einheitenProWoche = 5,
            fussballTage = setOf(Weekday.SAMSTAG),
        )
        val nachher = MotivationRechner.berechne(sessions, sets, emptyList(), listOf(plan), profil, heute)

        assertEquals(vorher.fortschritt.xp, nachher.fortschritt.xp)
        assertEquals(vorher.fortschritt.level, nachher.fortschritt.level)
    }

    @Test
    fun `Abschluss enthaelt Einheit, Tagesziel und Challenge-XP und erkennt Level-Up`() {
        val di = montag.plusDays(1)
        val erste = einheit(1, montag)
        val ersteSaetze = saetze(1, montag, arbeit = 3)
        // Erste Einheit: 50 + 6 + 10 = 66 XP (Level 1).
        // Zweite Einheit am Dienstag (offen übergeben): 50 + 6 + 10 (Tagesziel) + 30 (Challenge „2 Einheiten“) = 96 XP → gesamt 162 XP (Level 2).
        val zweiteOffen = WorkoutSession(
            id = 2,
            startZeit = di.atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant(),
            istAbgeschlossen = false,
        )
        val zweiteSaetze = saetze(2, di, arbeit = 3)

        val stand = MotivationRechner.abschluss(
            abgeschlosseneSessions = listOf(erste),
            abgeschlosseneSets = ersteSaetze,
            aktuelleSession = zweiteOffen,
            aktuelleSets = zweiteSaetze,
            aktivitaeten = emptyList(),
            plaene = emptyList(),
            profil = null,
            heute = heute,
        )

        assertEquals(96, stand.xpGewonnen)
        assertEquals(1, stand.vorher.level)
        assertEquals(2, stand.nachher.level)
        assertTrue(stand.istLevelUp)
    }

    @Test
    fun `Abschluss zaehlt Tagesziel am selben Tag nicht doppelt`() {
        val erste = einheit(1, montag)
        val ersteSaetze = saetze(1, montag, arbeit = 2)
        val zweiteAmSelbenTag = einheit(2, montag)
        val zweiteSaetze = saetze(2, montag, arbeit = 2)

        val stand = MotivationRechner.abschluss(
            // Auch wenn aktuelleSession bereits in abgeschlosseneSessions liegt, wird sie vorab herausgefiltert.
            abgeschlosseneSessions = listOf(erste, zweiteAmSelbenTag),
            abgeschlosseneSets = ersteSaetze + zweiteSaetze,
            aktuelleSession = zweiteAmSelbenTag,
            aktuelleSets = zweiteSaetze,
            aktivitaeten = emptyList(),
            plaene = emptyList(),
            profil = null,
            heute = heute,
        )

        // Zweite Einheit am Montag: 50 + 4 + 30 (Challenge „2 Einheiten“), aber 0 fürs Tagesziel (schon durch Einheit 1 erfüllt).
        assertEquals(84, stand.xpGewonnen)
    }
}
