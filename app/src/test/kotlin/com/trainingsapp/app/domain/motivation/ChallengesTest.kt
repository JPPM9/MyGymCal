package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.data.model.TrainingsZiel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ChallengesTest {

    private val woche = LocalDate.of(2026, 9, 28) // Montag, KW 40

    @Test
    fun `immer drei verschiedene Herausforderungen`() {
        for (ziel in listOf(null, TrainingsZiel.KRAFT, TrainingsZiel.FUSSBALL_ATHLETIK)) {
            for (volumen in listOf(false, true)) {
                for (n in 0L..10L) {
                    val arten = ChallengeRechner.waehle(woche.plusWeeks(n), ziel, volumen)
                    assertEquals(3, arten.size)
                    assertEquals(3, arten.distinct().size)
                }
            }
        }
    }

    @Test
    fun `die Auswahl ist fuer dieselbe Woche stabil und wechselt ueber die Wochen`() {
        assertEquals(
            ChallengeRechner.waehle(woche, null, true),
            ChallengeRechner.waehle(woche.plusDays(0), null, true),
        )
        val verschiedene = (0L..5L).map { ChallengeRechner.waehle(woche.plusWeeks(it), null, true) }.distinct()
        assertTrue(verschiedene.size > 1)
    }

    @Test
    fun `Plan-Einheiten sind immer dabei, Ausdauer beim Fussball-Ziel`() {
        val normal = ChallengeRechner.waehle(woche, TrainingsZiel.KRAFT, true)
        assertTrue(ChallengeArt.PLAN_EINHEITEN in normal)
        assertFalse(ChallengeArt.AUSDAUER in normal)
        val fussball = ChallengeRechner.waehle(woche, TrainingsZiel.FUSSBALL_ATHLETIK, true)
        assertTrue(ChallengeArt.PLAN_EINHEITEN in fussball)
        assertTrue(ChallengeArt.AUSDAUER in fussball)
    }

    @Test
    fun `Volumen-Challenge nur mit Volumen in der Vorwoche`() {
        for (n in 0L..5L) assertFalse(ChallengeArt.VOLUMEN in ChallengeRechner.waehle(woche.plusWeeks(n), null, false))
        assertTrue((0L..5L).any { ChallengeArt.VOLUMEN in ChallengeRechner.waehle(woche.plusWeeks(it), null, true) })
    }

    @Test
    fun `Fortschritt und Erledigt-Flag kommen aus den Wochendaten`() {
        val stand = WochenStand(woche, einheiten = 2, volumenKg = 10_500.0, rekorde = 1, aktivMinuten = 200, ausdauerEinheiten = 1)
        val vor = WochenStand(woche.minusWeeks(1), volumenKg = 10_000.0)
        val liste = (0L..5L).flatMap {
            ChallengeRechner.fuer(stand.copy(start = woche.plusWeeks(it)), vor, wochenziel = 3, ziel = TrainingsZiel.FUSSBALL_ATHLETIK)
        }.associateBy { it.art }

        val plan = liste.getValue(ChallengeArt.PLAN_EINHEITEN)
        assertEquals("Alle 3 Plan-Einheiten", plan.titel)
        assertEquals("2 von 3", plan.stand)
        assertFalse(plan.erledigt)
        assertEquals(2f / 3f, plan.anteil, 0.001f)

        assertTrue(liste.getValue(ChallengeArt.AUSDAUER).erledigt)
        assertTrue(liste.getValue(ChallengeArt.REKORD).erledigt)
        assertTrue(liste.getValue(ChallengeArt.AKTIVITAET).erledigt)
        // 10.000 kg · 1,05 = 10.500 kg: genau erreicht.
        assertTrue(liste.getValue(ChallengeArt.VOLUMEN).erledigt)
    }

    @Test
    fun `Volumen unter dem Ziel ist offen`() {
        val stand = WochenStand(woche, volumenKg = 10_499.0)
        val vor = WochenStand(woche.minusWeeks(1), volumenKg = 10_000.0)
        val volumen = (0L..5L).flatMap { ChallengeRechner.fuer(stand.copy(start = woche.plusWeeks(it)), vor, 3, null) }
            .first { it.art == ChallengeArt.VOLUMEN }
        assertFalse(volumen.erledigt)
        assertTrue(volumen.anteil < 1f)
    }

    @Test
    fun `ohne Wochenziel gilt eine Standard-Zahl Einheiten`() {
        val plan = ChallengeRechner.fuer(WochenStand(woche, einheiten = 2), null, wochenziel = null, ziel = null)
            .first { it.art == ChallengeArt.PLAN_EINHEITEN }
        assertEquals("2 Einheiten trainieren", plan.titel)
        assertTrue(plan.erledigt)
    }

    @Test
    fun `Jahreswechsel KW 52 und 53 auf KW 1 zaehlt ohne Sprung oder Wiederholung weiter`() {
        // 2026 hat 53 KW (28.12.2026 = KW 53 → 04.01.2027 = KW 1); 2027 hat 52 KW (27.12.2027 → 03.01.2028)
        val kw53_2026 = LocalDate.of(2026, 12, 28)
        val kw1_2027 = LocalDate.of(2027, 1, 4)
        val kw52_2027 = LocalDate.of(2027, 12, 27)
        val kw1_2028 = LocalDate.of(2028, 1, 3)

        assertEquals(ChallengeRechner.seed(kw53_2026) + 1, ChallengeRechner.seed(kw1_2027))
        assertEquals(ChallengeRechner.seed(kw52_2027) + 1, ChallengeRechner.seed(kw1_2028))
        val auswahl2027 = ChallengeRechner.waehle(kw52_2027, null, true)
        val auswahl2028 = ChallengeRechner.waehle(kw1_2028, null, true)
        assertFalse(auswahl2027 == auswahl2028)
    }
}
