package com.trainingsapp.app.data.katalog

import android.content.Context
import com.trainingsapp.app.domain.nutrition.KatalogLebensmittel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Liest die mitgelieferten Lebensmitteldatenbanken — einmal, danach aus dem Speicher. Reihenfolge = Vorrang bei
 * gleichem Namen: Bundeslebensmittelschlüssel (BLS 4.0), Schweizer Nährwertdatenbank, Gerichte (aus BLS-Zutaten berechnet), Open Food Facts (Auszug). Jede Datei bleibt getrennt,
 * weil für jede Quelle eigene Lizenzbedingungen gelten.
 */
@Singleton
class LebensmittelKatalogQuelle @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cache: List<KatalogLebensmittel>? = null

    suspend fun lebensmittel(): List<KatalogLebensmittel> = cache ?: withContext(Dispatchers.IO) {
        DATEIEN.flatMap { datei ->
            context.assets.open(datei).bufferedReader().use { json.decodeFromString<List<KatalogLebensmittel>>(it.readText()) }
        }
    }.also { cache = it }

    private companion object {
        val DATEIEN = listOf("lebensmittel.json", "lebensmittel_ch.json", "lebensmittel_gerichte.json", "lebensmittel_off.json")
    }
}
