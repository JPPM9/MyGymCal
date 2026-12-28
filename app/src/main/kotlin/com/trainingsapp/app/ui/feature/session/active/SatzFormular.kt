package com.trainingsapp.app.ui.feature.session.active

import com.trainingsapp.app.core.common.tr
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import com.trainingsapp.app.core.designsystem.theme.Motion
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalFocusManager
import com.trainingsapp.app.core.common.formatSekunden
import com.trainingsapp.app.domain.session.SatzVorgabe
import com.trainingsapp.app.core.designsystem.theme.numberMedium
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.mutableIntStateOf
import com.trainingsapp.app.core.designsystem.theme.Dimens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.core.designsystem.component.TextAktion
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.filterDezimalEingabe
import com.trainingsapp.app.core.common.filterGanzzahlEingabe
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.domain.session.SatzEingabeRegeln
import androidx.compose.ui.text.coerceIn
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.domain.equipment.PlateCalculator
import com.trainingsapp.app.domain.equipment.scheibenText
import com.trainingsapp.app.domain.equipment.weichtVomZielAb
import com.trainingsapp.app.core.designsystem.component.AppPrimaryButton
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import kotlinx.coroutines.delay
import java.time.Duration

@Composable
internal fun AddSetForm(
    vorgabe: SatzVorgabe,
    loggedSetCount: Int,
    zeitbasiert: Boolean,
    gewichtSchrittKg: Double,
    stangenGewichtKg: Double?,
    animAktiv: Boolean,
    onHaptik: (HapticFeedbackType) -> Unit,
    onLogSet: (Double, Int, Double?, Int?, SatzTyp, Int?) -> Unit,
) {
    // Nach jedem Satz (loggedSetCount ändert sich) und bei neuer Vorgabe neu vorbelegt.
    // Bei Zeitübungen ist das Gewicht ein optionales Zusatzgewicht (leer = 0) und statt der Wiederholungen
    // wird die Dauer in Sekunden erfasst.
    var gewicht by rememberSaveable(loggedSetCount, vorgabe) {
        mutableStateOf(vorgabe.gewichtKg.takeIf { !zeitbasiert || it > 0.0 }?.formatKg() ?: "")
    }
    var wiederholungen by rememberSaveable(loggedSetCount, vorgabe) { mutableStateOf(vorgabe.wiederholungen.toString()) }
    var dauer by rememberSaveable(loggedSetCount, vorgabe) { mutableStateOf(vorgabe.dauerSekunden.toString()) }
    var rpe by rememberSaveable(loggedSetCount) { mutableStateOf("") }
    var rir by rememberSaveable(loggedSetCount) { mutableStateOf("") }
    var satzTyp by rememberSaveable(loggedSetCount) { mutableStateOf(SatzTyp.NORMAL) }
    var mehr by rememberSaveable { mutableStateOf(false) }
    var eingabeVersucht by rememberSaveable(loggedSetCount) { mutableStateOf(false) }
    val fokus = LocalFocusManager.current

    val gewichtWert = SatzEingabeRegeln.gewicht(gewicht, zeitbasiert)
    val wiederholungenWert = if (zeitbasiert) 0 else SatzEingabeRegeln.wiederholungen(wiederholungen)
    val dauerWert = if (zeitbasiert) SatzEingabeRegeln.dauerSekunden(dauer) else null
    val rpeGueltig = SatzEingabeRegeln.rpeGueltig(rpe)
    val rirGueltig = SatzEingabeRegeln.rirGueltig(rir)
    val gewichtFehler = (gewicht.isNotBlank() || eingabeVersucht) && gewichtWert == null
    val wiederholungenFehler = !zeitbasiert && (wiederholungen.isNotBlank() || eingabeVersucht) && wiederholungenWert == null
    val dauerFehler = zeitbasiert && (dauer.isNotBlank() || eingabeVersucht) && dauerWert == null

    val fieldColors = appTextFieldColors()
    val fieldShape = RoundedCornerShape(Dimens.RadiusM)

    var haken by remember { mutableIntStateOf(0) }
    var hakenSichtbar by remember { mutableStateOf(false) }
    LaunchedEffect(haken) {
        if (haken == 0) return@LaunchedEffect
        hakenSichtbar = true
        delay(800)
        hakenSichtbar = false
    }

    val loggen: () -> Unit = {
        val geprueft = SatzEingabeRegeln.pruefe(gewicht, wiederholungen, dauer, rpe, rir, zeitbasiert)
        if (geprueft == null) {
            eingabeVersucht = true
            if (!rpeGueltig || !rirGueltig) mehr = true
        } else {
            eingabeVersucht = false
            fokus.clearFocus()
            onHaptik(Motion.SatzHaptik)
            onLogSet(geprueft.gewichtKg, geprueft.wiederholungen, geprueft.rpe, geprueft.rir, satzTyp, geprueft.dauerSekunden)
            haken++
            // Kein manuelles Zurücksetzen nötig: sobald der Satz gespeichert ist,
            // wird das Formular über rememberSaveable(loggedSetCount) neu vorbelegt.
        }
    }
    val werte = if (zeitbasiert) {
        listOfNotNull(
            gewichtWert?.takeIf { it > 0.0 }?.let { "+${it.formatKg()} kg" },
            dauerWert?.formatSekunden(),
        ).joinToString(" · ").ifEmpty { "–" }
    } else {
        "${gewichtWert?.formatKg() ?: "–"} kg × ${wiederholungenWert ?: "–"}"
    }

    Column {
        ZahlMitSchritten(
            wert = gewicht,
            onWert = { gewicht = filterDezimalEingabe(it) },
            onSchritt = { gewicht = SatzEingabeRegeln.gewichtMit(gewicht, it * gewichtSchrittKg) },
            onHaptik = onHaptik,
            beschreibungSchritt = "${gewichtSchrittKg.formatKg()} kg",
            label = if (zeitbasiert) tr("Zusatzgewicht", "Extra weight") else tr("Gewicht", "Weight"),
            einheit = "kg",
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Next,
            colors = fieldColors,
            shape = fieldShape,
            isError = gewichtFehler,
            fehlerText = if (gewichtFehler) tr("0–1.000 kg", "0–1,000 kg") else null,
        )
        if (stangenGewichtKg != null) {
            ScheibenZeile(gewicht = gewicht, stangenGewichtKg = stangenGewichtKg)
        }
        Spacer(Modifier.height(8.dp))
        if (zeitbasiert) {
            ZahlMitSchritten(
                wert = dauer,
                onWert = { dauer = filterGanzzahlEingabe(it, 5) },
                onSchritt = { dauer = SatzEingabeRegeln.dauerMit(dauer, it * 5) },
                onHaptik = onHaptik,
                beschreibungSchritt = "5 s",
                label = tr("Dauer", "Duration"),
                einheit = "s",
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
                onDone = loggen,
                colors = fieldColors,
                shape = fieldShape,
                isError = dauerFehler,
                fehlerText = if (dauerFehler) tr("Mind. 1 s", "Min. 1 s") else null,
            )
        } else {
            ZahlMitSchritten(
                wert = wiederholungen,
                onWert = { wiederholungen = filterGanzzahlEingabe(it, 3) },
                onSchritt = { wiederholungen = SatzEingabeRegeln.wiederholungenMit(wiederholungen, it) },
                onHaptik = onHaptik,
                beschreibungSchritt = tr("1 Wiederholung", "1 rep"),
                label = tr("Wiederholungen", "Reps"),
                einheit = tr("Wdh.", "reps"),
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
                onDone = loggen,
                colors = fieldColors,
                shape = fieldShape,
                isError = wiederholungenFehler,
                fehlerText = if (wiederholungenFehler) "1–999" else null,
            )
        }
        Spacer(Modifier.height(12.dp))
        Box {
            AppPrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = (if (satzTyp == SatzTyp.NORMAL) tr("Satz loggen", "Log set") else satzTyp.anzeigename) + " · $werte",
                onClick = loggen,
            )
            if (hakenSichtbar) GespeichertHaken(Modifier.matchParentSize())
        }
        TextAktion(if (mehr) tr("Weniger", "Less") else tr("Mehr: Satzart, RPE/RIR", "More: set type, RPE/RIR"), onClick = { mehr = !mehr }, modifier = Modifier.padding(top = 8.dp))
        AnimatedVisibility(
            visible = mehr,
            enter = Motion.aufklappen(animAktiv),
            exit = Motion.zuklappen(animAktiv),
        ) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rpe,
                        onValueChange = { rpe = filterDezimalEingabe(it, 4) },
                        label = { Text("RPE (optional)") },
                        isError = !rpeGueltig,
                        supportingText = if (!rpeGueltig) { { Text("1–10") } } else null,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = fieldShape,
                        colors = fieldColors,
                    )
                    OutlinedTextField(
                        value = rir,
                        onValueChange = { rir = filterGanzzahlEingabe(it, 2) },
                        label = { Text("RIR (optional)") },
                        isError = !rirGueltig,
                        supportingText = if (!rirGueltig) { { Text("0–20") } } else null,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = fieldShape,
                        colors = fieldColors,
                    )
                }
                Spacer(Modifier.height(8.dp))
                SatzTypAuswahl(selected = satzTyp, onSelect = { satzTyp = it })
            }
        }
    }
}

