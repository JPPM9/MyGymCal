package com.trainingsapp.app.ui.feature.settings

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.backup.AppDatenLoescher
import com.trainingsapp.app.data.health.GesundheitsSync
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.data.backup.AutoSicherung
import com.trainingsapp.app.data.backup.BackupManager
import com.trainingsapp.app.data.local.ExerciseSeeder
import com.trainingsapp.app.data.preferences.Akzent
import com.trainingsapp.app.data.preferences.AppDesign
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.data.preferences.ThemePreference
import com.trainingsapp.app.data.preferences.ThemePreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.trainingsapp.app.domain.achievements.AchievementSync
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val themePreferencesRepository: ThemePreferencesRepository,
    private val trainingPreferencesRepository: TrainingPreferencesRepository,
    private val backupManager: BackupManager,
    private val exerciseSeeder: ExerciseSeeder,
    private val gesundheitsSync: GesundheitsSync,
    private val datenLoescher: AppDatenLoescher,
    private val achievementSync: AchievementSync,
    private val autoSicherung: AutoSicherung,
) : ViewModel() {

    val autoStand = autoSicherung.stand

    fun onSicherungsOrdner(ordner: Uri) = autoSicherung.waehleOrdner(ordner)

    fun onAutoSicherungAus() = autoSicherung.schalteAus()

    /** Berechtigungen, die der Dialog von Health Connect abfragt (nur Lesen). */
    val gesundheitsBerechtigungen: Set<String> get() = gesundheitsSync.quelle.benoetigteBerechtigungen

    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        combine(themePreferencesRepository.themePreference, themePreferencesRepository.aussehen, themePreferencesRepository.profilName, ::Triple),
        combine(trainingPreferencesRepository.stangenGewichtKg, trainingPreferencesRepository.standardPauseSekunden) { kg, pause -> kg to pause },
        trainingPreferencesRepository.sessionBenachrichtigungAktiv,
        message,
        combine(gesundheitsSync.aktiv, gesundheitsSync.letzterAbgleich) { aktiv, letzter -> aktiv to letzter },
    ) { (theme, aussehen, name), (stangeKg, pause), benachrichtigung, msg, health ->
        SettingsUiState(
            themePreference = theme,
            aussehen = aussehen,
            profilName = name,
            stangenGewichtKg = stangeKg,
            standardPauseSekunden = pause,
            sessionBenachrichtigungAktiv = benachrichtigung,
            gesundheitsStatus = gesundheitsSync.quelle.status(),
            healthConnectAktiv = health.first,
            letzterAbgleich = health.second,
            message = msg,
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun onThemePreferenceChange(preference: ThemePreference) {
        viewModelScope.launch { themePreferencesRepository.setThemePreference(preference) }
    }

    fun onDesignChange(design: AppDesign) {
        viewModelScope.launch { themePreferencesRepository.setDesign(design) }
    }

    fun onAkzentChange(akzent: Akzent) {
        viewModelScope.launch { themePreferencesRepository.setAkzent(akzent) }
    }

    /** Ungültige Zwischenstände beim Tippen ("", "2,") werden ignoriert statt gespeichert. */
    fun onStangenGewichtChange(eingabe: String) {
        val kg = eingabe.parseGermanDouble()?.takeIf { it > 0.0 && it <= 100.0 } ?: return
        viewModelScope.launch { trainingPreferencesRepository.setStangenGewichtKg(kg) }
    }

    fun onStandardPauseChange(sekunden: Int) {
        viewModelScope.launch { trainingPreferencesRepository.setStandardPauseSekunden(sekunden) }
    }

    fun onSessionBenachrichtigungChange(aktiv: Boolean) {
        viewModelScope.launch { trainingPreferencesRepository.setSessionBenachrichtigungAktiv(aktiv) }
    }

    /** Ergebnis des Berechtigungsdialogs: mindestens ein Recht erteilt → einschalten und gleich abgleichen. */
    fun onGesundheitsBerechtigungen(erteilt: Set<String>) {
        viewModelScope.launch {
            if (erteilt.none { it in gesundheitsBerechtigungen }) {
                gesundheitsSync.setAktiv(false)
                message.value = tr("Ohne Berechtigung liest die App nichts aus Health Connect.", "Without permission the app reads nothing from Health Connect.")
                return@launch
            }
            gesundheitsSync.setAktiv(true)
            message.value = gesundheitsSync.abgleichen().text
        }
    }

    fun onHealthConnectAusschalten() {
        viewModelScope.launch { gesundheitsSync.setAktiv(false) }
    }

    fun onHealthConnectAbgleichen() {
        viewModelScope.launch { message.value = gesundheitsSync.abgleichen().text }
    }

    fun exportData(uri: Uri) {
        viewModelScope.launch {
            runCatching { backupManager.exportTo(uri) }
                .onSuccess { message.value = tr("Daten erfolgreich exportiert", "Data exported") }
                .onFailure { message.value = tr("Export fehlgeschlagen: ${it.message}", "Export failed: ${it.message}") }
        }
    }

    fun importData(uri: Uri) {
        viewModelScope.launch {
            // Erfolge sind aus dem Verlauf ableitbar: nach dem Import fremde entfernen und fehlende nachziehen.
            runCatching { backupManager.importFrom(uri); achievementSync.gleicheAb() }
                .onSuccess { message.value = tr("Daten erfolgreich importiert", "Data imported") }
                .onFailure { message.value = tr("Import fehlgeschlagen: ${it.message}", "Import failed: ${it.message}") }
        }
    }

    fun alleDatenLoeschen() {
        viewModelScope.launch {
            runCatching { datenLoescher.alleLoeschen() }
                .onSuccess { message.value = tr("Alle Daten wurden gelöscht", "All data was deleted") }
                .onFailure { message.value = tr("Löschen fehlgeschlagen: ${it.message}", "Deleting failed: ${it.message}") }
        }
    }

    fun addDefaultExercises() {
        viewModelScope.launch {
            val added = exerciseSeeder.insertMissingDefaults()
            message.value = if (added > 0) {
                tr("$added Standard-Übungen hinzugefügt", "Standard exercises added: $added")
            } else {
                tr("Alle Standard-Übungen sind bereits vorhanden", "All standard exercises are already there")
            }
        }
    }

    fun onMessageShown() {
        message.value = null
    }
}
