package com.trainingsapp.app.data.katalog

import com.trainingsapp.app.domain.nutrition.KatalogLebensmittel
import com.trainingsapp.app.domain.nutrition.SuchIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hält den Suchindex über alle mitgelieferten Lebensmittel (rund 18.000) einmal im Speicher. Das Lesen der Dateien und
 * der Aufbau kosten einige hundert Millisekunden — deshalb stößt das Tagebuch sie schon beim Öffnen an, damit das
 * Auswahlfenster später sofort bereit ist. Mehrfaches Anfordern baut den Index nur einmal.
 */
@Singleton
class LebensmittelSuchdienst @Inject constructor(
    private val katalogQuelle: LebensmittelKatalogQuelle,
) {
    private val sperre = Mutex()

    @Volatile
    private var index: SuchIndex<KatalogLebensmittel>? = null

    /** Der fertige Index, falls er schon existiert — ohne zu warten. */
    val bereit: SuchIndex<KatalogLebensmittel>? get() = index

    suspend fun index(): SuchIndex<KatalogLebensmittel> {
        index?.let { return it }
        return sperre.withLock {
            index ?: withContext(Dispatchers.Default) {
                val katalog = katalogQuelle.lebensmittel()
                SuchIndex(katalog, rang = { it.quelle.suchRang }) { it.name }
            }.also { index = it }
        }
    }
}
