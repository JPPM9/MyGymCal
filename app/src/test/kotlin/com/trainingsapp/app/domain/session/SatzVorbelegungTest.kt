package com.trainingsapp.app.domain.session

import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.domain.progression.NaechsterSchritt
import org.junit.Assert.assertEquals
import org.junit.Test

class SatzVorbelegungTest {
    private fun satz(kg: Double, wdh: Int, typ: SatzTyp = SatzTyp.NORMAL, dauer: Int? = null) =
        SetEntry(sessionId = 1, exerciseId = 1, exerciseName = "x", satzNummer = 1, gewichtKg = kg, wiederholungen = wdh, satzTyp = typ, dauerSekunden = dauer)

    private val vorschlag = NaechsterSchritt(82.5, 8, "Heute", "weil")
    private val letztesMal = satz(80.0, 8)

    @Test fun ersterSatzNimmtDenVorschlag() {
        assertEquals(82.5 to 8, satzVorbelegung(emptyList(), vorschlag, letztesMal).let { it.gewichtKg to it.wiederholungen })
    }

    @Test fun ohneVorschlagGiltDerErsteArbeitssatzVomLetztenMal() {
        assertEquals(80.0 to 8, satzVorbelegung(emptyList(), null, letztesMal).let { it.gewichtKg to it.wiederholungen })
    }

    @Test fun nachEinemArbeitssatzHeuteWirdDieserWiederholtNichtDerVorschlag() {
        val v = satzVorbelegung(listOf(satz(82.5, 6)), vorschlag, letztesMal)
        assertEquals(82.5 to 6, v.gewichtKg to v.wiederholungen)
    }

    @Test fun aufwaermUndDropSaetzeSindKeinBezug() {
        val heute = listOf(satz(40.0, 10, SatzTyp.AUFWAERMSATZ), satz(60.0, 12, SatzTyp.DROPSATZ))
        val v = satzVorbelegung(heute, vorschlag, letztesMal)
        assertEquals(82.5 to 8, v.gewichtKg to v.wiederholungen)
    }

    @Test fun ohneJedenBezugStartetBeiNullKiloMitStandardWiederholungen() {
        val v = satzVorbelegung(emptyList(), null, null, standardWdh = 12)
        assertEquals(0.0 to 12, v.gewichtKg to v.wiederholungen)
    }

    @Test fun zeitsatzBringtDieDauerMitUndWerteBleibenInDenGrenzen() {
        assertEquals(45, satzVorbelegung(listOf(satz(0.0, 0, dauer = 45)), null, null).dauerSekunden)
        val v = satzVorbelegung(listOf(satz(5000.0, 0)), null, null, standardWdh = 10)
        assertEquals(SatzEingabeRegeln.MAX_GEWICHT_KG, v.gewichtKg, 0.0)
        assertEquals(10, v.wiederholungen)
    }
}
