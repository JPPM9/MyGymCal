package com.trainingsapp.app.domain.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SupersatzTest {
    private fun u(id: Long, saetze: Int, gruppe: Int? = 1, aktiv: Boolean = true) = SupersatzUebung(id, gruppe, aktiv, saetze)

    @Test fun ersteUebungFuehrtOhnePauseZurZweiten() {
        assertEquals(SupersatzSchritt(2, pause = false), Supersatz.nachSatz(listOf(u(1, 1), u(2, 0)), 1))
    }

    @Test fun nachDerRundeKommtDiePauseUndWiederDieErste() {
        assertEquals(SupersatzSchritt(1, pause = true), Supersatz.nachSatz(listOf(u(1, 1), u(2, 1)), 2))
    }

    @Test fun beginnMitDerZweitenUebungHoltDieErsteNach() {
        assertEquals(SupersatzSchritt(1, pause = false), Supersatz.nachSatz(listOf(u(1, 0), u(2, 1)), 2))
    }

    @Test fun zurueckliegendeUebungHoltMitPausenAuf() {
        assertEquals(SupersatzSchritt(2, pause = true), Supersatz.nachSatz(listOf(u(1, 3), u(2, 1)), 2))
    }

    @Test fun dreiUebungenUndFremdeDazwischen() {
        val liste = listOf(u(1, 1), u(9, 0, gruppe = null), u(2, 1), u(3, 0))
        assertEquals(SupersatzSchritt(3, pause = false), Supersatz.nachSatz(liste, 2))
    }

    @Test fun abgeschlosseneUebungWirdUebersprungen() {
        // Die erste hat ihr Satzziel erreicht: Die zweite fehlt in der Runde noch, danach geht es mit ihr allein weiter.
        assertEquals(SupersatzSchritt(2, pause = false), Supersatz.nachSatz(listOf(u(1, 3, aktiv = false), u(2, 2)), 1))
        assertNull(Supersatz.nachSatz(listOf(u(1, 3, aktiv = false), u(2, 3)), 2))
    }

    @Test fun ohneGruppeOderPartnerGiltDerNormaleAblauf() {
        assertNull(Supersatz.nachSatz(listOf(u(1, 1, gruppe = null), u(2, 0, gruppe = null)), 1))
        assertNull(Supersatz.nachSatz(listOf(u(1, 1), u(2, 0, gruppe = 2)), 1))
    }
}
