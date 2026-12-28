package com.trainingsapp.app.ui.feature.session.active

import com.trainingsapp.app.core.designsystem.component.UebungsBild
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import com.trainingsapp.app.core.designsystem.theme.Motion
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import com.trainingsapp.app.domain.progression.NextStepAdvisor
import com.trainingsapp.app.domain.session.satzVorbelegung
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.kurzText
import androidx.compose.runtime.key
import com.trainingsapp.app.ui.feature.session.common.WischbareSatzZeile
import com.trainingsapp.app.ui.feature.session.common.AufwaermHinweis
import androidx.compose.foundation.layout.FlowRow
import com.trainingsapp.app.domain.progression.NaechsterSchritt
import com.trainingsapp.app.core.common.toGermanDateShort
import com.trainingsapp.app.ui.feature.session.common.SetRow
import com.trainingsapp.app.domain.history.SatzTrend
import com.trainingsapp.app.core.designsystem.theme.Dimens
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.clickable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.core.designsystem.component.TextAktion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.saetzeText
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.domain.equipment.PlateCalculator
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.SetEntry

@Composable
internal fun ExerciseSessionCard(
    planExercise: PlanExercise,
    statusHinweis: String?,
    abgeschlossen: Boolean,
    supersatzPartner: List<String>,
    loggedSets: List<SetEntry>,
    letztesMal: SetEntry?,
    bestWeight: Double?,
    previousSets: List<SetEntry>,
    trends: Map<Long, SatzTrend>,
    naechsterSchritt: NaechsterSchritt?,
    stangenGewichtKg: Double,
    animAktiv: Boolean,
    onHaptik: (HapticFeedbackType) -> Unit,
    onLogSet: (Double, Int, Double?, Int?, SatzTyp, Int?) -> Unit,
    onDeleteSet: (SetEntry) -> Unit,
    onDuplicateSet: (SetEntry) -> Unit,
    onSatzTippen: (SetEntry) -> Unit,
    onAendern: () -> Unit,
    onAbschliessen: () -> Unit,
    aufwaermVerdacht: List<SetEntry>,
    onAlsAufwaermsaetze: (List<SetEntry>) -> Unit,
    onKeineAufwaermsaetze: (List<SetEntry>) -> Unit,
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    standardText(planExercise.exercise.name),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                AusfuehrungKnopf(planExercise.exercise)
            }
            if (supersatzPartner.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                    Icon(AppIcons.Superset, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(
                        tr("Supersatz mit ${supersatzPartner.joinToString(" und ")}, Pause nach der Runde", "Superset with ${supersatzPartner.joinToString(" and ")}, rest after the round"),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (statusHinweis != null) {
                Text(statusHinweis, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            if (abgeschlossen) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                    Icon(AppIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(
                        tr("Abgeschlossen · ${loggedSets.count { it.satzTyp.zaehltFuerVolumen }.saetzeText()}", "Completed · ${loggedSets.count { it.satzTyp.zaehltFuerVolumen }.saetzeText()}"),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            // „+ Satz hinzufügen“ öffnet das Formular einer abgeschlossenen Übung für genau einen Satz.
            var nochEinSatz by remember(loggedSets.size) { mutableStateOf(false) }
            val formularOffen = !abgeschlossen || nochEinSatz
            val zeitbasiert = planExercise.exercise.istZeitbasiert
            val zielEinheit = if (zeitbasiert) " s" else ""
            val zielText = listOfNotNull(
                when {
                    planExercise.zielSaetze != null && planExercise.zielWiederholungen != null ->
                        tr("Ziel ${planExercise.zielSaetze} × ${planExercise.zielWiederholungen}$zielEinheit", "Goal ${planExercise.zielSaetze} × ${planExercise.zielWiederholungen}$zielEinheit")
                    planExercise.zielSaetze != null -> tr("Ziel ${planExercise.zielSaetze} Sätze", "Goal ${planExercise.zielSaetze.saetzeText()}")
                    planExercise.zielWiederholungen != null -> tr("Ziel ${planExercise.zielWiederholungen}${if (zeitbasiert) " s" else " Wdh."}", "Goal ${planExercise.zielWiederholungen}${if (zeitbasiert) " s" else " reps"}")
                    else -> null
                },
                planExercise.pausenSekunden?.let { tr("Pause $it s", "Rest $it s") },
                bestWeight?.takeIf { !zeitbasiert && it > 0.0 }?.let { tr("Bestwert ${it.formatKg()} kg", "Best ${it.formatKg()} kg") },
            ).joinToString(" · ")
            if (zielText.isNotBlank()) {
                Text(zielText, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            // Eine Zeile statt „Letztes Mal“ plus Vorschlags-Box; der Vorschlag steckt außerdem schon in der Vorbelegung.
            val arbeitssaetze = previousSets.filter { it.satzTyp.zaehltFuerPr }
            if (arbeitssaetze.isNotEmpty()) {
                val datum = arbeitssaetze.first().timestamp.toGermanDateShort()
                val vorschlag = naechsterSchritt?.takeIf { formularOffen }?.let { tr("Vorschlag ${it.gewichtKg.formatKg()} × ${it.wiederholungen}", "Suggestion ${it.gewichtKg.formatKg()} × ${it.wiederholungen}") }
                Text(
                    (tr("Letztes Mal ($datum): ", "Last time ($datum): ") + arbeitssaetze.joinToString(" · ") { it.kurzText() } + (vorschlag?.let { " · $it" } ?: "")),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            // Weniger Gewicht als zuletzt braucht eine Erklärung, eine normale Steigerung nicht.
            if (formularOffen && naechsterSchritt?.leichter == true) {
                Text(naechsterSchritt.begruendung, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall)
            }

            val initialeIds = remember { loggedSets.map { it.id }.toSet() }
            if (loggedSets.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                loggedSets.sortedWith(compareBy({ it.satzNummer }, { it.timestamp })).forEach { set ->
                    // key: Der Wisch-Zustand gehört zum Satz, nicht zur Position in der Liste.
                    key(set.id) {
                        var sichtbar by remember { mutableStateOf(!animAktiv || set.id in initialeIds) }
                        LaunchedEffect(animAktiv) { sichtbar = true }
                        val zeilenAlpha by animateFloatAsState(
                            targetValue = if (!animAktiv || sichtbar) 1f else 0f,
                            animationSpec = Motion.spec(Motion.KURZ_MS, easing = Motion.EinblendenEasing, aktiv = animAktiv),
                            label = "SatzZeileAlpha",
                        )
                        WischbareSatzZeile(
                            onLoeschen = { onDeleteSet(set) },
                            onDuplizieren = { onDuplicateSet(set) },
                            modifier = Modifier.graphicsLayer { alpha = zeilenAlpha },
                        ) {
                            SetRow(
                                set = set,
                                trend = trends[set.id],
                                onClick = { onSatzTippen(set) },
                                // TalkBack: Wischgesten als Aktionen auf der antippbaren Zeile (kein Löschen-Knopf mehr).
                                modifier = Modifier.semantics {
                                    customActions = listOf(
                                        CustomAccessibilityAction(tr("Löschen", "Delete")) { onDeleteSet(set); true },
                                        CustomAccessibilityAction(tr("Duplizieren", "Duplicate")) { onDuplicateSet(set); true },
                                    )
                                },
                            )
                        }
                    }
                }
            }

            if (aufwaermVerdacht.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                AufwaermHinweis(
                    saetze = aufwaermVerdacht,
                    onAufwaermsatz = { onAlsAufwaermsaetze(aufwaermVerdacht) },
                    onNein = { onKeineAufwaermsaetze(aufwaermVerdacht) },
                )
            }

            if (formularOffen) {
                Spacer(Modifier.height(10.dp))
                AddSetForm(
                    vorgabe = satzVorbelegung(
                        heute = loggedSets,
                        vorschlag = naechsterSchritt,
                        letztesMal = letztesMal,
                        standardWdh = NextStepAdvisor.zielbereich(planExercise.zielWiederholungen)?.first ?: 10,
                    ),
                    loggedSetCount = loggedSets.size,
                    zeitbasiert = zeitbasiert,
                    gewichtSchrittKg = NextStepAdvisor.steigerungKg(planExercise.exercise.kategorie),
                    stangenGewichtKg = stangenGewichtKg.takeIf {
                        planExercise.exercise.run { PlateCalculator.istLanghantelUebung(name, kategorie, geraet, katalogId) }
                    },
                    animAktiv = animAktiv,
                    onHaptik = onHaptik,
                    onLogSet = onLogSet,
                )
            }
            // Auslöser am Ende des Blocks (Daumenzone): „Übung ändern“ — immer sichtbar, auch nach Satz 1.
            FlowRow(
                modifier = Modifier.padding(top = Dimens.SpaceXs),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
            ) {
                if (abgeschlossen && !nochEinSatz) {
                    TextAktion(text = tr("+ Satz hinzufügen", "+ Add set"), onClick = { nochEinSatz = true })
                }
                TextAktion(
                    text = tr("Übung ändern", "Change exercise"),
                    onClick = onAendern,
                    modifier = Modifier.semantics { contentDescription = tr("Übung ändern: ${standardText(planExercise.exercise.name)}", "Change exercise: ${standardText(planExercise.exercise.name)}") },
                )
                if (!abgeschlossen && loggedSets.isNotEmpty()) {
                    TextAktion(
                        text = tr("Übung abschließen", "Finish exercise"),
                        onClick = onAbschliessen,
                        modifier = Modifier.semantics { contentDescription = tr("Übung abschließen: ${standardText(planExercise.exercise.name)}", "Finish exercise: ${standardText(planExercise.exercise.name)}") },
                    )
                }
            }
        }
    }
}

/**
 * Ein Hauptknopf „Satz loggen · 82,5 kg × 8“ mit Schrittknöpfen (−/+) über den Zahlen. Die Zahlen sind vorbelegt
 * ([satzVorbelegung]) und lassen sich antippen und tippen; „Fertig“ auf der Tastatur loggt ebenfalls.
 * Satzart und RPE/RIR liegen hinter „Mehr“.
 */
/** Kleine Zeichnung neben dem Übungsnamen; Antippen zeigt die Bewegung groß. Ohne Zeichnung erscheint nichts. */
@Composable
private fun AusfuehrungKnopf(uebung: Exercise) {
    var offen by rememberSaveable(uebung.id) { mutableStateOf(false) }
    val name = standardText(uebung.name)
    val beschreibung = tr("Ausführung ansehen: $name", "Show how to do it: $name")
    UebungsBild(
        uebung.name,
        uebung.katalogId,
        Modifier.size(56.dp).clickable(role = Role.Button) { offen = true },
        beschreibung = beschreibung,
    )
    if (offen) {
        AlertDialog(
            onDismissRequest = { offen = false },
            title = { Text(name) },
            text = { UebungsBild(uebung.name, uebung.katalogId, Modifier.fillMaxWidth(), animiert = true) },
            confirmButton = { TextButton(onClick = { offen = false }) { Text(tr("Schließen", "Close")) } },
        )
    }
}
