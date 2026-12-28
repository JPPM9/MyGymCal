package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class RivalenTest {

    private val montag = LocalDate.of(2026, 9, 21)
    private val sonntag = montag.plusDays(6)
    private val danach = LocalDate.of(2026, 10, 5)

    @Test
    fun `Rivalen sind deterministisch, skalieren mit Basis und starten ohne Historie mit sechs Plaetzen`() {
        val a = Rivalen.liga(300, montag, 400.0, danach)
        val b = Rivalen.liga(300, montag, 400.0, danach)
        assertEquals(a, b)

        val kaltstart = Rivalen.liga(0, montag, Rivalen.basis(null), danach)
        assertEquals(6, kaltstart.plaetze.size)
        assertEquals(5, kaltstart.plaetze.count { it.simuliert })
        assertTrue(kaltstart.plaetze.filter { it.simuliert }.all { it.xp > 0 })
        assertEquals(6, kaltstart.platz)
        assertEquals(LigaStufe.BRONZE, kaltstart.stufe)

        assertEquals(Rivalen.KALTSTART_XP_PRO_WOCHE, Rivalen.basis(null), 0.0)
        assertEquals(Rivalen.MIN_XP_PRO_WOCHE, Rivalen.basis(0.0), 0.0)

        val profi = Rivalen.ALLE.first { it.name == "Profi" }
        val klein = Rivalen.wochenXp(profi, montag, 200.0, danach)
        val gross = Rivalen.wochenXp(profi, montag, 400.0, danach)
        assertEquals(2.0, gross.toDouble() / klein, 0.02)
    }

    @Test
    fun `Streuung bleibt in 8 Prozent, laufende Woche anteilig und Neuling waechst schneller`() {
        for (n in 0L..120L) for (rivale in Rivalen.ALLE) {
            val s = Rivalen.streuung(montag.plusWeeks(n), rivale)
            assertTrue("Streuung $s", s in 0.92..1.08)
        }
        val rivale = Rivalen.ALLE.first { it.name == "Rivale" }
        val ganz = Rivalen.wochenXp(rivale, montag, 700.0, danach)
        val mittwoch = Rivalen.wochenXp(rivale, montag, 700.0, montag.plusDays(2))
        val ende = Rivalen.wochenXp(rivale, montag, 700.0, sonntag)
        assertEquals(ganz, ende)
        assertEquals(ganz * 3.0 / 7.0, mittwoch.toDouble(), 1.0)

        val neuling = Rivalen.ALLE.first { it.name == "Neuling" }
        val profi = Rivalen.ALLE.first { it.name == "Profi" }
        assertTrue(neuling.xpTrend(16) > profi.xpTrend(16))
    }

    @Test
    fun `Wochenindex laeuft ueber KW 52 und KW 53 am Jahreswechsel ohne Sprung weiter`() {
        // 2026 hat 53 ISO-Kalenderwochen: 21.12. (KW 52) -> 28.12. (KW 53) -> 04.01.2027 (KW 1)
        val kw52 = LocalDate.of(2026, 12, 21)
        val kw53 = LocalDate.of(2026, 12, 28)
        val kw01 = LocalDate.of(2027, 1, 4)

        assertEquals(Rivalen.wochenIndex(kw52) + 1L, Rivalen.wochenIndex(kw53))
        assertEquals(Rivalen.wochenIndex(kw53) + 1L, Rivalen.wochenIndex(kw01))
        assertEquals(Rivalen.wochenIndex(kw53), Rivalen.wochenIndex(LocalDate.of(2026, 12, 31)))
        assertEquals(Rivalen.wochenIndex(kw53), Rivalen.wochenIndex(LocalDate.of(2027, 1, 1)))

        val liga53 = Rivalen.liga(250, kw53, 300.0, kw01.plusWeeks(1))
        val liga01 = Rivalen.liga(250, kw01, 300.0, kw01.plusWeeks(1))
        assertNotEquals(liga53.plaetze, liga01.plaetze)
    }

    @Test
    fun `Aufstieg und Abstieg ueber mehrere Wochen von Bronze bis Diamant und zurueck`() {
        val start = LocalDate.of(2026, 8, 3)
        // Vier dominante Wochen in Folge (Platz 1): Bronze -> Silber -> Gold -> Platin -> Diamant
        val aufstiegWochen = (0L..3L).associate { i ->
            start.plusWeeks(i) to (600 + i.toInt() * 300)
        }
        val diamantWoche = start.plusWeeks(4)
        val inDiamant = Rivalen.ligaAusHistorie(
            xpJeWoche = aufstiegWochen + (diamantWoche to 2000),
            ersteWoche = start,
            dieseWoche = diamantWoche,
            heute = diamantWoche.plusDays(6),
            hatHistorie = true,
        )
        assertEquals(LigaStufe.DIAMANT, inDiamant.stufe)
        assertEquals(LigaBewegung.AUFSTIEG, inDiamant.vorwocheBewegung)
        assertEquals(1, inDiamant.platz)
        assertEquals("Platz 1 in Diamant – Spitzenplatz", inDiamant.standText)

        // Auch eine fünfte Spitzenwoche bleibt auf Diamant gedeckelt, danach zwei Null-Wochen -> Abstieg über Platin nach Gold
        val nachFuenf = aufstiegWochen + (diamantWoche to 2500) +
            (start.plusWeeks(5) to 0) + (start.plusWeeks(6) to 0)
        val wocheSieben = start.plusWeeks(7)
        val nachAbstiegen = Rivalen.ligaAusHistorie(
            xpJeWoche = nachFuenf,
            ersteWoche = start,
            dieseWoche = wocheSieben,
            heute = wocheSieben.plusDays(2),
            hatHistorie = true,
        )
        assertEquals(LigaStufe.GOLD, nachAbstiegen.stufe)
        assertEquals(LigaBewegung.ABSTIEG, nachAbstiegen.vorwocheBewegung)
    }

    @Test
    fun `wer nur sein Normaltempo haelt steigt nicht auf und Platz 2 reicht nicht`() {
        val start = LocalDate.of(2026, 8, 3)
        val diese = start.plusWeeks(9)
        val gleichmaessig = (0L..9L).associate { start.plusWeeks(it) to 300 }
        val liga = Rivalen.ligaAusHistorie(gleichmaessig, start, diese, diese.plusDays(6), hatHistorie = true)
        assertEquals(LigaStufe.BRONZE, liga.stufe)
        assertTrue(liga.platz > Rivalen.AUFSTIEG_BIS_PLATZ)

        // Knapp hinter dem Profi (Platz 2) steigt nicht auf: Basis 300 -> Profi liegt bei rund 366 XP.
        val zweiter = Rivalen.liga(duXp = 355, wochenStart = start, basis = 300.0, heute = start.plusDays(10))
        assertEquals(2, zweiter.platz)
        assertEquals("Platz 2 – sicherer Platz in Bronze", zweiter.standText)
    }

    @Test
    fun `Spruch-Auswahl ist stabil je Woche und alle Rivalen decken jede Lage ab`() {
        for (rivale in Rivalen.ALLE) {
            for (lage in SpruchLage.entries) {
                val erster = Rivalen.spruchText(rivale, lage, montag)
                val zweiter = Rivalen.spruchText(rivale, lage, montag)
                assertEquals(erster, zweiter)
                assertTrue(erster.isNotBlank())
            }
        }
    }

    @Test
    fun `1RM-Vergleich am Trainingsende zeigt hoechstens 3 Zeilen und laesst Zeit- und Koerpergewicht aus`() {
        val tagDamals = LocalDate.of(2026, 8, 20)
        val tagJetzt = LocalDate.of(2026, 9, 25)

        fun satz(session: Long, tag: LocalDate, uebungId: Long, name: String, kg: Double, wdh: Int, minute: Long, typ: SatzTyp = SatzTyp.NORMAL, dauer: Int? = null) =
            SetEntry(
                sessionId = session,
                exerciseId = uebungId,
                exerciseName = name,
                satzNummer = 1,
                gewichtKg = kg,
                wiederholungen = wdh,
                timestamp = tag.atTime(18, minute.toInt()).atZone(ZoneId.systemDefault()).toInstant(),
                satzTyp = typ,
                dauerSekunden = dauer,
            )

        val sets = listOf(
            // 4 gültige Kraftübungen vor > 4 Wochen + heute -> es dürfen höchstens die ersten 3 erscheinen
            satz(1, tagDamals, 1, "Kniebeuge", 100.0, 5, 0),
            satz(1, tagDamals, 2, "Bankdrücken", 80.0, 5, 5),
            satz(1, tagDamals, 3, "Rudern", 70.0, 8, 10),
            satz(1, tagDamals, 4, "Schulterdrücken", 40.0, 8, 15),
            // Auszulassen: Körpergewicht (ID 5), Zeitsatz (ID 6), Aufwärmsatz (ID 7)
            satz(1, tagDamals, 5, "Klimmzüge", 10.0, 8, 20),
            satz(1, tagDamals, 6, "Plank", 10.0, 1, 25, dauer = 60),
            satz(1, tagDamals, 7, "Seitheben", 12.0, 10, 30, typ = SatzTyp.AUFWAERMSATZ),

            satz(2, tagJetzt, 1, "Kniebeuge", 105.0, 5, 0),
            satz(2, tagJetzt, 2, "Bankdrücken", 82.5, 5, 5),
            satz(2, tagJetzt, 3, "Rudern", 72.5, 8, 10),
            satz(2, tagJetzt, 4, "Schulterdrücken", 42.5, 8, 15),
            satz(2, tagJetzt, 5, "Klimmzüge", 12.5, 8, 20),
            satz(2, tagJetzt, 6, "Plank", 10.0, 1, 25, dauer = 75),
            satz(2, tagJetzt, 7, "Seitheben", 14.0, 10, 30, typ = SatzTyp.AUFWAERMSATZ),
        )

        val vergleiche = Rivalen.uebungsVergleiche(sets, sessionId = 2, ausgelasseneUebungIds = setOf(5L))
        assertEquals(listOf("Kniebeuge", "Bankdrücken", "Rudern"), vergleiche.map { it.uebung })
        assertEquals(3, vergleiche.map { it.rivaleName }.distinct().size)
        assertTrue(vergleiche.all { it.rivaleKg > 0 && it.text.contains("simuliert") })
    }
}
