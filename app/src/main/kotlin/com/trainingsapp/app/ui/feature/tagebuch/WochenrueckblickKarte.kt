package com.trainingsapp.app.ui.feature.tagebuch

import com.trainingsapp.app.core.common.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.trainingsapp.app.core.common.formatVolumen
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.KvZeile
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.domain.nutrition.Wochenrueckblick
import com.trainingsapp.app.domain.nutrition.WochenrueckblickRechner
import kotlin.math.roundToInt

/**
 * Wochenrückblick auf Kalorien und Makros als Tonfläche (die eine der Kalorien-Statistik). Neutral formuliert:
 * Zahlen, Richtwert, Vergleich; keine Farben für „gut“ oder „schlecht“. Auf der Startseite steht nur ein Textbutton.
 */
@Composable
fun WochenrueckblickKarte(rueckblick: Wochenrueckblick, onClick: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(Dimens.SpaceL), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
            AppSectionLabel(
                buildString {
                    append(tr("Wochenrückblick · KW ${rueckblick.kalenderwoche}", "Weekly review · week ${rueckblick.kalenderwoche}"))
                    if (rueckblick.laufend) append(tr(" · läuft noch", " · in progress"))
                },
            )
            Text(
                tr("An ${rueckblick.erfassteTage} von 7 Tagen eingetragen", "Logged on ${rueckblick.erfassteTage} of 7 days"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
            )
            rueckblick.kcalDurchschnitt?.let { kcal ->
                KvZeile(
                    name = tr("Ø pro Tag", "Average per day"),
                    wert = "${kcal.formatVolumen()} kcal",
                    zweitzeile = rueckblick.kcalRichtwert?.let { ziel ->
                        tr("Richtwert ${ziel.toDouble().formatVolumen()} (${WochenrueckblickRechner.vorzeichen(kcal - ziel)})", "Target ${ziel.toDouble().formatVolumen()} (${WochenrueckblickRechner.vorzeichen(kcal - ziel)})")
                    },
                )
            }
            rueckblick.makros.filter { it.tageMitWerten > 0 }.forEach { m ->
                KvZeile(
                    name = m.name,
                    wert = tr("Ø ${m.durchschnittGramm.roundToInt()} g", "avg ${m.durchschnittGramm.roundToInt()} g") + (m.richtwertGramm?.let { " / $it g" } ?: ""),
                    zweitzeile = m.tageImBereich?.let { imBereich ->
                        tr("An $imBereich von ${m.tageMitWerten} ${if (m.tageMitWerten == 1) "Tag" else "Tagen"} im Bereich", "In range on $imBereich of ${m.tageMitWerten} ${if (m.tageMitWerten == 1) "day" else "days"}")
                    },
                )
            }
            rueckblick.vorwoche?.let { v ->
                val zeilen = listOfNotNull(
                    v.kcal?.let { tr("Kalorien", "Calories") to "${WochenrueckblickRechner.vorzeichen(it)} kcal" },
                    v.protein?.let { "Protein" to "${WochenrueckblickRechner.vorzeichen(it)} g" },
                    v.kohlenhydrate?.let { tr("Kohlenhydrate", "Carbs") to "${WochenrueckblickRechner.vorzeichen(it)} g" },
                    v.fett?.let { tr("Fett", "Fat") to "${WochenrueckblickRechner.vorzeichen(it)} g" },
                )
                if (zeilen.isNotEmpty()) {
                    AppSectionLabel(tr("Gegenüber der Vorwoche (Ø je Tag)", "Compared to the previous week (avg per day)"))
                    zeilen.forEach { (name, wert) -> KvZeile(name, wert) }
                }
            }
            rueckblick.hinweise.forEach { hinweis ->
                Text("• $hinweis", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            }
            Text(
                tr("Im Bereich heißt: höchstens ${(WochenrueckblickRechner.TOLERANZ * 100).roundToInt()} % vom Richtwert entfernt. ", "In range means at most ${(WochenrueckblickRechner.TOLERANZ * 100).roundToInt()} % away from the target. ") +
                    tr("Richtwerte, keine medizinische Beratung", "Guidelines, not medical advice"),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}
