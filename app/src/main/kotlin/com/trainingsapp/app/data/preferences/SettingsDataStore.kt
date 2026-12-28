package com.trainingsapp.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.trainingsapp.app.data.model.enumOder
import com.trainingsapp.app.domain.equipment.PlateCalculator

// Genau EINE Delegat-Instanz pro Datei: DataStore wirft zur Laufzeit, wenn zwei Instanzen
// dieselbe Datei öffnen — deshalb teilen sich alle Preference-Repositories diese hier.
internal val Context.dataStore by preferencesDataStore(name = "trainingsapp_settings")

/** Alle Schlüssel der gemeinsamen Einstellungen — eine Quelle für Repositories, Health Connect und Backups. */
internal object SettingsKeys {
    val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
    /** Nur noch lesen: Version 0.2.0 kannte nur „Glas an/aus“. */
    val GLAS_DESIGN = booleanPreferencesKey("glas_design")
    val DESIGN = stringPreferencesKey("design")
    val AKZENT = stringPreferencesKey("akzent")
    val PROFIL_NAME = stringPreferencesKey("profil_name")
    val BAR_WEIGHT = doublePreferencesKey("bar_weight_kg")
    val SESSION_NOTIFICATION = booleanPreferencesKey("session_notification_enabled")
    val PROFILE_HINT_DISMISSED = booleanPreferencesKey("training_profile_hint_dismissed")
    val CURRENT_LOCATION = longPreferencesKey("current_location_id")
    val CONFIRMED_WORKING_SETS = stringSetPreferencesKey("warmup_hint_confirmed_working_sets")
    val STANDARD_PAUSE_SEKUNDEN = intPreferencesKey("default_rest_seconds")
    // Pro Installation: die Benachrichtigungs-Frage kommt höchstens einmal, nicht bei jedem Training.
    val BENACHRICHTIGUNG_GEFRAGT = booleanPreferencesKey("notification_permission_asked")
    /** Übungsliste des laufenden Trainings: „Session-ID:Zahlen“ (siehe UebungsListe.kodieren). */
    val SESSION_UEBUNGEN = stringPreferencesKey("active_session_exercises")
    /** Laufende Pause des Trainings: „Session-ID:Ende in ms:Gesamtsekunden:Übung“. */
    val SESSION_PAUSE = stringPreferencesKey("active_session_rest")
    /** Letzte leichtere Woche: „von:bis“ in ms. */
    val LEICHTE_WOCHE = stringPreferencesKey("light_week")
    val HEALTH_CONNECT_AKTIV = booleanPreferencesKey("health_connect_aktiv")
    val HEALTH_CONNECT_LETZTER_ABGLEICH = stringPreferencesKey("health_connect_letzter_abgleich")

    /**
     * Gilt ein Pausen-Alarm noch? Nein, wenn die Pause inzwischen weg oder verschoben ist (übersprungen, Import,
     * „Alle Daten löschen“) oder die Benachrichtigung ausgeschaltet wurde.
     */
    fun alarmNochAktuell(prefs: Preferences, endeMillis: Long): Boolean =
        prefs[SESSION_NOTIFICATION] != false && prefs[SESSION_PAUSE]?.split(':', limit = 4)?.getOrNull(1) == endeMillis.toString()

    fun leseTheme(prefs: Preferences): ThemePreference =
        enumOder(prefs[THEME_PREFERENCE], ThemePreference.SYSTEM)

    fun leseAussehen(prefs: Preferences) = Aussehen(
        design = enumOder(prefs[DESIGN], if (prefs[GLAS_DESIGN] == true) AppDesign.GLAS else AppDesign.RUHIG),
        akzent = enumOder(prefs[AKZENT], Akzent.STANDARD),
    )

    fun leseStandardPause(prefs: Preferences): Int =
        (prefs[STANDARD_PAUSE_SEKUNDEN] ?: STANDARD_PAUSE_SEKUNDEN_VORGABE).coerceIn(0, 600)

    fun leseStangengewicht(prefs: Preferences): Double =
        prefs[BAR_WEIGHT] ?: PlateCalculator.STANDARD_STANGE_KG
}
