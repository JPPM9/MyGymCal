package com.trainingsapp.app.ui.feature.statistics

import com.trainingsapp.app.core.designsystem.component.TextAktion
import com.trainingsapp.app.core.designsystem.component.AppSecondaryButton
import com.trainingsapp.app.domain.insights.SatzVorschlag
import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.component.AppGruppe
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.saveable.rememberSaveable
import com.trainingsapp.app.core.designsystem.component.KoerperKarte
import com.trainingsapp.app.core.designsystem.component.UebungsBild
import com.trainingsapp.app.data.model.Exercise
import androidx.compose.foundation.lazy.LazyColumn
import com.trainingsapp.app.core.designsystem.theme.punktForm
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.formatDuration
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.formatSekunden
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.common.formatVolumen
import com.trainingsapp.app.core.common.saetzeText
import com.trainingsapp.app.core.common.toGermanDate
import com.trainingsapp.app.core.common.toGermanDateShort
import com.trainingsapp.app.core.designsystem.component.AppBalken
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.AuswahlChip
import com.trainingsapp.app.core.designsystem.component.KvZeile
import com.trainingsapp.app.core.designsystem.component.LeerBlock
import com.trainingsapp.app.core.designsystem.component.ZahlBlock
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.designsystem.theme.numberHero
import com.trainingsapp.app.core.designsystem.theme.numberMedium
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.domain.insights.ErholungsStatus
import com.trainingsapp.app.domain.insights.Insight
import com.trainingsapp.app.domain.insights.InsightTon
import com.trainingsapp.app.domain.insights.MuskelStatus
import com.trainingsapp.app.domain.insights.Wochenanalyse
import com.trainingsapp.app.domain.progression.UebungsFortschritt
import com.trainingsapp.app.domain.progression.UebungsFortschrittRechner
import com.trainingsapp.app.domain.records.ExercisePersonalRecord
import com.trainingsapp.app.domain.records.GlobaleRekorde
import com.trainingsapp.app.domain.records.rekordText
import com.trainingsapp.app.domain.statistics.StatistikZeitraum
import com.trainingsapp.app.domain.statistics.StrukturBilanz
import com.trainingsapp.app.domain.statistics.WochenWert
import com.trainingsapp.app.ui.feature.statistics.charts.WochenBalkenChart
import com.trainingsapp.app.ui.feature.statistics.charts.WochenLinienChart
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Ø je Woche im gewählten Zeitraum; null, wenn der Zeitraum leer ist (dann steht „–“). */
private fun List<WochenWert>.schnitt(): Double? = if (isEmpty() || all { it.wert == 0.0 }) null else sumOf { it.wert } / size

private fun Double.eineNachkomma(): String = String.format(Sprache.locale, "%.1f", this)

