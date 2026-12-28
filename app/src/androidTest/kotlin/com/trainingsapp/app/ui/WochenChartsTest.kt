package com.trainingsapp.app.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trainingsapp.app.domain.statistics.WochenWert
import com.trainingsapp.app.ui.feature.statistics.charts.WochenBalkenChart
import com.trainingsapp.app.ui.feature.statistics.charts.WochenLinienChart
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Zeitraum-Chips in den Statistiken: dieselben Diagramme bekommen nacheinander kürzere und längere Reihen.
 * Ohne Compose-Testregel, weil deren Espresso auf neueren Android-Versionen nicht läuft.
 */
@RunWith(AndroidJUnit4::class)
class WochenChartsTest {

    private fun wochen(anzahl: Int) =
        List(anzahl) { WochenWert(LocalDate.of(2026, 1, 5).plusWeeks(it.toLong()), 1000.0 + it) }

    @Test
    fun wechselDesZeitraumsStuerztNichtAb() {
        var anzahl by mutableIntStateOf(52)
        ActivityScenario.launch(ComponentActivity::class.java).use { szene ->
            szene.onActivity {
                it.setContent {
                    MaterialTheme {
                        Column {
                            WochenBalkenChart(wochen(anzahl))
                            WochenLinienChart(wochen(anzahl))
                        }
                    }
                }
            }
            for (naechste in listOf(4, 52, 12, 104, 1, 52)) {
                // Vico baut sein Modell im Hintergrund auf; erst danach ist der Wechsel der Fall, der abstürzt.
                Thread.sleep(1500)
                szene.onActivity { anzahl = naechste }
                InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            }
            Thread.sleep(1500)
        }
    }
}
