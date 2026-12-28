package com.trainingsapp.app.domain.session

import com.trainingsapp.app.data.model.OffeneSession
import com.trainingsapp.app.data.model.WorkoutSession
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class OpenSessionManagerTest {

    private val jetzt = Instant.parse("2026-10-01T18:00:00Z")

    private fun offen(letzterSatzVor: Duration) = OffeneSession(
        session = WorkoutSession(id = 1, startZeit = jetzt.minus(letzterSatzVor).minusSeconds(600)),
        anzahlSaetze = 3,
        letzteAktivitaet = jetzt.minus(letzterSatzVor),
    )

    @Test
    fun `kurz unterbrochenes Training gilt nicht als vergessen`() {
        assertFalse(OpenSessionManager.istVergessen(offen(Duration.ofMinutes(20)), jetzt))
    }

    @Test
    fun `nach mehr als vier Stunden ohne Satz gilt es als vergessen`() {
        assertTrue(OpenSessionManager.istVergessen(offen(Duration.ofHours(5)), jetzt))
    }
}
