package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.data.local.SeedData
import com.trainingsapp.app.data.model.Ausruestung
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.Trainingserfahrung
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.Weekday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanRecommenderTest {

    private val profil = TrainingProfile(
        ziel = TrainingsZiel.MUSKELAUFBAU,
        einheitenProWoche = 4,
        erfahrung = Trainingserfahrung.FORTGESCHRITTEN,
        minutenProEinheit = 60,
        ausruestung = Ausruestung.STUDIO,
    )

    @Test
    fun `unvollstaendiges Profil liefert keine Vorschlaege`() {
        assertTrue(PlanRecommender.vorschlaege(profil.copy(ziel = null)).isEmpty())
    }

    @Test
    fun `jede Haeufigkeit bekommt passende Vorlagen mit genau so vielen Einheiten`() {
        for (einheiten in 2..6) {
            val vorschlaege = PlanRecommender.vorschlaege(profil.copy(einheitenProWoche = einheiten))
            assertTrue("keine Vorschläge für $einheiten", vorschlaege.isNotEmpty())
            assertTrue(vorschlaege.first().empfohlen)
            vorschlaege.forEach { vorschlag ->
                assertEquals(einheiten, vorschlag.vorlage.einheitenProWoche)
                assertEquals(einheiten, vorschlag.tage.sumOf { it.wochentage.size })
                assertEquals(einheiten, vorschlag.tage.flatMap { it.wochentage }.distinct().size)
            }
        }
    }

    @Test
    fun `vier Einheiten empfehlen Oberkoerper Unterkoerper mit Wechsel`() {
        val vorschlag = PlanRecommender.vorschlaege(profil).first()
        assertEquals(PlanTemplates.OK_UK_4, vorschlag.vorlage)
        val oberkoerper = vorschlag.tage.first { it.name == "Oberkörper" }
        assertEquals(listOf(Weekday.MONTAG, Weekday.DONNERSTAG), oberkoerper.wochentage)
    }

    @Test
    fun `geschaetzte Dauer haelt das Zeitbudget ein`() {
        for (ziel in TrainingsZiel.entries) for (erfahrung in Trainingserfahrung.entries) for (minuten in listOf(45, 60, 90)) {
            for (einheiten in 2..6) {
                val p = profil.copy(ziel = ziel, erfahrung = erfahrung, minutenProEinheit = minuten, einheitenProWoche = einheiten)
                PlanRecommender.vorschlaege(p).forEach { vorschlag ->
                    vorschlag.tage.forEach { tag ->
                        val sekunden = DauerSchaetzer.sekunden(tag.uebungen.map { it.umfang })
                        assertTrue("${tag.name} $ziel $erfahrung $minuten Min.: ${sekunden / 60} Min.", sekunden <= minuten * 60)
                    }
                }
            }
        }
    }

    @Test
    fun `nie mehr als vier Saetze pro Uebung, Einsteiger hoechstens drei`() {
        for (minuten in TrainingProfile.MINUTEN_OPTIONEN) for (einheiten in 2..6) {
            val p = profil.copy(minutenProEinheit = minuten, einheitenProWoche = einheiten, fokus = setOf(MuscleGroup.BRUST, MuscleGroup.SCHULTERN))
            PlanRecommender.vorschlaege(p.copy(erfahrung = Trainingserfahrung.ERFAHREN)).flatMap { it.tage }.flatMap { it.uebungen }
                .forEach { assertTrue("${it.name}: ${it.saetze}", it.saetze <= PlanRecommender.MAX_SAETZE) }
            PlanRecommender.vorschlaege(p.copy(erfahrung = Trainingserfahrung.EINSTEIGER)).flatMap { it.tage }.flatMap { it.uebungen }
                .forEach { assertTrue("${it.name}: ${it.saetze}", it.saetze <= 3) }
        }
    }

    @Test
    fun `45 Minuten Ganzkoerper ergibt vier bis sechs Uebungen mit hoechstens vier Saetzen`() {
        // Der Fall aus dem Gym: Erfahren, Muskelaufbau, Fokus Brust/Schultern — vorher 5 × 5 Sätze in „45“ Minuten.
        val p = profil.copy(einheitenProWoche = 2, minutenProEinheit = 45, erfahrung = Trainingserfahrung.ERFAHREN, fokus = setOf(MuscleGroup.BRUST, MuscleGroup.SCHULTERN))
        val ganzkoerperA = PlanRecommender.vorschlaege(p).first { it.vorlage == PlanTemplates.GANZKOERPER_AB }.tage.first()
        assertTrue(ganzkoerperA.uebungen.size in 4..6)
        assertTrue(ganzkoerperA.geschaetzteMinuten <= 45)
        assertTrue(ganzkoerperA.uebungen.sumOf { it.saetze } in 13..17)
        // Der Fokus wirkt auch bei knapper Zeit: Brust und Schultern bekommen ihren vierten Satz.
        assertEquals(4, ganzkoerperA.uebungen.first { it.rolle == UebungsRolle.HORIZONTAL_DRUECKEN }.saetze)
        assertEquals(4, ganzkoerperA.uebungen.first { it.rolle == UebungsRolle.VERTIKAL_DRUECKEN }.saetze)
    }

    @Test
    fun `mehr Zeit gibt mehr Umfang, langsameres Tempo weniger`() {
        fun saetze(minuten: Int, tempo: Tempo = TrainingsTempo.RICHTWERT) =
            PlanRecommender.vorschlaege(profil.copy(minutenProEinheit = minuten), tempo).first().tage.sumOf { tag -> tag.uebungen.sumOf { it.saetze } }
        assertTrue(saetze(30) < saetze(45))
        assertTrue(saetze(45) < saetze(60))
        assertTrue(saetze(60, Tempo(1.4, 5)) < saetze(60))
    }

    @Test
    fun `geschaetzte Minuten beruecksichtigen das eigene Tempo`() {
        val langsam = PlanRecommender.vorschlaege(profil, Tempo(1.3, 4)).first().tage.first()
        val sekunden = DauerSchaetzer.sekunden(langsam.uebungen.map { it.umfang }, 1.3)
        assertEquals(Math.round(sekunden / 60.0).toInt(), langsam.geschaetzteMinuten)
        assertTrue(langsam.geschaetzteMinuten <= 60)
    }

    @Test
    fun `alle vorgeschlagenen Uebungen existieren im Standard-Katalog und sind je Tag eindeutig`() {
        val katalog = SeedData.exercises.map { it.name }.toSet()
        for (ausruestung in Ausruestung.entries) for (einheiten in 2..6) {
            PlanRecommender.vorschlaege(profil.copy(ausruestung = ausruestung, einheitenProWoche = einheiten)).forEach { vorschlag ->
                vorschlag.tage.forEach { tag ->
                    tag.uebungen.forEach { assertTrue("${it.name} fehlt im Katalog", it.name in katalog) }
                    assertEquals(tag.uebungen.size, tag.uebungen.map { it.name }.distinct().size)
                    assertTrue("${tag.name} ohne Übungen ($ausruestung)", tag.uebungen.size >= 3)
                }
            }
        }
    }

    @Test
    fun `Eigengewicht nutzt keine Geraete`() {
        val vorschlag = PlanRecommender.vorschlaege(profil.copy(ausruestung = Ausruestung.EIGENGEWICHT)).first()
        val namen = vorschlag.tage.flatMap { tag -> tag.uebungen.map { it.name } }
        assertTrue("Liegestütze" in namen)
        assertTrue(namen.none { it.contains("Langhantel") || it.contains("Kabelzug") || it == "Beinpresse" })
    }

    @Test
    fun `Ziel bestimmt Satzschema und Pause`() {
        val kraft = PlanRecommender.vorschlaege(profil.copy(ziel = TrainingsZiel.KRAFT)).first()
        val kniebeuge = kraft.tage.flatMap { it.uebungen }.first { it.rolle == UebungsRolle.KNIEBEUGE }
        assertEquals(4, kniebeuge.saetze)
        assertEquals("4–6", kniebeuge.wiederholungen)
        assertEquals(180, kniebeuge.pausenSekunden)
        // Ergänzungsübungen brauchen auch beim Krafttraining keine drei Minuten Pause.
        assertTrue(kraft.tage.flatMap { it.uebungen }.filterNot { it.rolle.grunduebung }.all { it.pausenSekunden == 90 })
        val fitness = PlanRecommender.vorschlaege(profil.copy(ziel = TrainingsZiel.FITNESS)).first()
        assertTrue(fitness.tage.flatMap { it.uebungen }.all { it.pausenSekunden == 60 })
    }

    @Test
    fun `Fokus bekommt zuerst die Zusatzsaetze und ergaenzt fehlende Muskelgruppen`() {
        // 55 Minuten: Für Oberkörper reicht die Zeit für genau einen Zusatzsatz.
        val knapp = profil.copy(minutenProEinheit = 55)
        fun schulterSaetze(p: TrainingProfile) = PlanRecommender.vorschlaege(p).first()
            .tage.first { it.name == "Oberkörper" }.uebungen.first { it.rolle == UebungsRolle.VERTIKAL_DRUECKEN }.saetze
        assertEquals(3, schulterSaetze(knapp))
        assertEquals(4, schulterSaetze(knapp.copy(fokus = setOf(MuscleGroup.SCHULTERN))))

        // Bei 30 Minuten fällt Bauch weg — mit Fokus ersetzt er eine Ergänzungsübung.
        val kurz = profil.copy(minutenProEinheit = 30)
        val ohneBauch = PlanRecommender.vorschlaege(kurz).first()
        assertTrue(ohneBauch.tage.none { tag -> tag.uebungen.any { it.rolle.muskelgruppe == MuscleGroup.BAUCH } })
        val mitBauch = PlanRecommender.vorschlaege(kurz.copy(fokus = setOf(MuscleGroup.BAUCH))).first()
        assertTrue(mitBauch.tage.any { tag -> tag.uebungen.any { it.rolle.muskelgruppe == MuscleGroup.BAUCH } })
    }

    @Test
    fun `Wunschtage werden gleichmaessig genutzt und bei Bedarf aufgefuellt`() {
        val alle = Weekday.entries.toSet()
        assertEquals(
            listOf(Weekday.MONTAG, Weekday.MITTWOCH, Weekday.FREITAG),
            PlanRecommender.verteileWochentage(3, setOf(Weekday.MONTAG, Weekday.MITTWOCH, Weekday.FREITAG)),
        )
        assertEquals(3, PlanRecommender.verteileWochentage(3, alle).size)
        val aufgefuellt = PlanRecommender.verteileWochentage(3, setOf(Weekday.SAMSTAG))
        assertEquals(3, aufgefuellt.size)
        assertTrue(Weekday.SAMSTAG in aufgefuellt)
    }
}
