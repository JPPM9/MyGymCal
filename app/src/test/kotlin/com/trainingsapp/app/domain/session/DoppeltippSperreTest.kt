package com.trainingsapp.app.domain.session

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoppeltippSperreTest {

    @Test
    fun `erster Tipp zaehlt, auch direkt nach dem Geraetestart`() {
        assertTrue(DoppeltippSperre().erlaubt(0))
    }

    @Test
    fun `zweiter Tipp innerhalb der Sperre zaehlt nicht`() {
        val sperre = DoppeltippSperre()
        assertTrue(sperre.erlaubt(1_000))
        assertFalse(sperre.erlaubt(1_044))
        assertFalse(sperre.erlaubt(1_499))
    }

    @Test
    fun `nach der Sperre zaehlt der naechste Satz, abgelehnte Tipps verlaengern sie nicht`() {
        val sperre = DoppeltippSperre()
        assertTrue(sperre.erlaubt(1_000))
        assertFalse(sperre.erlaubt(1_400))
        assertTrue(sperre.erlaubt(1_500))
    }
}
