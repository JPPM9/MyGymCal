package com.trainingsapp.app.domain.calories

import com.trainingsapp.app.data.model.BodyMetricEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalorieCalibrationTest {
    private val start = LocalDate.of(2026, 10, 1)

    // 2500 - 1950 = 550 kcal Defizit am Tag, also genau -0,5 kg pro Woche.
    private fun tagebuch(tage: Int, kcal: Double = 1950.0) = (0 until tage).associate { start.plusDays(it.toLong()) to kcal }

    private fun pruefe(
        gewichte: List<Double>,
        abstandTage: Long = 1,
        tagebuch: Map<LocalDate, Double> = tagebuch(400),
        bisher: Int = 0,
        seit: LocalDate? = null,
        ziel: Int = 1950,
    ) = CalorieCalibration.calibrate(
        gewichte.mapIndexed { i, kg -> BodyMetricEntry(datum = start.plusDays(i * abstandTage), gewichtKg = kg) },
        2500, ziel, tagebuch, bisher, seit,
    )

    private fun abnahme(tage: Int, von: Double = 80.0, proWoche: Double = -0.5) = List(tage) { von + it * proWoche / 7 }

    @Test fun planmaessigeAbnahmeBrauchtNieEineAnpassung() {
        for (tage in listOf(15, 22, 29, 57)) {
            val r = pruefe(abnahme(tage))
            assertTrue(r.ausreichendDaten)
            assertEquals(-0.5, r.tatsaechlicheAenderungKgProWoche!!, 0.001)
            assertNull(r.empfohleneKcalAnpassung)
            assertFalse(r.zuUngenau)
        }
    }

    @Test fun fruehereAufbauphaseVerfaelschtDenTrendNicht() {
        val aufbau = List(140) { 75.0 + it * 0.25 / 7 }
        assertNull(pruefe(aufbau + abnahme(42)).empfohleneKcalAnpassung)
    }

    @Test fun echterStillstandErgibtWenigerKalorien() {
        // Gerechnet wären es 550 kcal; ein Vorschlag ändert höchstens 250.
        assertEquals(-250, pruefe(List(29) { 80.0 }).empfohleneKcalAnpassung)
    }

    @Test fun uebernommeneKorrekturenSindZusammenBegrenzt() {
        val still = List(29) { 80.0 }
        assertEquals(-100, pruefe(still, tagebuch = tagebuch(29, 1550.0), bisher = -400, ziel = 1550).empfohleneKcalAnpassung)
        val voll = pruefe(still, tagebuch = tagebuch(29, 1450.0), bisher = -500, ziel = 1450)
        assertNull(voll.empfohleneKcalAnpassung)
        assertTrue(voll.grenzeErreicht)
    }

    @Test fun eineKorrekturAusserhalbDerGrenzeDarfNurZurueck() {
        // Verbrauch 2500, Grenze 500: Von 700 aus geht ein Schritt nach unten normal, nach oben nichts.
        val runter = pruefe(List(29) { 80.0 }, tagebuch = tagebuch(29, 3000.0), bisher = 700, ziel = 3000)
        assertEquals(-200, runter.empfohleneKcalAnpassung)
        val rauf = pruefe(List(29) { 80.0 }, tagebuch = tagebuch(29, 3400.0), bisher = 700, ziel = 3400)
        assertNull(rauf.empfohleneKcalAnpassung)
        assertTrue(rauf.grenzeErreicht)
    }

    @Test fun ohneGenugTagebuchGibtEsKeinenVorschlag() {
        // 29 Messungen sind 28 Tage dazwischen: 22 reichen nicht, 23 reichen.
        val r = pruefe(List(29) { 80.0 }, tagebuch = tagebuch(22))
        assertNull(r.empfohleneKcalAnpassung)
        assertTrue(r.tagebuchZuDuenn)
        assertEquals(22, r.tagebuchTage)
        assertEquals(-250, pruefe(List(29) { 80.0 }, tagebuch = tagebuch(23)).empfohleneKcalAnpassung)
        // Ein Tag mit nur einem Snack gilt nicht als eingetragen.
        assertTrue(pruefe(List(29) { 80.0 }, tagebuch = tagebuch(29, 300.0)).tagebuchZuDuenn)
    }

    @Test fun gerechnetWirdMitDemGegessenen() {
        // 2100 statt 1950 kcal gegessen: Die Abnahme passt genau zu 400 kcal Defizit, also ist nichts zu korrigieren.
        val r = pruefe(abnahme(29, proWoche = -400 * 7 / 7700.0), tagebuch = tagebuch(29, 2100.0))
        assertNull(r.empfohleneKcalAnpassung)
        assertFalse(r.zuUngenau)
    }

    @Test fun werDasZielNichtEinhaeltBekommtKeinenVorschlag() {
        // Stillstand bei 2800 statt 1950 kcal: Gerechnet ergäbe das eine Korrektur, aber nicht aus so einem Tagebuch.
        val r = pruefe(List(29) { 80.0 }, tagebuch = tagebuch(29, 2800.0))
        assertNull(r.empfohleneKcalAnpassung)
        assertTrue(r.richtwertNichtGehalten)
        assertEquals(2800, r.tagebuchSchnitt)
        assertEquals(0.27, r.erwarteteAenderungKgProWoche!!, 0.01)
    }

    @Test fun nachEinerAenderungZaehlenNurNeueMessungen() {
        val r = pruefe(List(40) { 80.0 }, bisher = -250, seit = start.plusDays(30))
        assertFalse(r.ausreichendDaten)
        assertNull(r.empfohleneKcalAnpassung)
    }

    @Test fun starkSchwankendeWerteErgebenKeinenVorschlag() {
        val r = pruefe(List(15) { 80.0 - it * 0.3 / 7 + if (it % 2 == 0) 1.0 else -1.0 })
        assertNull(r.empfohleneKcalAnpassung)
        assertTrue(r.zuUngenau)
    }

    @Test fun zuWenigDatenBleibenOhneAussage() {
        assertFalse(pruefe(abnahme(14)).ausreichendDaten)
        assertFalse(pruefe(listOf(80.0, 79.5, 79.0, 78.5), abstandTage = 7).ausreichendDaten)
        assertFalse(pruefe(emptyList()).ausreichendDaten)
    }
}
