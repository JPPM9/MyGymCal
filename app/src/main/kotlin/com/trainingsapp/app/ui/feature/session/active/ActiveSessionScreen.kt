package com.trainingsapp.app.ui.feature.session.active

import androidx.compose.ui.zIndex
import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.trainingsapp.app.core.designsystem.theme.Motion
import com.trainingsapp.app.core.designsystem.theme.animierteGroesse
import com.trainingsapp.app.core.designsystem.theme.animiertesElement
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import com.trainingsapp.app.domain.progression.NextStepAdvisor
import com.trainingsapp.app.domain.session.satzVorbelegung
import com.trainingsapp.app.ui.feature.history.detail.EditSetDialog
import com.trainingsapp.app.data.model.Exercise
import androidx.compose.runtime.key
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.mutableIntStateOf
import com.trainingsapp.app.core.designsystem.theme.Dimens
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Snackbar
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.core.designsystem.component.HauptPille
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.domain.session.UebungsStatus
import com.trainingsapp.app.ui.feature.plans.edit.ExercisePickerSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.data.model.SatzTyp
import com.trainingsapp.app.core.designsystem.component.AppPrimaryButton
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.SetEntry
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveSessionScreen(
    uiState: ActiveSessionUiState,
    onLogSet: (PlanExercise, Double, Int, Double?, Int?, SatzTyp, Int?) -> Unit,
    onDeleteSet: (SetEntry) -> Unit,
    onEditSet: (SetEntry) -> Unit,
    onDuplicateSet: (SetEntry) -> Unit,
    onTauscheUebung: (Exercise, Exercise) -> Unit,
    onEntferneUebung: (Exercise) -> Unit,
    onFuegeUebungHinzu: (Exercise, Long?) -> Unit,
    onSchliesseUebungAb: (Exercise) -> Unit,
    onUebungRueckgaengig: () -> Unit,
    onClearSprungZiel: (Long) -> Unit,
    onClearUebungsAktion: () -> Unit,
    onSatzAktionRueckgaengig: () -> Unit,
    onClearSatzAktion: () -> Unit,
    onAlsAufwaermsaetze: (List<SetEntry>) -> Unit,
    onKeineAufwaermsaetze: (List<SetEntry>) -> Unit,
    onFinishSession: (String?) -> Unit,
    onDiscardSession: () -> Unit,
    onSessionFinished: () -> Unit,
    onNavigateBack: () -> Unit,
    onClearNeuerPr: () -> Unit,
    onSkipRestTimer: () -> Unit,
    onExtendRestTimer: (Int) -> Unit,
    onBenachrichtigungErlaubt: () -> Unit,
    onBenachrichtigungGefragt: () -> Unit,
) {
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }
    var finishNotizen by rememberSaveable { mutableStateOf("") }
    // „Übung ändern“: Menü → Tauschen / Entfernen / Hinzufügen. Nur IDs speichern, damit Drehen/Konfigurationswechsel erhalten bleibt.
    var menueFuerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var ersatzFuerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var hinzufuegenNach by rememberSaveable { mutableStateOf<Long?>(null) }
    var hinzufuegen by rememberSaveable { mutableStateOf(false) }
    var entfernenFuerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var aufgeklappt by rememberSaveable { mutableStateOf(setOf<Long>()) }
    var gewaehlt by rememberSaveable { mutableStateOf<Long?>(null) }
    var bearbeiteterSatzId by rememberSaveable { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()
    val aktuellId = uiState.aktuelleUebung(gewaehlt)

    // Kontextbezogen beim ersten Training statt beim App-Start, danach nie wieder (Flag im DataStore).
    // Bei Ablehnung läuft alles weiter, nur ohne Benachrichtigung.
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { erlaubt ->
        if (erlaubt) onBenachrichtigungErlaubt()
    }
    LaunchedEffect(uiState.benachrichtigungGefragt) {
        if (uiState.benachrichtigungGefragt == false &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            onBenachrichtigungGefragt()
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Bildschirm bleibt während der Einheit an (nicht auf der Zusammenfassung).
    val view = LocalView.current
    DisposableEffect(uiState.isFinished) {
        view.keepScreenOn = !uiState.isFinished
        onDispose { view.keepScreenOn = false }
    }

    // Pause vorbei: einmal vibrieren, die Leiste schließt sich nach 5 s selbst. „+30 s“ bricht das ab.
    // Während der 300-ms-Vibration keine Haptik auslösen — performHapticFeedback bricht sonst die Pausen-Vibration ab.
    val animAktiv = rememberAnimationenAktiv()
    val haptik = LocalHapticFeedback.current
    var pauseVibriertBisMs by remember { mutableLongStateOf(0L) }
    val pauseVorbei = uiState.restTimer?.istAbgelaufen == true
    val spieleHaptik: (HapticFeedbackType) -> Unit = { typ ->
        if (!pauseVorbei && SystemClock.elapsedRealtime() >= pauseVibriertBisMs) {
            haptik.performHapticFeedback(typ)
        }
    }
    LaunchedEffect(pauseVorbei) {
        if (!pauseVorbei) return@LaunchedEffect
        pauseVibriertBisMs = SystemClock.elapsedRealtime() + 450L
        context.getSystemService(Vibrator::class.java)
            ?.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
        delay(5_000)
        onSkipRestTimer()
    }

    // Fokus: nach dem Abschluss einer Übung ist wieder die erste aktive die aktuelle, und die Liste scrollt zu ihr.
    val fertigAnzahl = uiState.bloecke.count { it.status == UebungsStatus.FERTIG }
    // Nur wenn eine Übung neu abgeschlossen wird (nicht beim Laden oder Drehen) die Wahl zurücksetzen.
    var vorherFertig by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(fertigAnzahl, uiState.isLoading) {
        if (uiState.isLoading) return@LaunchedEffect
        if (vorherFertig in 0 until fertigAnzahl) {
            gewaehlt = null
            spieleHaptik(HapticFeedbackType.LongPress)
        }
        vorherFertig = fertigAnzahl
    }
    LaunchedEffect(aktuellId) {
        val index = uiState.bloecke.indexOfFirst { it.planExercise.exercise.id == aktuellId }
        if (index >= 0) listState.animateScrollToItem(index)
    }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val rekordHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.startZeit, uiState.isFinished) {
        val start = uiState.startZeit ?: return@LaunchedEffect
        while (!uiState.isFinished) {
            elapsedSeconds = Duration.between(start, Instant.now()).seconds.toInt().coerceAtLeast(0)
            delay(1000)
        }
    }

    // Nur die jeweils letzte Aktion bietet „Rückgängig“ an; nach Anzeige/Ablauf zurücksetzen (kein Wiedererscheinen nach Drehen).
    LaunchedEffect(uiState.satzAktion?.nummer) {
        val aktion = uiState.satzAktion ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val ergebnis = snackbarHostState.showSnackbar(
            message = aktion.text,
            actionLabel = tr("Rückgängig", "Undo"),
            duration = SnackbarDuration.Short,
        )
        if (ergebnis == SnackbarResult.ActionPerformed) onSatzAktionRueckgaengig() else onClearSatzAktion()
    }

    // Änderungen der Übungsliste: Leiste mit „Rückgängig“ (lang), außer bei „schon in dieser Einheit“.
    LaunchedEffect(uiState.uebungsAktion?.nummer) {
        val aktion = uiState.uebungsAktion ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val ergebnis = snackbarHostState.showSnackbar(
            message = aktion.text,
            actionLabel = if (aktion.rueckgaengig) tr("Rückgängig", "Undo") else null,
            duration = SnackbarDuration.Long,
        )
        if (ergebnis == SnackbarResult.ActionPerformed) onUebungRueckgaengig() else onClearUebungsAktion()
    }

    // „Schon im Training“: zur Übung springen, kompakte Zeile aufklappen.
    LaunchedEffect(uiState.sprungZiel?.nummer) {
        val ziel = uiState.sprungZiel ?: return@LaunchedEffect
        val index = uiState.bloecke.indexOfFirst { it.planExercise.exercise.id == ziel.exerciseId }
        if (index < 0) return@LaunchedEffect
        if (uiState.bloecke[index].status.istKompakt) aufgeklappt = aufgeklappt + ziel.exerciseId else gewaehlt = ziel.exerciseId
        // finally: Das Scrollen der neu geöffneten Karte kann dieses hier abbrechen.
        try {
            listState.animateScrollToItem(index)
        } finally {
            onClearSprungZiel(ziel.nummer)
        }
    }

    LaunchedEffect(uiState.neuerPr) {
        val pr = uiState.neuerPr ?: return@LaunchedEffect
        // Zweimal lang, damit sich ein Rekord anders anfühlt als ein normaler Satz.
        // Nicht über die Vibration am Pausenende legen.
        if (!pauseVorbei) {
            pauseVibriertBisMs = SystemClock.elapsedRealtime() + 500L
            context.getSystemService(Vibrator::class.java)
                ?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 120, 100, 220), -1))
        }
        rekordHostState.showSnackbar(tr("Neuer persönlicher Rekord bei ${standardText(pr.exerciseName)} (${pr.artLabel()})", "New personal record: ${standardText(pr.exerciseName)} (${pr.artLabel()})"))
        onClearNeuerPr()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                if (uiState.isFinished) {
                    AppTopBar(title = tr("Zusammenfassung", "Summary"))
                } else {
                    // Zurück lässt das Training offen — es ist über die Dashboard-Karte fortsetzbar.
                    AppTopBar(
                        title = uiState.planName?.let(::planText) ?: tr("Training", "Workout"),
                        onBack = onNavigateBack,
                        actions = {
                            DauerChip(elapsedSeconds)
                            TextButton(onClick = { showFinishDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(tr("Beenden", "Finish"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        },
                    )
                }
            },
            snackbarHost = { Meldungen(snackbarHostState) },
            bottomBar = {
                if (uiState.isFinished) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        AppPrimaryButton(text = tr("Fertig", "Done"), onClick = onSessionFinished)
                    }
                } else {
                    Column {
                        var pauseGross by rememberSaveable { mutableStateOf(false) }
                        val laufend = uiState.restTimer
                        if (laufend == null) pauseGross = false
                        if (pauseGross && laufend != null) {
                            PauseAnsicht(laufend, naechsterSatzText(uiState, aktuellId), onExtendRestTimer, onSkipRestTimer, onSchliessen = { pauseGross = false })
                        }
                        var letzterTimer by remember { mutableStateOf(uiState.restTimer) }
                        if (uiState.restTimer != null) letzterTimer = uiState.restTimer
                        AnimatedVisibility(
                            visible = uiState.restTimer != null,
                            enter = Motion.aufklappen(animAktiv),
                            exit = Motion.zuklappen(animAktiv),
                        ) {
                            letzterTimer?.let { timer ->
                                RestTimerBar(
                                    timer = timer,
                                    onAdjust = onExtendRestTimer,
                                    onSkip = onSkipRestTimer,
                                    onVergroessern = { pauseGross = true },
                                )
                            }
                        }
                        if (!uiState.isLoading && uiState.ohneAktiveUebung) {
                            // Leerzustand: Primäraktion verankert unten (A2).
                            HauptPille(
                                text = tr("Übung hinzufügen", "Add exercise"),
                                onClick = { hinzufuegenNach = uiState.bloecke.lastOrNull()?.planExercise?.exercise?.id; hinzufuegen = true },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            // Direkt unter der Kopfzeile, über dem Inhalt.
            Meldungen(rekordHostState, Modifier.zIndex(1f).padding(top = padding.calculateTopPadding()).fillMaxWidth())
            if (uiState.isLoading) return@Scaffold
            if (uiState.isFinished) {
                SessionSummaryContent(
                    uiState = uiState,
                    animAktiv = animAktiv,
                    onHaptik = spieleHaptik,
                    modifier = Modifier.padding(padding),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val naechsteId = aktuellId?.let { id ->
                        uiState.supersatzSchritt(id, uiState.supersatzRunden(id) + 1)?.naechsteId?.takeIf { it != id }
                    } ?: uiState.bloecke.firstOrNull {
                        it.status == UebungsStatus.AKTIV && it.planExercise.exercise.id != aktuellId &&
                            uiState.setsFor(it.planExercise.exercise.id).isEmpty()
                    }?.planExercise?.exercise?.id
                    items(uiState.bloecke, key = { it.planExercise.exercise.id }) { block ->
                        val planExercise = block.planExercise
                        val exerciseId = planExercise.exercise.id
                        val geklappt = if (block.status.istKompakt) exerciseId in aufgeklappt else exerciseId == aktuellId
                        Box(
                            modifier = animiertesElement(animAktiv)
                                .fillMaxWidth()
                                .animierteGroesse(animAktiv),
                        ) {
                            if (!geklappt) {
                                val saetze = uiState.setsFor(exerciseId)
                                KompakteUebungsZeile(
                                    block = block,
                                    saetze = saetze,
                                    hinweis = when {
                                        block.status.istKompakt -> null
                                        block.status == UebungsStatus.FERTIG -> tr("Abgeschlossen", "Completed")
                                        exerciseId == naechsteId -> tr("Als Nächstes", "Up next")
                                        saetze.isNotEmpty() -> tr("Läuft noch", "In progress")
                                        else -> tr("Noch offen", "To do")
                                    }?.let { if (uiState.supersatzPartner(block).isEmpty()) it else tr("$it · Supersatz", "$it · superset") },
                                    onClick = { if (block.status.istKompakt) aufgeklappt = aufgeklappt + exerciseId else gewaehlt = exerciseId },
                                )
                            } else {
                                ExerciseSessionCard(
                                    planExercise = planExercise,
                                    statusHinweis = when (block.status) {
                                        UebungsStatus.ENTFERNT -> tr("Aus der Einheit entfernt. Ein neuer Satz macht sie wieder aktiv.", "Removed from the workout. A new set makes it active again.")
                                        UebungsStatus.ERSETZT -> tr("Ersetzt durch ${block.ersetztDurchName ?: "eine andere Übung"}. Ein neuer Satz macht sie wieder aktiv.", "Replaced by ${block.ersetztDurchName ?: "another exercise"}. A new set makes it active again.")
                                        UebungsStatus.AKTIV, UebungsStatus.FERTIG -> null
                                    },
                                    abgeschlossen = block.status == UebungsStatus.FERTIG,
                                    supersatzPartner = uiState.supersatzPartner(block),
                                    loggedSets = uiState.setsFor(exerciseId),
                                    letztesMal = uiState.letztesMalFor(exerciseId),
                                    bestWeight = uiState.bestWeights[exerciseId],
                                    previousSets = uiState.previousSets[exerciseId].orEmpty(),
                                    trends = uiState.trendsFor(planExercise),
                                    naechsterSchritt = uiState.naechsterSchrittFor(planExercise),
                                    stangenGewichtKg = uiState.stangenGewichtKg,
                                    animAktiv = animAktiv,
                                    onHaptik = spieleHaptik,
                                    onLogSet = { gewicht, wdh, rpe, rir, satzTyp, dauer ->
                                        onLogSet(planExercise, gewicht, wdh, rpe, rir, satzTyp, dauer)
                                    },
                                    onDeleteSet = onDeleteSet,
                                    onDuplicateSet = {
                                        spieleHaptik(Motion.SatzHaptik)
                                        onDuplicateSet(it)
                                    },
                                    onSatzTippen = { bearbeiteterSatzId = it.id },
                                    onAendern = { menueFuerId = planExercise.exercise.id },
                                    onAbschliessen = { onSchliesseUebungAb(planExercise.exercise) },
                                    aufwaermVerdacht = uiState.aufwaermVerdachtFor(exerciseId),
                                    onAlsAufwaermsaetze = onAlsAufwaermsaetze,
                                    onKeineAufwaermsaetze = onKeineAufwaermsaetze,
                                )
                            }
                        }
                    }
                    if (uiState.ohneAktiveUebung) {
                        item(key = "leer") {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 12.dp)) {
                                Text(
                                    tr("Keine Übungen in dieser Einheit", "No exercises in this workout"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Text(
                                    tr("Füge eine Übung hinzu oder beende das Training. Dein Plan bleibt unverändert.", "Add an exercise or finish the workout. Your plan stays unchanged."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val vorhandene = uiState.bloecke.map { it.planExercise.exercise.id }.toSet()
    fun findeUebung(id: Long?): Exercise? =
        id?.let { ziel -> uiState.bloecke.firstOrNull { it.planExercise.exercise.id == ziel }?.planExercise?.exercise }

    findeUebung(menueFuerId)?.let { uebung ->
        val saetze = uiState.setsFor(uebung.id).size
        UebungMenueSheet(
            uebung = uebung,
            anzahlSaetze = saetze,
            istLetzteUebung = uiState.bloecke.count { !it.status.istKompakt } <= 1,
            onTauschen = { ersatzFuerId = uebung.id; menueFuerId = null },
            onEntfernen = {
                menueFuerId = null
                // Dialog nur, wenn geloggte Sätze im Spiel sind; sonst sofort mit „Rückgängig“.
                if (saetze > 0) entfernenFuerId = uebung.id else onEntferneUebung(uebung)
            },
            onHinzufuegen = { hinzufuegenNach = uebung.id; hinzufuegen = true; menueFuerId = null },
            onDismiss = { menueFuerId = null },
        )
    }
    findeUebung(ersatzFuerId)?.let { alt ->
        ErsatzSheet(
            uebung = alt,
            anzahlSaetze = uiState.setsFor(alt.id).size,
            alle = uiState.alleUebungen,
            ort = uiState.ort,
            vorhanden = vorhandene,
            onWaehlen = { neu ->
                onTauscheUebung(alt, neu)
                ersatzFuerId = null
            },
            onDismiss = { ersatzFuerId = null },
        )
    }
    if (hinzufuegen) {
        val nach = uiState.bloecke.firstOrNull { it.planExercise.exercise.id == hinzufuegenNach }?.planExercise?.exercise
        ExercisePickerSheet(
            exercises = uiState.alleUebungen,
            onDismiss = { hinzufuegen = false },
            onExerciseSelected = { neu ->
                onFuegeUebungHinzu(neu, hinzufuegenNach)
                hinzufuegen = false
            },
            ort = uiState.ort,
            untertitel = (if (nach != null) tr("Wird unter ${standardText(nach.name)} eingefügt", "Will be added below ${standardText(nach.name)}") else tr("Wird als erste Übung eingefügt", "Will be added as the first exercise")) +
                tr(". Gilt nur für dieses Training.", ". Only for this workout."),
            vorhanden = vorhandene,
        )
    }
    findeUebung(entfernenFuerId)?.let { uebung ->
        EntfernenDialog(
            uebung = uebung,
            anzahlSaetze = uiState.setsFor(uebung.id).size,
            onEntfernen = {
                onEntferneUebung(uebung)
                entfernenFuerId = null
            },
            onAbbrechen = { entfernenFuerId = null },
        )
    }

    uiState.loggedSets.firstOrNull { it.id == bearbeiteterSatzId }?.let { satz ->
        EditSetDialog(
            set = satz,
            onConfirm = { onEditSet(it); bearbeiteterSatzId = null },
            onDismiss = { bearbeiteterSatzId = null },
            onLoeschen = { onDeleteSet(satz); bearbeiteterSatzId = null },
        )
    }

    if (showFinishDialog && uiState.loggedSets.isEmpty()) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text(tr("Noch keine Sätze geloggt", "No sets logged yet")) },
            text = { Text(tr("Ein Training ohne Sätze wird nicht gespeichert. Möchtest du es verwerfen?", "A workout without sets is not saved. Do you want to discard it?")) },
            confirmButton = {
                TextButton(onClick = {
                    showFinishDialog = false
                    onDiscardSession()
                }) { Text(tr("Verwerfen", "Discard")) }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) { Text(tr("Weiter trainieren", "Keep training")) }
            },
        )
    } else if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text(tr("Training beenden?", "Finish workout?")) },
            text = {
                OutlinedTextField(
                    value = finishNotizen,
                    onValueChange = { finishNotizen = it },
                    label = { Text(tr("Notiz zum Training (optional)", "Note for the workout (optional)")) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onFinishSession(finishNotizen.ifBlank { null })
                    finishNotizen = ""
                    showFinishDialog = false
                }) { Text(tr("Beenden", "Finish")) }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) { Text(tr("Weiter trainieren", "Keep training")) }
            },
        )
    }
}

/** Entfernte und ersetzte Übungen erscheinen als kompakte Zeile; aktive und abgeschlossene als voller Block. */
internal val UebungsStatus.istKompakt: Boolean get() = this == UebungsStatus.ENTFERNT || this == UebungsStatus.ERSETZT

/** Laufzeit des Trainings als kompakter Chip in der Kopfzeile. */
@Composable
private fun DauerChip(elapsedSeconds: Int) {
    val stunden = elapsedSeconds / 3600
    val minuten = (elapsedSeconds % 3600) / 60
    val sekunden = (elapsedSeconds % 60).toString().padStart(2, '0')
    val text = if (stunden > 0) "$stunden:${minuten.toString().padStart(2, '0')}:$sekunden" else "$minuten:$sekunden"
    Row(
        modifier = Modifier
            .clip(pillenForm)
            .background(MaterialTheme.extendedColors.feld)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = tr("Trainingsdauer $text", "Workout duration $text") },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(AppIcons.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Pausen-Leiste am unteren Rand — ersetzt während der Pause die (ausgeblendete) Navigation. */
/** „Als Nächstes“ für die große Pausenansicht: dieselbe Vorbelegung wie im Formular. */
private fun naechsterSatzText(uiState: ActiveSessionUiState, aktuellId: Long?): String? {
    val block = uiState.bloecke.firstOrNull { it.planExercise.exercise.id == aktuellId && it.status == UebungsStatus.AKTIV } ?: return null
    val planExercise = block.planExercise
    val heute = uiState.setsFor(planExercise.exercise.id)
    val vorgabe = satzVorbelegung(
        heute = heute,
        vorschlag = uiState.naechsterSchrittFor(planExercise),
        letztesMal = uiState.letztesMalFor(planExercise.exercise.id),
        standardWdh = NextStepAdvisor.zielbereich(planExercise.zielWiederholungen)?.first ?: 10,
    )
    val werte = when {
        planExercise.exercise.istZeitbasiert && vorgabe.gewichtKg > 0 -> "${vorgabe.gewichtKg.formatKg()} kg · ${vorgabe.dauerSekunden} s"
        planExercise.exercise.istZeitbasiert -> "${vorgabe.dauerSekunden} s"
        vorgabe.gewichtKg > 0 -> "${vorgabe.gewichtKg.formatKg()} kg × ${vorgabe.wiederholungen}"
        else -> tr("${vorgabe.wiederholungen} Wdh.", "${vorgabe.wiederholungen} reps")
    }
    val satz = heute.size + 1
    return tr("Als Nächstes: ${standardText(planExercise.exercise.name)} · Satz $satz · $werte", "Up next: ${standardText(planExercise.exercise.name)} · set $satz · $werte")
}

@Composable
private fun Meldungen(host: SnackbarHostState, modifier: Modifier = Modifier) {
    val ext = MaterialTheme.extendedColors
    SnackbarHost(host, modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(Dimens.RadiusS),
            containerColor = ext.heroAction,
            contentColor = ext.onHeroAction,
            actionColor = ext.onHeroAction,
        )
    }
}
