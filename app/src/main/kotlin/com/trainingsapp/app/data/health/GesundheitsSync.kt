package com.trainingsapp.app.data.health

import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.tr
import android.content.Context
import androidx.datastore.preferences.core.edit
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.data.preferences.SettingsKeys
import com.trainingsapp.app.data.preferences.dataStore
import com.trainingsapp.app.data.repository.BodyMetricRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.domain.health.GesundheitsAbgleich
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Ergebnis eines Abgleichs für die Anzeige in den Einstellungen. */
sealed interface AbgleichMeldung {
    val text: String

    data class Fertig(override val text: String) : AbgleichMeldung
    data class Fehler(override val text: String) : AbgleichMeldung
}

@Singleton
class GesundheitsSync @Inject constructor(
    @ApplicationContext private val context: Context,
    val quelle: GesundheitsQuelle,
    private val userProfileRepository: UserProfileRepository,
    private val bodyMetricRepository: BodyMetricRepository,
) {
    /** Hat der Nutzer die Verbindung eingeschaltet? Ohne Schalter liest die App nie etwas. */
    val aktiv: Flow<Boolean> = context.dataStore.data.map { it[SettingsKeys.HEALTH_CONNECT_AKTIV] ?: false }
    val letzterAbgleich: Flow<LocalDate?> = context.dataStore.data.map { prefs ->
        prefs[SettingsKeys.HEALTH_CONNECT_LETZTER_ABGLEICH]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }

    suspend fun setAktiv(aktiv: Boolean) {
        context.dataStore.edit { it[SettingsKeys.HEALTH_CONNECT_AKTIV] = aktiv }
    }

    /** Beim App-Start: höchstens einmal pro Tag, nur bei eingeschalteter Verbindung und erteilten Rechten. */
    suspend fun abgleichenFallsFaellig() {
        if (!aktiv.first()) return
        if (letzterAbgleich.first() == LocalDate.now()) return
        if (quelle.status() != GesundheitsStatus.BEREIT) return
        abgleichen()
    }

    suspend fun abgleichen(): AbgleichMeldung {
        if (quelle.status() != GesundheitsStatus.BEREIT) {
            return AbgleichMeldung.Fehler(tr("Health Connect ist auf diesem Gerät nicht bereit.", "Health Connect is not ready on this device."))
        }
        return try {
            val gewaehrt = quelle.gewaehrteBerechtigungen()
            if (gewaehrt.none { it in quelle.benoetigteBerechtigungen }) {
                return AbgleichMeldung.Fehler(tr("Es sind keine Berechtigungen erteilt.", "No permissions granted."))
            }
            val daten = quelle.lese()
            val profil = userProfileRepository.observeProfile().first() ?: UserProfile()
            val ergebnis = GesundheitsAbgleich.uebernehmen(profil, daten, bodyMetricRepository.observeAll().first())
            if (ergebnis.profilGeaendert) userProfileRepository.saveProfile(ergebnis.profil)
            ergebnis.neuerGewichtsEintrag?.let { bodyMetricRepository.upsert(it) }
            context.dataStore.edit { it[SettingsKeys.HEALTH_CONNECT_LETZTER_ABGLEICH] = LocalDate.now().toString() }
            AbgleichMeldung.Fertig(zusammenfassung(ergebnis.profil, ergebnis.neuerGewichtsEintrag != null))
        } catch (e: Exception) {
            // SecurityException (Recht entzogen), RemoteException (Health Connect nicht erreichbar) u. a.
            AbgleichMeldung.Fehler(tr("Abgleich fehlgeschlagen: ${e.message ?: e::class.simpleName}", "Sync failed: ${e.message ?: e::class.simpleName}"))
        }
    }

    private fun zusammenfassung(profil: UserProfile, gewichtNeu: Boolean): String {
        val teile = buildList {
            profil.schritteProTag?.let { add(tr("Ø $it Schritte/Tag", "avg $it steps/day")) }
            profil.schlafstundenProNacht?.let { add(tr("Ø ${"%.1f".format(Sprache.locale, it)} h Schlaf", "avg ${"%.1f".format(Sprache.locale, it)} h sleep")) }
            if (gewichtNeu) add(tr("neues Gewicht", "new weight"))
        }
        return if (teile.isEmpty()) tr("Keine neuen Daten gefunden.", "No new data found.") else tr("Übernommen: ${teile.joinToString(", ")}.", "Imported: ${teile.joinToString(", ")}.")
    }
}
