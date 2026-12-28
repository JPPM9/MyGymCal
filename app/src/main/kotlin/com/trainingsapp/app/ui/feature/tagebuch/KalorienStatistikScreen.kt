package com.trainingsapp.app.ui.feature.tagebuch

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.component.AppGruppe
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.common.formatVolumen
import com.trainingsapp.app.core.designsystem.component.AppBalken
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AuswahlChip
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.KvZeile
import com.trainingsapp.app.domain.calories.AktivitaetsSumme
import com.trainingsapp.app.domain.calories.VerbrauchsVergleich
import com.trainingsapp.app.core.designsystem.component.TextAktion
import com.trainingsapp.app.core.designsystem.component.ZahlBlock
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.designsystem.theme.numberHero
import com.trainingsapp.app.core.designsystem.theme.numberSmall
import com.trainingsapp.app.domain.nutrition.MakroVerteilung
import com.trainingsapp.app.domain.nutrition.WochenUebersicht
import com.trainingsapp.app.domain.statistics.StatistikZeitraum
import com.trainingsapp.app.ui.feature.statistics.charts.WochenBalkenChart
import java.time.temporal.IsoFields
import kotlin.math.abs
import kotlin.math.roundToInt

private fun Double.kcalText() = "${formatVolumen()} kcal"

/**
 * Kalorien-Statistik: was in der Woche und über die Wochen eingetragen wurde. Durchschnitte laufen nur über Tage mit
 * Einträgen; die Texte beschreiben, ohne zu bewerten. Eine Tonfläche (Wochenrückblick), sonst nur Abstand.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KalorienStatistikScreen(
    uiState: KalorienStatistikUiState,
    umschalter: @Composable () -> Unit,
    onZeitraumChange: (StatistikZeitraum) -> Unit,
    onZumTagebuch: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    AppTopBar(title = tr("Kalorien", "Calories"))
                    Box(Modifier.padding(horizontal = Dimens.ScreenPadding).padding(bottom = Dimens.SpaceXs)) { umschalter() }
                }
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceL),
            ) {
                if (uiState.geladen && !uiState.hatDaten) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                            Text(
                                tr("Noch keine Statistik", "No statistics yet"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.onSurface,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                tr("Sobald du im Tagebuch Mahlzeiten einträgst, siehst du hier, wie sich deine Woche und die letzten Wochen entwickeln.", "When you log meals in the diary, you see here how your week and the last weeks develop."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                            TextAktion(tr("Zum Tagebuch", "To the diary"), onClick = onZumTagebuch)
                        }
                    }
                } else if (uiState.woche != null) {
                    item { WochenZahl(uiState.woche) }
                    item { WochenPaar(uiState.woche, uiState.richtwertKcal) }
                    uiState.rueckblick?.let { rueckblick -> item { WochenrueckblickKarte(rueckblick) } }
                    item {
                        AppGruppe {
                            AppSectionLabel(if (uiState.verbrauchTage.isEmpty()) tr("Letzte 14 Tage (kcal)", "Last 14 days (kcal)") else tr("Letzte 14 Tage: Gegessen und Verbraucht (kcal)", "Last 14 days: eaten and burned (kcal)"))
                            WochenBalkenChart(
                                uiState.tageswerte,
                                alleSichtbar = true,
                                zweiteReihe = uiState.verbrauchTage.takeIf { it.isNotEmpty() },
                            )
                            Text(
                                if (uiState.verbrauchTage.isEmpty()) {
                                    tr("Eine leere Säule heißt: an dem Tag ist nichts eingetragen.", "An empty column means nothing was logged that day.")
                                } else {
                                    tr("Links je Tag das Gegessene (Amber), rechts der geschätzte Verbrauch (Grau). ", "For each day, eaten on the left (accent colour) and estimated burn on the right (grey). ") +
                                        tr("Eine fehlende Amber-Säule heißt: nichts eingetragen.", "A missing left column means nothing was logged.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    item { VerbrauchBlock(uiState.aktivitaetWoche, uiState.verbrauchVergleich) }
                    item {
                        AppGruppe {
                            AppSectionLabel(tr("Ø kcal pro Woche", "Average daily kcal by week"))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                                StatistikZeitraum.entries.forEach { zr ->
                                    AuswahlChip(zr.anzeigename, uiState.zeitraum == zr, { onZeitraumChange(zr) })
                                }
                            }
                            val schnitt = uiState.durchschnittImZeitraum
                            Text(
                                if (schnitt != null) tr("Ø ${schnitt.kcalText()} je erfasstem Tag", "avg ${schnitt.kcalText()} per logged day") else "–",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                if (schnitt != null) {
                                    tr("${uiState.erfassteTageImZeitraum} Tage eingetragen", "${uiState.erfassteTageImZeitraum} ${if (uiState.erfassteTageImZeitraum == 1) "day" else "days"} logged") +
                                        (uiState.richtwertKcal?.let { tr(" · Richtwert ${it.toDouble().kcalText()}", " · target ${it.toDouble().kcalText()}") } ?: "")
                                } else {
                                    tr("In diesem Zeitraum ist nichts eingetragen", "Nothing logged in this period")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                            WochenBalkenChart(uiState.wochenDurchschnitt)
                        }
                    }
                    uiState.makros?.let { makros -> item { MakroBlock(makros) } }
                    item {
                        Text(
                            tr("Richtwerte, keine medizinische Beratung. Durchschnitte zählen nur Tage mit Einträgen.", "Guidelines, not medical advice. Averages only count days with entries."),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Die Wochenzahl: Ø je erfasstem Tag in dieser Woche, größte Zahl der Seite. */
