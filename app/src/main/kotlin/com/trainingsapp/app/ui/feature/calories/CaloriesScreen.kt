package com.trainingsapp.app.ui.feature.calories

import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.tr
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import com.trainingsapp.app.core.designsystem.theme.punktForm
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.designsystem.component.AppSecondaryButton
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.AuswahlChip
import com.trainingsapp.app.core.designsystem.component.KvZeile
import com.trainingsapp.app.core.designsystem.component.TextAktion
import com.trainingsapp.app.core.designsystem.component.ZahlBlock
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.numberHero
import com.trainingsapp.app.core.designsystem.theme.numberMedium
import com.trainingsapp.app.core.designsystem.theme.numberSmall
import com.trainingsapp.app.data.model.ActivityEntry
import com.trainingsapp.app.data.model.BerufAktivitaet
import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.Geschlecht
import com.trainingsapp.app.data.model.Intensitaet
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.domain.calories.CalibrationResult
import com.trainingsapp.app.domain.calories.KALIBRIERUNG_MIN_EINTRAEGE
import com.trainingsapp.app.domain.calories.KALIBRIERUNG_MIN_TAGE
import com.trainingsapp.app.domain.calories.CalorieResult
import com.trainingsapp.app.domain.calories.Tagesaufteilung
import com.trainingsapp.app.domain.calories.ZielEmpfehlung
import java.time.format.DateTimeFormatter

