package com.trainingsapp.app.domain.calories

import org.junit.Assert.assertEquals
import org.junit.Test

class KcalOffenTest {
    @Test fun nochOffen() = assertEquals(2410, kcalOffen(2650, 240))
    @Test fun nichtsGegessen() = assertEquals(2650, kcalOffen(2650, 0))
    @Test fun ueberRichtwertIstNegativ() = assertEquals(-150, kcalOffen(2000, 2150))
}
