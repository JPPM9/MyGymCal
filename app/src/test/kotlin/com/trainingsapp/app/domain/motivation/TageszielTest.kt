package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.Weekday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TageszielTest {

    // Mo 28.09., Di 29.09., Mi 30.09.2026
    private val montag = LocalDate.of(2026, 9, 28)
    private val dienstag = montag.plusDays(1)
    private val mittwoch = montag.plusDays(2)

    private val plan = TrainingPlan(name = "A", wochentage = setOf(Weekday.MONTAG))
    private val fussball = TrainingProfile(ziel = TrainingsZiel.FUSSBALL_ATHLETIK, fussballTage = setOf(Weekday.DIENSTAG))

    @Test
    fun `Plantag will eine Einheit`() {
        val ziel = TageszielRechner.berechne(montag, listOf(plan), null, einheitGemacht = false, aktivMinuten = 45)
        assertEquals(TageszielArt.EINHEIT, ziel.art)
        assertEquals("Einheit machen", ziel.titel)
        // Aktivität allein erfüllt ein Einheiten-Ziel nicht.
        assertFalse(ziel.erreicht)
        assertTrue(TageszielRechner.berechne(montag, listOf(plan), null, einheitGemacht = true, aktivMinuten = 0).erreicht)
    }

    @Test
    fun `Fussballtag will eine eingetragene Aktivitaet`() {
        val offen = TageszielRechner.berechne(dienstag, listOf(plan), fussball, false, 0)
        assertEquals(TageszielArt.AKTIVITAET, offen.art)
        assertEquals("Aktivität eintragen", offen.titel)
        assertFalse(offen.erreicht)
        assertTrue(TageszielRechner.berechne(dienstag, listOf(plan), fussball, false, 5).erreicht)
    }

    @Test
    fun `Fussballtage gelten nur beim Fussball-Ziel`() {
        val ohneZiel = fussball.copy(ziel = TrainingsZiel.KRAFT)
        assertEquals(TageszielArt.RUHETAG, TageszielRechner.art(dienstag, listOf(plan), ohneZiel))
    }

    @Test
    fun `Ruhetag will 20 Minuten Aktivitaet und zeigt den Stand`() {
        val teil = TageszielRechner.berechne(mittwoch, listOf(plan), null, false, 5)
        assertEquals(TageszielArt.RUHETAG, teil.art)
        assertEquals("20 Min. Aktivität", teil.titel)
        assertFalse(teil.erreicht)
        assertEquals("5 von 20 Min.", teil.stand)

        val fertig = TageszielRechner.berechne(mittwoch, listOf(plan), null, false, 20)
        assertTrue(fertig.erreicht)
        assertNull(fertig.stand)
    }

    @Test
    fun `ohne feste Plantage gelten die bevorzugten Tage`() {
        val profil = TrainingProfile(bevorzugteTage = setOf(Weekday.MITTWOCH))
        assertEquals(TageszielArt.EINHEIT, TageszielRechner.art(mittwoch, emptyList(), profil))
        assertEquals(TageszielArt.RUHETAG, TageszielRechner.art(montag, emptyList(), profil))
        // Feste Plantage haben Vorrang vor den bevorzugten Tagen.
        assertEquals(TageszielArt.RUHETAG, TageszielRechner.art(mittwoch, listOf(plan), profil))
    }

    @Test
    fun `eine Einheit erfuellt auch das Ruhetag-Ziel`() {
        assertTrue(TageszielRechner.berechne(mittwoch, emptyList(), null, einheitGemacht = true, aktivMinuten = 0).erreicht)
    }
}
