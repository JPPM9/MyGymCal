package com.trainingsapp.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MahlzeitTest {
    @Test
    fun zurStundePasstZurTageszeit() {
        val erwartet = mapOf(
            4 to Mahlzeit.SNACKS, 5 to Mahlzeit.FRUEHSTUECK, 10 to Mahlzeit.FRUEHSTUECK, 11 to Mahlzeit.MITTAGESSEN,
            14 to Mahlzeit.MITTAGESSEN, 15 to Mahlzeit.SNACKS, 17 to Mahlzeit.ABENDESSEN, 21 to Mahlzeit.ABENDESSEN, 22 to Mahlzeit.SNACKS,
        )
        assertEquals(erwartet, erwartet.mapValues { Mahlzeit.zurStunde(it.key) })
    }
}
