package com.trainingsapp.app.domain.nutrition

import com.trainingsapp.app.data.model.EssensEintrag
import com.trainingsapp.app.data.model.Lebensmittel
import com.trainingsapp.app.data.model.LebensmittelQuelle
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.Menge
import com.trainingsapp.app.data.model.Mengen
import com.trainingsapp.app.data.model.Naehrwerte
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TagebuchTest {
    private val tag = LocalDate.of(2026, 10, 20)
    private val haferflocken = Lebensmittel(name = "Haferflocken", je100g = Naehrwerte(370.0, 13.0, 7.0, 59.0))

    private fun eintrag(mahlzeit: Mahlzeit, kcal: Double, p: Double = 0.0, name: String = "x", gramm: Double = 100.0) =
        EssensEintrag(datum = tag, mahlzeit = mahlzeit, name = name, gramm = gramm, naehrwerte = Naehrwerte(kcal, p, 0.0, 0.0))

    @Test fun kopieIstEinNeuerEintragAmZieltag() {
        val alt = eintrag(Mahlzeit.FRUEHSTUECK, 100.0).copy(id = 7)
        val neu = Tagebuch.kopie(listOf(alt, alt.copy(id = 8, name = "y")), tag.plusDays(1))
        assertEquals(listOf(0L, 0L), neu.map { it.id })
        assertEquals(listOf(tag.plusDays(1), tag.plusDays(1)), neu.map { it.datum })
        assertEquals(listOf("x", "y"), neu.sortedBy { it.erstelltAm }.map { it.name })
    }

    @Test fun gerichtRechnetJe100gUndEinePortionIstDieGanzeMahlzeit() {
        val gericht = Tagebuch.alsGericht(
            " Müsli ",
            listOf(eintrag(Mahlzeit.FRUEHSTUECK, 300.0, p = 10.0, gramm = 100.0), eintrag(Mahlzeit.FRUEHSTUECK, 100.0, p = 20.0, gramm = 300.0)),
        )!!
        assertEquals("Müsli", gericht.name)
        assertEquals(100.0, gericht.je100g.kcal, 0.001)
        assertEquals(7.5, gericht.je100g.protein, 0.001)
        assertEquals(400.0, gericht.portionGramm!!, 0.001)
    }

    @Test fun gerichtOhneMengeGibtEsNicht() {
        assertNull(Tagebuch.alsGericht("x", listOf(eintrag(Mahlzeit.SNACKS, 100.0, gramm = 0.0))))
        assertNull(Tagebuch.alsGericht(" ", listOf(eintrag(Mahlzeit.SNACKS, 100.0))))
        assertNull(Tagebuch.alsGericht("x", listOf(eintrag(Mahlzeit.SNACKS, 100.0, gramm = 5001.0))))
    }

    @Test fun proteinreicheMahlzeitenAb04gJeKg() {
        val bilanz = Tagebuch.bilanz(listOf(eintrag(Mahlzeit.FRUEHSTUECK, 1.0, p = 32.0), eintrag(Mahlzeit.MITTAGESSEN, 1.0, p = 31.0)), null)
        assertEquals(32, Tagebuch.proteinSchwelle(80.0))
        assertEquals(1, Tagebuch.proteinMahlzeiten(bilanz, 32))
        assertEquals(0, Tagebuch.proteinMahlzeiten(Tagebuch.bilanz(emptyList(), null), 0))
    }

    @Test fun schnellKorrekturBehaeltDieMakros() {
        val schnell = Tagebuch.schnellKalorien(500.0, Mahlzeit.SNACKS, tag, protein = 30.0)
        val neu = EintragKorrektur.schnellKalorienNeu(schnell, 600.0, Mahlzeit.SNACKS, tag)
        assertEquals(600.0, neu.naehrwerte.kcal, 0.001)
        assertEquals(30.0, neu.naehrwerte.protein, 0.001)
    }

    @Test fun mengeWirdVonJe100gUmgerechnet() {
        val n = Tagebuch.fuerMenge(haferflocken.je100g, 60.0)
        assertEquals(222.0, n.kcal, 0.001)
        assertEquals(7.8, n.protein, 0.001)
        assertEquals(35.4, n.kohlenhydrate, 0.001)
    }

    @Test fun leererTagIstNull() {
        val bilanz = Tagebuch.bilanz(emptyList(), null)
        assertEquals(0.0, bilanz.gesamt.kcal, 0.0)
        assertNull(bilanz.verbleibendeKcal)
        assertNull(bilanz.anteilKcal())
        assertEquals(Mahlzeit.entries.size, bilanz.jeMahlzeit.size)
    }

    @Test fun summiertJeMahlzeitUndGesamt() {
        val bilanz = Tagebuch.bilanz(
            listOf(eintrag(Mahlzeit.FRUEHSTUECK, 300.0), eintrag(Mahlzeit.FRUEHSTUECK, 100.0), eintrag(Mahlzeit.ABENDESSEN, 600.0, 40.0)),
            TagesZiel(2000, 150, 70, 220),
        )
        assertEquals(400.0, bilanz.jeMahlzeit.getValue(Mahlzeit.FRUEHSTUECK).kcal, 0.001)
        assertEquals(0.0, bilanz.jeMahlzeit.getValue(Mahlzeit.MITTAGESSEN).kcal, 0.001)
        assertEquals(1000.0, bilanz.gesamt.kcal, 0.001)
        assertEquals(1000, bilanz.verbleibendeKcal)
        assertEquals(0.5f, bilanz.anteilKcal()!!, 0.001f)
    }

    @Test fun ueberschreitungWirdNegativUndNichtGedeckelt() {
        val bilanz = Tagebuch.bilanz(listOf(eintrag(Mahlzeit.SNACKS, 2300.0)), TagesZiel(2000, 150, 70, 220))
        assertEquals(-300, bilanz.verbleibendeKcal)
        assertTrue(bilanz.anteilKcal()!! > 1f)
    }

    @Test fun eintragMerktSichDieNaehrwerteZumZeitpunkt() {
        val e = Tagebuch.eintrag(haferflocken.copy(id = 7), Menge(50.0, Mengen.GRAMM), Mahlzeit.FRUEHSTUECK, tag)!!
        assertEquals(7L, e.lebensmittelId)
        assertEquals(185.0, e.naehrwerte.kcal, 0.001)
        assertEquals("50 g", e.mengeText)
    }

    private val ei = Lebensmittel(name = "Hühnerei roh", je100g = Naehrwerte(137.0, 12.0, 9.0, 0.5), portionName = "Stück", portionGramm = 55.0)

    @Test fun portionWirdInGrammUmgerechnet() {
        val e = Tagebuch.eintrag(ei, Menge(2.0, "Stück"), Mahlzeit.FRUEHSTUECK, tag)!!
        assertEquals(110.0, e.gramm, 0.001)
        assertEquals(150.7, e.naehrwerte.kcal, 0.001)
        assertEquals("2 Stück · 110 g", e.mengeText)
    }

    @Test fun halbePortionUndEinzahlWerdenRichtigBeschriftet() {
        assertEquals("1 Scheibe · 45 g", Mengen.text(1.0, "Scheibe", 45.0))
        assertEquals("2 Scheiben · 90 g", Mengen.text(2.0, "Scheibe", 90.0))
        assertEquals("0,5 Stück · 27,5 g", Mengen.text(0.5, "Stück", 27.5))
        assertEquals("250 ml", Mengen.text(250.0, "ml", 250.0))
    }

    @Test fun milliliterZaehlenWieGramm() {
        val milch = Lebensmittel(name = "Vollmilch", je100g = Naehrwerte(62.0, 3.4, 3.5, 4.8))
        val e = Tagebuch.eintrag(milch, Menge(250.0, Mengen.MILLILITER), Mahlzeit.SNACKS, tag)!!
        assertEquals(250.0, e.gramm, 0.001)
        assertEquals(155.0, e.naehrwerte.kcal, 0.001)
        assertEquals("250 ml", e.mengeText)
    }

    @Test fun unbekannteEinheitErgibtKeinenEintrag() {
        assertNull(Tagebuch.eintrag(haferflocken, Menge(1.0, "Stück"), Mahlzeit.SNACKS, tag))
        // Portionsname ohne Gramm zählt nicht als Portion
        assertNull(Tagebuch.eintrag(ei.copy(portionGramm = null), Menge(1.0, "Stück"), Mahlzeit.SNACKS, tag))
    }

    @Test fun vorschlagBevorzugtZuletztBenutzteEinheitDannPortionDann100g() {
        assertEquals(Menge(1.0, "Stück"), Mengen.vorschlag(ei))
        assertEquals(Menge(100.0, "g"), Mengen.vorschlag(haferflocken))
        assertEquals(Menge(100.0, "ml"), Mengen.vorschlag(ei.copy(standardEinheit = "ml")))
        assertEquals(Menge(100.0, "g"), Mengen.vorschlag(ei.copy(standardEinheit = "g")))
        assertEquals(Menge(1.0, "Stück"), Mengen.vorschlag(ei.copy(standardEinheit = "Stück")))
    }

    @Test fun alteEintraegeOhneMengeZeigenGramm() {
        val alt = EssensEintrag(datum = tag, mahlzeit = Mahlzeit.SNACKS, name = "x", gramm = 150.0, naehrwerte = Naehrwerte())
        assertEquals("150 g", alt.mengeText)
    }

    @Test fun schnellKalorienHabenKeinLebensmittelUndKeineMakros() {
        val e = Tagebuch.schnellKalorien(250.0, Mahlzeit.SNACKS, tag)
        assertNull(e.lebensmittelId)
        assertEquals(250.0, e.naehrwerte.kcal, 0.0)
        assertEquals(0.0, e.naehrwerte.protein, 0.0)
    }

    @Test fun zuletztGegessenZeigtJeNamenEinmalUndKeineSchnellKalorien() {
        val liste = listOf(
            eintrag(Mahlzeit.SNACKS, 100.0, name = "Apfel"),
            eintrag(Mahlzeit.SNACKS, 250.0, name = "Schnell-Kalorien", gramm = 0.0),
            eintrag(Mahlzeit.SNACKS, 90.0, name = "apfel"),
            eintrag(Mahlzeit.SNACKS, 70.0, name = "Banane"),
        )
        assertEquals(listOf("Apfel", "Banane"), Tagebuch.zuletztGegessen(liste).map { it.name })
    }

    // --- Suche ---

    private val namen = listOf(
        "Bananenkuchen mit Schokoguss",
        "Banane",
        "Apfel-Bananen-Birnenmus roh",
        "Käse, Gouda",
        "Hähnchenbrust gebraten",
        "Süßkartoffel",
    )

    private fun suche(q: String) = LebensmittelSuche.suche(q, namen, { it })

    @Test fun findetOhneUmlauteUndGrossschreibung() {
        assertEquals(listOf("Käse, Gouda"), suche("kaese"))
        assertEquals(listOf("Käse, Gouda"), suche("KÄSE"))
        assertEquals(listOf("Hähnchenbrust gebraten"), suche("haehnchen"))
        assertEquals(listOf("Süßkartoffel"), suche("suesskartoffel"))
    }

    @Test fun mehrereWoerterMuessenAlleVorkommen() {
        assertEquals(listOf("Hähnchenbrust gebraten"), suche("brust gebraten"))
        assertTrue(suche("brust kuchen").isEmpty())
    }

    @Test fun kuerzererNameUndNamensanfangZuerst() {
        assertEquals("Banane", suche("banane").first())
        assertEquals("Bananenkuchen mit Schokoguss", suche("banane")[1])
        // „Apfel-Bananen-Birnenmus“: Wort beginnt mit „banane“, aber der Name nicht → nach den Namensanfängen
        assertEquals("Apfel-Bananen-Birnenmus roh", suche("banane").last())
    }

    @Test fun indexLiefertDasselbeWieDieEinzelsuche() {
        val index = SuchIndex(namen) { it }
        listOf("banane", "kaese", "brust gebraten", "xyz").forEach { q ->
            assertEquals(suche(q), index.suche(q))
        }
    }

    @Test fun katalogEintragBehaeltSeineQuelleUndMilliliterStandard() {
        val ch = KatalogLebensmittel(id = "CH:1", name = "Apfelsaft", kcal = 46.0, protein = 0.1, fett = 0.1, kh = 10.5, fluessig = true, quelle = LebensmittelQuelle.SCHWEIZ)
        val l = ch.alsLebensmittel()
        assertEquals(LebensmittelQuelle.SCHWEIZ, l.quelle)
        assertEquals("CH:1", l.katalogId)
        assertEquals(Menge(100.0, "ml"), Mengen.vorschlag(l))
        // ohne Quellenangabe im JSON gilt der BLS
        assertEquals(LebensmittelQuelle.BLS, KatalogLebensmittel("X1", "x", 1.0, 0.0, 0.0, 0.0).quelle)
    }

    @Test fun genericVorMarkenprodukteBeiGleicherQualitaet() {
        val eintraege = listOf("Milch Bio (Marke)" to 2, "Milch fettarm" to 0, "Milch" to 2)
        val ergebnis = SuchIndex(eintraege, rang = { it.second }) { it.first }.suche("milch").map { it.first }
        // alle beginnen mit „milch“: erst der niedrigere Rang, dann die kürzere Bezeichnung
        assertEquals(listOf("Milch fettarm", "Milch", "Milch Bio (Marke)"), ergebnis)
    }

    @Test fun gerichteStehenVorMarkenprodukten() {
        assertEquals(
            listOf(LebensmittelQuelle.EIGEN, LebensmittelQuelle.BLS, LebensmittelQuelle.SCHWEIZ, LebensmittelQuelle.GERICHT, LebensmittelQuelle.OPEN_FOOD_FACTS),
            LebensmittelQuelle.entries.sortedBy { it.suchRang },
        )
    }

    @Test fun heuteSpringtNachMitternachtWeiter() {
        val gestern = tag
        val heute = tag.plusDays(1)
        assertEquals(heute, Tagebuch.datumNachPause(angezeigt = gestern, zuletztHeute = gestern, heute = heute))
        // Ein bewusst geöffneter älterer Tag bleibt stehen.
        assertEquals(tag.minusDays(3), Tagebuch.datumNachPause(tag.minusDays(3), zuletztHeute = gestern, heute = heute))
        assertEquals(tag, Tagebuch.datumNachPause(tag, zuletztHeute = tag, heute = tag))
    }

    @Test fun leereSucheLiefertNichts() {
        assertTrue(suche("  ").isEmpty())
    }
}