/**
 * Kalorienrechner: Ergebnis zuerst, darunter die Eingaben. Ergebnisse stehen ohne Karte auf dem Hintergrund; die eine
 * Tonfläche ist die Zielauswahl. Eingabefelder behalten ihren Rand (zählen nicht als Karte).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CaloriesScreen(
    uiState: CaloriesUiState,
    onFormChange: ((CaloriesForm) -> CaloriesForm) -> Unit,
    onGeschlechtChange: (Geschlecht) -> Unit,
    onVorschlagUebernehmen: () -> Unit,
    onAnpassungZuruecknehmen: () -> Unit,
    onBerufChange: (BerufAktivitaet) -> Unit,
    onAddActivity: (Sportart, Double, Intensitaet) -> Unit,
    onDeleteActivity: (ActivityEntry) -> Unit,
    onZielAuswaehlen: (Ernaehrungsziel) -> Unit,
    onOpenBodyMetrics: () -> Unit,
    onOpenGoals: () -> Unit,
    umschalter: @Composable () -> Unit = {},
) {
    var showAddActivityDialog by remember { mutableStateOf(false) }
    val fieldColors = appTextFieldColors()
    val colors = MaterialTheme.colorScheme

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    AppTopBar(title = tr("Kalorien", "Calories"))
                    Box(Modifier.padding(horizontal = Dimens.ScreenPadding).padding(bottom = Dimens.SpaceXs)) { umschalter() }
                }
            },
        ) { padding ->
            if (uiState.isLoading) return@Scaffold
            val form = uiState.form
            val result = uiState.result
            var umfaengeOffen by remember {
                mutableStateOf(form.bauchumfang.isNotBlank() || form.halsumfang.isNotBlank() || form.hueftumfang.isNotBlank())
            }
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXl),
            ) {
                if (result != null) {
                    // Ergebnis zuerst: das gewählte Ziel (oder der Gesamtumsatz) ist die größte Zahl der Seite.
                    item { ErgebnisBlock(result, form.aktivesZiel) }
                    item { UmsatzPaar(result, zeigeUmsatz = form.aktivesZiel != null) }
                    result.ziele.firstOrNull { it.ziel == form.aktivesZiel }?.tagesaufteilung?.let { aufteilung ->
                        item { TagesaufteilungBlock(aufteilung, uiState.heuteIstTrainingstag) }
                    }
                    item {
                        ZielAuswahl(
                            ziele = result.ziele,
                            aktiv = form.aktivesZiel,
                            onWaehlen = onZielAuswaehlen,
                        )
                    }
                    item { UmsatzAufschluesselung(result) }
                    if (uiState.calibration != null) item { KalibrierungBlock(uiState, onVorschlagUebernehmen, onAnpassungZuruecknehmen) }
                    item { LinkBlock(onOpenBodyMetrics, onOpenGoals) }
                } else {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                            Text(
                                tr("Noch keine Berechnung möglich", "Not enough data to calculate yet"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.onSurface,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                tr("Es fehlen: ${form.missingRequiredFields().joinToString(", ")}", "Missing: ${form.missingRequiredFields().joinToString(", ")}"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Fester Schlüssel: sonst verliert das Feld beim Tippen den Fokus, sobald darüber das Ergebnis erscheint.
                item(key = "angaben") {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                        AppSectionLabel(tr("Deine Angaben", "Your details"))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                            Geschlecht.entries.forEach { geschlecht ->
                                AuswahlChip(geschlecht.anzeigename, form.geschlecht == geschlecht, { onGeschlechtChange(geschlecht) })
                            }
                        }
                        FeldRaster(
                            felder = listOf(
                                Feld(tr("Alter", "Age"), form.alter, { v -> onFormChange { it.copy(alter = v) } }, KeyboardType.Number),
                                Feld(tr("Größe (cm)", "Height (cm)"), form.groesse, { v -> onFormChange { it.copy(groesse = v) } }),
                                Feld(tr("Gewicht (kg)", "Weight (kg)"), form.gewicht, { v -> onFormChange { it.copy(gewicht = v) } }),
                                Feld(tr("Zielgewicht (kg)", "Target weight (kg)"), form.zielgewicht, { v -> onFormChange { it.copy(zielgewicht = v) } }),
                                Feld(tr("Körperfett (%)", "Body fat (%)"), form.koerperfett, { v -> onFormChange { it.copy(koerperfett = v) } }),
                                Feld(tr("Muskelmasse (kg)", "Muscle mass (kg)"), form.muskelmasse, { v -> onFormChange { it.copy(muskelmasse = v) } }),
                            ),
                            colors = fieldColors,
                        )
                        if (umfaengeOffen) {
                            FeldRaster(
                                felder = listOf(
                                    Feld(tr("Bauch (cm)", "Waist (cm)"), form.bauchumfang, { v -> onFormChange { it.copy(bauchumfang = v) } }),
                                    Feld(tr("Hals (cm)", "Neck (cm)"), form.halsumfang, { v -> onFormChange { it.copy(halsumfang = v) } }),
                                    Feld(tr("Hüfte (cm)", "Hips (cm)"), form.hueftumfang, { v -> onFormChange { it.copy(hueftumfang = v) } }),
                                ),
                                colors = fieldColors,
                            )
                            Text(
                                tr("Umfänge dienen der Körperfett-Schätzung (US-Navy-Methode), falls kein Körperfettwert angegeben ist. Hüfte nur bei Frauen nötig.", "Measurements are used to estimate body fat (US Navy method) if you did not enter a value. The hip measurement is only needed for women."),
                                color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        } else {
                            TextAktion(tr("Umfänge ergänzen (optional)", "Add measurements (optional)"), onClick = { umfaengeOffen = true })
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                        AppSectionLabel(tr("Alltag und Aktivität", "Daily life and activity"))
                        BerufAuswahl(form.beruf, onBerufChange)
                        FeldRaster(
                            felder = listOf(
                                Feld(tr("Schritte/Tag", "Steps/day"), form.schritte, { v -> onFormChange { it.copy(schritte = v) } }, KeyboardType.Number),
                                Feld(tr("Schlaf (Std.)", "Sleep (h)"), form.schlaf, { v -> onFormChange { it.copy(schlaf = v) } }),
                            ),
                            colors = fieldColors,
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppSectionLabel(tr("Sport-Aktivitäten", "Sports"))
                            TextAktion(tr("Hinzufügen", "Add"), onClick = { showAddActivityDialog = true })
                        }
                        if (uiState.activities.isEmpty()) {
                            Text(
                                tr("Noch keine Aktivitäten. Füge z. B. deinen Vereinssport oder dein Gym-Training hinzu.", "No activities yet. Add your club sport or your gym training, for example."),
                                color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        uiState.activities.forEach { activity ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    tr("${activity.sportart.anzeigename} · ${activity.stundenProWoche.formatHours()} Std./Woche · ${activity.intensitaet.anzeigename}", "${activity.sportart.anzeigename} · ${activity.stundenProWoche.formatHours()} h/week · ${activity.intensitaet.anzeigename}"),
                                    color = colors.onSurface,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                AppIconButton(onClick = { onDeleteActivity(activity) }) {
                                    Icon(AppIcons.Delete, contentDescription = tr("Aktivität entfernen", "Remove activity"))
                                }
                            }
                        }
                    }
                }

                if (result == null) {
                    item { LinkBlock(onOpenBodyMetrics, onOpenGoals) }
                    item {
                        Text(
                            tr("Fülle mindestens Alter, Größe und Gewicht aus, um deine Werte zu berechnen.", "Fill in at least age, height and weight to calculate your values."),
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }

    if (showAddActivityDialog) {
        AddActivityDialog(
            onConfirm = { sportart, stunden, intensitaet ->
                onAddActivity(sportart, stunden, intensitaet)
                showAddActivityDialog = false
            },
            onDismiss = { showAddActivityDialog = false },
        )
    }
}

/** Das gewählte Ziel als größte Zahl mit seinen Makros als Zeilen — oder, ohne Ziel, der Gesamtumsatz. */
@Composable
private fun ErgebnisBlock(result: CalorieResult, aktivesZiel: Ernaehrungsziel?) {
    val ausgewaehlt = aktivesZiel?.let { ziel -> result.ziele.firstOrNull { it.ziel == ziel } }
    if (ausgewaehlt != null) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
            ZahlBlock(
                label = tr("Richtwert · ${ausgewaehlt.ziel.anzeigename}", "Target · ${ausgewaehlt.ziel.anzeigename}"),
                zahl = ausgewaehlt.kalorien.formatTausend(),
                einheit = tr("kcal/Tag", "kcal/day"),
                zahlStil = MaterialTheme.typography.numberHero,
                kontext = if (ausgewaehlt.tagesaufteilung != null) tr("Wochenschnitt aus Trainings- und Ruhetagen", "Weekly average of training and rest days") else null,
            )
            MakroErgebnis("Protein", ausgewaehlt.proteinGramm)
            MakroErgebnis(tr("Kohlenhydrate", "Carbs"), ausgewaehlt.kohlenhydrateGramm)
            MakroErgebnis(tr("Fett", "Fat"), ausgewaehlt.fettGramm)
        }
    } else {
        ZahlBlock(
            label = tr("Dein Gesamtumsatz", "Your daily energy expenditure"),
            zahl = result.tdee.gesamtumsatz.formatTausend(),
            einheit = tr("kcal/Tag", "kcal/day"),
            zahlStil = MaterialTheme.typography.numberHero,
            kontext = tr("Grundumsatz ${result.tdee.grundumsatz.formatTausend()} kcal. Wähle unten ein Ziel, um es hier anzuzeigen.", "BMR ${result.tdee.grundumsatz.formatTausend()} kcal. Choose a goal below to show it here."),
        )
    }
}

