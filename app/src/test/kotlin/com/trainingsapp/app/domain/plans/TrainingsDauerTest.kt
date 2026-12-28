package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.data.model.TrainingPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingsDauerTest {

    @Test
    fun `Uebung kostet Wechsel plus Saetze plus Pausen dazwischen`() {
        // 180 s Wechsel/Aufwärmen + 3 × 45 s Satz + 2 × 90 s Pause
        assertEquals(495, DauerSchaetzer.sekunden(listOf(UebungsUmfang(3, 90))))
        // Ohne Pausen-Timer im Plan wird trotzdem pausiert.
        assertEquals(495, DauerSchaetzer.sekunden(listOf(UebungsUmfang(3, null))))
        assertEquals(990, DauerSchaetzer.sekunden(listOf(UebungsUmfang(3, 90)), tempoFaktor = 2.0))
        assertEquals(0, DauerSchaetzer.sekunden(listOf(UebungsUmfang(0, 90))))
    }

    @Test
    fun `Richtwerte treffen das gemessene Gym-Training`() {
        // 4 Grundübungen à 4 Sätze + 1 Ergänzung à 2 Sätze bei 90 s Pause — real ≈ 50 Min.
        val uebungen = List(4) { UebungsUmfang(4, 90) } + UebungsUmfang(2, 90)
        assertTrue(DauerSchaetzer.minuten(uebungen) in 45..52)
    }

    @Test
    fun `Tempo bleibt unter drei Trainings beim Richtwert, zaehlt aber mit`() {
        val messung = TrainingsMessung(dauerSekunden = 3000, uebungen = List(5) { UebungsUmfang(3, 90) })
        val tempo = TrainingsTempo.berechne(listOf(messung, messung))
        assertEquals(1.0, tempo.faktor, 0.0)
        assertEquals(2, tempo.trainings)
        assertFalse(tempo.istPersoenlich)
    }

    @Test
    fun `Tempo ist der Median aus echter und geschaetzter Dauer`() {
        val uebungen = List(5) { UebungsUmfang(3, 90) } // 5 × 495 s = 2475 s
        val messungen = listOf(2475 * 1.2, 2475 * 1.1, 2475 * 1.5).map { TrainingsMessung(it.toInt(), uebungen) }
        val tempo = TrainingsTempo.berechne(messungen)
        assertEquals(1.2, tempo.faktor, 0.01)
        assertTrue(tempo.istPersoenlich)
    }

    @Test
    fun `kurze Trainings und Ausreisser verzerren das Tempo nicht`() {
        val uebungen = List(5) { UebungsUmfang(3, 90) }
        val normal = TrainingsMessung(2475, uebungen)
        val zuKurz = TrainingsMessung(5 * 60, uebungen)
        val zuWenigSaetze = TrainingsMessung(2475, listOf(UebungsUmfang(2, 90)))
        assertEquals(2, TrainingsTempo.berechne(listOf(normal, zuKurz, zuWenigSaetze, normal)).trainings)

        val vergessen = TrainingsMessung(3 * 60 * 60 - 1, uebungen)
        assertEquals(1.8, TrainingsTempo.berechne(listOf(vergessen, vergessen, vergessen)).faktor, 0.0)
    }

    @Test
    fun `gleichnamige Plaene werden beim Ersetzen erkannt`() {
        val vorschlag = PlanRecommender.vorschlaege(
            com.trainingsapp.app.data.model.TrainingProfile(
                ziel = com.trainingsapp.app.data.model.TrainingsZiel.MUSKELAUFBAU,
                einheitenProWoche = 2,
                erfahrung = com.trainingsapp.app.data.model.Trainingserfahrung.ERFAHREN,
                minutenProEinheit = 45,
                ausruestung = com.trainingsapp.app.data.model.Ausruestung.STUDIO,
            ),
        ).first { it.vorlage == PlanTemplates.GANZKOERPER_AB }
        val bestehend = listOf(TrainingPlan(id = 1, name = "ganzkörper a "), TrainingPlan(id = 2, name = "Tag1"))
        assertEquals(listOf(1L), PlanUebernahme.gleichnamigePlaene(vorschlag, bestehend).map { it.id })
    }
}
