package com.trainingsapp.app.ui.feature.aktivitaet

import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.tr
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import com.trainingsapp.app.core.common.filterDezimalEingabe
import com.trainingsapp.app.core.common.filterGanzzahlEingabe
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.data.model.enumOder
import java.time.Instant
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.domain.calories.Verbrauch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val TAGESFORMAT = DateTimeFormatter.ofPattern(tr("EE, dd.MM.", "EE, d MMM"), Sprache.locale)
private const val MAX_MINUTEN = 1_440

/** Eine neue Aktivität für [datum]; mit ID 0 weiß [AktivitaetEditor], dass angelegt statt geändert wird. */
fun neueAktivitaet(datum: LocalDate = LocalDate.now()) =
    Aktivitaet(datum = datum, sportart = Sportart.JOGGEN, minuten = 0)

/** „Joggen · 30 Min. · 5,2 km“ — für die Zeilen im Tagebuch und in der Historie. */
fun Aktivitaet.beschreibung(): String = listOfNotNull(
    sportart.anzeigename,
    tr("$minuten Min.", "$minuten min"),
    distanzKm?.let { "${it.formatKg()} km" },
).joinToString(" · ")

/** „≈ 360 kcal“ bei Schätzung, „360 kcal“ bei eigener Angabe; ohne Wert (kein Gewicht) „–“. */
fun kcalText(kcal: Int?, geschaetzt: Boolean): String =
    if (kcal == null) "–" else "${if (geschaetzt) "≈ " else ""}${kcal.formatTausend()} kcal"

/** Saver für den Dialogzustand in den Aufruf-Routen (überlebt Drehen und Konfigurationswechsel). */
val AktivitaetNullbarSaver: Saver<Aktivitaet?, Any> = listSaver(
    save = { a ->
        if (a == null) emptyList()
        else listOf(
            a.id,
            a.datum.toString(),
            a.sportart.name,
            a.minuten,
            a.distanzKm ?: -1.0,
            a.intensitaet.name,
            a.kcal ?: -1,
            a.notiz ?: "",
            a.erstelltAm.toEpochMilli(),
        )
    },
    restore = { liste ->
        if (liste.isEmpty()) null
        else Aktivitaet(
            id = (liste[0] as Number).toLong(),
            datum = LocalDate.parse(liste[1] as String),
            sportart = enumOder(liste[2] as String, Sportart.JOGGEN),
            minuten = (liste[3] as Number).toInt(),
            distanzKm = (liste[4] as Number).toDouble().takeIf { it >= 0.0 },
            intensitaet = enumOder(liste[5] as String, Intensitaet.MODERAT),
            kcal = (liste[6] as Number).toInt().takeIf { it >= 0 },
            notiz = (liste[7] as String).ifEmpty { null },
            erstelltAm = Instant.ofEpochMilli((liste[8] as Number).toLong()),
        )
    },
)

