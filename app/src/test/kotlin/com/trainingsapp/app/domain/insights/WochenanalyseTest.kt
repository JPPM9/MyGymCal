package com.trainingsapp.app.domain.insights

import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WochenanalyseTest {

    // Donnerstag; die zuletzt abgeschlossene Woche ist Mo 21.09. – So 27.09. (KW 39), die davor KW 38.
    private val heute = LocalDate.of(2026, 10, 1)
    private val montag = LocalDate.of(2026, 9, 21)

    private val uebungen = listOf(
        uebung(1, "Bankdrücken", MuscleGroup.BRUST),
        uebung(2, "Schrägbankdrücken", MuscleGroup.BRUST),
        uebung(3, "Kniebeuge", MuscleGroup.BEINE),
        uebung(4, "Rudern", MuscleGroup.RUECKEN),
        uebung(5, "Plank", MuscleGroup.BAUCH, zeit = true),
    ).associateBy { it.id }

    private fun uebung(id: Long, name: String, gruppe: MuscleGroup, zeit: Boolean = false) =
        Exercise(id = id, name = name, muskelgruppe = gruppe, kategorie = ExerciseCategory.FREIHANTEL, istZeitbasiert = zeit)

    /** [woche] relativ zur ausgewerteten Woche: 0 = diese, −1 = Vorwoche, −2 … */
    private fun tag(woche: Int, offset: Long = 0): LocalDate = montag.plusWeeks(woche.toLong()).plusDays(offset)

    private fun einheit(id: Long, woche: Int, offset: Long = 0) = WorkoutSession(
        id = id,
        startZeit = tag(woche, offset).atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant(),
        istAbgeschlossen = true,
    )

    private fun satz(session: Long, uebung: Long, kg: Double, wdh: Int, typ: SatzTyp = SatzTyp.NORMAL, dauer: Int? = null) = SetEntry(
        sessionId = session,
        exerciseId = uebung,
        exerciseName = uebungen.getValue(uebung).name,
        satzNummer = 1,
        gewichtKg = kg,
        wiederholungen = wdh,
        dauerSekunden = dauer,
        satzTyp = typ,
    )

    private fun saetze(session: Long, uebung: Long, anzahl: Int, kg: Double = 50.0, wdh: Int = 10) =
        List(anzahl) { satz(session, uebung, kg, wdh) }

    private fun analyse(
        sessions: List<WorkoutSession>,
        sets: List<SetEntry>,
        aktivitaeten: List<Aktivitaet> = emptyList(),
        ziel: Wochenziel? = null,
        plan: Set<MuscleGroup> = MuscleGroup.entries.toSet(),
        trainingsZiel: TrainingsZiel? = null,
        tagHeute: LocalDate = heute,
    ) = WochenanalyseRechner.berechne(sessions, sets, uebungen, aktivitaeten, ziel, plan, trainingsZiel, tagHeute)

    private fun aktivitaet(sportart: Sportart, minuten: Int, woche: Int = 0, offset: Long = 2) =
        Aktivitaet(datum = tag(woche, offset), sportart = sportart, minuten = minuten)

    private fun hinweise(a: Wochenanalyse?, art: WochenHinweisArt) = a!!.hinweise.filter { it.art == art }

    @Test
    fun `im Defizit nennt der Rueckgang das Abnehmtempo`() {
        val sessions = listOf(einheit(1, -1), einheit(2, 0))
        val sets = saetze(1, 1, 3, kg = 100.0) + saetze(2, 1, 3, kg = 80.0)
        fun tipp(defizit: Boolean) = hinweise(
            WochenanalyseRechner.berechne(sessions, sets, uebungen, emptyList(), null, emptySet(), null, heute, imDefizit = defizit),
            WochenHinweisArt.RUECKGANG,
        ).single().tipp
        assert("Defizit" in tipp(true))
        assert("Defizit" !in tipp(false))
    }

    @Test
    fun `ohne Trainings gibt es keine Analyse`() {
        assertNull(analyse(emptyList(), emptyList()))
    }

    @Test
    fun `leere Woche zaehlt null Einheiten und nennt das Wochenziel`() {
        val a = analyse(listOf(einheit(1, -3)), saetze(1, 1, 3), ziel = Wochenziel(3, "aus deinem Trainingsprofil"))!!
        assertEquals(0, a.einheiten)
        assertEquals(0, a.saetze)
        assertEquals(3, a.wochenziel)
        assertEquals("0 von 3 Einheiten geschafft.", hinweise(a, WochenHinweisArt.WOCHENZIEL).single().befund)
    }

    @Test
    fun `Steigerung je Muskelgruppe mit Zahlen und Tipp`() {
        val a = analyse(
            listOf(einheit(1, -1), einheit(2, 0)),
            listOf(satz(1, 1, 80.0, 5), satz(2, 1, 85.0, 5)),
        )
        val h = hinweise(a, WochenHinweisArt.STAERKE).single()
        assertEquals("Brust: +6 % (Bankdrücken, 1RM 93 → 99 kg).", h.befund)
        assertEquals("Weiter so: diese Woche +2,5 kg im ersten Satz.", h.tipp)
        assertTrue(h.grundlage.contains("KW 39 gegenüber KW 38"))
    }

    @Test
    fun `laufende Woche empfiehlt Steigerung fuer naechste Woche`() {
        val a = analyse(
            listOf(einheit(1, -1), einheit(2, 0)),
            listOf(satz(1, 1, 80.0, 5), satz(2, 1, 85.0, 5)),
            tagHeute = tag(0, 6),
        )
        val h = hinweise(a, WochenHinweisArt.STAERKE).single()
        assertEquals("Weiter so: nächste Woche +2,5 kg im ersten Satz.", h.tipp)
    }

    @Test
    fun `Rueckgang wird neutral benannt`() {
        val a = analyse(
            listOf(einheit(1, -1), einheit(2, 0)),
            listOf(satz(1, 4, 100.0, 5), satz(2, 4, 95.0, 5)),
        )
        val h = hinweise(a, WochenHinweisArt.RUECKGANG).single()
        assertEquals("Rücken: −5 % (Rudern, 1RM 117 → 111 kg).", h.befund)
        assertTrue(hinweise(a, WochenHinweisArt.STAERKE).isEmpty())
    }

    @Test
    fun `eine Uebung braucht mindestens 3 Prozent, zwei Uebungen genuegt eine kleine Aenderung`() {
        val sessions = listOf(einheit(1, -1), einheit(2, 0))
        val eine = analyse(sessions, listOf(satz(1, 1, 80.0, 5), satz(2, 1, 81.0, 5)))
        assertTrue(hinweise(eine, WochenHinweisArt.STAERKE).isEmpty())

        val zwei = analyse(
            sessions,
            listOf(satz(1, 1, 80.0, 5), satz(1, 2, 60.0, 5), satz(2, 1, 81.0, 5), satz(2, 2, 61.0, 5)),
        )
        val h = hinweise(zwei, WochenHinweisArt.STAERKE).single()
        assertTrue(h.befund.startsWith("Brust: +1 % (Ø aus 2 Übungen"))
    }

    @Test
    fun `Aufwaermsaetze, Zeitsaetze und nicht gemeinsam trainierte Uebungen zaehlen nicht zur Staerke`() {
        val a = analyse(
            listOf(einheit(1, -1), einheit(2, 0)),
            listOf(
                satz(1, 1, 80.0, 5), satz(2, 1, 80.0, 5), satz(2, 1, 120.0, 5, SatzTyp.AUFWAERMSATZ),
                satz(1, 5, 0.0, 0, dauer = 30), satz(2, 5, 0.0, 0, dauer = 60),
                satz(2, 3, 100.0, 5),
            ),
        )
        assertTrue(hinweise(a, WochenHinweisArt.STAERKE).isEmpty())
        assertTrue(hinweise(a, WochenHinweisArt.RUECKGANG).isEmpty())
    }

    @Test
    fun `vernachlaessigte Gruppe nennt Saetze und Schnitt`() {
        val sessions = (1L..4L).map { einheit(it, -it.toInt()) } + einheit(10, 0)
        val sets = (1L..4L).flatMap { saetze(it, 3, 12) } + saetze(10, 3, 4) + saetze(10, 1, 10) + (1L..4L).flatMap { saetze(it, 1, 10) }
        val a = analyse(sessions, sets, plan = setOf(MuscleGroup.BEINE, MuscleGroup.BRUST))
        val h = hinweise(a, WochenHinweisArt.VERNACHLAESSIGT).single()
        assertEquals("Beine: letzte Woche weniger Training (4 statt Ø 12 Sätze).", h.befund)
        assertTrue(h.tipp.contains("zusätzliche Einheit"))
    }

    @Test
    fun `Gruppe ohne Saetze in der Woche und Gruppen ausserhalb der Plaene`() {
        val sessions = (1L..4L).map { einheit(it, -it.toInt()) } + einheit(10, 0)
        val sets = (1L..4L).flatMap { saetze(it, 3, 8) + saetze(it, 4, 8) } + saetze(10, 1, 10)
        val a = analyse(sessions, sets, plan = setOf(MuscleGroup.BEINE, MuscleGroup.BRUST))
        // Rücken wurde ebenfalls vernachlässigt, steht aber in keinem aktiven Plan.
        assertEquals(
            listOf("Beine: letzte Woche kein Training (Ø 8 Sätze in den 4 Wochen davor)."),
            hinweise(a, WochenHinweisArt.VERNACHLAESSIGT).map { it.befund },
        )
    }

    @Test
    fun `Sonntag nutzt diese Woche fuer die laufende Woche`() {
        val sessions = (1L..4L).map { einheit(it, -it.toInt()) } + einheit(10, 0)
        val sets = (1L..4L).flatMap { saetze(it, 3, 8) } + saetze(10, 1, 10)
        val a = analyse(sessions, sets, plan = setOf(MuscleGroup.BEINE, MuscleGroup.BRUST), tagHeute = tag(0, 6))
        assertEquals(
            listOf("Beine: diese Woche kein Training (Ø 8 Sätze in den 4 Wochen davor)."),
            hinweise(a, WochenHinweisArt.VERNACHLAESSIGT).map { it.befund },
        )
    }

    @Test
    fun `Gruppe ohne Vorgeschichte wird nicht als vernachlaessigt gemeldet`() {
        val a = analyse(listOf(einheit(10, 0)), saetze(10, 1, 10), plan = setOf(MuscleGroup.BEINE, MuscleGroup.BRUST))
        assertTrue(hinweise(a, WochenHinweisArt.VERNACHLAESSIGT).isEmpty())
    }

    @Test
    fun `Wochenziel erreicht und nicht erreicht`() {
        val ziel = Wochenziel(2, "aus deinem Trainingsprofil")
        val erreicht = analyse(listOf(einheit(1, 0), einheit(2, 0, 2)), emptyList(), ziel = ziel)
        assertEquals(
            "Du hast dein Wochenziel erreicht (2 von 2 Einheiten).",
            hinweise(erreicht, WochenHinweisArt.WOCHENZIEL).single().befund,
        )
        val offen = analyse(listOf(einheit(1, 0)), emptyList(), ziel = ziel)
        assertEquals("1 von 2 Einheiten geschafft.", hinweise(offen, WochenHinweisArt.WOCHENZIEL).single().befund)
    }

    @Test
    fun `Fussball-Ziel ohne Lauf bekommt den Ausdauerhinweis, mit Lauf nicht`() {
        val sessions = listOf(einheit(1, 0))
        val nurFussball = analyse(
            sessions, emptyList(), listOf(aktivitaet(Sportart.FUSSBALL, 90)),
            trainingsZiel = TrainingsZiel.FUSSBALL_ATHLETIK,
        )
        assertEquals(1, hinweise(nurFussball, WochenHinweisArt.AUSDAUER).size)
        assertEquals(90, nurFussball!!.ausdauerMinuten)

        val mitLauf = analyse(
            sessions, emptyList(), listOf(aktivitaet(Sportart.FUSSBALL, 90), aktivitaet(Sportart.JOGGEN, 30, offset = 4)),
            trainingsZiel = TrainingsZiel.FUSSBALL_ATHLETIK,
        )
        assertTrue(hinweise(mitLauf, WochenHinweisArt.AUSDAUER).isEmpty())
        assertEquals(120, mitLauf!!.ausdauerMinuten)

        val anderesZiel = analyse(sessions, emptyList(), trainingsZiel = TrainingsZiel.MUSKELAUFBAU)
        assertTrue(hinweise(anderesZiel, WochenHinweisArt.AUSDAUER).isEmpty())
    }

    @Test
    fun `Aktivitaeten ausserhalb der Woche und Sonstiges zaehlen nicht zu den Ausdauerminuten`() {
        val a = analyse(
            listOf(einheit(1, 0)), emptyList(),
            listOf(aktivitaet(Sportart.JOGGEN, 40, woche = -1), aktivitaet(Sportart.TENNIS, 60), aktivitaet(Sportart.RADFAHREN, 25)),
        )
        assertEquals(25, a!!.ausdauerMinuten)
    }

    @Test
    fun `Woche beginnt am Montag, am Montag wird die gerade beendete Woche ausgewertet`() {
        val sonntagDavor = einheit(1, -1, 6)
        val montagWoche = einheit(2, 0)
        val sonntag = einheit(3, 0, 6)
        val folgemontag = einheit(4, 1)
        val sessions = listOf(sonntagDavor, montagWoche, sonntag, folgemontag)

        val amMontag = analyse(sessions, emptyList(), tagHeute = tag(1))!!
        assertEquals(tag(0), amMontag.wochenStart)
        assertEquals(2, amMontag.einheiten)
        assertEquals(false, amMontag.laufend)

        val amSonntag = analyse(sessions.dropLast(1), emptyList(), tagHeute = tag(0, 6))!!
        assertEquals(tag(0), amSonntag.wochenStart)
        assertEquals(2, amSonntag.einheiten)
        assertEquals(true, amSonntag.laufend)
        assertEquals(39, amSonntag.kalenderwoche)
    }

    @Test
    fun `Saetze und Volumen gegenueber der Vorwoche ohne Aufwaermsaetze`() {
        val a = analyse(
            listOf(einheit(1, -1), einheit(2, 0)),
            listOf(satz(1, 1, 50.0, 10), satz(2, 1, 60.0, 10), satz(2, 1, 20.0, 10, SatzTyp.AUFWAERMSATZ)),
        )!!
        assertEquals(1, a.saetze)
        assertEquals(1, a.saetzeVorwoche)
        assertEquals(600.0, a.volumenKg, 0.001)
        assertEquals(500.0, a.volumenVorwocheKg, 0.001)
    }

    @Test
    fun `Rekord nur bei frueheren Daten`() {
        val sessions = listOf(einheit(1, -1), einheit(2, 0))
        val a = analyse(
            sessions,
            listOf(satz(1, 1, 80.0, 5), satz(2, 1, 85.0, 5), satz(2, 3, 100.0, 5)),
        )!!
        // Bankdrücken schlägt die Vorwoche; Kniebeuge war vorher nie dran und ist deshalb kein Rekord.
        assertEquals(listOf("Bankdrücken"), a.rekorde)
    }

    @Test
    fun `hoechstens fuenf Aussagen, nach Prioritaet`() {
        val sessions = (1L..4L).map { einheit(it, -it.toInt()) } + einheit(10, 0)
        val sets = (1L..4L).flatMap { saetze(it, 3, 12) + saetze(it, 1, 12) + saetze(it, 2, 12) + saetze(it, 4, 8) } +
            // Brust und Rücken: Stärke
            listOf(satz(1, 1, 80.0, 5), satz(10, 1, 90.0, 5), satz(1, 4, 100.0, 5), satz(10, 4, 90.0, 5))
        val a = analyse(
            sessions, sets,
            aktivitaeten = emptyList(),
            ziel = Wochenziel(3, "aus deinem Trainingsprofil"),
            plan = setOf(MuscleGroup.BEINE, MuscleGroup.BRUST, MuscleGroup.RUECKEN),
            trainingsZiel = TrainingsZiel.FUSSBALL_ATHLETIK,
        )
        assertNotNull(a)
        val arten = a!!.hinweise.map { it.art }
        assertEquals(WochenanalyseRechner.MAX_HINWEISE, arten.size)
        assertEquals(arten.sortedBy { it.ordinal }, arten)
        assertEquals(WochenHinweisArt.WOCHENZIEL, arten.first())
        // Die größte Steigerung bleibt erhalten; dafür weicht der letzte Hinweis zum Verbesserungspotenzial.
        assertEquals(WochenHinweisArt.STAERKE, arten.last())
        assertTrue(WochenHinweisArt.AUSDAUER !in arten)
        assertTrue(WochenHinweisArt.RUECKGANG in arten)
    }
}
