package com.trainingsapp.app.ui.feature.tagebuch

import com.trainingsapp.app.core.common.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import com.trainingsapp.app.data.model.Lebensmittel
import com.trainingsapp.app.data.model.Mengen
import com.trainingsapp.app.data.model.Naehrwerte

/** Die Eingaben des Dialogs, geprüft und bereit zum Speichern. */
data class LebensmittelEingabe(
    val name: String,
    val je100g: Naehrwerte,
    val portionName: String?,
    val portionGramm: Double?,
    /** Nur beim Bearbeiten: bisherige Einträge mit den neuen Werten korrigieren. */
    val eintraegeMitkorrigieren: Boolean,
)

/**
 * Eigenes Lebensmittel anlegen ([vorhanden] = null) oder korrigieren. Beim Korrigieren fragt ein Häkchen, ob auch die
 * [anzahlEintraege] bisherigen Einträge die neuen Werte übernehmen — voreingestellt, weil meist ein Tippfehler der
 * Grund ist.
 */
@Composable
fun LebensmittelDialog(
    vorhanden: Lebensmittel?,
    anzahlEintraege: Int,
    onAbbrechen: () -> Unit,
    onSpeichern: (LebensmittelEingabe) -> Unit,
    onLoeschen: (() -> Unit)? = null,
    hinweis: String? = null,
) {
    fun Double?.text() = this?.formatKg() ?: ""
    var name by remember { mutableStateOf(vorhanden?.name ?: "") }
    var kcal by remember { mutableStateOf(vorhanden?.je100g?.kcal.text()) }
    var protein by remember { mutableStateOf(vorhanden?.je100g?.protein.text()) }
    var kh by remember { mutableStateOf(vorhanden?.je100g?.kohlenhydrate.text()) }
    var fett by remember { mutableStateOf(vorhanden?.je100g?.fett.text()) }
    var portionName by remember { mutableStateOf(vorhanden?.portionName ?: "") }
    var portion by remember { mutableStateOf(vorhanden?.portionGramm.text()) }
    var mitkorrigieren by remember { mutableStateOf(true) }
    var loeschenFragen by remember { mutableStateOf(false) }

    val kcalWert = kcal.parseGermanDouble()?.takeIf { it in 0.0..900.0 }
    val proteinWert = protein.ifBlank { "0" }.parseGermanDouble()?.takeIf { it in 0.0..100.0 }
    val khWert = kh.ifBlank { "0" }.parseGermanDouble()?.takeIf { it in 0.0..100.0 }
    val fettWert = fett.ifBlank { "0" }.parseGermanDouble()?.takeIf { it in 0.0..100.0 }
    val portionWert = portion.takeIf { it.isNotBlank() }?.parseGermanDouble()?.takeIf { it > 0 && it <= 2000 }
    val portionKlar = portion.isBlank() ||
        (portionWert != null && portionName.isNotBlank() && portionName.trim() !in listOf(Mengen.GRAMM, Mengen.MILLILITER))
    val gueltig = name.isNotBlank() && kcalWert != null && proteinWert != null && khWert != null && fettWert != null && portionKlar

    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(if (vorhanden == null) tr("Eigenes Lebensmittel", "Custom food") else tr("Lebensmittel bearbeiten", "Edit food")) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                hinweis?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
                Text(tr("Nährwerte je 100 g (bzw. 100 ml) — so stehen sie meist auf der Packung.", "Nutrition values per 100 g (or 100 ml), as usually printed on the packaging."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Feld("Name", name, { name = it }, KeyboardType.Text, true)
                Feld(tr("Kalorien (kcal)", "Calories (kcal)"), kcal, { kcal = it }, KeyboardType.Decimal, kcalWert != null || kcal.isEmpty())
                Feld("Protein (g)", protein, { protein = it }, KeyboardType.Decimal, proteinWert != null)
                Feld(tr("Kohlenhydrate (g)", "Carbs (g)"), kh, { kh = it }, KeyboardType.Decimal, khWert != null)
                Feld(tr("Fett (g)", "Fat (g)"), fett, { fett = it }, KeyboardType.Decimal, fettWert != null)
                Text(tr("Optional: eine übliche Portion", "Optional: a usual portion"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Feld(tr("Name der Portion (z. B. Stück, Scheibe)", "Portion name (e.g. piece, slice)"), portionName, { portionName = it.take(14) }, KeyboardType.Text, true)
                Feld(tr("Gramm je Portion", "Grams per portion"), portion, { portion = it }, KeyboardType.Decimal, portion.isBlank() || portionWert != null)
                if (vorhanden != null && anzahlEintraege > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(value = mitkorrigieren, onValueChange = { mitkorrigieren = it }, role = Role.Checkbox),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = mitkorrigieren, onCheckedChange = null)
                        Text(
                            if (anzahlEintraege == 1) tr("Auch den bisherigen Eintrag korrigieren", "Also correct the existing entry") else tr("Auch die $anzahlEintraege bisherigen Einträge korrigieren", "Also correct the $anzahlEintraege existing entries"),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Text(
                        if (mitkorrigieren) {
                            tr("Tagebuch und Statistik übernehmen die neuen Werte — richtig bei einem Tippfehler.", "Diary and statistics take the new values. Right for a typo.")
                        } else {
                            tr("Vergangene Tage bleiben, wie sie sind — richtig, wenn sich nur das Produkt geändert hat.", "Past days stay as they are. Right if only the product changed.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onLoeschen != null) {
                    TextButton(onClick = { loeschenFragen = true }) {
                        Text(tr("Lebensmittel löschen", "Delete food"), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = gueltig,
                onClick = {
                    onSpeichern(
                        LebensmittelEingabe(
                            name = name.trim(),
                            je100g = Naehrwerte(kcalWert ?: 0.0, proteinWert ?: 0.0, fettWert ?: 0.0, khWert ?: 0.0),
                            portionName = portionName.trim().takeIf { portionWert != null },
                            portionGramm = portionWert,
                            eintraegeMitkorrigieren = mitkorrigieren,
                        ),
                    )
                },
            ) { Text(if (vorhanden == null) tr("Anlegen", "Create") else tr("Speichern", "Save")) }
        },
        dismissButton = { TextButton(onClick = onAbbrechen) { Text(tr("Abbrechen", "Cancel")) } },
    )

    if (loeschenFragen && onLoeschen != null) {
        ConfirmDeleteDialog(
            title = tr("Lebensmittel löschen?", "Delete food?"),
            text = tr("„${vorhanden?.name}“ verschwindet aus deinen Lebensmitteln. Bisherige Tagebuch-Einträge bleiben mit ihren Werten erhalten.", "“${vorhanden?.name}” disappears from your foods. Existing diary entries keep their values."),
            onConfirm = {
                loeschenFragen = false
                onLoeschen()
            },
            onDismiss = { loeschenFragen = false },
        )
    }
}

@Composable
internal fun Feld(label: String, wert: String, onChange: (String) -> Unit, typ: KeyboardType, gueltig: Boolean) {
    OutlinedTextField(
        value = wert,
        onValueChange = onChange,
        label = { Text(label) },
        isError = !gueltig,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = typ),
        modifier = Modifier.fillMaxWidth(),
        colors = appTextFieldColors(),
    )
}

/** Das gespeicherte Lebensmittel mit den korrigierten Angaben; ID, Quelle und Favorit bleiben. */
fun Lebensmittel.mitEingabe(eingabe: LebensmittelEingabe): Lebensmittel = copy(
    name = eingabe.name,
    je100g = eingabe.je100g,
    portionName = eingabe.portionName,
    portionGramm = eingabe.portionGramm,
    // Eine entfernte Portion darf nicht als zuletzt benutzte Einheit stehen bleiben.
    standardEinheit = standardEinheit?.takeIf { it == Mengen.GRAMM || it == Mengen.MILLILITER || it == eingabe.portionName },
)
