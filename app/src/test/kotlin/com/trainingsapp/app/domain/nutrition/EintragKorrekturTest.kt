package com.trainingsapp.app.domain.nutrition

import com.trainingsapp.app.data.model.EssensEintrag
import com.trainingsapp.app.data.model.Lebensmittel
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.Menge
import com.trainingsapp.app.data.model.Naehrwerte
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class EintragKorrekturTest {
    private val tag = LocalDate.of(2026, 11, 5)
    private val zeit = Instant.ofEpochMilli(1_000)

    // 1000 g statt 100 g Haferflocken eingetippt
    private val vertippt = EssensEintrag(
        id = 42, datum = tag, mahlzeit = Mahlzeit.FRUEHSTUECK, lebensmittelId = 7, name = "Haferflocken",
        gramm = 1000.0, menge = 1000.0, einheit = "g", naehrwerte = Naehrwerte(3700.0, 130.0, 70.0, 590.0), erstelltAm = zeit,
    )

    @Test fun mengeKorrigierenRechnetAusDenWertenDesEintrags() {
        val basis = EintragKorrektur.rechenbasis(vertippt, gespeichert = null)!!
        assertEquals(370.0, basis.je100g.kcal, 0.001)
        val neu = EintragKorrektur.mitNeuerMenge(vertippt, basis, Menge(100.0, "g"), Mahlzeit.FRUEHSTUECK, tag)!!
        assertEquals(42L, neu.id)
        assertEquals(7L, neu.lebensmittelId)
        assertEquals(zeit, neu.erstelltAm)
        assertEquals(370.0, neu.naehrwerte.kcal, 0.001)
        assertEquals(13.0, neu.naehrwerte.protein, 0.001)
        assertEquals("100 g", neu.mengeText)
    }

    @Test fun mahlzeitUndTagLassenSichMitAendern() {
        val basis = EintragKorrektur.rechenbasis(vertippt, null)!!
        val neu = EintragKorrektur.mitNeuerMenge(vertippt, basis, Menge(1000.0, "g"), Mahlzeit.ABENDESSEN, tag.minusDays(1))!!
        assertEquals(Mahlzeit.ABENDESSEN, neu.mahlzeit)
        assertEquals(tag.minusDays(1), neu.datum)
        assertEquals(3700.0, neu.naehrwerte.kcal, 0.001)
    }

    @Test fun portionKommtVomLebensmittelOderAusDemEintrag() {
        val eier = EssensEintrag(
            datum = tag, mahlzeit = Mahlzeit.FRUEHSTUECK, name = "Ei", gramm = 110.0, menge = 2.0, einheit = "Stück",
            naehrwerte = Naehrwerte(150.0, 13.0, 10.0, 0.5),
        )
        // ohne gespeichertes Lebensmittel: 2 Stück = 110 g → 1 Stück = 55 g
        val basis = EintragKorrektur.rechenbasis(eier, null)!!
        assertEquals("Stück", basis.portionName)
        assertEquals(55.0, basis.portionGramm!!, 0.001)
        val drei = EintragKorrektur.mitNeuerMenge(eier, basis, Menge(3.0, "Stück"), Mahlzeit.FRUEHSTUECK, tag)!!
        assertEquals(165.0, drei.gramm, 0.001)
        assertEquals(225.0, drei.naehrwerte.kcal, 0.001)
        // mit gespeichertem Lebensmittel gilt dessen Portion
        val gespeichert = Lebensmittel(name = "Ei", je100g = Naehrwerte(1.0), portionName = "Stück", portionGramm = 60.0)
        assertEquals(60.0, EintragKorrektur.rechenbasis(eier, gespeichert)!!.portionGramm!!, 0.001)
    }

    @Test fun schnellKalorienHabenKeineRechenbasisAberLassenSichAendern() {
        val schnell = Tagebuch.schnellKalorien(500.0, Mahlzeit.SNACKS, tag).copy(id = 3)
        assertNull(EintragKorrektur.rechenbasis(schnell, null))
        val neu = EintragKorrektur.schnellKalorienNeu(schnell, 350.0, Mahlzeit.MITTAGESSEN, tag)
        assertEquals(350.0, neu.naehrwerte.kcal, 0.0)
        assertEquals(3L, neu.id)
        assertEquals(Mahlzeit.MITTAGESSEN, neu.mahlzeit)
    }

    @Test fun korrigiertesLebensmittelAendertWerteUndNameAberNichtDieMenge() {
        val korrigiert = Lebensmittel(id = 7, name = "Haferflocken kernig", je100g = Naehrwerte(372.0, 13.5, 7.0, 58.7))
        val neu = EintragKorrektur.mitKorrigiertemLebensmittel(vertippt.copy(gramm = 60.0, menge = 60.0), korrigiert)
        assertEquals("Haferflocken kernig", neu.name)
        assertEquals(60.0, neu.gramm, 0.001)
        assertEquals(223.2, neu.naehrwerte.kcal, 0.001)
    }

    @Test fun neuePortionsgroesseBehaeltDieStueckzahl() {
        val eintrag = EssensEintrag(
            datum = tag, mahlzeit = Mahlzeit.SNACKS, lebensmittelId = 9, name = "Riegel", gramm = 80.0, menge = 2.0,
            einheit = "Stück", naehrwerte = Naehrwerte(400.0),
        )
        val korrigiert = Lebensmittel(id = 9, name = "Riegel", je100g = Naehrwerte(500.0), portionName = "Stück", portionGramm = 35.0)
        val neu = EintragKorrektur.mitKorrigiertemLebensmittel(eintrag, korrigiert)
        assertEquals(70.0, neu.gramm, 0.001)
        assertEquals(2.0, neu.menge, 0.0)
        assertEquals(350.0, neu.naehrwerte.kcal, 0.001)
    }
}