/** Zahlenfeld mit −/+ links und rechts (je 56 dp, über dem 48-dp-Minimum); [onSchritt] bekommt −1 oder +1. */
@Composable
private fun ZahlMitSchritten(
    wert: String,
    onWert: (String) -> Unit,
    onSchritt: (Int) -> Unit,
    onHaptik: (HapticFeedbackType) -> Unit,
    beschreibungSchritt: String,
    label: String,
    einheit: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    colors: androidx.compose.material3.TextFieldColors,
    shape: RoundedCornerShape,
    isError: Boolean,
    fehlerText: String?,
    onDone: (() -> Unit)? = null,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS), verticalAlignment = Alignment.Bottom) {
        SchrittKnopf("−", tr("$label um $beschreibungSchritt verringern", "Decrease $label by $beschreibungSchritt")) {
            onHaptik(HapticFeedbackType.TextHandleMove)
            onSchritt(-1)
        }
        SatzWertFeld(
            value = wert,
            onValueChange = onWert,
            label = label,
            einheit = einheit,
            keyboardType = keyboardType,
            imeAction = imeAction,
            onDone = onDone,
            colors = colors,
            shape = shape,
            isError = isError,
            fehlerText = fehlerText,
            modifier = Modifier.weight(1f),
        )
        SchrittKnopf("+", tr("$label um $beschreibungSchritt erhöhen", "Increase $label by $beschreibungSchritt")) {
            onHaptik(HapticFeedbackType.TextHandleMove)
            onSchritt(1)
        }
    }
}

