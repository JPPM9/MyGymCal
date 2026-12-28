package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.data.local.SeedData
import com.trainingsapp.app.data.model.Ausruestung
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.Trainingserfahrung
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.Weekday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FussballPlanTest {

    private val profil = TrainingProfile(
        ziel = TrainingsZiel.FUSSBALL_ATHLETIK,
        einheitenProWoche = 3,
        erfahrung = Trainingserfahrung.FORTGESCHRITTEN,
        minutenProEinheit = 60,
        ausruestung = Ausruestung.STUDIO,
        fussballTage = setOf(Weekday.DIENSTAG, Weekday.DONNERSTAG),
    )

    private fun vorschlag(p: TrainingProfile) = PlanRecommender.vorschlaege(p).single()

    private val athletikNamen = setOf("Box Jumps", "Sprungkniebeugen", "Broad Jumps", "Kurzsprints (30 m)")

    private fun alleProfile() = sequence {
        for (ausruestung in Ausruestung.entries) for (minuten in TrainingProfile.MINUTEN_OPTIONEN) for (einheiten in 2..6) {
            yield(profil.copy(ausruestung = ausruestung, minutenProEinheit = minuten, einheitenProWoche = einheiten))
        }
    }

    @Test
    fun `Fussballtage Di und Do - keine Einheit an Fussballtagen, keine schweren Beine am Tag davor`() {
        val vorschlag = vorschlag(profil)
        val plan = vorschlag.tage.flatMap { tag -> tag.wochentage.map { it to tag } }
        assertEquals(3, plan.size)
        plan.forEach { (tag, einheit) ->
            assertTrue("${einheit.name} liegt auf einem Fußballtag", tag !in profil.fussballTage)
        }
        plan.filter { (_, einheit) -> einheit.uebungen.any { it.rolle.schwereBeine } }.forEach { (tag, einheit) ->
            assertTrue("${einheit.name} mit schweren Beinen am Tag vor Fußball", Weekday.entries[(tag.ordinal + 1) % 7] !in profil.fussballTage)
        }
        // Konkret für diesen Fall: Oberkörper Mi (vor Fußball, ohne Beine), Beine Fr, Lauf So.
        assertEquals(listOf(Weekday.MITTWOCH), vorschlag.tage.first { it.name == "Kraft Oberkörper" }.wochentage)
        assertEquals(listOf(Weekday.FREITAG), vorschlag.tage.first { it.name == "Kraft Unterkörper" }.wochentage)
        assertEquals(listOf(Weekday.SONNTAG), vorschlag.tage.first { it.name == "Lauf & Intervalle" }.wochentage)
    }

    @Test
    fun `jedes Paar Fussballtage und jede Haeufigkeit werden respektiert`() {
        val tage = Weekday.entries
        for (a in tage.indices) for (b in a + 1 until tage.size) for (einheiten in 2..6) {
            val fussball = setOf(tage[a], tage[b])
            val vorschlag = vorschlag(profil.copy(fussballTage = fussball, einheitenProWoche = einheiten))
            val erwartet = minOf(einheiten, FussballPlan.MAX_EINHEITEN)
            val belegt = vorschlag.tage.flatMap { it.wochentage }
            assertEquals("$fussball $einheiten", erwartet, belegt.size)
            assertEquals("$fussball $einheiten: Tage doppelt belegt", erwartet, belegt.toSet().size)
            vorschlag.tage.forEach { tag ->
                tag.wochentage.forEach { d ->
                    assertTrue("${tag.name} am Fußballtag $d", d !in fussball)
                    if (tag.uebungen.any { it.rolle.schwereBeine }) {
                        assertTrue("${tag.name} mit schweren Beinen am Tag vor Fußball ($d, $fussball)", Weekday.entries[(d.ordinal + 1) % 7] !in fussball)
                    }
                }
            }
        }
    }

    @Test
    fun `drei Fussballtage lassen genug freie Tage - Plan wird gekuerzt statt Fussballtage zu belegen`() {
        val fussball = setOf(Weekday.MONTAG, Weekday.MITTWOCH, Weekday.SAMSTAG)
        val vorschlag = vorschlag(profil.copy(fussballTage = fussball, einheitenProWoche = 6))
        val belegt = vorschlag.tage.flatMap { it.wochentage }
        assertEquals(4, belegt.size)
        assertTrue(belegt.none { it in fussball })
        assertTrue(vorschlag.hinweise.any { it.contains("4 statt 6") })
    }

    @Test
    fun `jede Krafteinheit beginnt mit dem Athletik-Block, auch bei knapper Zeit`() {
        alleProfile().forEach { p ->
            vorschlag(p).tage.filter { !it.name.startsWith("Lauf") }.forEach { tag ->
                val block = tag.uebungen.take(3)
                assertTrue("${tag.name}: ${block.map { it.name }}", block.all { it.name in athletikNamen })
                assertEquals("Kurzsprints (30 m)", block.last().name)
                assertTrue("Block ≈ 10–15 Min.", DauerSchaetzer.minuten(block.map { it.umfang }) in 10..15)
                // Moderates Volumen: Kraftübungen höchstens 3 Sätze.
                assertTrue(tag.uebungen.drop(3).all { it.saetze <= 3 })
            }
        }
    }

    @Test
    fun `genau eine Lauf-Einheit pro Woche`() {
        alleProfile().forEach { p ->
            val laeufe = vorschlag(p).tage.filter { tag -> tag.uebungen.any { it.rolle == UebungsRolle.INTERVALL_LAUF } }
            assertEquals(1, laeufe.sumOf { it.wochentage.size })
            assertEquals("Intervall-Läufe", laeufe.single().uebungen.first().name)
        }
    }

    @Test
    fun `alle Uebungen existieren im Katalog, Zeitubungen zaehlen Sekunden`() {
        val katalog = SeedData.exercises.associateBy { it.name }
        alleProfile().forEach { p ->
            vorschlag(p).tage.forEach { tag ->
                assertEquals(tag.uebungen.size, tag.uebungen.map { it.name }.distinct().size)
                tag.uebungen.forEach { uebung ->
                    val eintrag = katalog[uebung.name]
                    assertTrue("${uebung.name} fehlt im Katalog", eintrag != null)
                    assertEquals("${uebung.name}: Zeitflag passt nicht zum Katalog", eintrag!!.istZeitbasiert, uebung.zeitbasiert)
                    if (eintrag.istZeitbasiert) {
                        assertTrue("${uebung.name}: Sekunden erwartet, ${uebung.wiederholungen}", uebung.wiederholungen.toIntOrNull() != null)
                    }
                }
            }
        }
    }

    @Test
    fun `Begruendung nennt Fussballtage, ohne Angabe kommt ein Hinweis`() {
        assertTrue(vorschlag(profil).begruendung.contains("Di, Do"))
        val ohne = vorschlag(profil.copy(fussballTage = emptySet()))
        assertTrue(ohne.hinweise.any { it.contains("Sporttage") })
        val tage = ohne.tage.flatMap { it.wochentage }
        assertEquals(3, tage.toSet().size)
    }

    @Test
    fun `Wunschtage werden genutzt, solange sie frei sind`() {
        val p = profil.copy(bevorzugteTage = setOf(Weekday.MONTAG, Weekday.MITTWOCH, Weekday.FREITAG, Weekday.DIENSTAG))
        val tage = vorschlag(p).tage.flatMap { it.wochentage }
        assertTrue(Weekday.DIENSTAG !in tage)
        assertTrue(tage.all { it in p.bevorzugteTage })
    }

    @Test
    fun `der allgemeine Generator nutzt keine Fussball-Rollen`() {
        for (ziel in TrainingsZiel.entries - TrainingsZiel.FUSSBALL_ATHLETIK) {
            val p = profil.copy(ziel = ziel, fokus = setOf(com.trainingsapp.app.data.model.MuscleGroup.BEINE, com.trainingsapp.app.data.model.MuscleGroup.BAUCH))
            PlanRecommender.vorschlaege(p).flatMap { it.tage }.flatMap { it.uebungen }
                .forEach { assertTrue("${it.name} nur im Fußball-Plan", !it.rolle.fussball) }
        }
    }

    @Test
    fun `gespeicherte Planuebungen werden wie im Vorschlag geschaetzt`() {
        vorschlag(profil).tage.flatMap { it.uebungen }.forEach {
            assertEquals(it.name, it.umfang, FussballPlan.umfang(it.name, it.saetze, it.pausenSekunden))
        }
    }
}
