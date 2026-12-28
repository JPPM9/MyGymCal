package com.trainingsapp.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import com.trainingsapp.app.domain.progression.LeichteWoche
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

/** Pause in Sekunden für Übungen ohne eigene Pause im Plan; 0 = kein Timer. */
const val STANDARD_PAUSE_SEKUNDEN_VORGABE = 90
val STANDARD_PAUSE_OPTIONEN = listOf(0, 60, 90, 120, 180)

/** Eine laufende Pause, gespeichert, damit sie „Zurück“ und eine geschlossene App übersteht. */
data class GespeichertePause(val ende: Instant, val gesamtSekunden: Int, val uebung: String)

interface TrainingPreferencesRepository {
    val standardPauseSekunden: Flow<Int>
    suspend fun setStandardPauseSekunden(sekunden: Int)

    /** Die Frage nach der Benachrichtigungs-Berechtigung wurde schon einmal gestellt. */
    val benachrichtigungGefragt: Flow<Boolean>
    suspend fun markiereBenachrichtigungGefragt()

    val stangenGewichtKg: Flow<Double>
    val sessionBenachrichtigungAktiv: Flow<Boolean>
    suspend fun setStangenGewichtKg(kg: Double)
    suspend fun setSessionBenachrichtigungAktiv(aktiv: Boolean)

    /** Dashboard-Hinweis „Profil einrichten“ wurde weggeklickt. */
    val profilHinweisAusgeblendet: Flow<Boolean>
    suspend fun blendeProfilHinweisAus()

    /** Der Ort, an dem gerade trainiert wird (null = keiner gewählt). Ein gelöschter Ort wird beim Lesen ignoriert. */
    val aktuellerOrtId: Flow<Long?>
    suspend fun setAktuellerOrt(id: Long?)

    /** Sätze, die der Nutzer beim Aufwärm-Hinweis mit „Nein“ als Arbeitssatz bestätigt hat. */
    val bestaetigteArbeitssaetze: Flow<Set<String>>
    suspend fun bestaetigeArbeitssaetze(schluessel: Set<String>)

    /** Getauschte, entfernte, ergänzte und abgeschlossene Übungen des laufenden Trainings; null = unverändert. */
    suspend fun uebungsListe(sessionId: Long): LongArray?
    suspend fun speichereUebungsListe(sessionId: Long, liste: LongArray)

    suspend fun pause(sessionId: Long): GespeichertePause?
    /** null = keine Pause mehr. */
    suspend fun speicherePause(sessionId: Long, pause: GespeichertePause?)

    /** Die laufende oder letzte leichtere Woche. */
    val leichteWoche: Flow<LeichteWoche?>
    suspend fun speichereLeichteWoche(woche: LeichteWoche?)
}

class DataStoreTrainingPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : TrainingPreferencesRepository {

    override val stangenGewichtKg: Flow<Double> = context.dataStore.data.map { prefs ->
        SettingsKeys.leseStangengewicht(prefs)
    }

