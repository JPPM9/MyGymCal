package com.trainingsapp.app.core.designsystem.theme

import com.trainingsapp.app.data.preferences.Akzent
import com.trainingsapp.app.data.preferences.AppDesign
import com.trainingsapp.app.data.preferences.Aussehen
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA (4,5:1) für alle Textfarben jedes Designs mit jedem Akzent, in den Glas-Designs auch über der hellsten und dunkelsten Stelle des Hintergrunds. */
class KontrastTest {

    @Test
    fun alleDesignsMitJedemAkzent() {
        val fehler = AppDesign.entries.flatMap { design ->
            Akzent.entries.flatMap { akzent ->
                listOf(false, true).flatMap { dunkel ->
                    val (farben, ext) = farbenVon(Aussehen(design, akzent), dunkel)
                    pruefe(farben, ext).map { "$design/$akzent/${if (dunkel) "dunkel" else "hell"}: $it" }
                }
            }
        }
        assertTrue(fehler.joinToString("\n"), fehler.isEmpty())
    }

    private fun pruefe(farben: ColorScheme, ext: ExtendedColors): List<String> {
        val fehler = mutableListOf<String>()
        fun paar(name: String, text: Color, flaeche: Color) {
            val (hell, dunkel) = listOf(text.luminance(), flaeche.luminance()).sortedDescending()
            val kontrast = (hell + 0.05f) / (dunkel + 0.05f)
            if (kontrast < 4.5f) fehler += "$name ${"%.2f".format(kontrast)}"
        }
        (ext.lichter + farben.background).forEachIndexed { i, grund ->
            val karten = ext.flaecheFarben.map { it.compositeOver(grund) }
            (karten + grund + ext.flaecheDicht).forEachIndexed { k, flaeche ->
                paar("Text $i/$k", farben.onSurface, flaeche)
                paar("Nebentext $i/$k", farben.onSurfaceVariant, flaeche)
                paar("Akzent $i/$k", farben.primary, flaeche)
                paar("Erfolg $i/$k", ext.success, flaeche)
            }
            karten.forEachIndexed { k, karte ->
                val feld = ext.feld.compositeOver(karte)
                paar("Feld-Text $i/$k", farben.onSurface, feld)
                paar("Feld-Nebentext $i/$k", farben.onSurfaceVariant, feld)
            }
            ext.heroFarben.map { it.compositeOver(grund) }.forEachIndexed { k, hero ->
                paar("Hero $i/$k", ext.onHero, hero)
                paar("Hero-Nebentext $i/$k", ext.onHeroVariant, hero)
            }
        }
        paar("Aktion", ext.onAction, ext.action)
        paar("Knopf", ext.onHeroAction, ext.heroAction)
        paar("Auswahl", farben.onSecondaryContainer, farben.secondaryContainer)
        paar("Akzentfläche", farben.onPrimary, farben.primary)
        return fehler
    }
}