@Composable
private fun MakroErgebnis(name: String, gramm: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS), verticalAlignment = Alignment.Bottom) {
        Text(name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text("$gramm g", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Gesamtumsatz (TDEE) und Wasserbedarf als Zahlenpaar. */
@Composable
private fun UmsatzPaar(result: CalorieResult, zeigeUmsatz: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
        if (zeigeUmsatz) {
            ZahlBlock(
                label = tr("Gesamtumsatz", "Energy expenditure"),
                zahl = result.tdee.gesamtumsatz.formatTausend(),
                einheit = "kcal",
                zahlStil = MaterialTheme.typography.displayMedium,
                kontext = tr("pro Tag (TDEE)", "per day (TDEE)"),
                modifier = Modifier.weight(1f),
            )
        }
        ZahlBlock(
            label = tr("Wasserbedarf", "Daily water target"),
            zahl = result.wasserbedarfLiter.formatKg(),
            einheit = "l",
            zahlStil = MaterialTheme.typography.displayMedium,
            kontext = tr("pro Tag", "per day"),
            modifier = Modifier.weight(1f),
        )
    }
}

/** Trainings- und Ruhetag untereinander; der heutige ist als „heute“ markiert, wenn er sich bestimmen lässt. */
@Composable
private fun TagesaufteilungBlock(aufteilung: Tagesaufteilung, heuteTrainingstag: Boolean?) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        AppSectionLabel(tr("Trainings- und Ruhetage", "Training and rest days"))
        KvZeile(
            name = if (heuteTrainingstag == true) tr("Trainingstag · heute", "Training day · today") else tr("Trainingstag", "Training day"),
            wert = "${aufteilung.trainingstagKalorien.formatTausend()} kcal",
            zweitzeile = tr("Kohlenhydrate ${aufteilung.trainingstagKohlenhydrate} g", "Carbs ${aufteilung.trainingstagKohlenhydrate} g"),
        )
        KvZeile(
            name = if (heuteTrainingstag == false) tr("Ruhetag · heute", "Rest day · today") else tr("Ruhetag", "Rest day"),
            wert = "${aufteilung.ruhetagKalorien.formatTausend()} kcal",
            zweitzeile = tr("Kohlenhydrate ${aufteilung.ruhetagKohlenhydrate} g", "Carbs ${aufteilung.ruhetagKohlenhydrate} g"),
        )
        Text(
            tr("Gleicher Wochenschnitt: Ruhetage etwas weniger, Trainingstage etwas mehr. Richtwert, keine medizinische Beratung.", "Same weekly average: a little less on rest days, a little more on training days. A guideline, not medical advice."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** Die eine Tonfläche der Seite: sechs Ziele als Auswahlzeilen (Punkt, Name, Makros, kcal). Tippen setzt das aktive Ziel. */
@Composable
private fun ZielAuswahl(ziele: List<ZielEmpfehlung>, aktiv: Ernaehrungsziel?, onWaehlen: (Ernaehrungsziel) -> Unit) {
    val colors = MaterialTheme.colorScheme
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.SpaceL).selectableGroup(), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            AppSectionLabel(tr("Ziel wählen", "Choose a goal"))
            ziele.forEach { empfehlung ->
                val gewaehlt = aktiv == empfehlung.ziel
                val delta = when {
                    empfehlung.differenzZuTdee > 0 -> " · +${empfehlung.differenzZuTdee}"
                    empfehlung.differenzZuTdee < 0 -> " · −${-empfehlung.differenzZuTdee}"
                    else -> " · ±0"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.TouchTarget)
                        .selectable(selected = gewaehlt, role = Role.RadioButton, onClick = { onWaehlen(empfehlung.ziel) })
                        .padding(vertical = Dimens.SpaceXs),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(punktForm)
                            .then(
                                if (gewaehlt) Modifier.background(colors.primary) else Modifier.border(Dimens.DotRing, colors.outline, punktForm),
                            ),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(empfehlung.ziel.anzeigename, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        // Feste Leerzeichen zwischen Wert und Einheit, damit „165 g“ nicht umbricht.
                        Text(
                            (if (gewaehlt) tr("Aktives Ziel · ", "Active goal · ") else "") +
                                "P ${empfehlung.proteinGramm} g · KH ${empfehlung.kohlenhydrateGramm} g · F ${empfehlung.fettGramm} g",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(empfehlung.kalorien.formatTausend(), style = MaterialTheme.typography.numberMedium, color = colors.onSurface)
                        Text("kcal$delta", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun UmsatzAufschluesselung(result: CalorieResult) {
    val t = result.tdee
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        AppSectionLabel(tr("So setzt sich dein Umsatz zusammen", "How your calorie burn is made up"))
        KvZeile(tr("Grundumsatz (${t.bmrFormel})", "BMR (${t.bmrFormel})"), "${t.grundumsatz.formatTausend()} kcal")
        KvZeile(tr("Alltag und Beruf", "Daily life and work"), "${t.alltagsUmsatz.formatTausend()} kcal")
        if (t.schritteZuschlag > 0) KvZeile(tr("Schritte-Zuschlag", "Extra for steps"), "+${t.schritteZuschlag.formatTausend()} kcal")
        if (t.sportUmsatz > 0) KvZeile("Sport", "+${t.sportUmsatz.formatTausend()} kcal")
        if (t.anpassung != 0) KvZeile(tr("Korrektur aus deinem Gewichtstrend", "Correction from your weight trend"), "${t.anpassung.mitVorzeichen()} kcal")
        t.verwendeterKfa?.let { kfa ->
            KvZeile(tr("Körperfett", "Body fat") + if (t.kfaGeschaetzt) tr(" (aus Umfängen geschätzt)", " (estimated from measurements)") else "", "${"%.1f".format(kfa)} %")
        }
    }
}

@Composable
private fun KalibrierungBlock(uiState: CaloriesUiState, onUebernehmen: () -> Unit, onZuruecknehmen: () -> Unit) {
    val calibration = uiState.calibration ?: return
    val richtwert = uiState.result?.ziele?.firstOrNull { it.ziel == uiState.form.aktivesZiel }?.kalorien ?: return
    val seit = uiState.angepasstSeit?.format(DateTimeFormatter.ofPattern(tr("d.M.", "MMM d"), Sprache.locale))
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
        AppSectionLabel(tr("Kalibrierungs-Tipp", "Calibration tip"))
        if (!calibration.ausreichendDaten) {
            Text(
                tr("Noch nicht genug Körperdaten für eine Einschätzung. Nötig sind mindestens $KALIBRIERUNG_MIN_EINTRAEGE ", "Not enough body data for an assessment yet. You need at least $KALIBRIERUNG_MIN_EINTRAEGE ") +
                    tr("Gewichtswerte über $KALIBRIERUNG_MIN_TAGE Tage innerhalb von 4 Wochen.", "weight entries over $KALIBRIERUNG_MIN_TAGE days within 4 weeks."),
                color = colors.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (seit != null) Hinweis(tr("Seit der Änderung am $seit zählen nur neuere Gewichtswerte.", "Only weight entries since the change on $seit count."))
        } else {
            val tatsaechlich = calibration.tatsaechlicheAenderungKgProWoche ?: 0.0
            val erwartet = calibration.erwarteteAenderungKgProWoche ?: 0.0
            Text(
                tr("Echter Trend: %.2f kg/Woche · Erwartet: %.2f kg/Woche", "Actual trend: %.2f kg/week · Expected: %.2f kg/week").format(tatsaechlich, erwartet),
                color = colors.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
            val vorschlag = uiState.vorschlagKalorien
            val tage = calibration.zeitraumTage ?: 0
            if (vorschlag != null) {
                Text(
                    tr("Vorschlag: ${richtwert.formatTausend()} → ${vorschlag.formatTausend()} kcal am Tag", "Suggestion: ${richtwert.formatTausend()} → ${vorschlag.formatTausend()} kcal per day"),
                    color = colors.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )
                Hinweis(
                    tr(
                        "Grundlage: Tagebuch an ${calibration.tagebuchTage} von $tage Tagen, im Schnitt ${calibration.tagebuchSchnitt} kcal.",
                        "Based on your food diary on ${calibration.tagebuchTage} of $tage days, ${calibration.tagebuchSchnitt} kcal on average.",
                    ),
                )
                AppSecondaryButton(tr("Übernehmen", "Apply"), onClick = onUebernehmen)
            } else {
                Hinweis(
                    when {
                        calibration.tagebuchZuDuenn -> tr(
                            "Dein Tagebuch ist nur an ${calibration.tagebuchTage} von $tage Tagen vollständig. Für einen Vorschlag braucht es mindestens 8 von 10 Tagen.",
                            "Your food diary is complete on only ${calibration.tagebuchTage} of $tage days. A suggestion needs at least 8 out of 10 days.",
                        )
                        calibration.richtwertNichtGehalten -> tr(
                            "Im Tagebuch stehen im Schnitt ${calibration.tagebuchSchnitt} kcal, dein Richtwert ist $richtwert kcal. Erst wenn beides ungefähr passt, zeigt der Trend, ob der Richtwert stimmt.",
                            "Your diary averages ${calibration.tagebuchSchnitt} kcal, your target is $richtwert kcal. Only when the two roughly match can the trend tell whether the target is right.",
                        )
                        calibration.grenzeErreicht -> tr(
                            "Weiter korrigiert die App nicht. Prüfe deine Angaben im Rechner.",
                            "The app does not correct further. Check the values in the calculator.",
                        )
                        calibration.empfohleneKcalAnpassung != null -> tr(
                            "Dein Richtwert liegt am Grundumsatz. Die App ändert ihn deshalb gerade nicht.",
                            "Your target is at your basal metabolic rate, so the app leaves it as it is.",
                        )
                        calibration.zuUngenau -> tr("Deine Werte schwanken noch zu stark für einen Vorschlag. Wiege dich öfter, am besten morgens.", "Your values still vary too much for a suggestion. Weigh yourself more often, ideally in the morning.")
                        else -> tr("Dein Gewichtstrend passt zur Verbrauchsschätzung. Nichts zu ändern.", "Your weight trend matches the estimated burn. Nothing to change.")
                    },
                )
            }
        }
        if (uiState.korrekturRuht) {
            Hinweis(tr("Deine Angaben haben sich deutlich geändert, deshalb ruht die frühere Korrektur.", "Your details changed a lot, so the earlier correction is paused."))
        }
        if (uiState.kcalAnpassung != 0 || uiState.kannRueckgaengig) {
            if (uiState.kcalAnpassung != 0) {
                val kcal = uiState.kcalAnpassung.mitVorzeichen()
                // Zwei Zeilen: Das deutsche Datum endet selbst mit einem Punkt.
                Hinweis(tr("Verbrauch korrigiert um $kcal kcal", "Calorie burn corrected by $kcal kcal") + (seit?.let { tr(" seit $it", " since $it") } ?: ""))
                Hinweis(tr("Neue Sportarten entfernen die Korrektur, deutlich andere Angaben pausieren sie.", "New sports remove the correction, clearly different details pause it."))
            }
            AppSecondaryButton(
                if (uiState.kannRueckgaengig) tr("Rückgängig", "Undo") else tr("Anpassung entfernen", "Remove adjustment"),
                onClick = onZuruecknehmen,
            )
        }
        Text(
            tr("Eine Schätzung, kein medizinischer Rat. Geändert wird der Richtwert erst, wenn du auf „Übernehmen“ tippst.", "An estimate, not medical advice. The target only changes when you tap “Apply”."),
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun Int.mitVorzeichen() = if (this > 0) "+$this" else "$this"

@Composable
private fun Hinweis(text: String) =
    Text(text, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)

/** Zwei Einstiege (Körperdaten, Ziele) als Linkzeilen, mindestens 48 dp hoch, mit Pfeil. */
@Composable
private fun LinkBlock(onOpenBodyMetrics: () -> Unit, onOpenGoals: () -> Unit) {
    Column {
        LinkZeile(tr("Körperdaten", "Body data"), tr("Gewicht, Körperfett & Umfänge", "Weight, body fat & measurements"), onOpenBodyMetrics)
        LinkZeile(tr("Ziele", "Goals"), tr("Fortschritt verfolgen", "Track your progress"), onOpenGoals)
    }
}

@Composable
private fun LinkZeile(titel: String, untertitel: String, onClick: () -> Unit) {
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

private class Feld(
    val label: String,
    val wert: String,
    val onChange: (String) -> Unit,
    val tastatur: KeyboardType = KeyboardType.Decimal,
)

/** Eingabe-Raster: zwei Spalten, Label über dem Feld; das Feld behält seinen Rand. */
@Composable
private fun FeldRaster(felder: List<Feld>, colors: androidx.compose.material3.TextFieldColors) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
        felder.chunked(2).forEach { zeile ->
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
                zeile.forEach { feld ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
                        Text(feld.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = feld.wert,
                            onValueChange = feld.onChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = feld.label },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = feld.tastatur),
                            shape = RoundedCornerShape(Dimens.RadiusS),
                            colors = colors,
                        )
                    }
                }
                if (zeile.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Beruf als Auswahlfeld über die volle Breite (Rand 2 dp `outline`, mindestens 48 dp hoch). */
@Composable
private fun BerufAuswahl(beruf: BerufAktivitaet, onWaehlen: (BerufAktivitaet) -> Unit) {
    var offen by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
        Text(tr("Beruf", "Work"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.TouchTarget)
                    .clip(RoundedCornerShape(Dimens.RadiusS))
                    .border(Dimens.DotRing, colors.outline, RoundedCornerShape(Dimens.RadiusS))
                    .clickable(role = Role.DropdownList, onClickLabel = tr("Beruf wählen", "Choose your kind of work")) { offen = true }
                    .padding(horizontal = Dimens.SpaceM, vertical = Dimens.SpaceS),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(beruf.anzeigename, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface, modifier = Modifier.weight(1f))
                Icon(AppIcons.MoveDown, contentDescription = null, tint = colors.onSurfaceVariant)
            }
            DropdownMenu(expanded = offen, onDismissRequest = { offen = false }) {
                BerufAktivitaet.entries.forEach { eintrag ->
                    DropdownMenuItem(
                        text = { Text(eintrag.anzeigename) },
                        onClick = {
                            offen = false
                            onWaehlen(eintrag)
                        },
                    )
                }
            }
        }
    }
}

/** Zahlenfeld im Dialog „Aktivität hinzufügen“. */
@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    colors: androidx.compose.material3.TextFieldColors,
    keyboardType: KeyboardType = KeyboardType.Decimal,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        modifier = modifier,
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(Dimens.RadiusM),
        colors = colors,
    )
}

@Composable
private fun AddActivityDialog(
    onConfirm: (Sportart, Double, Intensitaet) -> Unit,
    onDismiss: () -> Unit,
) {
    var sportart by remember { mutableStateOf(Sportart.GYM) }
    var stunden by remember { mutableStateOf("") }
    var intensitaet by remember { mutableStateOf(Intensitaet.MODERAT) }
    var sportMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Aktivität hinzufügen", "Add activity")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { sportMenuExpanded = true }) {
                    Text(sportart.anzeigename)
                }
                DropdownMenu(expanded = sportMenuExpanded, onDismissRequest = { sportMenuExpanded = false }) {
                    Sportart.entries.forEach { sport ->
                        DropdownMenuItem(
                            text = { Text(sport.anzeigename) },
                            onClick = {
                                sportart = sport
                                sportMenuExpanded = false
                            },
                        )
                    }
                }
                NumberField(stunden, { stunden = it }, tr("Stunden pro Woche", "Hours per week"), Modifier.fillMaxWidth(), OutlinedTextFieldDefaults.colors())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Intensitaet.entries.forEach { stufe ->
                        FilterChip(
                            selected = intensitaet == stufe,
                            onClick = { intensitaet = stufe },
                            label = { Text(stufe.anzeigename) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    stunden.replace(',', '.').toDoubleOrNull()?.let { onConfirm(sportart, it, intensitaet) }
                },
                enabled = stunden.replace(',', '.').toDoubleOrNull()?.let { it > 0 } == true,
            ) { Text(tr("Hinzufügen", "Add")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Abbrechen", "Cancel")) }
        },
    )
}

private fun Double.formatHours(): String =
    if (this % 1.0 == 0.0) toInt().toString() else toString()
