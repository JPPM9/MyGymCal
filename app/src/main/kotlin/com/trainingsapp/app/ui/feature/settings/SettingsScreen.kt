package com.trainingsapp.app.ui.feature.settings

import com.trainingsapp.app.core.common.tr
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.luminance
import com.trainingsapp.app.core.designsystem.component.AnimierterAnsichtWechsel
import com.trainingsapp.app.core.designsystem.component.AppCard
import com.trainingsapp.app.core.designsystem.component.NavZeile
import com.trainingsapp.app.data.preferences.Akzent
import com.trainingsapp.app.data.preferences.AppDesign
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import com.trainingsapp.app.core.common.Sprache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.trainingsapp.app.data.backup.AutoSicherungStand
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.health.connect.client.PermissionController
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.designsystem.component.AppPrimaryButton
import com.trainingsapp.app.core.designsystem.component.AppSecondaryButton
import com.trainingsapp.app.core.designsystem.component.AppSectionLabel
import com.trainingsapp.app.core.designsystem.component.AppTopBar
import com.trainingsapp.app.core.designsystem.component.AuswahlChip
import com.trainingsapp.app.core.designsystem.component.ConfirmDeleteDialog
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.data.health.GesundheitsStatus
import com.trainingsapp.app.data.preferences.STANDARD_PAUSE_OPTIONEN
import com.trainingsapp.app.data.preferences.ThemePreference
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onThemePreferenceChange: (ThemePreference) -> Unit,
    onDesignChange: (AppDesign) -> Unit,
    onAkzentChange: (Akzent) -> Unit,
    onStangenGewichtChange: (String) -> Unit,
    onStandardPauseChange: (Int) -> Unit,
    onSessionBenachrichtigungChange: (Boolean) -> Unit,
    gesundheitsBerechtigungen: Set<String>,
    onGesundheitsBerechtigungen: (Set<String>) -> Unit,
    onHealthConnectAusschalten: () -> Unit,
    onHealthConnectAbgleichen: () -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
    onAddDefaultExercises: () -> Unit,
    onAlleDatenLoeschen: () -> Unit,
    onMessageShown: () -> Unit,
    onNavigateBack: () -> Unit,
    onOpenProfil: () -> Unit,
    onOpenOrte: () -> Unit,
    onOpenQuellen: () -> Unit,
    autoStand: AutoSicherungStand,
    onSicherungsOrdner: (Uri) -> Unit,
    onAutoSicherungAus: () -> Unit,
) {
    val ordnerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { ordner -> ordner?.let(onSicherungsOrdner) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(onExport) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onImport) }

    val healthLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { erteilt -> onGesundheitsBerechtigungen(erteilt) }

    var showImportWarning by remember { mutableStateOf(false) }
    var showLoeschenWarnung by remember { mutableStateOf(false) }
    var seite by rememberSaveable { mutableStateOf(Seite.UEBERSICHT) }
    BackHandler(enabled = seite != Seite.UEBERSICHT) { seite = Seite.UEBERSICHT }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            onMessageShown()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AppTopBar(
                    title = seite.titel,
                    onBack = { if (seite == Seite.UEBERSICHT) onNavigateBack() else seite = Seite.UEBERSICHT },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            AnimierterAnsichtWechsel(seite, Modifier.padding(padding)) { ansicht ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceM),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXl),
                ) {
                    when (ansicht) {
                        Seite.UEBERSICHT -> Uebersicht(
                            uiState = uiState,
                            onThemePreferenceChange = onThemePreferenceChange,
                            onDesignChange = onDesignChange,
                            onAkzentChange = onAkzentChange,
                            onSeite = { seite = it },
                            onOpenProfil = onOpenProfil,
                            onOpenOrte = onOpenOrte,
                            sicherungFehlt = autoStand.fehler != null,
                        )
                        Seite.TRAINING -> {
                            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                                SchalterZeile(
                                    tr("Trainings-Benachrichtigung", "Workout notification"),
                                    tr("Dauer und Pause im Sperrbildschirm", "Duration and rest on the lock screen"),
                                    uiState.sessionBenachrichtigungAktiv,
                                    onSessionBenachrichtigungChange,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXxs)) {
                                    Text(tr("Standard-Pause", "Default rest"), color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        tr("Für Übungen ohne eigene Pause im Plan, nicht nach Aufwärmsätzen", "For exercises without their own rest in the plan, not after warm-up sets"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                FlowRow(
                                    modifier = Modifier.selectableGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
                                ) {
                                    STANDARD_PAUSE_OPTIONEN.forEach { sekunden ->
                                        AuswahlChip(
                                            text = if (sekunden == 0) tr("Aus", "Off") else "$sekunden s",
                                            aktiv = uiState.standardPauseSekunden == sekunden,
                                            onClick = { onStandardPauseChange(sekunden) },
                                        )
                                    }
                                }
                                // Lokaler Text statt direkter Bindung an den gespeicherten Wert: sonst
                                // würde ein Zwischenstand wie "7," beim Tippen sofort zu "7" überschrieben.
                                var stangeText by rememberSaveable { mutableStateOf<String?>(null) }
                                OutlinedTextField(
                                    value = stangeText ?: uiState.stangenGewichtKg.formatKg(),
                                    onValueChange = {
                                        stangeText = it
                                        onStangenGewichtChange(it)
                                    },
                                    label = { Text(tr("Stangengewicht (kg)", "Bar weight (kg)")) },
                                    supportingText = {
                                        Text(
                                            tr("Für den Scheiben-Rechner bei Freihantel-Übungen", "For the plate calculator with barbell exercises"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(Dimens.RadiusM),
                                    colors = appTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                                AppSectionLabel(tr("Übungen", "Exercises"))
                                Text(
                                    tr("Fügt gängige Gym-Übungen (Bankdrücken, Kniebeuge, …) zur Übungsliste hinzu. ", "Adds common gym exercises (bench press, squat, …) to the list. ") +
                                        tr("Bereits vorhandene Übungen bleiben unverändert.", "Existing exercises stay unchanged."),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                AppSecondaryButton(
                                    text = tr("Standard-Übungen hinzufügen", "Add standard exercises"),
                                    icon = AppIcons.Exercises,
                                    onClick = onAddDefaultExercises,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        Seite.HEALTH -> {
                            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                                Text(
                                    tr("Liest Schritte, Schlaf und Gewicht aus Health Connect und übernimmt sie ins Profil und in die ", "Reads steps, sleep and weight from Health Connect and uses them in your profile and ") +
                                        tr("Körperdaten. Die App schreibt nie nach Health Connect. Die Daten verlassen das Gerät nur in deinen Sicherungen.", "body data. The app never writes to Health Connect. The data only leaves the device in your backups."),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (uiState.gesundheitsStatus == GesundheitsStatus.UPDATE_NOETIG) {
                                    Text(
                                        tr("Aktualisiere zuerst die App „Health Connect“ im Play Store.", "First update the “Health Connect” app in the Play Store."),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                } else if (!uiState.healthConnectAktiv) {
                                    AppPrimaryButton(
                                        text = tr("Health Connect verbinden", "Connect Health Connect"),
                                        onClick = { healthLauncher.launch(gesundheitsBerechtigungen) },
                                        enabled = uiState.gesundheitsStatus == GesundheitsStatus.BEREIT,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    Text(
                                        uiState.letzterAbgleich?.let { tr("Letzter Abgleich: ${it.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}", "Last sync: ${it.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}") }
                                            ?: tr("Noch nicht abgeglichen", "Not synced yet"),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    AppPrimaryButton(
                                        text = tr("Jetzt abgleichen", "Sync now"),
                                        onClick = onHealthConnectAbgleichen,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    AppSecondaryButton(
                                        text = tr("Verbindung trennen", "Disconnect"),
                                        onClick = onHealthConnectAusschalten,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                        Seite.DATEN -> {
                            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                                AppSectionLabel(tr("Daten", "Data"))
                                Text(
                                    tr("Deine Trainingsdaten werden ausschließlich lokal auf diesem Gerät gespeichert. ", "Your training data is stored on this device only. ") +
                                        tr("Erstelle regelmäßig ein Backup, um sie bei einem Gerätewechsel nicht zu verlieren.", "Create a backup regularly so you do not lose it when you change devices."),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                AppPrimaryButton(
                                    text = tr("Daten exportieren", "Export data"),
                                    icon = AppIcons.Export,
                                    onClick = { exportLauncher.launch("mygymcal_backup.json") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                AppSecondaryButton(
                                    text = tr("Daten importieren", "Import data"),
                                    icon = AppIcons.Import,
                                    onClick = { showImportWarning = true },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            AutoSicherungAbschnitt(autoStand, { ordnerLauncher.launch(null) }, onAutoSicherungAus)
                            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                                AppSectionLabel(tr("Datenschutz", "Privacy"))
                                Text(
                                    tr("Die App hat keinen Internetzugang, keine Konten, ", "The app has no internet access, no accounts, ") +
                                        tr("keine Werbung und kein Tracking. Health Connect wird nur gelesen und nur, wenn du es ", "no ads and no tracking. Health Connect is only read, and only if you ") +
                                        tr("in den Einstellungen verbunden hast. Deine Daten verlassen das Gerät nur in Rückblick-Bildern, die du selbst teilst, und in Sicherungen: unverschlüsselten Dateien mit ", "connected it in the settings. Your data only leaves the device in recap pictures you share yourself and in backups: unencrypted files with ") +
                                        tr("deinen Trainings- und Körperdaten — bewahre sie sicher auf.", "your training and body data, so keep it safe."),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                AppSecondaryButton(
                                    text = tr("Alle Daten löschen", "Delete all data"),
                                    onClick = { showLoeschenWarnung = true },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        Seite.UEBER -> {
                            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                                AppSectionLabel(tr("Über die Daten", "About the data"))
                                Text(
                                    tr("Woher Katalog und Datenbanken stammen und unter welcher Lizenz sie stehen.", "Where the catalogue and databases come from and their licences."),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                AppSecondaryButton(
                                    text = tr("Quellen & Lizenzen", "Sources & licences"),
                                    onClick = onOpenQuellen,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLoeschenWarnung) {
        ConfirmDeleteDialog(
            title = tr("Alle Daten löschen?", "Delete all data?"),
            text = tr("Trainings, Pläne, Tagebuch, Körperdaten, Orte und Einstellungen werden von diesem Gerät gelöscht. ", "Workouts, plans, diary, body data, places and settings are deleted from this device. ") +
                tr("Das lässt sich nicht rückgängig machen — exportiere vorher eine Sicherung, wenn du die Daten behalten willst.", "This cannot be undone. Export a backup first if you want to keep the data.") +
                tr(" Schon geschriebene Sicherungsdateien bleiben, wo sie sind.", " Backup files already written stay where they are."),
            confirmLabel = tr("Alles löschen", "Delete everything"),
            onConfirm = {
                showLoeschenWarnung = false
                onAlleDatenLoeschen()
            },
            onDismiss = { showLoeschenWarnung = false },
        )
    }

    if (showImportWarning) {
        AlertDialog(
            onDismissRequest = { showImportWarning = false },
            title = { Text(tr("Daten importieren?", "Import data?")) },
            text = {
                Text(
                    tr("Dies ersetzt alle aktuellen Daten (Übungen, Pläne, Historie) durch den Inhalt der ", "This replaces all current data (exercises, plans, history) with the content of the ") +
                        tr("ausgewählten Datei. Diese Aktion kann nicht rückgängig gemacht werden.", "selected file. This cannot be undone."),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showImportWarning = false
                    importLauncher.launch(arrayOf("application/json"))
                }) { Text(tr("Datei auswählen", "Choose file")) }
            },
            dismissButton = {
                TextButton(onClick = { showImportWarning = false }) { Text(tr("Abbrechen", "Cancel")) }
            },
        )
    }
}

/** Unterseiten der Einstellungen; Zurück führt immer erst zur Übersicht. */
private enum class Seite(val titel: String) {
    UEBERSICHT(tr("Einstellungen", "Settings")),
    TRAINING("Training"),
    HEALTH("Health Connect"),
    DATEN(tr("Daten und Sicherung", "Data and backup")),
    UEBER(tr("Über die App", "About the app")),
}

@Composable
private fun Uebersicht(
    uiState: SettingsUiState,
    onThemePreferenceChange: (ThemePreference) -> Unit,
    onDesignChange: (AppDesign) -> Unit,
    onAkzentChange: (Akzent) -> Unit,
    onSeite: (Seite) -> Unit,
    onOpenProfil: () -> Unit,
    onOpenOrte: () -> Unit,
    sicherungFehlt: Boolean,
) {
    val dunkel = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        AppSectionLabel("Design")
        DesignAuswahl(uiState.aussehen, dunkel, onDesignChange)
        AppSectionLabel(tr("Akzentfarbe", "Accent colour"))
        AkzentAuswahl(uiState.aussehen, dunkel, onAkzentChange)
        AppSectionLabel(tr("Hell oder dunkel", "Light or dark"))
        Segmente(ThemePreference.entries, uiState.themePreference, { it.label() }, onThemePreferenceChange)
        // Zweisprachig, damit man den Schalter in jeder Sprache wiederfindet.
        AppSectionLabel("Sprache · Language")
        val context = LocalContext.current
        Segmente(Sprache.entries, Sprache.aktuell, { it.anzeigename }) { if (it != Sprache.aktuell) wechsleSprache(context, it) }
        Text(
            tr(
                "Die App startet beim Wechsel kurz neu. Lebensmittel und deine eigenen Namen bleiben, wie sie sind.",
                "The app restarts briefly when you switch. Foods and your own names stay as they are.",
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            NavZeile(tr("Profil", "Profile"), uiState.profilName.ifEmpty { tr("Name, Level und Körperwerte", "Name, level and body values") }, AppIcons.Profile, onOpenProfil)
            NavZeile("Training", tr("Pause, Benachrichtigung, Stange, Übungen", "Rest, notification, bar, exercises"), AppIcons.Timer) { onSeite(Seite.TRAINING) }
            NavZeile(tr("Orte", "Places"), tr("Welche Geräte es wo gibt", "Which equipment is where"), AppIcons.Exercises, onOpenOrte)
            if (uiState.gesundheitsStatus != GesundheitsStatus.NICHT_VERFUEGBAR) {
                NavZeile("Health Connect", if (uiState.healthConnectAktiv) tr("Verbunden", "Connected") else tr("Schritte, Schlaf und Gewicht", "Steps, sleep and weight"), AppIcons.BodyMetrics) {
                    onSeite(Seite.HEALTH)
                }
            }
            NavZeile(tr("Daten und Sicherung", "Data and backup"), if (sicherungFehlt) tr("Automatische Sicherung fehlgeschlagen", "Automatic backup failed") else tr("Exportieren, importieren, löschen", "Export, import, delete"), AppIcons.Export) { onSeite(Seite.DATEN) }
            NavZeile(tr("Über die App", "About the app"), tr("Quellen und Lizenzen", "Sources and licences"), AppIcons.Info) { onSeite(Seite.UEBER) }
        }
    }
}

/** Startet den Prozess neu, damit auch Enum-Werte und Konstanten die neue Sprache übernehmen (siehe [Sprache]). */
private fun wechsleSprache(context: Context, sprache: Sprache) {
    val start = context.packageManager.getLaunchIntentForPackage(context.packageName)?.component ?: return
    if (!Sprache.speichere(context, sprache)) return
    context.startActivity(Intent.makeRestartActivityTask(start))
    Runtime.getRuntime().exit(0)
}

private fun ThemePreference.label(): String = when (this) {
    ThemePreference.SYSTEM -> "System"
    ThemePreference.LIGHT -> tr("Hell", "Light")
    ThemePreference.DARK -> tr("Dunkel", "Dark")
}

@Composable
private fun AutoSicherungAbschnitt(stand: AutoSicherungStand, onOrdnerWaehlen: () -> Unit, onAus: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        AppSectionLabel(tr("Automatische Sicherung", "Automatic backup"))
        Text(
            tr("Einmal pro Woche beim Öffnen der App in einen Ordner deiner Wahl, die letzten vier bleiben. ", "Once a week when you open the app, into a folder you choose; the last four are kept. ") +
                tr("Die Dateien sind unverschlüsselt; bei einem Cloud-Ordner lädt dessen Anbieter sie hoch.", "The files are not encrypted; with a cloud folder its provider uploads them."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        if (stand.aktiv) {
            Text(
                stand.letzte?.let { tr("Letzte Sicherung: ${it.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}", "Last backup: ${it.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}") }
                    ?: tr("Noch keine Sicherung", "No backup yet"),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
            stand.fehler?.let {
                Text(
                    tr("Sicherung fehlgeschlagen: $it. Wähle den Ordner neu.", "Backup failed: $it. Choose the folder again."),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        AppSecondaryButton(
            text = if (stand.aktiv) tr("Ordner ändern", "Change folder") else tr("Ordner wählen", "Choose folder"),
            onClick = onOrdnerWaehlen,
            modifier = Modifier.fillMaxWidth(),
        )
        if (stand.aktiv) {
            AppSecondaryButton(text = tr("Automatik ausschalten", "Turn off automatic backup"), onClick = onAus, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SchalterZeile(titel: String, text: String, an: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.TouchTarget)
            .toggleable(value = an, onValueChange = onChange, role = Role.Switch),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
    ) {
        Column(Modifier.weight(1f)) {
            Text(titel, color = MaterialTheme.colorScheme.onSurface)
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = an, onCheckedChange = null)
    }
}
