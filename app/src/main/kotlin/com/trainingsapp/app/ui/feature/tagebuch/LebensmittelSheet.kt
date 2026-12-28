package com.trainingsapp.app.ui.feature.tagebuch

import androidx.activity.result.contract.ActivityResultContracts
import com.trainingsapp.app.domain.nutrition.Barcode
import com.trainingsapp.app.core.designsystem.component.AuswahlChip
import com.journeyapps.barcodescanner.ScanOptions
import com.journeyapps.barcodescanner.ScanContract
import androidx.activity.compose.rememberLauncherForActivityResult
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import com.trainingsapp.app.core.designsystem.component.AppSecondaryButton
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.data.model.Lebensmittel
import com.trainingsapp.app.data.model.LebensmittelQuelle
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.Menge
import com.trainingsapp.app.data.model.Mengen
import com.trainingsapp.app.data.model.Naehrwerte
import com.trainingsapp.app.domain.nutrition.Tagebuch
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class Dialog { SCHNELL, EIGENES }

/** „Zu <Mahlzeit> hinzufügen“: Suche im Katalog und in eigenen Lebensmitteln, Favoriten, zuletzt Gegessenes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LebensmittelSheet(
    mahlzeit: Mahlzeit,
    datum: LocalDate,
    onDismiss: () -> Unit,
    viewModel: LebensmittelViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    var gewaehlt by remember { mutableStateOf<LebensmittelZeile?>(null) }
    // Eigenes Lebensmittel, das gerade korrigiert wird, und wie viele Einträge es nutzen.
    var bearbeiten by remember { mutableStateOf<Pair<Lebensmittel, Int>?>(null) }
    var dialog by remember { mutableStateOf<Dialog?>(null) }
    // Nach einem Scan ohne Treffer: unter dieser Katalog-ID wird das neue Lebensmittel angelegt.
    var scanId by rememberSaveable { mutableStateOf<String?>(null) }
    var scanFehler by remember { mutableStateOf(false) }
    // Wie oft in diesem Fenster per Plus eingetragen wurde, als kurze Rückmeldung.
    var zuletztPlus by remember { mutableStateOf<String?>(null) }
    var plusZahl by remember { mutableStateOf(0) }
    val scanner = rememberLauncherForActivityResult(ScanContract()) { ergebnis ->
        val code = Barcode.ausgeschrieben(ergebnis.contents ?: return@rememberLauncherForActivityResult, ergebnis.formatName)
        scanFehler = false
        viewModel.sucheBarcode(code, onGefunden = { gewaehlt = it }) { neu ->
            if (neu == null) {
                scanFehler = true
            } else {
                scanId = neu
                dialog = Dialog.EIGENES
            }
        }
    }
    var ohneKamera by remember { mutableStateOf(false) }
    // Selbst fragen: Bei „Ablehnen“ meldet die Bibliothek sonst einen Kamerafehler auf Englisch.
    val kamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { erlaubt ->
        ohneKamera = !erlaubt
        if (erlaubt) scanner.launch(
            ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.PRODUCT_CODE_TYPES)
                .setPrompt(tr("Barcode auf der Packung in den Rahmen halten", "Hold the barcode on the package in the frame"))
                .setBeepEnabled(false)
                .setOrientationLocked(false),
        )
    }
    val scannen = {
        scanFehler = false
        kamera.launch(android.Manifest.permission.CAMERA)
    }
    // Das Eingabefeld hält seinen Text selbst. Käme er erst über den (verzögerten) ViewModel-Zustand zurück,
    // gingen bei schnellem Tippen Zeichen verloren und der Cursor spränge.
    var eingabe by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxHeight(0.9f)
                .padding(horizontal = Dimens.ScreenPadding)
                .navigationBarsPadding(),
        ) {
            Text(tr("Zu ${mahlzeit.anzeigename} hinzufügen", "Add to ${mahlzeit.anzeigename}"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            OutlinedTextField(
                value = eingabe,
                onValueChange = {
                    eingabe = it
                    viewModel.onSucheChange(it)
                },
                modifier = Modifier.fillMaxWidth().padding(top = Dimens.SpaceS),
                placeholder = { Text(tr("Lebensmittel suchen, z. B. Haferflocken", "Search food (German names), e.g. Haferflocken"), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                trailingIcon = {
                    AppIconButton(onClick = scannen) { Icon(AppIcons.Scan, contentDescription = tr("Barcode scannen", "Scan barcode")) }
                },
                singleLine = true,
                shape = pillenForm,
                colors = appTextFieldColors(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppSecondaryButton(tr("Schnell-Kalorien", "Quick calories"), { dialog = Dialog.SCHNELL }, Modifier.weight(1f))
                AppSecondaryButton(tr("Eigenes", "Custom"), { scanId = null; dialog = Dialog.EIGENES }, Modifier.weight(1f), icon = AppIcons.Add)
            }
            if (scanFehler) Hinweis(tr("Das war kein Produkt-Barcode.", "That was not a product barcode."))
            if (ohneKamera) Hinweis(tr("Zum Scannen braucht die App die Kamera. Erlauben kannst du sie in den Android-Einstellungen unter Apps → MyGymCal → Berechtigungen.", "Scanning needs the camera. You can allow it in Android settings under Apps → MyGymCal → Permissions."))
            zuletztPlus?.let { Hinweis(tr("Eingetragen: $it ($plusZahl in diesem Fenster)", "Logged: $it ($plusZahl in this window)")) }
            val eintragenDirekt: (LebensmittelZeile) -> Unit = { zeile ->
                viewModel.eintragen(zeile.lebensmittel, zeile.vorschlag, mahlzeit, datum, zeile.lebensmittel.istFavorit) {
                    zuletztPlus = zeile.lebensmittel.name
                    plusZahl++
                }
            }
            val sucht = eingabe.isNotBlank()
            LazyColumn(modifier = Modifier.weight(1f)) {
                when {
                    sucht && state.zuKurz -> item { Hinweis(tr("Bitte mindestens zwei Zeichen eingeben", "Enter at least two characters")) }
                    sucht && state.laedt -> item { Hinweis(tr("Lebensmittel werden geladen …", "Loading foods …")) }
                    // Zwischen Tastendruck und Ergebnis bleibt die alte Liste stehen, statt kurz „keine Treffer“ zu zeigen.
                    sucht && state.treffer.isEmpty() && state.suche == eingabe -> item {
                        Hinweis(tr("Keine Treffer. Versuche ein kürzeres Wort — oder lege das Lebensmittel mit „Eigenes“ selbst an.", "No results. Try a shorter German word, or create the food yourself with “Custom”."))
                    }
                    sucht -> {
                        item {
                            AuswahlChip(tr("Viel Protein zuerst", "High protein first"), state.nachProtein, { viewModel.onNachProteinChange(!state.nachProtein) })
                        }
                        items(state.treffer, key = { it.lebensmittel.katalogId ?: "e${it.lebensmittel.id}" }) { zeile ->
                            Zeile(zeile, { gewaehlt = zeile }) { l -> viewModel.zumBearbeiten(l) { bearbeiten = l to it } }
                        }
                    }
                    else -> {
                        if (state.favoriten.isNotEmpty()) {
                            item { Ueberschrift(tr("Favoriten", "Favourites")) }
                            items(state.favoriten, key = { "f${it.lebensmittel.id}" }) { zeile ->
                                Zeile(zeile, { gewaehlt = zeile }, onPlus = { eintragenDirekt(zeile) }) { l -> viewModel.zumBearbeiten(l) { bearbeiten = l to it } }
                            }
                        }
                        if (state.zuletzt.isNotEmpty()) {
                            item { Ueberschrift(tr("Zuletzt gegessen", "Recently eaten")) }
                            items(state.zuletzt, key = { "z${it.lebensmittel.name}" }) { zeile ->
                                Zeile(zeile, { gewaehlt = zeile }, onPlus = { eintragenDirekt(zeile) }) { l -> viewModel.zumBearbeiten(l) { bearbeiten = l to it } }
                            }
                        }
                        if (state.favoriten.isEmpty() && state.zuletzt.isEmpty()) {
                            item { Hinweis(tr("Suche oben nach einem Lebensmittel. Über 18.000 Einträge sind dabei, auch rund 480 fertige Gerichte wie Kartoffelpfanne mit Hähnchen.", "Search for a food above. There are more than 18,000 entries with German names, including about 480 dishes such as Kartoffelpfanne mit Hähnchen.")) }
                        }
                    }
                }
            }
        }
    }

    gewaehlt?.let { zeile ->
        MengeDialog(
            zeile = zeile,
            onAbbrechen = { gewaehlt = null },
            onEintragen = { lebensmittel, menge, favorit ->
                viewModel.eintragen(lebensmittel, menge, mahlzeit, datum, favorit) { onDismiss() }
            },
        )
    }
    when (dialog) {
        Dialog.SCHNELL -> SchnellDialog(
            onAbbrechen = { dialog = null },
            onEintragen = { kcal, protein, kh, fett -> viewModel.schnellKalorien(kcal, protein, kh, fett, mahlzeit, datum) { onDismiss() } },
        )
        Dialog.EIGENES -> LebensmittelDialog(
            vorhanden = null,
            anzahlEintraege = 0,
            hinweis = scanId?.let { tr("Barcode ${it.substringAfter(':')} ist nicht in der Datenbank. Lege das Produkt einmal an, beim nächsten Scan wird es gefunden.", "Barcode ${it.substringAfter(':')} is not in the database. Create the product once and the next scan finds it.") },
            onAbbrechen = { dialog = null },
            onSpeichern = { eingabe ->
                viewModel.eigenesAnlegen(eingabe.name, eingabe.je100g, eingabe.portionName, eingabe.portionGramm, scanId) { zeile ->
                    dialog = null
                    gewaehlt = zeile
                }
            },
        )
        null -> Unit
    }
    bearbeiten?.let { (lebensmittel, anzahl) ->
        LebensmittelDialog(
            vorhanden = lebensmittel,
            anzahlEintraege = anzahl,
            onAbbrechen = { bearbeiten = null },
            onSpeichern = { eingabe -> viewModel.eigenesKorrigieren(lebensmittel, eingabe) { bearbeiten = null } },
            onLoeschen = { viewModel.eigenesLoeschen(lebensmittel) { bearbeiten = null } },
        )
    }
}

@Composable
private fun Ueberschrift(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
    )
}

@Composable
private fun Hinweis(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = Dimens.SpaceM))
}

/** Eine Trefferzeile; eigene, gespeicherte Lebensmittel haben zusätzlich einen Stift zum Korrigieren. */
@Composable
private fun Zeile(zeile: LebensmittelZeile, onClick: () -> Unit, onPlus: (() -> Unit)? = null, onBearbeiten: (Lebensmittel) -> Unit) {
    val n = zeile.lebensmittel.je100g
    val bearbeitbar = zeile.lebensmittel.quelle == LebensmittelQuelle.EIGEN && zeile.lebensmittel.id != 0L
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.TouchTarget)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
    Column(Modifier.weight(1f)) {
        Text(zeile.lebensmittel.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            buildString {
                append(tr("${n.kcal.roundToInt().formatTausend()} kcal je 100 g · P ${n.protein.roundToInt()} · KH ${n.kohlenhydrate.roundToInt()} · F ${n.fett.roundToInt()}", "${n.kcal.roundToInt().formatTausend()} kcal per 100 g · P ${n.protein.roundToInt()} · C ${n.kohlenhydrate.roundToInt()} · F ${n.fett.roundToInt()}"))
                when (zeile.lebensmittel.quelle) {
                    LebensmittelQuelle.EIGEN -> append(tr(" · eigenes", " · custom"))
                    LebensmittelQuelle.SCHWEIZ -> append(tr(" · Schweiz", " · Switzerland"))
                    LebensmittelQuelle.OPEN_FOOD_FACTS -> append(" · Open Food Facts")
                    LebensmittelQuelle.GERICHT -> append(tr(" · Gericht", " · dish"))
                    LebensmittelQuelle.BLS -> Unit
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (onPlus != null) {
        AppIconButton(onClick = onPlus) {
            Icon(AppIcons.Add, contentDescription = tr("„${zeile.lebensmittel.name}“ sofort eintragen", "Log “${zeile.lebensmittel.name}” now"))
        }
    }
    if (bearbeitbar) {
        AppIconButton(onClick = { onBearbeiten(zeile.lebensmittel) }) {
            Icon(AppIcons.Edit, contentDescription = tr("„${zeile.lebensmittel.name}“ bearbeiten", "Edit “${zeile.lebensmittel.name}”"))
        }
    }
    }
}

/**
 * Menge wählen: Gramm, Milliliter oder die Portion des Lebensmittels („Stück“, „Scheibe“ …). Hat das Lebensmittel
 * noch keine Portion, lässt sie sich hier festlegen und wird für das nächste Mal gemerkt.
 */
@Composable
private fun MengeDialog(
    zeile: LebensmittelZeile,
    onAbbrechen: () -> Unit,
    onEintragen: (Lebensmittel, Menge, Boolean) -> Unit,
) {
    var lebensmittel by remember { mutableStateOf(zeile.lebensmittel) }
    var einheit by remember { mutableStateOf(zeile.vorschlag.einheit) }
    var eingabe by remember { mutableStateOf(zeile.vorschlag.wert.formatKg()) }
    var favorit by remember { mutableStateOf(zeile.lebensmittel.istFavorit) }
    var portionBearbeiten by remember { mutableStateOf(false) }

    val portion = lebensmittel.portionName?.takeIf { lebensmittel.portionGramm != null }
    val wert = eingabe.parseGermanDouble()?.takeIf { it > 0 && it <= 5000 }
    val menge = wert?.let { Menge(it, einheit) }
    val gramm = menge?.let { Mengen.gramm(it, lebensmittel) }
    val werte = gramm?.let { Tagebuch.fuerMenge(lebensmittel.je100g, it) }

    fun waehleEinheit(neu: String) {
        // Beim Wechsel eine sinnvolle Startmenge setzen: 1 Stück, aber 100 g bzw. 100 ml.
        if (neu == einheit) return
        einheit = neu
        eingabe = if (neu == Mengen.GRAMM || neu == Mengen.MILLILITER) "100" else "1"
    }

    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(lebensmittel.name) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppFilterChip(label = Mengen.GRAMM, selected = einheit == Mengen.GRAMM, onClick = { waehleEinheit(Mengen.GRAMM) })
                    AppFilterChip(label = Mengen.MILLILITER, selected = einheit == Mengen.MILLILITER, onClick = { waehleEinheit(Mengen.MILLILITER) })
                    if (portion != null) {
                        AppFilterChip(label = standardText(portion), selected = einheit == portion, onClick = { waehleEinheit(portion) })
                    }
                }
                OutlinedTextField(
                    value = eingabe,
                    onValueChange = { eingabe = it },
                    label = { Text(tr("Menge in $einheit", "Amount (${standardText(einheit)})")) },
                    isError = wert == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = appTextFieldColors(),
                )
                Text(
                    if (werte != null && gramm != null) {
                        buildString {
                            if (einheit == portion) append("${gramm.formatKg()} g · ")
                            append(tr("${werte.kcal.roundToInt().formatTausend()} kcal · Protein ${werte.protein.roundToInt()} g · KH ${werte.kohlenhydrate.roundToInt()} g · Fett ${werte.fett.roundToInt()} g", "${werte.kcal.roundToInt().formatTausend()} kcal · protein ${werte.protein.roundToInt()} g · carbs ${werte.kohlenhydrate.roundToInt()} g · fat ${werte.fett.roundToInt()} g"))
                        }
                    } else {
                        tr("Bitte eine Menge zwischen 0 und 5000 eingeben", "Enter an amount between 0 and 5000")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (einheit == Mengen.MILLILITER) {
                    Text(
                        tr("Milliliter werden wie Gramm gerechnet — bei Wasser, Milch und Saft genau genug, bei Öl etwas zu hoch.", "Millilitres are counted as grams. Accurate enough for water, milk and juice, a little too high for oil."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (portion == null || portionBearbeiten) {
                    PortionFelder(
                        name = lebensmittel.portionName,
                        gramm = lebensmittel.portionGramm,
                        onFestlegen = { name, g ->
                            lebensmittel = lebensmittel.copy(portionName = name, portionGramm = g)
                            portionBearbeiten = false
                            einheit = name
                            eingabe = "1"
                        },
                    )
                } else {
                    TextButton(onClick = { portionBearbeiten = true }) { Text(tr("Portionsgröße ändern ($portion = ${lebensmittel.portionGramm?.formatKg()} g)", "Change portion size (${standardText(portion)} = ${lebensmittel.portionGramm?.formatKg()} g)")) }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = favorit, onValueChange = { favorit = it }, role = Role.Checkbox),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = favorit, onCheckedChange = null)
                    Text(tr("Als Favorit merken", "Save as favourite"), modifier = Modifier.padding(start = 8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = menge != null && gramm != null, onClick = { menge?.let { onEintragen(lebensmittel, it, favorit) } }) {
                Text(tr("Eintragen", "Log"))
            }
        },
        dismissButton = { TextButton(onClick = onAbbrechen) { Text(tr("Abbrechen", "Cancel")) } },
    )
}

/** „1 Stück = 60 g“ festlegen. */
@Composable
private fun PortionFelder(name: String?, gramm: Double?, onFestlegen: (String, Double) -> Unit) {
    var bezeichnung by remember { mutableStateOf(name ?: tr("Stück", "piece")) }
    var grammText by remember { mutableStateOf(gramm?.formatKg() ?: "") }
    val g = grammText.parseGermanDouble()?.takeIf { it > 0 && it <= 5000 }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(tr("Portion festlegen (z. B. 1 Stück = 60 g)", "Set a portion (e.g. 1 piece = 60 g)"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = bezeichnung,
                onValueChange = { bezeichnung = it.take(14) },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = appTextFieldColors(),
            )
            OutlinedTextField(
                value = grammText,
                onValueChange = { grammText = it },
                label = { Text(tr("Gramm", "Grams")) },
                isError = grammText.isNotBlank() && g == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                colors = appTextFieldColors(),
            )
        }
        TextButton(
            enabled = bezeichnung.isNotBlank() && bezeichnung.trim() !in listOf(Mengen.GRAMM, Mengen.MILLILITER) && g != null,
            onClick = { g?.let { onFestlegen(bezeichnung.trim().let { b -> if (b == tr("Stück", "piece")) "Stück" else b }, it) } },
        ) { Text(tr("Portion übernehmen", "Use portion")) }
    }
}

@Composable
private fun SchnellDialog(onAbbrechen: () -> Unit, onEintragen: (kcal: Double, protein: Double, kohlenhydrate: Double, fett: Double) -> Unit) {
    var eingabe by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var kh by remember { mutableStateOf("") }
    var fett by remember { mutableStateOf("") }
    fun gramm(text: String) = text.ifBlank { "0" }.parseGermanDouble()?.takeIf { it in 0.0..500.0 }
    val kcal = eingabe.parseGermanDouble()?.takeIf { it > 0 && it <= 5000 }
    val p = gramm(protein)
    val k = gramm(kh)
    val f = gramm(fett)
    val gueltig = kcal != null && p != null && k != null && f != null
    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(tr("Schnell-Kalorien", "Quick calories")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    tr("Ohne Lebensmittel eintragen. Protein, Kohlenhydrate und Fett sind freiwillig.", "Log without a food. Protein, carbs and fat are optional."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Feld(tr("Kalorien (kcal)", "Calories (kcal)"), eingabe, { eingabe = it }, KeyboardType.Decimal, kcal != null || eingabe.isEmpty())
                Feld("Protein (g)", protein, { protein = it }, KeyboardType.Decimal, p != null)
                Feld(tr("Kohlenhydrate (g)", "Carbs (g)"), kh, { kh = it }, KeyboardType.Decimal, k != null)
                Feld(tr("Fett (g)", "Fat (g)"), fett, { fett = it }, KeyboardType.Decimal, f != null)
            }
        },
        confirmButton = { TextButton(enabled = gueltig, onClick = { if (gueltig) onEintragen(kcal!!, p!!, k!!, f!!) }) { Text(tr("Eintragen", "Log")) } },
        dismissButton = { TextButton(onClick = onAbbrechen) { Text(tr("Abbrechen", "Cancel")) } },
    )
}
