package com.trainingsapp.app.domain.achievements

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementCheckerTest {

    private fun def(id: String) = AchievementDefinitions.ALLE.first { it.id == id }

    @Test
    fun `fortschritt berechnet Anteil und Text je Kategorie`() {
        val trainings = AchievementChecker.fortschritt(def("zehn_trainings"), 7, 0, 0, 0.0)
        assertEquals(7, trainings.aktuell)
        assertEquals(0.7f, trainings.anteil, 0.001f)
        assertEquals("7/10 Trainings", trainings.standText)

        val erstes = AchievementChecker.fortschritt(def("erstes_training"), 0, 0, 0, 0.0)
        assertEquals("0/1 Training", erstes.standText)

        val serie = AchievementChecker.fortschritt(def("serie_7"), 0, 3, 0, 0.0)
        assertEquals("3/4 Wochen", serie.standText)

        val rekorde = AchievementChecker.fortschritt(def("zehn_prs"), 0, 0, 3, 0.0)
        assertEquals("3/10 Übungen", rekorde.standText)

        val volumen = AchievementChecker.fortschritt(def("hundert_tonnen"), 0, 0, 0, 42_500.0)
        assertEquals(0.425f, volumen.anteil, 0.001f)
        assertEquals("42.500 / 100.000 kg", volumen.standText)
    }

    @Test
    fun `fortschritt deckelt Anzeige und Anteil bei Erreichen des Ziels`() {
        val uebertroffen = AchievementChecker.fortschritt(def("zehn_trainings"), 18, 0, 0, 0.0)
        assertEquals(18, uebertroffen.aktuell)
        assertEquals(1f, uebertroffen.anteil, 0.001f)
        assertEquals("10/10 Trainings", uebertroffen.standText)
    }

    @Test
    fun `checkNewUnlocks liefert nur neu erreichte Erfolge`() {
        val neu = AchievementChecker.checkNewUnlocks(
            abgeschlosseneTrainings = 10,
            laengsteSerieJe = 4,
            anzahlUebungenMitPr = 1,
            gesamtvolumenKg = 99_999.0,
            bereitsFreigeschaltet = setOf("erstes_training"),
        ).map { it.id }

        assertEquals(listOf("zehn_trainings", "serie_7", "erste_pr"), neu)
        assertTrue("hundert_tonnen" !in neu)
    }
}
