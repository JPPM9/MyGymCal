package com.trainingsapp.app.ui.feature.tagebuch

import com.trainingsapp.app.domain.nutrition.Tagebuch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.theme.animierterStand
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.getValue
import com.trainingsapp.app.core.designsystem.component.HauptPille
import java.time.LocalTime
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.formatLiter
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.designsystem.component.AppBalken
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.AppIconButton
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.KvZeile
import com.trainingsapp.app.core.designsystem.component.TextAktion
import com.trainingsapp.app.core.designsystem.component.ZahlBlock
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.numberHero
import com.trainingsapp.app.core.designsystem.theme.numberSmall
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.EssensEintrag
import com.trainingsapp.app.ui.feature.aktivitaet.beschreibung
import com.trainingsapp.app.ui.feature.aktivitaet.kcalText
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.domain.nutrition.Tagesbilanz
import com.trainingsapp.app.ui.feature.session.common.WischbareSatzZeile
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

private val DATUMSFORMAT = DateTimeFormatter.ofPattern(tr("EEEE, d. MMMM", "EEEE, d MMMM"), Sprache.locale)

@Composable
fun TagebuchScreen(
    uiState: TagebuchUiState,
    umschalter: @Composable () -> Unit,
    onTagVerschieben: (Long) -> Unit,
    onHeute: () -> Unit,
    onTrinken: (Int) -> Unit,
    onLoeschen: (EssensEintrag) -> Unit,
    onDuplizieren: (EssensEintrag) -> Unit,
    onRueckgaengig: () -> Unit,
    onAktionAngezeigt: () -> Unit,
    onHinzufuegen: (Mahlzeit) -> Unit,
    onBearbeiten: (EssensEintrag) -> Unit,
    onZumRechner: () -> Unit,
    onAktivitaetEintragen: () -> Unit,
    onAktivitaetBearbeiten: (Aktivitaet) -> Unit,
    onWieAmVortag: (Mahlzeit) -> Unit,
    onAlsGericht: (String, List<EssensEintrag>) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.aktion?.nummer) {
        val aktion = uiState.aktion ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val ergebnis = snackbarHostState.showSnackbar(aktion.text, actionLabel = tr("Rückgängig", "Undo"), duration = SnackbarDuration.Short)
        if (ergebnis == SnackbarResult.ActionPerformed) onRueckgaengig() else onAktionAngezeigt()
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    AppTopBar(title = tr("Kalorien", "Calories"))
                    Box(Modifier.padding(horizontal = Dimens.ScreenPadding).padding(bottom = Dimens.SpaceXs)) { umschalter() }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                HauptPille(
                    text = tr("Essen eintragen", "Log food"),
                    onClick = { onHinzufuegen(Mahlzeit.zurStunde(LocalTime.now().hour)) },
                    modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceXs),
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceL),
            ) {
                item { Datumsleiste(uiState.datum, onTagVerschieben, onHeute) }
                item { TagesBilanz(uiState.bilanz, uiState.zielHinweis, uiState.istHeute, uiState.verbrauch.verbrauchKcal, onZumRechner) }
                item { WasserBlock(uiState.wasser, onTrinken, uiState.istHeute) }
                item { MakroBlock(uiState.bilanz, uiState.proteinSchwelle) }
                item {
                    MahlzeitenGruppe(
                        eintraege = uiState.eintraege,
                        bilanz = uiState.bilanz,
                        onLoeschen = onLoeschen,
                        onDuplizieren = onDuplizieren,
                        onHinzufuegen = onHinzufuegen,
                        onBearbeiten = onBearbeiten,
                        vortag = uiState.vortag,
                        onWieAmVortag = onWieAmVortag,
                        onAlsGericht = onAlsGericht,
                    )
                }
                item { AktivitaetenBlock(uiState.verbrauch, onAktivitaetEintragen, onAktivitaetBearbeiten) }
                item {
                    Text(
                        tr("Alle Werte sind Richtwerte und ersetzen keine medizinische oder ernährungsfachliche Beratung. ", "All values are guidelines and do not replace medical or nutritional advice. ") +
                            tr("Nährwerte aus dem Bundeslebensmittelschlüssel (siehe Einstellungen → Quellen & Lizenzen).", "Nutrition values from the German food database BLS (see Settings → About the app)."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Datumsleiste(datum: LocalDate, onVerschieben: (Long) -> Unit, onHeute: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppIconButton(onClick = { onVerschieben(-1) }) {
            Icon(AppIcons.Back, contentDescription = tr("Vortag", "Previous day"))
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (datum == LocalDate.now()) tr("Heute", "Today") else datum.format(DATUMSFORMAT),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            if (datum != LocalDate.now()) {
                TextAktion(tr("Zurück zu heute", "Back to today"), onClick = onHeute)
            }
        }
        AppIconButton(onClick = { onVerschieben(1) }) {
            Icon(AppIcons.TrendFlat, contentDescription = tr("Folgetag", "Next day"))
        }
    }
}

/** Gegessen im Ring, daneben Rest und Richtwert; ohne Ziel nur die Zahl. Neutral, kein Rot. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagesBilanz(
    bilanz: Tagesbilanz,
    zielHinweis: String?,
    istHeute: Boolean,
    verbrauchKcal: Int?,
    onZumRechner: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val gegessen = bilanz.gesamt.kcal.roundToInt()
    val anteil = bilanz.anteilKcal()
    val ziel = bilanz.ziel
    AppGruppe {
        if (ziel != null && anteil != null) {
            val rest = bilanz.verbleibendeKcal ?: 0
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceL),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                KalorienRing(gegessen, anteil)
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    AppSectionLabel(if (rest >= 0) tr("Noch übrig", "Left") else tr("Über dem Richtwert", "Above target"))
                    Text(abs(rest).formatTausend(), style = MaterialTheme.typography.displaySmall, color = colors.onSurface)
                    Text(tr("Richtwert ${ziel.kcal.formatTausend()} kcal", "Target ${ziel.kcal.formatTausend()} kcal"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            if (zielHinweis != null) Text(zielHinweis, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        } else {
            ZahlBlock(
                label = if (istHeute) tr("Gegessen heute", "Eaten today") else tr("Gegessen", "Eaten"),
                zahl = gegessen.formatTausend(),
                einheit = "kcal",
                zahlStil = MaterialTheme.typography.numberHero,
                kontext = tr("Lege im Kalorienrechner ein Ziel fest, dann siehst du hier den Richtwert für den Tag.", "Choose a goal in the calorie calculator to see the target for the day here."),
            )
            TextAktion(tr("Zum Rechner", "To the calculator"), onClick = onZumRechner)
        }
        if (verbrauchKcal != null) {
            // Rein beschreibend: kein Rot/Grün, kein Urteil — ein Defizit kann Absicht sein.
            // Ohne Eintrag gibt es keine Bilanz: „nichts gegessen“ hieße sonst „ein ganzer Tag Defizit“.
            val bilanzKcal = gegessen - verbrauchKcal
            Text(
                tr("Gegessen ${gegessen.formatTausend()} · Verbraucht ${verbrauchKcal.formatTausend()}", "Eaten ${gegessen.formatTausend()} · burned ${verbrauchKcal.formatTausend()}") +
                    if (gegessen > 0) tr(" · Bilanz ${if (bilanzKcal < 0) "−" else "+"}${abs(bilanzKcal).formatTausend()} kcal", " · balance ${if (bilanzKcal < 0) "−" else "+"}${abs(bilanzKcal).formatTausend()} kcal") else " kcal",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** Gegessene kcal in einem Ring, der sich bis zum Richtwert füllt. Die Mindestgröße wächst mit großer Schrift mit. */
@Composable
private fun KalorienRing(gegessen: Int, anteil: Float) {
    val colors = MaterialTheme.colorScheme
    val stand by animierterStand(anteil)
    val durchmesser = 132.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Column(
        modifier = Modifier
            .size(durchmesser)
            .drawBehind {
                val strich = Stroke(9.dp.toPx(), cap = StrokeCap.Round)
                val rand = strich.width / 2
                val oben = Offset(rand, rand)
                val mass = Size(size.width - strich.width, size.height - strich.width)
                drawArc(colors.outlineVariant, 0f, 360f, false, oben, mass, style = strich)
                if (stand > 0f) drawArc(colors.primary, -90f, 360f * stand, false, oben, mass, style = strich)
            }
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(gegessen.formatTausend(), style = MaterialTheme.typography.displaySmall, color = colors.onSurface)
        Text(tr("kcal gegessen", "kcal eaten"), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
    }
}

/** Wasser des Tages unter der Tagesbilanz: Zahl gegen den Richtwert, in 250-ml-Schritten; „−250 ml“ nimmt einen Schluck zurück. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WasserBlock(wasser: WasserAnzeige, onTrinken: (Int) -> Unit, istHeute: Boolean) {
    val anteil = (wasser.ml.toFloat() / wasser.zielMl.coerceAtLeast(1)).coerceIn(0f, 1f)
    AppGruppe(Dimens.SpaceXs) {
        ZahlBlock(
            label = tr("Wasser", "Water"),
            zahl = wasser.ml.formatLiter().removeSuffix(" l"),
            einheit = tr("l von ${wasser.zielMl.formatLiter()} Richtwert", "l of ${wasser.zielMl.formatLiter()} target"),
            zahlStil = MaterialTheme.typography.displayMedium,
            modifier = Modifier.semantics(mergeDescendants = true) {
                contentDescription = tr("Wasser ${if (istHeute) "heute " else ""}${wasser.ml.formatLiter()} von ${wasser.zielMl.formatLiter()} Richtwert", "Water ${if (istHeute) "today " else ""}${wasser.ml.formatLiter()} of ${wasser.zielMl.formatLiter()} target")
            },
        )
        AppBalken(anteil)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            TextAktion("−250 ml", onClick = { onTrinken(-250) }, enabled = wasser.ml > 0)
            TextAktion("+250 ml", onClick = { onTrinken(250) })
            TextAktion("+500 ml", onClick = { onTrinken(500) })
        }
    }
}

/**
 * Aktivitäten des Tages unter den Mahlzeiten: Krafttraining aus den Einheiten (nur Anzeige), eigene Einträge zum
 * Antippen. Der Verbrauch ist eine Schätzung für den ganzen Tag, deshalb steht das Wort „Schätzung“ dabei.
 */
@Composable
private fun AktivitaetenBlock(
    stand: VerbrauchsStand,
    onEintragen: () -> Unit,
    onBearbeiten: (Aktivitaet) -> Unit,
) {
    AppGruppe(Dimens.SpaceXs) {
        AppSectionLabel(tr("Aktivitäten", "Activities"))
        if (stand.kraftMinuten > 0) {
            Box(Modifier.heightIn(min = Dimens.TouchTarget), contentAlignment = Alignment.CenterStart) {
                KvZeile(name = tr("Krafttraining · ${stand.kraftMinuten} Min.", "Strength training · ${stand.kraftMinuten} min"), wert = kcalText(stand.kraftKcal, geschaetzt = true))
            }
        }
        stand.aktivitaeten.forEach { zeile ->
            androidx.compose.runtime.key(zeile.aktivitaet.id) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.TouchTarget)
                        .clickable(onClickLabel = tr("Aktivität bearbeiten", "Edit activity")) { onBearbeiten(zeile.aktivitaet) },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    KvZeile(
                        name = zeile.aktivitaet.beschreibung(),
                        wert = kcalText(zeile.kcal, geschaetzt = zeile.aktivitaet.kcal == null),
                    )
                }
            }
        }
        if (stand.kraftMinuten == 0 && stand.aktivitaeten.isEmpty()) {
            Text(
                tr("Noch keine Aktivität an diesem Tag", "No activity on this day yet"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextAktion(tr("Aktivität eintragen", "Log activity"), onClick = onEintragen)
        Text(
            tr("Verbraucht ist eine Schätzung für den ganzen Tag: Grundumsatz, Alltag, Schritte, Krafttraining und deine Aktivitäten.", "Burned is an estimate for the whole day: basal metabolic rate (BMR), daily life, steps, strength training and your activities."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Makros als Zeilen untereinander, nie nebeneinander: „Kohlenhydrate“ bricht auch bei Schrift 1,3 nicht ab. */
@Composable
private fun MakroBlock(bilanz: Tagesbilanz, proteinSchwelle: Int?) {
    AppGruppe {
        AppSectionLabel(tr("Makros", "Macros"))
        MakroZeile("Protein", bilanz.gesamt.protein, bilanz.ziel?.proteinGramm)
        MakroZeile(tr("Kohlenhydrate", "Carbs"), bilanz.gesamt.kohlenhydrate, bilanz.ziel?.kohlenhydrateGramm)
        MakroZeile(tr("Fett", "Fat"), bilanz.gesamt.fett, bilanz.ziel?.fettGramm)
        if (proteinSchwelle != null) {
            Text(
                tr("Proteinreiche Mahlzeiten: ${Tagebuch.proteinMahlzeiten(bilanz, proteinSchwelle)} von ${Mahlzeit.entries.size} (ab $proteinSchwelle g)", "Protein-rich meals: ${Tagebuch.proteinMahlzeiten(bilanz, proteinSchwelle)} of ${Mahlzeit.entries.size} (from $proteinSchwelle g)"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MakroZeile(name: String, gramm: Double, ziel: Int?) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
            Text(
                name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (ziel != null) "${gramm.roundToInt()} / $ziel g" else "${gramm.roundToInt()} g",
                style = MaterialTheme.typography.numberSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (ziel != null && ziel > 0) AppBalken((gramm / ziel).toFloat())
    }
}

/** Alle Mahlzeiten, 24 dp Abstand, keine Linien. Wischen und Tippen wie bisher. */
@Composable
private fun MahlzeitenGruppe(
    eintraege: Map<Mahlzeit, List<EssensEintrag>>,
    bilanz: Tagesbilanz,
    onLoeschen: (EssensEintrag) -> Unit,
    onDuplizieren: (EssensEintrag) -> Unit,
    onHinzufuegen: (Mahlzeit) -> Unit,
    onBearbeiten: (EssensEintrag) -> Unit,
    vortag: Map<Mahlzeit, List<EssensEintrag>>,
    onWieAmVortag: (Mahlzeit) -> Unit,
    onAlsGericht: (String, List<EssensEintrag>) -> Unit,
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = Dimens.SpaceL), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceL)) {
            Mahlzeit.entries.forEach { mahlzeit ->
                MahlzeitBlock(
                    mahlzeit = mahlzeit,
                    eintraege = eintraege[mahlzeit].orEmpty(),
                    kcal = bilanz.jeMahlzeit[mahlzeit]?.kcal ?: 0.0,
                    onLoeschen = onLoeschen,
                    onDuplizieren = onDuplizieren,
                    onHinzufuegen = { onHinzufuegen(mahlzeit) },
                    onBearbeiten = onBearbeiten,
                    vortag = vortag[mahlzeit].orEmpty(),
                    onWieAmVortag = { onWieAmVortag(mahlzeit) },
                    onAlsGericht = onAlsGericht,
                )
            }
        }
    }
}

@Composable
private fun MahlzeitBlock(
    mahlzeit: Mahlzeit,
    eintraege: List<EssensEintrag>,
    kcal: Double,
    onLoeschen: (EssensEintrag) -> Unit,
    onDuplizieren: (EssensEintrag) -> Unit,
    onHinzufuegen: () -> Unit,
    onBearbeiten: (EssensEintrag) -> Unit,
    vortag: List<EssensEintrag>,
    onWieAmVortag: () -> Unit,
    onAlsGericht: (String, List<EssensEintrag>) -> Unit,
) {
    var gerichtName by rememberSaveable { mutableStateOf<String?>(null) }
    Column {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.SpaceL),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                mahlzeit.anzeigename,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Text(
                "${kcal.roundToInt().formatTausend()} kcal",
                style = MaterialTheme.typography.numberSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (eintraege.isEmpty()) {
            Text(
                tr("Noch nichts eingetragen", "Nothing logged yet"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Dimens.SpaceL, vertical = Dimens.SpaceXs),
            )
        }
        eintraege.forEach { eintrag ->
            androidx.compose.runtime.key(eintrag.id) {
                WischbareSatzZeile(
                    onLoeschen = { onLoeschen(eintrag) },
                    onDuplizieren = { onDuplizieren(eintrag) },
                    loeschenText = tr("Eintrag löschen", "Delete entry"),
                    duplizierenText = tr("Eintrag duplizieren", "Duplicate entry"),
                ) {
                    EintragZeile(eintrag, onClick = { onBearbeiten(eintrag) })
                }
            }
        }
        FlowRow(
            modifier = Modifier.padding(horizontal = Dimens.SpaceL),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
        ) {
            TextAktion(tr("Hinzufügen", "Add"), onClick = onHinzufuegen)
            if (eintraege.isEmpty() && vortag.isNotEmpty()) {
                val kcalVortag = vortag.sumOf { it.naehrwerte.kcal }.roundToInt().formatTausend()
                TextAktion(tr("Wie am Vortag · $kcalVortag kcal", "Same as the day before · $kcalVortag kcal"), onClick = onWieAmVortag)
            }
            if (eintraege.size > 1 && Tagebuch.alsGericht("x", eintraege) != null) {
                TextAktion(tr("Als Gericht speichern", "Save as dish"), onClick = { gerichtName = "" })
            }
        }
    }
    gerichtName?.let { name ->
        AlertDialog(
            onDismissRequest = { gerichtName = null },
            title = { Text(tr("Als Gericht speichern", "Save as dish")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                    Text(tr("Alle Einträge dieser Mahlzeit werden zu einer Portion, die du mit einem Tipp wieder einträgst.", "All entries of this meal become one portion that you can log again with a single tap."), style = MaterialTheme.typography.bodySmall)
                    Feld("Name", name, { gerichtName = it.take(60) }, KeyboardType.Text, true)
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = { onAlsGericht(name, eintraege); gerichtName = null }) { Text(tr("Speichern", "Save")) }
            },
            dismissButton = { TextButton(onClick = { gerichtName = null }) { Text(tr("Abbrechen", "Cancel")) } },
        )
    }
}

@Composable
private fun EintragZeile(eintrag: EssensEintrag, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Antippen öffnet die Korrektur (Menge, Mahlzeit, Tag); Wischen bleibt für Löschen/Duplizieren.
            .clickable(onClickLabel = tr("Eintrag bearbeiten", "Edit entry"), onClick = onClick)
            .padding(horizontal = Dimens.SpaceL, vertical = Dimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(standardText(eintrag.name), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            val n = eintrag.naehrwerte
            // Schnell-Kalorien haben keine Menge.
            val vorne = if (eintrag.gramm > 0) "${eintrag.mengeText} · " else ""
            if (eintrag.gramm > 0 || n.protein > 0 || n.kohlenhydrate > 0 || n.fett > 0) {
                Text(
                    tr("${vorne}P ${eintrag.naehrwerte.protein.roundToInt()} · KH ${eintrag.naehrwerte.kohlenhydrate.roundToInt()} · F ${eintrag.naehrwerte.fett.roundToInt()}", "${vorne}P ${eintrag.naehrwerte.protein.roundToInt()} · C ${eintrag.naehrwerte.kohlenhydrate.roundToInt()} · F ${eintrag.naehrwerte.fett.roundToInt()}"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            "${eintrag.naehrwerte.kcal.roundToInt().formatTausend()} kcal",
            style = MaterialTheme.typography.numberSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
