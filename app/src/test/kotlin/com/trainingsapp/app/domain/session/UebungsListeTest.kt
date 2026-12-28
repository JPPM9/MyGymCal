package com.trainingsapp.app.domain.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UebungsListeTest {
    private val a = UebungsSlot(1, 10)
    private val b = UebungsSlot(2, 20)
    private val start = listOf(a, b)

    private fun geaendert(r: UebungsAenderung) = (r as UebungsAenderung.Geaendert).liste

    @Test fun tauschenOhneSaetzeErsetztAnOrtUndStelle() {
        val r = geaendert(UebungsListe.tauschen(start, alt = 1, neu = 3, hatSaetze = false))
        assertEquals(listOf(UebungsSlot(3, 10), b), r)
    }

    @Test fun tauschenMitSaetzenBehaeltAlteAlsKompakteZeile() {
        val r = geaendert(UebungsListe.tauschen(start, alt = 1, neu = 3, hatSaetze = true))
        assertEquals(listOf(UebungsSlot(1, 10, UebungsStatus.ERSETZT, 3), UebungsSlot(3, 10), b), r)
    }

    @Test fun tauschenGegenVorhandeneUebungAendertNichts() {
        val r = UebungsListe.tauschen(start, alt = 1, neu = 2, hatSaetze = false)
        assertEquals(UebungsAenderung.SchonVorhanden(b), r)
    }

    @Test fun entfernenOhneSaetzeLoeschtZeile() {
        assertEquals(listOf(b), UebungsListe.entfernen(start, 1, hatSaetze = false))
    }

    @Test fun entfernenMitSaetzenBleibtKompakt() {
        val r = UebungsListe.entfernen(start, 1, hatSaetze = true)
        assertEquals(listOf(a.copy(status = UebungsStatus.ENTFERNT), b), r)
    }

    @Test fun letzteUebungEntfernenGibtLeereListe() {
        assertTrue(UebungsListe.entfernen(listOf(a), 1, hatSaetze = false).isEmpty())
    }

    @Test fun hinzufuegenHintermAnker() {
        val r = geaendert(UebungsListe.hinzufuegen(start, neu = 3, nach = 1))
        assertEquals(listOf(a, UebungsSlot(3, null), b), r)
    }

    @Test fun hinzufuegenInLeereListeStehtAnErsterStelle() {
        assertEquals(listOf(UebungsSlot(3, null)), geaendert(UebungsListe.hinzufuegen(emptyList(), 3, null)))
    }

    @Test fun hinzufuegenVorhandenerUebungSpringtStattDoppelAnzulegen() {
        assertEquals(UebungsAenderung.SchonVorhanden(a), UebungsListe.hinzufuegen(start, 1, nach = 2))
    }

    @Test fun entfernteUebungGiltAlsVorhanden() {
        val entfernt = UebungsListe.entfernen(start, 1, hatSaetze = true)
        val r = UebungsListe.hinzufuegen(entfernt, 1, null) as UebungsAenderung.SchonVorhanden
        assertEquals(UebungsStatus.ENTFERNT, r.slot.status)
    }

    @Test fun ersetzteUebungGiltAlsVorhanden() {
        val liste = geaendert(UebungsListe.tauschen(start, 1, 3, hatSaetze = true))
        assertTrue(UebungsListe.hinzufuegen(liste, 1, null) is UebungsAenderung.SchonVorhanden)
    }

    @Test fun neuerSatzMachtEntfernteUebungWiederAktiv() {
        val entfernt = UebungsListe.entfernen(start, 1, hatSaetze = true)
        assertEquals(start, UebungsListe.aktivieren(entfernt, 1))
    }

    @Test fun rueckgaengigIstDerSchnappschussVorherUndLaesstSichKodieren() {
        val danach = geaendert(UebungsListe.tauschen(start, 1, 3, hatSaetze = true))
        assertEquals(danach, UebungsListe.dekodieren(UebungsListe.kodieren(danach)))
    }

    @Test fun abgleichenFuegtVerwaisteSaetzeAlsZeileHinzu() {
        assertEquals(start + UebungsSlot(9, null), UebungsListe.abgleichen(start, listOf(1, 9, 9)))
    }

    @Test fun ausPlanLegtKeineUebungDoppeltAn() {
        assertEquals(listOf(a), UebungsListe.ausPlan(listOf(1L to 10L, 1L to 11L)))
    }

    @Test fun abschliessenSperrtNurDieseUebungUndUeberlebtKodieren() {
        val fertig = UebungsListe.abschliessen(start, 1)
        assertEquals(listOf(a.copy(status = UebungsStatus.FERTIG), b), fertig)
        assertEquals(fertig, UebungsListe.dekodieren(UebungsListe.kodieren(fertig)))
    }

    @Test fun neuerSatzLaesstAbgeschlosseneUebungGesperrt() {
        val fertig = UebungsListe.abschliessen(start, 1)
        assertEquals(fertig, UebungsListe.aktivieren(fertig, 1))
    }

    @Test fun autoSperreGenauBeimErreichenDesSatzziels() {
        assertFalse(UebungsListe.erreichtZiel(zielSaetze = 3, arbeitssaetzeVorher = 1, neuerSatzZaehlt = true))
        assertTrue(UebungsListe.erreichtZiel(zielSaetze = 3, arbeitssaetzeVorher = 2, neuerSatzZaehlt = true))
        // Nach „Rückgängig“ sperrt ein vierter Satz nicht erneut.
        assertFalse(UebungsListe.erreichtZiel(zielSaetze = 3, arbeitssaetzeVorher = 3, neuerSatzZaehlt = true))
        assertFalse(UebungsListe.erreichtZiel(zielSaetze = null, arbeitssaetzeVorher = 2, neuerSatzZaehlt = true))
    }

    @Test fun aufwaermsatzZaehltNichtFuersSatzziel() {
        assertFalse(UebungsListe.erreichtZiel(zielSaetze = 3, arbeitssaetzeVorher = 2, neuerSatzZaehlt = false))
    }

    @Test fun abgleichenNachRueckgaengigBehaeltUebungMitGeloggtenSaetzen() {
        // Übung 3 wurde hinzugefügt, ein Satz geloggt, danach „Rückgängig“ auf den Stand (1, 2).
        val nachRueckgaengig = UebungsListe.abgleichen(start, listOf(1L, 3L))
        assertEquals(start + UebungsSlot(3, null), nachRueckgaengig)
    }

    @Test fun aktuelleUebungIstDieErsteAktiveUndSpringtNachDemAbschlussWeiter() {
        val alle = listOf(1L to UebungsStatus.FERTIG, 2L to UebungsStatus.ENTFERNT, 3L to UebungsStatus.AKTIV, 4L to UebungsStatus.AKTIV)
        assertEquals(3L, UebungsListe.aktuelleUebung(alle, gewaehlt = null))
        assertEquals(4L, UebungsListe.aktuelleUebung(alle, gewaehlt = 4))
        assertEquals(1L, UebungsListe.aktuelleUebung(alle, gewaehlt = 1))
    }

    @Test fun aktuelleUebungIgnoriertGewaehlteEntfernteUndFehlendeUebungen() {
        val alle = listOf(1L to UebungsStatus.ERSETZT, 2L to UebungsStatus.AKTIV)
        assertEquals(2L, UebungsListe.aktuelleUebung(alle, gewaehlt = 1))
        assertEquals(2L, UebungsListe.aktuelleUebung(alle, gewaehlt = 99))
        assertNull(UebungsListe.aktuelleUebung(listOf(1L to UebungsStatus.FERTIG).drop(1), gewaehlt = null))
        assertNull(UebungsListe.aktuelleUebung(listOf(5L to UebungsStatus.ENTFERNT), gewaehlt = null))
    }
}
