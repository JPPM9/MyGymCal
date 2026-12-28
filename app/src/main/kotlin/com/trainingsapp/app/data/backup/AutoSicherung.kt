package com.trainingsapp.app.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

data class AutoSicherungStand(val aktiv: Boolean = false, val letzte: LocalDate? = null, val fehler: String? = null)

internal const val AUTO_SICHERUNGEN_BEHALTEN = 4
// Sekundengenau: nie zweimal derselbe Name, auch wenn ein Anbieter nicht selbst umbenennt.
private val ZEITSTEMPEL = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")
internal const val AUTO_SICHERUNG_ABSTAND_MILLIS = 7 * 24 * 60 * 60 * 1000L

/** `letzte` 0 = noch nie. Liegt sie in der Zukunft, wurde die Uhr zurückgestellt: dann auch sichern. */
internal fun sicherungFaellig(letzte: Long, jetzt: Long) =
    letzte == 0L || jetzt - letzte !in 0 until AUTO_SICHERUNG_ABSTAND_MILLIS

/**
 * Schreibt immer in eine neue Datei und räumt erst nach Erfolg alte auf, damit ein Abbruch nie eine gute Sicherung
 * verdrängt. `bisher` sind nur die selbst geschriebenen Dateien, älteste zuerst; fremde fasst die App nie an.
 */
internal suspend fun sichereUndRotiere(
    bisher: List<String>,
    anlegen: () -> String,
    schreiben: suspend (String) -> Unit,
    loeschen: (String) -> Unit,
): List<String> {
    val neu = anlegen()
    try {
        schreiben(neu)
    } catch (e: Exception) {
        if (neu !in bisher) loeschen(neu)
        throw e
    }
    val alle = bisher - neu + neu
    alle.dropLast(AUTO_SICHERUNGEN_BEHALTEN).forEach(loeschen)
    return alle.takeLast(AUTO_SICHERUNGEN_BEHALTEN)
}

/** Wöchentliche Sicherung in einen Ordner, den der Nutzer einmal auswählt. */
@Singleton
class AutoSicherung @Inject constructor(
    private val backupManager: BackupManager,
    @ApplicationScope private val scope: CoroutineScope,
    @ApplicationContext private val context: Context,
) {
    // Eigene Datei, die Android weder in die Cloud noch aufs neue Handy übernimmt (res/xml): dort wäre die Ordner-Freigabe tot.
    private val prefs = context.getSharedPreferences("auto_sicherung", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private val _stand = MutableStateFlow(lese())
    val stand: StateFlow<AutoSicherungStand> = _stand

    fun beiBedarf() {
        scope.launch {
            mutex.withLock { if (sicherungFaellig(prefs.getLong(ZEIT, 0), System.currentTimeMillis())) sichere() }
        }
    }

    /** Sichert sofort, damit man gleich sieht, ob der Ordner funktioniert. */
    fun waehleOrdner(ordner: Uri) {
        scope.launch {
            mutex.withLock {
                // Ohne dauerhafte Freigabe würde jede spätere Sicherung scheitern: dann bleibt der bisherige Ordner.
                runCatching { context.contentResolver.takePersistableUriPermission(ordner, RECHTE) }.onFailure {
                    prefs.edit().putString(FEHLER, it.message ?: it.javaClass.simpleName).apply()
                    _stand.value = lese()
                    return@withLock
                }
                val gleicher = ordner.toString() == prefs.getString(ORDNER, null)
                if (!gleicher) {
                    gibOrdnerFrei()
                    prefs.edit().clear().putString(ORDNER, ordner.toString()).apply()
                }
                sichere()
            }
        }
    }

    /** Im App-Scope, damit das Verlassen der Einstellungen das Ausschalten nicht abbricht. */
    fun schalteAus() {
        scope.launch { ausschalten() }
    }

    /** Die schon geschriebenen Dateien bleiben im Ordner. */
    suspend fun ausschalten() = mutex.withLock {
        gibOrdnerFrei()
        prefs.edit().clear().apply()
        _stand.value = lese()
    }

    private suspend fun sichere() {
        val ordner = prefs.getString(ORDNER, null)?.let(Uri::parse) ?: return
        val resolver = context.contentResolver
        runCatching {
            sichereUndRotiere(
                bisher = prefs.getString(DATEIEN, "").orEmpty().lines().filter { it.isNotEmpty() },
                anlegen = {
                    val wurzel = DocumentsContract.buildDocumentUriUsingTree(ordner, DocumentsContract.getTreeDocumentId(ordner))
                    DocumentsContract.createDocument(resolver, wurzel, "application/json", "mygymcal-auto-${LocalDateTime.now().format(ZEITSTEMPEL)}.json")
                        ?.toString() ?: error(tr("Konnte keine Datei anlegen", "Could not create a file"))
                },
                schreiben = { backupManager.exportTo(Uri.parse(it)) },
                // Eine von Hand gelöschte Datei darf die Sicherung nicht scheitern lassen.
                loeschen = { runCatching { DocumentsContract.deleteDocument(resolver, Uri.parse(it)) } },
            )
        }.onSuccess { dateien ->
            prefs.edit().putString(DATEIEN, dateien.joinToString("\n")).putLong(ZEIT, System.currentTimeMillis()).remove(FEHLER).apply()
        }.onFailure {
            prefs.edit().putString(FEHLER, it.message ?: it.javaClass.simpleName).apply()
        }
        _stand.value = lese()
    }

    private fun gibOrdnerFrei() {
        val alt = prefs.getString(ORDNER, null) ?: return
        runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(alt), RECHTE) }
    }

    private fun lese() = AutoSicherungStand(
        aktiv = prefs.contains(ORDNER),
        letzte = prefs.getLong(ZEIT, 0).takeIf { it > 0 }?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() },
        fehler = prefs.getString(FEHLER, null),
    )

    private companion object {
        const val ORDNER = "ordner"
        const val ZEIT = "letzte_millis"
        const val DATEIEN = "dateien"
        const val FEHLER = "fehler"
        const val RECHTE = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}
