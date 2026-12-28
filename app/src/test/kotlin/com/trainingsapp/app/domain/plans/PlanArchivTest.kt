package com.trainingsapp.app.domain.plans

import org.junit.Assert.assertEquals
import org.junit.Test

class PlanArchivTest {

    @Test fun neuerPlanWirdNieArchiviert() {
        assertEquals(listOf(1L, 2L), PlanArchiv.zuArchivieren(listOf(1, 2, 3), neuePlanIds = listOf(3)))
    }

    @Test fun alleVorschlagsPlaeneDerselbenUebernahmeBleiben() {
        // Plan 2 wurde beim Übernehmen aktualisiert (gleichnamig), 4 und 5 neu angelegt.
        assertEquals(listOf(1L), PlanArchiv.zuArchivieren(listOf(1, 2, 4, 5), neuePlanIds = listOf(2, 4, 5)))
    }

    @Test fun ohneAndereAktivePlaeneWirdNichtsArchiviert() {
        assertEquals(emptyList<Long>(), PlanArchiv.zuArchivieren(listOf(7), neuePlanIds = listOf(7)))
    }
}