@Composable
private fun SchrittKnopf(text: String, beschreibung: String, onClick: () -> Unit) {
    val form = RoundedCornerShape(Dimens.RadiusM)
    // Wie ein Eingabefeld gezeichnet (die Karte hat selbst den Ton der Tonfläche). Nicht fokussierbar, damit
    // „Weiter“ der Tastatur vom Gewicht direkt zu den Wiederholungen springt.
    Box(
        modifier = Modifier
            .size(56.dp)
            .focusProperties { canFocus = false }
            .clip(form)
            .background(MaterialTheme.extendedColors.feld)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, form)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = beschreibung },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SatzTypAuswahl(selected: SatzTyp, onSelect: (SatzTyp) -> Unit) {
    // FlowRow: bei schmalem Display oder großer Schrift rutscht ein Chip in die nächste Zeile,
    // statt dass „Versagen“ mitten im Wort umbricht.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SatzTyp.Sondertypen.forEach { typ ->
            AppFilterChip(
                label = typ.anzeigename,
                selected = selected == typ,
                onClick = { onSelect(selected.umschaltenAuf(typ)) },
            )
        }
    }
}

/** "Stange 20 kg + 2×20 · 1×2,5 pro Seite" — aktualisiert sich live mit dem Gewichts-Stepper. */
@Composable
private fun ScheibenZeile(gewicht: String, stangenGewichtKg: Double) {
    val zielKg = gewicht.parseGermanDouble() ?: return
    val load = PlateCalculator.berechne(zielKg, stangenGewichtKg) ?: return
    val text = buildString {
        if (load.scheibenProSeite.isEmpty()) {
            append(tr("Nur Stange (${stangenGewichtKg.formatKg()} kg)", "Bar only (${stangenGewichtKg.formatKg()} kg)"))
        } else {
            append(tr("Stange ${stangenGewichtKg.formatKg()} kg + ${load.scheibenText()} pro Seite", "Bar ${stangenGewichtKg.formatKg()} kg + ${load.scheibenText()} per side"))
        }
        if (load.weichtVomZielAb(zielKg)) append(" · ≈ ${load.erreichtesGewichtKg.formatKg()} kg")
    }
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 6.dp),
    )
}

/**
 * Zahlenfeld für Gewicht bzw. Wiederholungen: Beschriftung über dem Feld (bricht nie ins Feld um),
 * große Ziffern, Einheit als Suffix. Beim Antippen wird der vorbelegte Wert komplett markiert —
 * Tippen ersetzt ihn also, statt anzuhängen („7072,5“).
 */
@Composable
private fun SatzWertFeld(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    einheit: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    colors: androidx.compose.material3.TextFieldColors,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    fehlerText: String? = null,
    onDone: (() -> Unit)? = null,
) {
    var auswahl by remember { mutableStateOf(TextRange(value.length)) }
    // Der Tipp, der das Feld fokussiert, setzt danach noch den Cursor — diese eine
    // Auswahländerung wird durch „alles markieren“ ersetzt.
    var allesMarkieren by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        OutlinedTextField(
            value = TextFieldValue(value, auswahl.coerceIn(0, value.length)),
            onValueChange = { neu ->
                when {
                    neu.text != value -> {
                        allesMarkieren = false
                        auswahl = neu.selection
                        onValueChange(neu.text)
                    }
                    allesMarkieren -> {
                        allesMarkieren = false
                        auswahl = TextRange(0, value.length)
                    }
                    else -> auswahl = neu.selection
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "$label ($einheit)" }
                .onFocusChanged { state ->
                    if (state.isFocused) {
                        auswahl = TextRange(0, value.length)
                        allesMarkieren = true
                    }
                },
            isError = isError,
            supportingText = fehlerText?.let { text -> { Text(text) } },
            textStyle = MaterialTheme.typography.numberMedium,
            suffix = { Text(einheit, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            shape = shape,
            colors = colors,
        )
    }
}
