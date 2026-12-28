package com.trainingsapp.app.domain.health

import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.model.BodyMetricQuelle
import com.trainingsapp.app.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GesundheitsAbgleichTest {
    private val tag = LocalDate.of(2026, 10, 10)

    private fun tage(vararg werte: Long) = werte.mapIndexed { i, w -> tag.plusDays(i.toLong()) to w }.toMap()

    @Test fun schritteSchnittAbDreiTagen() {
        assertNull(GesundheitsAbgleich.durchschnittSchritte(GesundheitsDaten(schritteProTag = tage(8000, 9000))))
        assertEquals(9000, GesundheitsAbgleich.durchschnittSchritte(GesundheitsDaten(schritteProTag = tage(8000, 9000, 10000))))
    }

    @Test fun schritteNullTageUndAusreisserZaehlenNicht() {
        val daten = GesundheitsDaten(schritteProTag = tage(0, 6000, 8000, 10000, 500_000))
        assertEquals(8000, GesundheitsAbgleich.durchschnittSchritte(daten))
    }

    @Test fun schlafIgnoriertKurzeNaechte() {
        val daten = GesundheitsDaten(
            schlafStundenProNacht = mapOf(tag to 7.0, tag.plusDays(1) to 8.0, tag.plusDays(2) to 1.5, tag.plusDays(3) to 6.0),
        )
        assertEquals(7.0, GesundheitsAbgleich.durchschnittSchlaf(daten)!!, 0.001)
    }

    @Test fun zweiAppsMitDerselbenNachtZaehlenNichtDoppelt() {
        val stunden = GesundheitsAbgleich.schlafStunden(
            listOf(Triple(tag, "uhr", 450L), Triple(tag, "handy", 420L), Triple(tag, "uhr", 60L)),
        )
        assertEquals(8.5, stunden.getValue(tag), 0.001)
    }

    @Test fun profilBleibtOhneBelastbareDatenUnveraendert() {
        val profil = UserProfile(schritteProTag = 5000)
        val ergebnis = GesundheitsAbgleich.uebernehmen(profil, GesundheitsDaten(), emptyList())
        assertEquals(profil, ergebnis.profil)
        assertFalse(ergebnis.profilGeaendert)
        assertNull(ergebnis.neuerGewichtsEintrag)
    }

    @Test fun neuestesGewichtWirdEintragUndProfilgewicht() {
        val daten = GesundheitsDaten(gewichte = mapOf(tag to 80.0, tag.plusDays(5) to 79.0))
        val ergebnis = GesundheitsAbgleich.uebernehmen(UserProfile(gewichtKg = 82.0), daten, emptyList())
        val eintrag = ergebnis.neuerGewichtsEintrag!!
        assertEquals(tag.plusDays(5), eintrag.datum)
        assertEquals(BodyMetricQuelle.HEALTH_CONNECT, eintrag.quelle)
        assertEquals(79.0, ergebnis.profil.gewichtKg!!, 0.001)
    }

    @Test fun vorhandenerEintragDesTagesWirdNieUeberschrieben() {
        val daten = GesundheitsDaten(gewichte = mapOf(tag to 80.0))
        val manuell = BodyMetricEntry(datum = tag, gewichtKg = 81.0)
        val ergebnis = GesundheitsAbgleich.uebernehmen(UserProfile(gewichtKg = 81.0), daten, listOf(manuell))
        assertNull(ergebnis.neuerGewichtsEintrag)
        assertEquals(81.0, ergebnis.profil.gewichtKg!!, 0.001)
    }

    @Test fun aeltereMessungZiehtProfilgewichtNichtZurueck() {
        val daten = GesundheitsDaten(gewichte = mapOf(tag to 80.0))
        val neuer = BodyMetricEntry(datum = tag.plusDays(3), gewichtKg = 78.0)
        val ergebnis = GesundheitsAbgleich.uebernehmen(UserProfile(gewichtKg = 78.0), daten, listOf(neuer))
        assertNotNull(ergebnis.neuerGewichtsEintrag)
        assertEquals(78.0, ergebnis.profil.gewichtKg!!, 0.001)
    }

    @Test fun unplausiblesGewichtWirdIgnoriert() {
        val daten = GesundheitsDaten(gewichte = mapOf(tag to 5.0))
        assertTrue(GesundheitsAbgleich.uebernehmen(UserProfile(), daten, emptyList()).neuerGewichtsEintrag == null)
    }
}
