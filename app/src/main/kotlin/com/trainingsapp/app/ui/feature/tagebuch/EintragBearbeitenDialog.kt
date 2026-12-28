package com.trainingsapp.app.ui.feature.tagebuch

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.common.formatTausend
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.EssensEintrag
import com.trainingsapp.app.data.model.Lebensmittel
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.Menge
import com.trainingsapp.app.data.model.Mengen
import com.trainingsapp.app.domain.nutrition.EintragKorrektur
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val TAGESFORMAT = DateTimeFormatter.ofPattern(tr("EE, dd.MM.", "EE, d MMM"), Sprache.locale)

/** Was zum Korrigieren eines Eintrags gebraucht wird. */
data class EintragBearbeitung(
    val eintrag: EssensEintrag,
    /** Rechenbasis für eine neue Menge; null bei „Schnell-Kalorien“. */
    val basis: Lebensmittel?,
    /** Das eigene Lebensmittel hinter dem Eintrag, falls es noch existiert — dann lassen sich auch seine Werte korrigieren. */
    val eigenesLebensmittel: Lebensmittel?,
    val anzahlEintraege: Int,
)

/**
 * Einen Tagebuch-Eintrag korrigieren: Menge und Einheit (bzw. kcal bei „Schnell-Kalorien“), Mahlzeit und Tag. Bei eigenen
 * Lebensmitteln führt ein Knopf zu deren Nährwerten, falls der Tippfehler dort steckt.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EintragBearbeitenDialog(
    bearbeitung: EintragBearbeitung,
    onSpeichern: (EssensEintrag) -> Unit,
    onLoeschen: () -> Unit,
    onLebensmittelKorrigieren: (Lebensmittel, LebensmittelEingabe) -> Unit,
    onAbbrechen: () -> Unit,
) {
    val eintrag = bearbeitung.eintrag
    val basis = bearbeitung.basis
    var einheit by remember { mutableStateOf(eintrag.einheit) }
    var eingabe by remember {
        mutableStateOf(if (basis != null) eintrag.menge.formatKg() else eintrag.naehrwerte.kcal.roundToInt().toString())
    }
    var mahlzeit by remember { mutableStateOf(eintrag.mahlzeit) }
    var datum by remember { mutableStateOf(eintrag.datum) }
    var lebensmittelBearbeiten by remember { mutableStateOf(false) }

    val portion = basis?.portionName?.takeIf { basis.portionGramm != null }
    val wert = eingabe.parseGermanDouble()?.takeIf { it > 0 && it <= 5000 }
    val neu: EssensEintrag? = when {
        wert == null -> null
        basis != null -> EintragKorrektur.mitNeuerMenge(eintrag, basis, Menge(wert, einheit), mahlzeit, datum)
        else -> EintragKorrektur.schnellKalorienNeu(eintrag, wert, mahlzeit, datum)
    }

    fun waehleEinheit(e: String) {
        if (e == einheit) return
        einheit = e
        eingabe = if (e == Mengen.GRAMM || e == Mengen.MILLILITER) "100" else "1"
    }

    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(standardText(eintrag.name)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (basis != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppFilterChip(label = Mengen.GRAMM, selected = einheit == Mengen.GRAMM, onClick = { waehleEinheit(Mengen.GRAMM) })
                        AppFilterChip(label = Mengen.MILLILITER, selected = einheit == Mengen.MILLILITER, onClick = { waehleEinheit(Mengen.MILLILITER) })
                        if (portion != null) AppFilterChip(label = standardText(portion), selected = einheit == portion, onClick = { waehleEinheit(portion) })
                    }
                }
                OutlinedTextField(
                    value = eingabe,
                    onValueChange = { eingabe = it },
                    label = { Text(if (basis != null) tr("Menge in $einheit", "Amount (${standardText(einheit)})") else tr("Kalorien (kcal)", "Calories (kcal)")) },
                    isError = wert == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = appTextFieldColors(),
                )
                Text(
                    neu?.let { n ->
                        if (basis != null) {
                            tr("${n.mengeText} · ${n.naehrwerte.kcal.roundToInt().formatTausend()} kcal · P ${n.naehrwerte.protein.roundToInt()} · KH ${n.naehrwerte.kohlenhydrate.roundToInt()} · F ${n.naehrwerte.fett.roundToInt()}", "${n.mengeText} · ${n.naehrwerte.kcal.roundToInt().formatTausend()} kcal · P ${n.naehrwerte.protein.roundToInt()} · C ${n.naehrwerte.kohlenhydrate.roundToInt()} · F ${n.naehrwerte.fett.roundToInt()}")
                        } else {
                            tr("Hier änderst du nur die Kalorien. Eingetragene Makros bleiben unverändert.", "Only calories are changed here. Logged macros stay as they are.")
                        }
                    } ?: tr("Bitte eine Zahl zwischen 0 und 5000 eingeben", "Enter a number between 0 and 5000"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(tr("Mahlzeit", "Meal"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Mahlzeit.entries.forEach { m ->
                        AppFilterChip(label = m.anzeigename, selected = mahlzeit == m, onClick = { mahlzeit = m })
                    }
                }
                Text(tr("Tag", "Day"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconButton(onClick = { datum = datum.minusDays(1) }) { Icon(AppIcons.Back, contentDescription = tr("Einen Tag früher", "One day earlier")) }
                    Text(
                        datum.format(TAGESFORMAT),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    AppIconButton(onClick = { datum = datum.plusDays(1) }) { Icon(AppIcons.TrendFlat, contentDescription = tr("Einen Tag später", "One day later")) }
                }
                bearbeitung.eigenesLebensmittel?.let { l ->
                    TextButton(onClick = { lebensmittelBearbeiten = true }) { Text(tr("Nährwerte von „${l.name}“ korrigieren", "Correct nutrition values of “${l.name}”")) }
                }
                TextButton(onClick = onLoeschen) { Text(tr("Eintrag löschen", "Delete entry"), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(enabled = neu != null, onClick = { neu?.let(onSpeichern) }) { Text(tr("Speichern", "Save")) } },
        dismissButton = { TextButton(onClick = onAbbrechen) { Text(tr("Abbrechen", "Cancel")) } },
    )

    val eigenes = bearbeitung.eigenesLebensmittel
    if (lebensmittelBearbeiten && eigenes != null) {
        LebensmittelDialog(
            vorhanden = eigenes,
            anzahlEintraege = bearbeitung.anzahlEintraege,
            onAbbrechen = { lebensmittelBearbeiten = false },
            onSpeichern = { e ->
                lebensmittelBearbeiten = false
                onLebensmittelKorrigieren(eigenes, e)
            },
        )
    }
}