@Composable
private fun WochenZahl(woche: WochenUebersicht) {
    val schnitt = woche.durchschnittKcal
    val kw = woche.wochenStart.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
    ZahlBlock(
        label = tr("Diese Woche · KW $kw", "This week · week $kw"),
        zahl = schnitt?.formatVolumen() ?: "–",
        einheit = if (schnitt != null) "kcal" else null,
        zahlStil = MaterialTheme.typography.numberHero,
        kontext = if (schnitt != null) {
            tr("Ø je erfasstem Tag · an ${woche.erfassteTage} ${if (woche.erfassteTage == 1) "Tag" else "Tagen"} eingetragen", "avg per logged day · ${woche.erfassteTage} ${if (woche.erfassteTage == 1) "day" else "days"} logged")
        } else {
            tr("Diese Woche ist noch nichts eingetragen", "Nothing logged this week yet")
        },
    )
}

/** Zwei Zahlen nebeneinander: Abstand zur Vorwoche und Richtwert. */
@Composable
private fun WochenPaar(woche: WochenUebersicht, richtwertKcal: Int?) {
    val schnitt = woche.durchschnittKcal
    val vorher = woche.vorwocheDurchschnittKcal
    val diff = if (schnitt != null && vorher != null) (schnitt - vorher).roundToInt() else null
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
        ZahlBlock(
            label = tr("Vorwoche", "Previous week"),
            zahl = diff?.let { (if (it >= 0) "+" else "−") + abs(it).formatTausend() } ?: "–",
            einheit = if (diff != null) "kcal" else null,
            zahlStil = MaterialTheme.typography.displayMedium,
            kontext = vorher?.let { tr("Ø ${it.kcalText()} in der Vorwoche", "avg ${it.kcalText()} in the previous week") } ?: tr("Vorwoche ohne Einträge", "No entries in the previous week"),
            modifier = Modifier.weight(1f),
        )
        ZahlBlock(
            label = tr("Richtwert", "Target"),
            zahl = richtwertKcal?.formatTausend() ?: "–",
            einheit = if (richtwertKcal != null) "kcal" else null,
            zahlStil = MaterialTheme.typography.displayMedium,
            kontext = if (richtwertKcal != null) tr("pro Tag", "per day") else tr("Kein Ziel im Rechner", "No goal in the calculator"),
            modifier = Modifier.weight(1f),
        )
    }
}

/** Aktivitäten der Woche und Ø Verbrauch an Trainings- und freien Tagen — nur Zahlen, ohne Wertung; „–“ ohne Daten. */
@Composable
private fun VerbrauchBlock(woche: AktivitaetsSumme, vergleich: VerbrauchsVergleich) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        AppSectionLabel(tr("Aktivitäten und Verbrauch", "Activities and burn"))
        KvZeile(
            name = tr("Aktivitäten diese Woche", "Activities this week"),
            wert = if (woche.anzahl == 0) "–" else tr("${woche.minuten} Min. · ${woche.kcal.formatTausend()} kcal", "${woche.minuten} min · ${woche.kcal.formatTausend()} kcal"),
            zweitzeile = if (woche.anzahl == 0) tr("Noch nichts eingetragen", "Nothing logged yet") else tr("${woche.anzahl} ${if (woche.anzahl == 1) "Eintrag" else "Einträge"}, ohne Krafttraining", "${woche.anzahl} ${if (woche.anzahl == 1) "entry" else "entries"}, without strength training"),
        )
        KvZeile(
            name = tr("Ø Verbrauch an Trainingstagen", "Average burn on training days"),
            wert = vergleich.trainingstagKcal?.let { "${it.formatTausend()} kcal" } ?: "–",
            zweitzeile = tr("letzte 4 Wochen · ${vergleich.trainingstage} ${if (vergleich.trainingstage == 1) "Tag" else "Tage"}", "last 4 weeks · ${vergleich.trainingstage} ${if (vergleich.trainingstage == 1) "day" else "days"}"),
        )
        KvZeile(
            name = tr("Ø Verbrauch an freien Tagen", "Average burn on rest days"),
            wert = vergleich.freierTagKcal?.let { "${it.formatTausend()} kcal" } ?: "–",
            zweitzeile = tr("letzte 4 Wochen · ${vergleich.freieTage} ${if (vergleich.freieTage == 1) "Tag" else "Tage"}", "last 4 weeks · ${vergleich.freieTage} ${if (vergleich.freieTage == 1) "day" else "days"}"),
        )
        Text(
            tr("Verbrauch ist eine Schätzung (MET statt Pulsmessung) aus Grundumsatz, Alltag, Schritten, Krafttraining und deinen Aktivitäten.", "Burn is an estimate (MET, not heart rate) from basal metabolic rate (BMR), daily life, steps, strength training and your activities."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MakroBlock(makros: MakroVerteilung) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        AppSectionLabel(tr("Makro-Verteilung · Ø je Tag", "Macro split · avg per day"))
        MakroZeile("Protein", makros.proteinGramm, makros.proteinAnteil)
        MakroZeile(tr("Kohlenhydrate", "Carbs"), makros.kohlenhydrateGramm, makros.kohlenhydrateAnteil)
        MakroZeile(tr("Fett", "Fat"), makros.fettGramm, makros.fettAnteil)
        Text(
            tr("Anteil an den Kalorien aus Lebensmitteln mit Nährwerten; „Schnell-Kalorien“ zählen hier nicht mit.", "Share of calories from foods with nutrition values; “Quick calories” do not count here."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MakroZeile(name: String, gramm: Double, anteil: Double) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(
                tr("Ø ${gramm.roundToInt()} g · ${(anteil * 100).roundToInt()} %", "avg ${gramm.roundToInt()} g · ${(anteil * 100).roundToInt()} %"),
                style = MaterialTheme.typography.numberSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        AppBalken(anteil.toFloat())
    }
}
