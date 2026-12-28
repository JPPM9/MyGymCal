package com.trainingsapp.app.domain.profil

import org.junit.Assert.assertEquals
import org.junit.Test

class BegruessungTest {

    @Test fun grussFolgtDerTageszeit() {
        val erwartet = mapOf(
            4 to "Noch wach", 5 to "Guten Morgen", 10 to "Guten Morgen", 11 to "Hallo", 17 to "Hallo",
            18 to "Guten Abend", 22 to "Guten Abend", 23 to "Noch wach", 0 to "Noch wach",
        )
        erwartet.forEach { (stunde, gruss) -> assertEquals("$stunde Uhr", gruss, begruessung(stunde, "")) }
        assertEquals("Hallo, Alex", begruessung(12, " Alex Muster "))
    }

    @Test fun initialenAusErstemUndLetztemWort() {
        assertEquals("", initialen("  "))
        assertEquals("A", initialen("alex"))
        assertEquals("AM", initialen("Alex von  Muster"))
        assertEquals("\uD83D\uDCAA", initialen("\uD83D\uDCAA"))
    }
}