    override val sessionBenachrichtigungAktiv: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SettingsKeys.SESSION_NOTIFICATION] ?: true
    }

    override suspend fun setStangenGewichtKg(kg: Double) {
        context.dataStore.edit { it[SettingsKeys.BAR_WEIGHT] = kg }
    }

    override suspend fun setSessionBenachrichtigungAktiv(aktiv: Boolean) {
        context.dataStore.edit { it[SettingsKeys.SESSION_NOTIFICATION] = aktiv }
    }

    override val standardPauseSekunden: Flow<Int> = context.dataStore.data.map { SettingsKeys.leseStandardPause(it) }

    override suspend fun setStandardPauseSekunden(sekunden: Int) {
        context.dataStore.edit { it[SettingsKeys.STANDARD_PAUSE_SEKUNDEN] = sekunden.coerceIn(0, 600) }
    }

    override val benachrichtigungGefragt: Flow<Boolean> = context.dataStore.data.map { it[SettingsKeys.BENACHRICHTIGUNG_GEFRAGT] ?: false }

    override suspend fun markiereBenachrichtigungGefragt() {
        context.dataStore.edit { it[SettingsKeys.BENACHRICHTIGUNG_GEFRAGT] = true }
    }

    override val profilHinweisAusgeblendet: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SettingsKeys.PROFILE_HINT_DISMISSED] ?: false
    }

    override suspend fun blendeProfilHinweisAus() {
        context.dataStore.edit { it[SettingsKeys.PROFILE_HINT_DISMISSED] = true }
    }

    override val aktuellerOrtId: Flow<Long?> = context.dataStore.data.map { prefs -> prefs[SettingsKeys.CURRENT_LOCATION] }

    override suspend fun setAktuellerOrt(id: Long?) {
        context.dataStore.edit { prefs ->
            if (id == null) prefs.remove(SettingsKeys.CURRENT_LOCATION) else prefs[SettingsKeys.CURRENT_LOCATION] = id
        }
    }

    override val bestaetigteArbeitssaetze: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[SettingsKeys.CONFIRMED_WORKING_SETS].orEmpty()
    }

    override suspend fun bestaetigeArbeitssaetze(schluessel: Set<String>) {
        context.dataStore.edit {
            it[SettingsKeys.CONFIRMED_WORKING_SETS] = it[SettingsKeys.CONFIRMED_WORKING_SETS].orEmpty() + schluessel
        }
    }

    override suspend fun uebungsListe(sessionId: Long): LongArray? =
        context.dataStore.data.first()[SettingsKeys.SESSION_UEBUNGEN]
            ?.takeIf { it.startsWith("$sessionId:") }
            ?.substringAfter(':')?.split(',')?.mapNotNull { it.toLongOrNull() }?.toLongArray()

    override suspend fun speichereUebungsListe(sessionId: Long, liste: LongArray) {
        context.dataStore.edit { it[SettingsKeys.SESSION_UEBUNGEN] = "$sessionId:${liste.joinToString(",")}" }
    }

    override suspend fun pause(sessionId: Long): GespeichertePause? {
        // Der Name steht zuletzt, weil er selbst einen Doppelpunkt enthalten kann.
        val teile = context.dataStore.data.first()[SettingsKeys.SESSION_PAUSE]?.split(':', limit = 4) ?: return null
        if (teile.size != 4 || teile[0].toLongOrNull() != sessionId) return null
        val ende = teile[1].toLongOrNull() ?: return null
        val gesamt = teile[2].toIntOrNull() ?: return null
        return GespeichertePause(Instant.ofEpochMilli(ende), gesamt, teile[3])
    }

    override val leichteWoche: Flow<LeichteWoche?> = context.dataStore.data.map { prefs ->
        val teile = prefs[SettingsKeys.LEICHTE_WOCHE]?.split(':')?.mapNotNull { it.toLongOrNull() }
        teile?.takeIf { it.size >= 2 }?.map(Instant::ofEpochMilli)?.let { LeichteWoche(it[0], it[1], it.getOrNull(2)) }
    }

    override suspend fun speichereLeichteWoche(woche: LeichteWoche?) {
        context.dataStore.edit {
            if (woche == null) {
                it.remove(SettingsKeys.LEICHTE_WOCHE)
            } else {
                it[SettingsKeys.LEICHTE_WOCHE] = listOfNotNull(woche.von, woche.bis, woche.verschoben).joinToString(":") { t -> t.toEpochMilli().toString() }
            }
        }
    }

    override suspend fun speicherePause(sessionId: Long, pause: GespeichertePause?) {
        context.dataStore.edit {
            if (pause == null) {
                it.remove(SettingsKeys.SESSION_PAUSE)
            } else {
                it[SettingsKeys.SESSION_PAUSE] = "$sessionId:${pause.ende.toEpochMilli()}:${pause.gesamtSekunden}:${pause.uebung}"
            }
        }
    }
}
