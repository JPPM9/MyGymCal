package com.trainingsapp.app.domain.session

import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.data.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AufwaermErkennungTest {

    private var naechsteId = 1L

    private fun satz(nr: Int, kg: Double, wdh: Int, typ: SatzTyp = SatzTyp.NORMAL, session: Long = 2) = SetEntry(
        id = naechsteId++,
        sessionId = session,
        exerciseId = 1,
        exerciseName = "Bankdrücken (Langhantel)",
        satzNummer = nr,
        gewichtKg = kg,
        wiederholungen = wdh,
        timestamp = Instant.EPOCH.plusSeconds(session * 86_400 + nr * 180L),
        satzTyp = typ,
    )

    private fun verdacht(heute: List<SetEntry>, vorher: List<SetEntry> = emptyList(), bestaetigt: Set<String> = emptySet()) =
        AufwaermErkennung.verdaechtige(heute, vorher, bestaetigt).map { it.satzNummer }

    @Test
    fun `leichter Satz vor dem Arbeitssatz faellt auf, sobald der schwere folgt`() {
        // Der Fall aus dem Gym: 40 × 12 vor 70 × 10.
        val satz1 = satz(1, 40.0, 12)
        assertTrue(verdacht(listOf(satz1)).isEmpty())
        assertEquals(listOf(1), verdacht(listOf(satz1, satz(2, 70.0, 10))))
    }

    @Test
    fun `mit Vortraining faellt der leichte Satz schon als erster auf`() {
        val vorher = listOf(satz(1, 70.0, 10, session = 1), satz(2, 70.0, 9, session = 1))
        assertEquals(listOf(1), verdacht(listOf(satz(1, 40.0, 12)), vorher))
    }

    @Test
    fun `ansteigende Arbeitssaetze und normales Training bleiben unangetastet`() {
        assertTrue(verdacht(listOf(satz(1, 60.0, 8), satz(2, 70.0, 8), satz(3, 80.0, 6))).isEmpty())
        assertTrue(verdacht(listOf(satz(1, 70.0, 10), satz(2, 70.0, 9), satz(3, 70.0, 8))).isEmpty())
    }

    @Test
    fun `nur der Anfang zaehlt - Drop-Saetze und leichte Saetze danach nicht`() {
        val heute = listOf(satz(1, 30.0, 12), satz(2, 50.0, 8), satz(3, 30.0, 12), satz(4, 25.0, 12, SatzTyp.DROPSATZ))
        assertEquals(listOf(1), verdacht(heute))
    }

    @Test
    fun `bereits markierte Aufwaermsaetze und Koerpergewicht loesen nichts aus`() {
        val markiert = listOf(satz(1, 40.0, 12, SatzTyp.AUFWAERMSATZ), satz(2, 50.0, 10, SatzTyp.AUFWAERMSATZ), satz(3, 80.0, 8))
        assertTrue(verdacht(markiert).isEmpty())
        assertTrue(verdacht(listOf(satz(1, 0.0, 12), satz(2, 0.0, 10))).isEmpty())
    }

    @Test
    fun `mehrere Aufwaermsaetze werden gemeinsam erkannt`() {
        assertEquals(listOf(1, 2), verdacht(listOf(satz(1, 20.0, 12), satz(2, 40.0, 8), satz(3, 70.0, 10))))
    }

    @Test
    fun `ein bestaetigter Arbeitssatz beendet den Verdacht fuer die Uebung`() {
        // Bewusst leichter Tag: 45 kg statt 70 kg — einmal „Nein“ genügt für alle folgenden Sätze.
        val vorher = listOf(satz(1, 70.0, 10, session = 1))
        val satz1 = satz(1, 45.0, 10)
        val heute = listOf(satz1, satz(2, 45.0, 10), satz(3, 45.0, 10))
        assertEquals(listOf(1, 2, 3), verdacht(heute, vorher))
        assertTrue(verdacht(heute, vorher, setOf(AufwaermErkennung.schluessel(satz1))).isEmpty())
    }
}
