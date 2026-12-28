package com.trainingsapp.app.ui.feature.statistics

import com.trainingsapp.app.core.common.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.core.common.formatVolumen
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.KvZeile
import com.trainingsapp.app.core.designsystem.component.ZahlBlock
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.domain.insights.WochenHinweis
import com.trainingsapp.app.domain.insights.Wochenanalyse
import com.trainingsapp.app.domain.nutrition.WochenrueckblickRechner

/**
 * „Trainingswoche KW n“ als Tonfläche: eine große Zahl (Einheiten), Kennzahlen als Zeilen, darunter die Tipps als
 * Fließtext. Neutral — keine Farben für „gut“ oder „schlecht“.
 */
@Composable
fun WochenanalyseKarte(analyse: Wochenanalyse, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.SpaceL), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
            ZahlBlock(
                label = tr("Trainingswoche KW ${analyse.kalenderwoche}", "Training · week ${analyse.kalenderwoche}") + if (analyse.laufend) tr(" · läuft noch", " · in progress") else "",
                zahl = if (analyse.wochenziel != null) tr("${analyse.einheiten} von ${analyse.wochenziel}", "${analyse.einheiten} of ${analyse.wochenziel}") else "${analyse.einheiten}",
                einheit = if (analyse.einheiten == 1 && analyse.wochenziel == null) tr("Einheit", "workout") else tr("Einheiten", "workouts"),
                zahlStil = MaterialTheme.typography.displayMedium,
            )
            KvZeile(
                name = tr("Sätze", "Sets"),
                wert = "${analyse.saetze}",
                zweitzeile = if (analyse.saetzeVorwoche > 0) tr("Vorwoche ${analyse.saetzeVorwoche}", "Previous week ${analyse.saetzeVorwoche}") else null,
            )
            KvZeile(
                name = tr("Volumen", "Volume"),
                wert = "${analyse.volumenKg.formatVolumen()} kg",
                zweitzeile = analyse.volumenVorwocheKg.takeIf { it > 0 }?.let {
                    tr("${WochenrueckblickRechner.vorzeichen((analyse.volumenKg - it) / it * 100)} % gegenüber der Vorwoche", "${WochenrueckblickRechner.vorzeichen((analyse.volumenKg - it) / it * 100)} % compared to the previous week")
                },
            )
            KvZeile(
                name = tr("Neue Rekorde", "New records"),
                wert = "${analyse.rekorde.size}",
                zweitzeile = analyse.rekorde.takeIf { it.isNotEmpty() }?.joinToString(", "),
            )
            if (analyse.ausdauerMinuten > 0) {
                KvZeile(name = tr("Ausdauer und Athletik", "Endurance and conditioning"), wert = tr("${analyse.ausdauerMinuten} Min.", "${analyse.ausdauerMinuten} min"))
            }
            analyse.hinweise.forEach { HinweisZeile(it) }
        }
    }
}

@Composable
private fun HinweisZeile(hinweis: WochenHinweis) {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Text(hinweis.befund, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
        Text(hinweis.tipp, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
        Text(hinweis.grundlage, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
    }
}
