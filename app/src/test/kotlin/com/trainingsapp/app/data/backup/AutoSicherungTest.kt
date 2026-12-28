package com.trainingsapp.app.data.backup

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AutoSicherungTest {

    private val geloescht = mutableListOf<String>()

    @Test
    fun `faellig ist sie nie gesichert, nach sieben Tagen und bei zurueckgestellter Uhr`() {
        val jetzt = 10 * AUTO_SICHERUNG_ABSTAND_MILLIS
        assertTrue(sicherungFaellig(0, jetzt))
        assertFalse(sicherungFaellig(jetzt - AUTO_SICHERUNG_ABSTAND_MILLIS + 1, jetzt))
        assertTrue(sicherungFaellig(jetzt - AUTO_SICHERUNG_ABSTAND_MILLIS, jetzt))
        assertTrue(sicherungFaellig(jetzt + 1, jetzt))
    }

    @Test
    fun `nach Erfolg bleiben nur die neuesten eigenen Dateien`() = runBlocking {
        val dateien = sichereUndRotiere(listOf("a", "b", "c", "d"), { "e" }, {}, { geloescht += it })
        assertEquals(listOf("b", "c", "d", "e"), dateien)
        assertEquals(listOf("a"), geloescht)
    }

    @Test
    fun `ein fehlgeschlagenes Schreiben loescht nur die neue Datei`() {
        assertThrows(IOException::class.java) {
            runBlocking { sichereUndRotiere(listOf("a", "b", "c", "d"), { "e" }, { throw IOException("voll") }, { geloescht += it }) }
        }
        assertEquals(listOf("e"), geloescht)
    }
}