/**
 * Aktivität eintragen oder korrigieren: Sportart, Minuten, optional Strecke und eigene kcal, Intensität, Tag.
 * Die kcal sind eine MET-Schätzung aus Sportart, Intensität und Körpergewicht — eine eigene Angabe (z. B. von der
 * Sportuhr) hat Vorrang. Speichern und Löschen laufen über das eigene ViewModel, [onFertig] schließt den Dialog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AktivitaetEditor(
    aktivitaet: Aktivitaet,
    onFertig: () -> Unit,
    viewModel: AktivitaetViewModel = hiltViewModel(),
) {
    val gewicht by viewModel.gewichtKg.collectAsState()
    val neu = aktivitaet.id == 0L
    var sportart by rememberSaveable(aktivitaet.id) { mutableStateOf(aktivitaet.sportart) }
    var intensitaet by rememberSaveable(aktivitaet.id) { mutableStateOf(aktivitaet.intensitaet) }
    var minuten by rememberSaveable(aktivitaet.id) { mutableStateOf(aktivitaet.minuten.takeIf { it > 0 }?.toString() ?: "") }
    var strecke by rememberSaveable(aktivitaet.id) { mutableStateOf(aktivitaet.distanzKm?.formatKg() ?: "") }
    var eigeneKcal by rememberSaveable(aktivitaet.id) { mutableStateOf(aktivitaet.kcal?.toString() ?: "") }
    var datumIso by rememberSaveable(aktivitaet.id) { mutableStateOf(aktivitaet.datum.toString()) }
    var zeigeLoeschenDialog by rememberSaveable(aktivitaet.id) { mutableStateOf(false) }
    val datum = LocalDate.parse(datumIso)

    val minutenWert = minuten.toIntOrNull()?.takeIf { it in 1..MAX_MINUTEN }
    // Leere Felder sind erlaubt (optional); ein ungültiger Text sperrt das Speichern statt still verworfen zu werden.
    val streckeWert = strecke.takeIf { it.isNotBlank() }?.let { s -> s.parseGermanDouble()?.takeIf { it in 0.0..1000.0 } }
    val kcalWert = eigeneKcal.takeIf { it.isNotBlank() }?.let { s -> s.toIntOrNull()?.takeIf { it in 1..20_000 } }
    val streckeOk = strecke.isBlank() || streckeWert != null
    val kcalOk = eigeneKcal.isBlank() || kcalWert != null
    val schaetzung = minutenWert?.let { m -> gewicht?.let { Verbrauch.kcalSchaetzung(sportart, intensitaet, m, it) } }

    // Krafttraining wird über eigene Trainingseinheiten erfasst — hier ausgeblendet, um Doppelzählung von kcal/XP zu vermeiden.
    val sportarten = remember(sportart) {
        Sportart.entries.filter { it != Sportart.GYM || it == sportart }
    }

    AlertDialog(
        onDismissRequest = onFertig,
        title = { Text(if (neu) tr("Aktivität eintragen", "Log activity") else tr("Aktivität bearbeiten", "Edit activity")) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                    sportarten.forEach { s -> AppFilterChip(s.anzeigename, sportart == s, { sportart = s }) }
                }
                OutlinedTextField(
                    value = minuten,
                    onValueChange = { minuten = filterGanzzahlEingabe(it, 4) },
                    label = { Text(tr("Minuten", "Minutes")) },
                    isError = minutenWert == null && minuten.isNotEmpty(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = appTextFieldColors(),
                )
                OutlinedTextField(
                    value = strecke,
                    onValueChange = { strecke = filterDezimalEingabe(it, 7) },
                    label = { Text(tr("Strecke in km (optional)", "Distance in km (optional)")) },
                    isError = !streckeOk,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = appTextFieldColors(),
                )
                Text(tr("Intensität", "Intensity"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                    Intensitaet.entries.forEach { i -> AppFilterChip(i.anzeigename, intensitaet == i, { intensitaet = i }) }
                }
                OutlinedTextField(
                    value = eigeneKcal,
                    onValueChange = { eigeneKcal = filterGanzzahlEingabe(it, 5) },
                    label = { Text(tr("Eigene kcal (optional)", "Your own kcal (optional)")) },
                    isError = !kcalOk,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = appTextFieldColors(),
                )
                Text(
                    when {
                        kcalWert != null -> kcalText(kcalWert, geschaetzt = false) + tr(" · deine Angabe zählt statt der Schätzung", " · your value counts instead of the estimate")
                        gewicht == null -> tr("Für eine Schätzung fehlt dein Gewicht — trag es im Kalorien-Rechner ein.", "Your weight is missing for an estimate. Enter it in the calorie calculator.")
                        schaetzung != null -> kcalText(schaetzung, geschaetzt = true) + tr(" · Schätzung aus Sportart, Intensität und Gewicht", " · estimated from sport, intensity and weight")
                        else -> tr("Trage die Minuten ein, dann siehst du die geschätzten kcal.", "Enter the minutes to see the estimated kcal.")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(tr("Tag", "Day"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconButton(onClick = { datumIso = datum.minusDays(1).toString() }) { Icon(AppIcons.Back, contentDescription = tr("Einen Tag früher", "One day earlier")) }
                    Text(
                        datum.format(TAGESFORMAT),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    AppIconButton(
                        onClick = { datumIso = datum.plusDays(1).toString() },
                        enabled = datum < LocalDate.now(),
                    ) { Icon(AppIcons.TrendFlat, contentDescription = tr("Einen Tag später", "One day later")) }
                }
                if (!neu) {
                    TextButton(onClick = { zeigeLoeschenDialog = true }) {
                        Text(tr("Aktivität löschen", "Delete activity"), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = minutenWert != null && streckeOk && kcalOk,
                onClick = {
                    viewModel.speichere(
                        aktivitaet.copy(
                            datum = datum, sportart = sportart, minuten = minutenWert ?: return@TextButton,
                            distanzKm = streckeWert, intensitaet = intensitaet, kcal = kcalWert,
                        ),
                    )
                    onFertig()
                },
            ) { Text(tr("Speichern", "Save")) }
        },
        dismissButton = { TextButton(onClick = onFertig) { Text(tr("Abbrechen", "Cancel")) } },
    )

    if (zeigeLoeschenDialog) {
        ConfirmDeleteDialog(
            title = tr("Aktivität löschen?", "Delete activity?"),
            text = tr("${aktivitaet.beschreibung()} wird unwiderruflich entfernt.", "${aktivitaet.beschreibung()} will be removed permanently."),
            onConfirm = {
                zeigeLoeschenDialog = false
                viewModel.loesche(aktivitaet.id)
                onFertig()
            },
            onDismiss = { zeigeLoeschenDialog = false },
        )
    }
}