/**
 * Statistik im Reiter „Fortschritt“: Wochenanalyse (die eine Tonfläche der Seite), Kennzahlen, Einstiege zu Körperdaten
 * und Zielen, „Für dich“-Tipps, Muskelgruppen-Erholung sowie Kalender, Diagramme und Rekorde ohne Kartenrahmen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatisticsScreen(
    uiState: StatistikUiState,
    wochenanalyse: Wochenanalyse?,
    onZeitraumChange: (StatistikZeitraum) -> Unit,
    onUebungAuswaehlen: (Long) -> Unit,
    onStartTraining: () -> Unit = {},
    onOpenBodyMetrics: () -> Unit = {},
    onOpenGoals: () -> Unit = {},
    onOpenUebung: (Long) -> Unit = {},
    umschalter: @Composable () -> Unit = {},
    onSatzUebernehmen: (SatzVorschlag) -> Unit = {},
    onSatzZuruecknehmen: () -> Unit = {},
    onLeichteWocheStarten: () -> Unit = {},
    onLeichteWocheBeenden: () -> Unit = {},
    onLeichteWocheVerschieben: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    AppTopBar(title = tr("Fortschritt", "Progress"))
                    Box(Modifier.padding(horizontal = Dimens.ScreenPadding).padding(bottom = Dimens.SpaceXs)) { umschalter() }
                }
            },
        ) { padding ->
            when (uiState) {
                is StatistikUiState.Loading -> Unit
                is StatistikUiState.Success -> {
                    val hatTrainings = uiState.verfuegbareUebungen.isNotEmpty()
                    val trainings = uiState.haeufigkeit.sumOf { it.wert }
                    val volumenSumme = uiState.volumen.sumOf { it.wert }
                    // Außerhalb der Liste, sonst verschwindet das Blatt beim Drehen mit seinem Listeneintrag.
                    var offeneGruppe by rememberSaveable { mutableStateOf<MuscleGroup?>(null) }
                    offeneGruppe?.let { gruppe ->
                        MuskelUebungen(gruppe, uiState.uebungen.filter { it.muskelgruppe == gruppe }, onDismiss = { offeneGruppe = null }) { id ->
                            offeneGruppe = null
                            onOpenUebung(id)
                        }
                    }
                    var rueckblickOffen by rememberSaveable { mutableStateOf(false) }
                    if (rueckblickOffen && uiState.monate.isNotEmpty()) {
                        MonatsrueckblickBlatt(uiState.monate) { rueckblickOffen = false }
                    }
                    LazyColumn(
                        modifier = Modifier.padding(padding),
                        contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceM),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceL),
                    ) {
                        wochenanalyse?.let { item { WochenanalyseKarte(it) } }

                        if (!hatTrainings) {
                            item {
                                LeerBlock(
                                    titel = tr("Noch keine Statistik", "No statistics yet"),
                                    text = tr("Sobald du Trainings mit Sätzen abschließt, siehst du hier Häufigkeit, Volumen, Fortschritt und Rekorde.", "When you complete workouts with sets, you see frequency, volume, progress and records here."),
                                    aktionLabel = tr("Training starten", "Start workout"),
                                    onAktion = onStartTraining,
                                )
                            }
                            item { EinstiegeBlock(onOpenBodyMetrics, onOpenGoals) }
                            if (uiState.insights.isNotEmpty() || uiState.leichteWocheBis != null || uiState.leichteWocheAngebot) {
                                item { InsightsBlock(uiState, onSatzUebernehmen, onSatzZuruecknehmen, onLeichteWocheStarten, onLeichteWocheBeenden, onLeichteWocheVerschieben) }
                            }
                        } else {
                            if (uiState.monate.isNotEmpty()) {
                                item {
                                    AppGruppe(Dimens.SpaceXs) {
                                        EinstiegZeile(tr("Monatsrückblick", "Monthly recap"), tr("Deine Zahlen als Bild teilen", "Share your numbers as a picture")) { rueckblickOffen = true }
                                    }
                                }
                            }
                            item {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                                    StatistikZeitraum.entries.forEach { zr ->
                                        AuswahlChip(zr.anzeigename, uiState.zeitraum == zr, { onZeitraumChange(zr) })
                                    }
                                }
                            }
                            item {
                                ZahlBlock(
                                    label = tr("Trainings", "Workouts"),
                                    zahl = trainings.toInt().formatTausend(),
                                    einheit = null,
                                    zahlStil = MaterialTheme.typography.numberHero,
                                    kontext = tr("im Zeitraum ${uiState.zeitraum.anzeigename}", "Period: ${uiState.zeitraum.anzeigename}") +
                                        (uiState.haeufigkeit.schnitt()?.let { tr(" · Ø ${it.eineNachkomma()} pro Woche", " · avg ${it.eineNachkomma()} per week") } ?: ""),
                                )
                            }
                            item {
                                ZahlBlock(
                                    label = tr("Volumen", "Volume"),
                                    zahl = volumenSumme.formatVolumen(),
                                    einheit = "kg",
                                    zahlStil = MaterialTheme.typography.displayMedium,
                                    kontext = uiState.volumen.schnitt()?.let { tr("Ø ${it.formatVolumen()} kg pro Woche", "avg ${it.formatVolumen()} kg per week") },
                                )
                            }
                            item { EinstiegeBlock(onOpenBodyMetrics, onOpenGoals) }
                            if (uiState.insights.isNotEmpty() || uiState.leichteWocheBis != null || uiState.leichteWocheAngebot) {
                                item { InsightsBlock(uiState, onSatzUebernehmen, onSatzZuruecknehmen, onLeichteWocheStarten, onLeichteWocheBeenden, onLeichteWocheVerschieben) }
                            }
                            if (uiState.muskelErholung.isNotEmpty()) {
                                item { ErholungsGruppe(uiState.muskelErholung, uiState.heute) { offeneGruppe = it } }
                            }
                            item { KalenderBlock(uiState) }
                            item {
                                DiagrammBlock(tr("Trainingshäufigkeit", "Training frequency"), uiState.haeufigkeit.schnitt()?.let { tr("Ø ${it.eineNachkomma()} pro Woche", "avg ${it.eineNachkomma()} per week") } ?: "Ø –") {
                                    WochenBalkenChart(uiState.haeufigkeit)
                                }
                            }
                            item {
                                DiagrammBlock(tr("Gesamtvolumen (kg)", "Total volume (kg)"), uiState.volumen.schnitt()?.let { tr("Ø ${it.formatVolumen()} kg pro Woche", "avg ${it.formatVolumen()} kg per week") } ?: "Ø –") {
                                    WochenBalkenChart(uiState.volumen)
                                }
                            }
                            item {
                                DiagrammBlock(tr("Trainingszeit (Minuten)", "Training time (minutes)"), uiState.trainingszeit.schnitt()?.let { tr("Ø ${it.toInt()} Min. pro Woche", "avg ${it.toInt()} min per week") } ?: "Ø –") {
                                    WochenBalkenChart(uiState.trainingszeit)
                                }
                            }
                            item {
                                DiagrammBlock(tr("Ø Gewicht (kg)", "Average weight (kg)"), tr("pro Satz", "per set")) { WochenBalkenChart(uiState.durchschnittsgewicht) }
                            }
                            if (uiState.strukturBilanz.hatDaten) {
                                item { StrukturBilanzBlock(uiState.strukturBilanz) }
                            }
                            item { MuskelgruppenBlock(uiState.muskelgruppenVerteilung) }
                            item { EntwicklungBlock(uiState, onUebungAuswaehlen) }
                            if (uiState.globaleRekorde.groesstesSessionVolumenKg != null || uiState.globaleRekorde.laengstesTrainingSekunden != null) {
                                item { RekordGruppe(uiState.globaleRekorde) }
                            }
                            if (uiState.uebungsRekorde.isEmpty()) {
                                item {
                                    Text(
                                        tr("Noch keine übungsspezifischen Rekorde vorhanden.", "No records per exercise yet."),
                                        color = colors.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            } else {
                                uiState.uebungsRekorde.forEach { record ->
                                    item { UebungsRekord(record) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Zwei Einstiege (Körperdaten, Ziele) als flache Linkzeilen, mindestens 48 dp hoch, mit Pfeil. */
