package com.trainingsapp.app.ui.feature.session.active

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.saetzeMitVerb
import com.trainingsapp.app.core.common.saetzeText
import com.trainingsapp.app.core.designsystem.component.AuswahlChip
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.numberSmall
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.Location
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.kurzText
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.domain.equipment.OrtRegeln

/**
 * Aktionsblatt „Übung ändern“: Tauschen, Entfernen, Übung hinzufügen. Gilt nur für diese Einheit. Alle Zeilen sind
 * gleich gewichtet (kein Rot), mindestens 56 dp hoch, und nennen die Folge in der Unterzeile.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UebungMenueSheet(
    uebung: Exercise,
    anzahlSaetze: Int,
    istLetzteUebung: Boolean,
    onTauschen: () -> Unit,
    onEntfernen: () -> Unit,
    onHinzufuegen: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding)
                .navigationBarsPadding(),
        ) {
            Text(standardText(uebung.name), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
            Text(
                (if (anzahlSaetze == 0) tr("Noch keine Sätze geloggt.", "No sets logged yet.") else tr("${anzahlSaetze.saetzeText()} geloggt.", "${anzahlSaetze.saetzeText()} logged.")) +
                    tr(" Gilt nur für diese Einheit, der Plan bleibt gleich.", " Only for this workout, the plan stays the same."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Dimens.SpaceXxs, bottom = Dimens.SpaceS),
            )
            MenueZeile(
                AppIcons.Swap, tr("Tauschen", "Swap"),
                if (anzahlSaetze == 0) tr("Andere Übung, nur für dieses Training", "Another exercise, only for this workout") else tr("${anzahlSaetze.saetzeMitVerb("bleibt", "bleiben")} bei ${standardText(uebung.name)}", "${anzahlSaetze.saetzeMitVerb("stays", "stay")} with ${standardText(uebung.name)}"),
                onTauschen,
            )
            MenueZeile(
                AppIcons.Delete, tr("Entfernen", "Remove"),
                when {
                    istLetzteUebung -> tr("Letzte Übung: danach ist die Einheit leer", "Last exercise: the workout is empty afterwards")
                    anzahlSaetze == 0 -> tr("Aus dieser Einheit nehmen", "Take it out of this workout")
                    else -> tr("${anzahlSaetze.saetzeMitVerb("bleibt", "bleiben")} in der Historie", "${anzahlSaetze.saetzeMitVerb("stays", "stay")} in the history")
                },
                onEntfernen,
            )
            MenueZeile(AppIcons.Add, tr("Übung hinzufügen", "Add exercise"), tr("Wird unter ${standardText(uebung.name)} eingefügt", "Will be added below ${standardText(uebung.name)}"), onHinzufuegen)
        }
    }
}

@Composable
private fun MenueZeile(icon: ImageVector, titel: String, unterzeile: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Dimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        Column(Modifier.weight(1f)) {
            Text(titel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(unterzeile, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * „Gerät besetzt oder fehlt“: Übungen derselben Muskelgruppe, optional nur am gewählten Ort. Bereits in der Einheit
 * stehende Übungen sind markiert („Schon im Training“); Antippen springt dorthin. Der Tausch gilt nur für dieses Training.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ErsatzSheet(
    uebung: Exercise,
    anzahlSaetze: Int,
    alle: List<Exercise>,
    ort: Location?,
    vorhanden: Set<Long>,
    onWaehlen: (Exercise) -> Unit,
    onDismiss: () -> Unit,
) {
    var nurAmOrt by remember { mutableStateOf(true) }
    val alternativen = remember(uebung, alle, ort, nurAmOrt) {
        OrtRegeln.alternativen(uebung, alle, ort.takeIf { nurAmOrt })
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding)
                .navigationBarsPadding(),
        ) {
            Text(tr("Ersatz für ${standardText(uebung.name)}", "Replacement for ${standardText(uebung.name)}"), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
            Text(
                buildString {
                    append(tr("Gleiche Muskelgruppe", "Same muscle group"))
                    if (ort != null && nurAmOrt) append(tr(", machbar am Ort „${ort.name}“", ", possible at “${ort.name}”"))
                    append(tr(". Gilt nur für dieses Training.", ". Only for this workout."))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Dimens.SpaceXxs, bottom = Dimens.SpaceXs),
            )
            if (anzahlSaetze > 0) {
                Text(
                    tr("${anzahlSaetze.saetzeMitVerb("bleibt", "bleiben")} bei ${standardText(uebung.name)} in der Historie. Die neue Übung beginnt leer.", "${anzahlSaetze.saetzeMitVerb("stays", "stay")} with ${standardText(uebung.name)} in the history. The new exercise starts empty."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = Dimens.SpaceXs),
                )
            }
            if (ort != null) {
                AuswahlChip(tr("Nur am Ort ${ort.name}", "Only at ${ort.name}"), nurAmOrt, { nurAmOrt = !nurAmOrt }, Modifier.padding(bottom = Dimens.SpaceXs))
            }
            if (alternativen.isEmpty()) {
                Text(
                    tr("Keine passende Alternative gefunden. Lege im Übungsdialog weitere Übungen an oder wähle einen anderen Ort.", "No matching alternative found. Create more exercises or choose another place."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = Dimens.SpaceM),
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    items(alternativen, key = { it.id }) { alternative ->
                        UebungsAuswahlZeile(alternative, schonImTraining = alternative.id in vorhanden, onClick = { onWaehlen(alternative) })
                    }
                }
            }
        }
    }
}

/** Zeile der Auswahl-Sheets: Name, „Muskelgruppe · Gerät“; bereits vorhandene Übungen mit Hinweis statt ausgegraut. */
@Composable
fun UebungsAuswahlZeile(uebung: Exercise, schonImTraining: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = Dimens.SpaceXs),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(standardText(uebung.name), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            listOfNotNull(uebung.untergruppe?.let(::standardText), uebung.geraet?.anzeigename).joinToString(" · ").ifEmpty { uebung.muskelgruppe.anzeigename },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (schonImTraining) {
            Text(
                tr("Schon im Training · Antippen springt zur Übung", "Already in the workout · tap to jump to it"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Entfernen einer Übung mit geloggten Sätzen: der einzige Dialog des Ablaufs; beide Buttons gleich sichtbar. */
@Composable
fun EntfernenDialog(uebung: Exercise, anzahlSaetze: Int, onEntfernen: () -> Unit, onAbbrechen: () -> Unit) {
    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(tr("${standardText(uebung.name)} entfernen?", "Remove ${standardText(uebung.name)}?")) },
        text = {
            Text(
                tr("${anzahlSaetze.saetzeMitVerb("bleibt", "bleiben")} in der Historie. Nur die noch offenen Sätze entfallen.", "${anzahlSaetze.saetzeMitVerb("stays", "stay")} in the history. Only the remaining sets are removed."),
            )
        },
        confirmButton = {
            TextButton(onClick = onEntfernen, modifier = Modifier.heightIn(min = Dimens.TouchTarget)) {
                Text(tr("Entfernen", "Remove"), style = MaterialTheme.typography.titleMedium)
            }
        },
        dismissButton = {
            TextButton(onClick = onAbbrechen, modifier = Modifier.heightIn(min = Dimens.TouchTarget)) {
                Text(tr("Abbrechen", "Cancel"), style = MaterialTheme.typography.titleMedium)
            }
        },
    )
}

/**
 * Kompakte Zeile: Name, Status, geloggte Sätze; ganze Zeile tippbar, klappt zum vollen Block auf. [hinweis] ersetzt den
 * Status entfernter/ersetzter Übungen („Als Nächstes“, „Abgeschlossen“); abgeschlossene Übungen tragen ein Häkchen.
 */
@Composable
fun KompakteUebungsZeile(block: UebungsBlock, saetze: List<SetEntry>, onClick: () -> Unit, hinweis: String? = null) {
    val colors = MaterialTheme.colorScheme
    val name = standardText(block.planExercise.exercise.name)
    val status = hinweis ?: when (block.status) {
        com.trainingsapp.app.domain.session.UebungsStatus.ERSETZT -> tr("Ersetzt durch ${block.ersetztDurchName ?: "andere Übung"}", "Replaced by ${block.ersetztDurchName ?: "another exercise"}")
        else -> tr("Aus der Einheit entfernt", "Removed from the workout")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.TouchTarget)
            .clickable(role = Role.Button, onClickLabel = tr("$name aufklappen", "Expand $name"), onClick = onClick)
            .padding(vertical = Dimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                if (block.status == com.trainingsapp.app.domain.session.UebungsStatus.FERTIG) {
                    Icon(AppIcons.Check, contentDescription = null, tint = colors.primary)
                }
                Text(name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            if (saetze.isNotEmpty()) {
                Text(
                    saetze.sortedBy { it.satzNummer }.joinToString(" · ") { it.kurzText() },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Text(saetze.size.saetzeText(), style = MaterialTheme.typography.numberSmall, color = colors.onSurface)
        Icon(AppIcons.TrendFlat, contentDescription = null, tint = colors.onSurfaceVariant)
    }
}
