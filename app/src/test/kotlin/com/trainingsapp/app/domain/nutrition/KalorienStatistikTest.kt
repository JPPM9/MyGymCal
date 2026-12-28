package com.trainingsapp.app.domain.nutrition

import com.trainingsapp.app.data.model.Naehrwerte
import com.trainingsapp.app.data.model.TagesSumme
import com.trainingsapp.app.domain.statistics.StatistikZeitraum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class KalorienStatistikTest {
    // Donnerstag, 22.10.2026 — die Woche beginnt Montag, 19.10.
    private val heute = LocalDate.of(2026, 10, 22)

    private fun tag(datum: LocalDate, kcal: Double, p: Double = 0.0, kh: Double = 0.0, f: Double = 0.0, mitLebensmittel: Boolean = true) =
        TagesSumme(datum, Naehrwerte(kcal, p, f, kh), eintraege = 1, mitLebensmittel = mitLebensmittel)

    @Test fun nurErfassteTageZaehlenImWochenschnitt() {
        val summen = listOf(
            tag(LocalDate.of(2026, 10, 19), 2000.0),
            tag(LocalDate.of(2026, 10, 21), 2400.0),
        )
        val woche = KalorienStatistik.wochenUebersicht(summen, heute)
        assertEquals(LocalDate.of(2026, 10, 19), woche.wochenStart)
        assertEquals(4400.0, woche.summeKcal, 0.001)
        assertEquals(2, woche.erfassteTage)
        // Ø über die zwei erfassten Tage, nicht über alle vier bisherigen Wochentage
        assertEquals(2200.0, woche.durchschnittKcal!!, 0.001)
    }

    @Test fun leereWocheHatKeinenDurchschnitt() {
        val woche = KalorienStatistik.wochenUebersicht(emptyList(), heute)
        assertEquals(0, woche.erfassteTage)
        assertNull(woche.durchschnittKcal)
        assertNull(woche.vorwocheDurchschnittKcal)
    }

    @Test fun vorwocheUndWochengrenzen() {
        val summen = listOf(
            tag(LocalDate.of(2026, 10, 18), 1800.0), // Sonntag der Vorwoche
            tag(LocalDate.of(2026, 10, 12), 2200.0), // Montag der Vorwoche
            tag(LocalDate.of(2026, 10, 11), 9999.0), // davor: zählt nicht
            tag(LocalDate.of(2026, 10, 19), 2000.0), // Montag dieser Woche
        )
        val woche = KalorienStatistik.wochenUebersicht(summen, heute)
        assertEquals(2000.0, woche.durchschnittKcal!!, 0.001)
        assertEquals(2000.0, woche.vorwocheDurchschnittKcal!!, 0.001)
        // Sonntag zählt noch zur laufenden Woche, wenn „heute“ der Sonntag ist
        assertEquals(1, KalorienStatistik.wochenUebersicht(summen, LocalDate.of(2026, 10, 25)).erfassteTage)
    }

    @Test fun tageOhneEintraegeSindKeineNullTage() {
        val leer = TagesSumme(LocalDate.of(2026, 10, 20), Naehrwerte(), eintraege = 0, mitLebensmittel = false)
        val woche = KalorienStatistik.wochenUebersicht(listOf(tag(LocalDate.of(2026, 10, 19), 2000.0), leer), heute)
        assertEquals(1, woche.erfassteTage)
    }

    @Test fun wochenDurchschnittFuerJedeWocheMitLuecken() {
        val summen = listOf(
            tag(LocalDate.of(2026, 10, 19), 2000.0),
            tag(LocalDate.of(2026, 10, 20), 3000.0),
            tag(LocalDate.of(2026, 10, 5), 1800.0),
        )
        val werte = KalorienStatistik.wochenDurchschnitt(summen, StatistikZeitraum.VIER_WOCHEN, heute)
        assertEquals(4, werte.size)
        assertEquals(LocalDate.of(2026, 9, 28), werte.first().wochenStart)
        assertEquals(listOf(0.0, 1800.0, 0.0, 2500.0), werte.map { it.wert })
    }

    @Test fun alleBegrenztDasRasterAufZweiJahre() {
        assertEquals(104, KalorienStatistik.wochenDurchschnitt(emptyList(), StatistikZeitraum.ALLE, heute).size)
    }

    @Test fun tageswerteLaufenBisHeuteUndLassenLueckenLeer() {
        val summen = listOf(tag(LocalDate.of(2026, 10, 22), 1500.0), tag(LocalDate.of(2026, 10, 20), 2100.0))
        val werte = KalorienStatistik.tageswerte(summen, heute, tage = 14)
        assertEquals(14, werte.size)
        assertEquals(LocalDate.of(2026, 10, 9), werte.first().wochenStart)
        assertEquals(heute, werte.last().wochenStart)
        assertEquals(1500.0, werte.last().wert, 0.001)
        assertEquals(0.0, werte[12].wert, 0.001) // 21.10. nicht erfasst
        assertEquals(2100.0, werte[11].wert, 0.001)
    }

    @Test fun durchschnittImZeitraumZaehltNurErfassteTage() {
        val summen = listOf(tag(LocalDate.of(2026, 10, 22), 1500.0), tag(LocalDate.of(2026, 10, 15), 2500.0), tag(LocalDate.of(2026, 1, 5), 100.0))
        val (schnitt, tage) = KalorienStatistik.durchschnittImZeitraum(summen, StatistikZeitraum.VIER_WOCHEN, heute)
        assertEquals(2000.0, schnitt!!, 0.001)
        assertEquals(2, tage)
        assertNull(KalorienStatistik.durchschnittImZeitraum(emptyList(), StatistikZeitraum.VIER_WOCHEN, heute).first)
    }

    @Test fun makroAnteileAusGrammUndKalorienfaktoren() {
        // Ø je Tag: 100 g Protein (400 kcal), 200 g KH (800 kcal), 100 g Fett (900 kcal) → 2.100 kcal
        val summen = listOf(
            tag(LocalDate.of(2026, 10, 21), 2100.0, p = 100.0, kh = 200.0, f = 100.0),
            tag(LocalDate.of(2026, 10, 22), 2100.0, p = 100.0, kh = 200.0, f = 100.0),
        )
        val m = KalorienStatistik.makroVerteilung(summen, StatistikZeitraum.VIER_WOCHEN, heute)!!
        assertEquals(100.0, m.proteinGramm, 0.001)
        assertEquals(200.0, m.kohlenhydrateGramm, 0.001)
        assertEquals(400.0 / 2100.0, m.proteinAnteil, 0.001)
        assertEquals(800.0 / 2100.0, m.kohlenhydrateAnteil, 0.001)
        assertEquals(900.0 / 2100.0, m.fettAnteil, 0.001)
        assertEquals(1.0, m.proteinAnteil + m.kohlenhydrateAnteil + m.fettAnteil, 0.001)
    }

    @Test fun tageNurMitSchnellKalorienZaehlenBeiMakrosNicht() {
        val summen = listOf(
            tag(LocalDate.of(2026, 10, 21), 500.0, mitLebensmittel = false),
            tag(LocalDate.of(2026, 10, 22), 2000.0, p = 80.0, kh = 250.0, f = 70.0),
        )
        val m = KalorienStatistik.makroVerteilung(summen, StatistikZeitraum.VIER_WOCHEN, heute)!!
        assertEquals(80.0, m.proteinGramm, 0.001) // nicht durch zwei geteilt
        assertNull(KalorienStatistik.makroVerteilung(listOf(summen[0]), StatistikZeitraum.VIER_WOCHEN, heute))
    }

    @Test fun ohneDatenKeineMakroVerteilung() {
        assertNull(KalorienStatistik.makroVerteilung(emptyList(), StatistikZeitraum.ALLE, heute))
        assertTrue(KalorienStatistik.tageswerte(emptyList(), heute).all { it.wert == 0.0 })
    }
}
