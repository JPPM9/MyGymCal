package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.model.BodyMetricQuelle
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BodyMetricMergeTest {
    @Test fun renphoImportBehaeltUmfaengeUndNotizen() {
        val tag = LocalDate.of(2026, 12, 1)
        val vorhanden = BodyMetricEntry(id = 5, datum = tag, gewichtKg = 80.0, muskelmasseKg = 60.0, bauchumfangCm = 85.0, notizen = "nüchtern")
        val waage = BodyMetricEntry(datum = tag, gewichtKg = 79.4, koerperfettProzent = 18.0, quelle = BodyMetricQuelle.RENPHO)
        assertEquals(
            vorhanden.copy(gewichtKg = 79.4, koerperfettProzent = 18.0, quelle = BodyMetricQuelle.RENPHO),
            vorhanden.ergaenztUm(waage),
        )
    }
}