@Composable
private fun EinstiegeBlock(onOpenBodyMetrics: () -> Unit, onOpenGoals: () -> Unit) {
    AppGruppe(Dimens.SpaceXs) {
        AppSectionLabel(tr("Körper & Ziele", "Body & goals"))
        EinstiegZeile(tr("Körperdaten", "Body data"), tr("Gewicht, Körperfett & Umfänge", "Weight, body fat & measurements"), onOpenBodyMetrics)
        EinstiegZeile(tr("Ziele", "Goals"), tr("Fortschritt verfolgen", "Track your progress"), onOpenGoals)
    }
}

@Composable
private fun EinstiegZeile(titel: String, untertitel: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.TouchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Dimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(untertitel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(AppIcons.TrendFlat, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** „Für dich“: die wichtigsten Empfehlungen, jeweils mit ihrer Datengrundlage — Abstand statt Karte. */
@Composable
private fun InsightsBlock(
    uiState: StatistikUiState.Success,
    onUebernehmen: (SatzVorschlag) -> Unit,
    onZuruecknehmen: () -> Unit,
    onLeichteWocheStarten: () -> Unit,
    onLeichteWocheBeenden: () -> Unit,
    onLeichteWocheVerschieben: () -> Unit,
) {
    AppGruppe(Dimens.SpaceM) {
        AppSectionLabel(tr("Für dich", "For you"))
        uiState.insights.forEach { InsightZeile(it) }
        val bis = uiState.leichteWocheBis
        if (bis != null) {
            Text(
                tr("Leichtere Woche bis einschließlich ${bis.toGermanDate()}: Im Training schlägt die App etwa 90 % des Gewichts vor.", "Lighter week through ${bis.toGermanDate()}: during workouts the app suggests about 90% of the weight."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            AppSecondaryButton(tr("Leichtere Woche beenden", "End lighter week"), onClick = onLeichteWocheBeenden)
        } else if (uiState.leichteWocheAngebot) {
            Text(
                tr("Du trainierst seit mindestens 6 Wochen am Stück und mehrere Übungen stagnieren. Eine leichtere Woche kann helfen: 7 Tage etwa 90 % des Gewichts bei gleich vielen Sätzen. XP und Wochenziel ändern sich nicht.", "You have trained for at least 6 weeks in a row and several exercises have stalled. A lighter week can help: 7 days at about 90% of the weight with the same number of sets. XP and weekly goal stay the same."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            AppSecondaryButton(tr("Leichtere Woche starten", "Start lighter week"), onClick = onLeichteWocheStarten)
            TextAktion(tr("Nicht jetzt", "Not now"), onClick = onLeichteWocheVerschieben)
        }
        // Die App ändert einen Plan nie selbst: erst die Vorschau im Knopf, dann der Tipp, danach „Rückgängig“.
        val erledigt = uiState.uebernommen
        val vorschlag = uiState.satzVorschlag
        if (erledigt != null) {
            Text(
                tr("„${planText(erledigt.planName)}“: ${standardText(erledigt.uebung)} jetzt mit ${erledigt.nachher} Sätzen.", "“${planText(erledigt.planName)}”: ${standardText(erledigt.uebung)} now has ${erledigt.nachher} sets."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            AppSecondaryButton(tr("Rückgängig", "Undo"), onClick = onZuruecknehmen)
        } else if (vorschlag != null) {
            AppSecondaryButton(
                tr(
                    "${standardText(vorschlag.uebung)}: ${vorschlag.vorher} → ${vorschlag.nachher} Sätze in „${planText(vorschlag.planName)}“",
                    "${standardText(vorschlag.uebung)}: ${vorschlag.vorher} → ${vorschlag.nachher} sets in “${planText(vorschlag.planName)}”",
                ),
                onClick = { onUebernehmen(vorschlag) },
            )
        }
    }
}

@Composable
private fun InsightZeile(insight: Insight) {
    val ext = MaterialTheme.extendedColors
    val colors = MaterialTheme.colorScheme
    val (icon, inhalt, flaeche) = when (insight.ton) {
        InsightTon.POSITIV -> Triple(AppIcons.TrendUp, ext.success, ext.successContainer)
        InsightTon.NEUTRAL -> Triple(AppIcons.CalendarToday, colors.onSecondaryContainer, colors.secondaryContainer)
        InsightTon.HINWEIS -> Triple(AppIcons.Suggestions, colors.onSecondaryContainer, colors.secondaryContainer)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(flaeche, punktForm),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = inhalt, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
            Text(insight.titel, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Text(insight.text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            Text(insight.grundlage, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
    }
}

private fun ErholungsStatus.anzeige(): String = when (this) {
    ErholungsStatus.BELASTET -> tr("belastet", "worked")
    ErholungsStatus.ERHOLT -> tr("erholt", "recovered")
    ErholungsStatus.LANGE_NICHT -> tr("lange nicht", "not recently")
    ErholungsStatus.NOCH_NIE -> tr("noch nie", "never")
}

private fun zuletztText(gruppe: MuskelStatus, heute: LocalDate): String {
    val letzter = gruppe.letzterSatz ?: return tr("noch nicht trainiert", "not trained yet")
    val tage = ChronoUnit.DAYS.between(letzter.atZone(ZoneId.systemDefault()).toLocalDate(), heute)
    return when (tage) {
        0L -> tr("zuletzt heute", "last trained today")
        1L -> tr("zuletzt gestern", "last trained yesterday")
        else -> tr("zuletzt vor $tage Tagen", "last trained $tage days ago")
    }
}

private fun erholungsAnteil(gruppe: MuskelStatus): Float = when (gruppe.status) {
    ErholungsStatus.NOCH_NIE -> 0f
    ErholungsStatus.LANGE_NICHT, ErholungsStatus.ERHOLT -> 1f
    ErholungsStatus.BELASTET -> {
        val stunden = gruppe.letzterSatz?.let { ChronoUnit.HOURS.between(it, Instant.now()) } ?: 0L
        (stunden / 48f).coerceIn(0.05f, 0.95f)
    }
}

/** Erholung je Muskelgruppe: als Körperkarte und als Liste. Antippen zeigt die Übungen der Gruppe. */
@Composable
private fun ErholungsGruppe(gruppen: List<MuskelStatus>, heute: LocalDate, onGruppe: (MuscleGroup) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val farben = gruppen.associate {
        it.gruppe to when (it.status) {
            ErholungsStatus.BELASTET -> colors.primary
            ErholungsStatus.ERHOLT -> colors.primary.copy(alpha = 0.45f)
            ErholungsStatus.LANGE_NICHT, ErholungsStatus.NOCH_NIE -> colors.onSurface.copy(alpha = 0.2f)
        }
    }
    AppGruppe {
        AppSectionLabel(tr("Muskelgruppen-Erholung", "Muscle group recovery"))
        KoerperKarte(farben, colors.onSurface.copy(alpha = 0.08f), onGruppe, Modifier.widthIn(max = 420.dp).fillMaxWidth().align(Alignment.CenterHorizontally))
        Text(
            tr("Kräftig: belastet · blass: erholt · grau: länger nicht dran. Tippe einen Muskel an, um die Übungen zu sehen.", "Strong: worked · pale: recovered · grey: not for a while. Tap a muscle to see its exercises."),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        gruppen.forEach { MuskelZeile(it, heute) { onGruppe(it.gruppe) } }
        Text(
            tr("Richtwert: Unter 48 Stunden nach dem letzten Satz gilt eine Muskelgruppe als belastet.", "Guideline: a muscle group counts as worked for 48 hours after the last set."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Die Übungen einer Muskelgruppe mit Zeichnung. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MuskelUebungen(gruppe: MuscleGroup, uebungen: List<Exercise>, onDismiss: () -> Unit, onOpenUebung: (Long) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceS)) {
            item { AppSectionLabel(gruppe.anzeigename) }
            if (uebungen.isEmpty()) {
                item { Text(tr("Noch keine Übung für diese Gruppe.", "No exercise for this group yet."), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(uebungen.sortedBy { standardText(it.name) }, key = { it.id }) { uebung ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenUebung(uebung.id) }.heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                ) {
                    UebungsBild(uebung.name, uebung.katalogId, Modifier.size(48.dp)) { Spacer(Modifier.size(48.dp)) }
                    Text(standardText(uebung.name), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun MuskelZeile(gruppe: MuskelStatus, heute: LocalDate, onClick: () -> Unit) {
    val zuletzt = zuletztText(gruppe, heute)
    val nieTrainiert = gruppe.status == ErholungsStatus.NOCH_NIE
    val vorgelesen = if (nieTrainiert) {
        tr("${gruppe.gruppe.anzeigename}: noch nicht trainiert.", "${gruppe.gruppe.anzeigename}: not trained yet.")
    } else {
        tr("${gruppe.gruppe.anzeigename}: ${gruppe.status.anzeige()}. ${gruppe.saetzeLetzte7Tage.saetzeText()} in den ", "${gruppe.gruppe.anzeigename}: ${gruppe.status.anzeige()}. ${gruppe.saetzeLetzte7Tage.saetzeText()} in the ") +
            tr("letzten 7 Tagen, in der Woche davor ${gruppe.saetzeVorwoche}. $zuletzt.", "last 7 days, ${gruppe.saetzeVorwoche} in the week before. $zuletzt.")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = tr("Übungen anzeigen", "Show exercises"), onClick = onClick)
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) { contentDescription = vorgelesen },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
    ) {
        Text(
            gruppe.gruppe.anzeigename,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics {},
        )
        AppBalken(erholungsAnteil(gruppe), Modifier.weight(1.4f).clearAndSetSemantics {})
        Text(
            gruppe.status.anzeige(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(0.9f)
                .clearAndSetSemantics {},
        )
    }
}

/** Trainingskalender: eigener Zeitraum (immer 12 Wochen), die Zeitraum-Chips gelten dafür nicht. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KalenderBlock(uiState: StatistikUiState.Success) {
    val kalender = uiState.trainingskalender
    AppGruppe {
        AppSectionLabel(tr("Trainingskalender · immer die letzten 12 Wochen", "Training calendar · always the last 12 weeks"))
        KalenderHeatmap(kalender)
    }
}

/** Diagrammblock: Label und Ø-Zeile in einer Zeile mit Umbruch, darunter das Diagramm. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagrammBlock(titel: String, schnitt: String, diagramm: @Composable () -> Unit) {
    AppGruppe {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs),
        ) {
            AppSectionLabel(titel)
            Text(schnitt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        diagramm()
    }
}

/** Sätze Drücken zu Ziehen und Oberkörper zu Beinen als geteilte Spur, plus sachliche Hinweise bei Schieflage. */
@Composable
private fun StrukturBilanzBlock(bilanz: StrukturBilanz) {
    AppGruppe(Dimens.SpaceM) {
        AppSectionLabel(tr("Strukturbilanz · letzte ${bilanz.tage} Tage", "Balance · last ${bilanz.tage} days"))
        VerhaeltnisBalken(tr("Drücken", "Push"), bilanz.druecken, tr("Ziehen", "Pull"), bilanz.ziehen)
        VerhaeltnisBalken(tr("Oberkörper", "Upper body"), bilanz.oberkoerper, tr("Beine", "Legs"), bilanz.beine)
        bilanz.hinweise.forEach { hinweis ->
            Text(hinweis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Text(
            tr("Nur zählende Sätze (ohne Aufwärmsätze). Bauch, Ganzkörper und Übungen ohne Untergruppe sind nicht enthalten.", "Only counted sets (without warm-ups). Abs, full body and exercises without a subgroup are not included."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VerhaeltnisBalken(linksName: String, links: Int, rechtsName: String, rechts: Int) {
    val colors = MaterialTheme.colorScheme
    val gesamt = (links + rechts).coerceAtLeast(1)
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs),
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "$linksName ${links.saetzeText()}, $rechtsName ${rechts.saetzeText()}"
        },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
            Text("$linksName · ${links.saetzeText()}", style = MaterialTheme.typography.bodySmall, color = colors.onSurface, modifier = Modifier.weight(1f))
            Text("${rechts.saetzeText()} · $rechtsName", style = MaterialTheme.typography.bodySmall, color = colors.onSurface, modifier = Modifier.weight(1f))
        }
        // Zwei Kanäle: Position, Farbe (primary / onSurfaceVariant) und Text; 2 dp Lücke zwischen den Teilen.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(punktForm),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (links > 0) Box(Modifier.weight(links.toFloat() / gesamt).fillMaxHeight().background(colors.primary))
            if (rechts > 0) Box(Modifier.weight(rechts.toFloat() / gesamt).fillMaxHeight().background(colors.onSurfaceVariant))
        }
    }
}

/** Sortierte Balkenliste (kein Kuchendiagramm): Name und Prozent als Text, ein Balken in `primary`. */
@Composable
private fun MuskelgruppenBlock(verteilung: Map<MuscleGroup, Double>) {
    val colors = MaterialTheme.colorScheme
    AppGruppe {
        AppSectionLabel(tr("Muskelgruppen-Verteilung", "Muscle group distribution"))
        if (verteilung.isEmpty() || verteilung.values.all { it == 0.0 }) {
            Text(tr("Keine Daten in diesem Zeitraum", "No data in this period"), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        } else {
            val gesamt = verteilung.values.sum()
            verteilung.entries.sortedByDescending { it.value }.forEach { (gruppe, wert) ->
                val anteil = if (gesamt > 0) wert / gesamt else 0.0
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                        Text(gruppe.anzeigename, color = colors.onSurface, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("${(anteil * 100).toInt()} %", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    AppBalken(anteil.toFloat())
                }
            }
        }
    }
}

/** Entwicklung pro Übung: Auswahlfeld statt Chip je Übung, dann Vergleich in drei Spalten und der Verlauf. */
@Composable
private fun EntwicklungBlock(uiState: StatistikUiState.Success, onUebungAuswaehlen: (Long) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var offen by remember { mutableStateOf(false) }
    AppGruppe {
        AppSectionLabel(tr("Entwicklung pro Übung", "Progress per exercise"))
        Text(tr("Übung", "Exercise"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.TouchTarget)
                    .clip(RoundedCornerShape(Dimens.RadiusS))
                    .border(Dimens.DotRing, colors.outline, RoundedCornerShape(Dimens.RadiusS))
                    .clickable(role = Role.DropdownList, onClickLabel = tr("Übung wählen", "Choose exercise")) { offen = true }
                    .padding(horizontal = Dimens.SpaceM, vertical = Dimens.SpaceS),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    uiState.ausgewaehlteUebung?.name?.let(::standardText) ?: tr("Übung wählen", "Choose exercise"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(AppIcons.MoveDown, contentDescription = null, tint = colors.onSurfaceVariant)
            }
            DropdownMenu(expanded = offen, onDismissRequest = { offen = false }) {
                uiState.verfuegbareUebungen.forEach { exercise ->
                    DropdownMenuItem(
                        text = { Text(standardText(exercise.name)) },
                        onClick = {
                            offen = false
                            onUebungAuswaehlen(exercise.id)
                        },
                    )
                }
            }
        }
        uiState.fortschritt?.let { fortschritt ->
            FortschrittVergleich(fortschritt)
            FortschrittVerlauf(fortschritt)
        }
    }
}

/** „Vor 4 Wochen / Letztes Training / Bestwert“ als drei Spalten (Label 12, Wert 22, Datum 13). */
@Composable
private fun FortschrittVergleich(fortschritt: UebungsFortschritt) {
    val stufen = listOf(
        tr("Vor 4 Wochen", "4 weeks ago") to fortschritt.vorVierWochen,
        tr("Letztes Training", "Last workout") to fortschritt.letztes,
        tr("Bestwert", "Best") to fortschritt.bestwert,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        stufen.forEach { (label, satz) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    satz?.let { if (it.dauerSekunden != null) it.dauerSekunden.formatSekunden() else "${it.gewichtKg.formatKg()} × ${it.wiederholungen}" } ?: "–",
                    style = MaterialTheme.typography.numberMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    satz?.datum?.toGermanDateShort() ?: tr("keine Daten", "no data"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Bestes Gewicht pro Training — Wochen ohne Training sind Lücken, kein Absturz auf null. */
@Composable
private fun FortschrittVerlauf(fortschritt: UebungsFortschritt) {
    if (fortschritt.verlauf.size < UebungsFortschrittRechner.MIN_PUNKTE_FUER_DIAGRAMM) {
        Text(
            tr("Ab ${UebungsFortschrittRechner.MIN_PUNKTE_FUER_DIAGRAMM} Trainings mit dieser Übung erscheint hier der Verlauf ", "From ${UebungsFortschrittRechner.MIN_PUNKTE_FUER_DIAGRAMM} workouts with this exercise on, the trend appears here ") +
                tr("(bisher ${fortschritt.verlauf.size}).", "(so far ${fortschritt.verlauf.size})."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val zeit = fortschritt.verlauf.any { it.dauerSekunden != null }
    AppSectionLabel(if (zeit) tr("Längste Dauer pro Training (s)", "Longest time per workout (s)") else tr("Bestes Gewicht pro Training (kg)", "Best weight per workout (kg)"))
    WochenLinienChart(fortschritt.verlauf.map { WochenWert(it.datum, it.diagrammWert) }, abNull = false)
}

/** Globale Rekorde ohne Serie (die Serie steht in der Liga) mit Datum als Zweitzeile. */
@Composable
private fun RekordGruppe(rekorde: GlobaleRekorde) {
    AppGruppe(Dimens.SpaceM) {
        AppSectionLabel(tr("Persönliche Rekorde", "Personal records"))
        rekorde.groesstesSessionVolumenKg?.let { volumen ->
            KvZeile(
                tr("Größtes Trainingsvolumen", "Highest workout volume"),
                "${volumen.formatVolumen()} kg",
                zweitzeile = rekorde.groesstesSessionVolumenDatum?.toGermanDate(),
            )
        }
        rekorde.laengstesTrainingSekunden?.let { sekunden ->
            KvZeile(
                tr("Längstes Training", "Longest workout"),
                formatDuration(sekunden),
                zweitzeile = rekorde.laengstesTrainingDatum?.toGermanDate(),
            )
        }
    }
}

/** Rekorde einer Übung: Name, darunter je Rekord eine Textzeile. */
@Composable
private fun UebungsRekord(record: ExercisePersonalRecord) {
    val grau = MaterialTheme.colorScheme.onSurfaceVariant
    AppGruppe(Dimens.SpaceXxs) {
        Text(standardText(record.exerciseName), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
        record.hoechstesGewichtKg?.takeIf { it > 0.0 }?.let {
            Text(
                tr("Höchstes Gewicht: ${it.formatKg()} kg", "Top weight: ${it.formatKg()} kg") + (record.hoechstesGewichtDatum?.let { d -> " (${d.toGermanDate()})" } ?: ""),
                color = grau,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        record.staerksterSatz?.let {
            Text(
                tr("Stärkster Satz: ${it.rekordText()}", "Strongest set: ${it.rekordText()}") + (record.staerksterSatzDatum?.let { d -> " (${d.toGermanDate()})" } ?: ""),
                color = grau,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        record.groesstesVolumenKg?.takeIf { it > 0.0 }?.let {
            Text(
                tr("Größtes Volumen (eine Einheit): ${it.formatVolumen()} kg", "Highest volume (one workout): ${it.formatVolumen()} kg") +
                    (record.groesstesVolumenDatum?.let { d -> " (${d.toGermanDate()})" } ?: ""),
                color = grau,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
