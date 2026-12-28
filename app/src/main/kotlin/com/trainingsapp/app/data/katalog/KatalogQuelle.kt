package com.trainingsapp.app.data.katalog

import android.content.Context
import com.trainingsapp.app.domain.katalog.KatalogEintrag
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** Liest die mitgelieferte Übungsdatenbank (assets/katalog.json) — einmal, danach aus dem Speicher. */
@Singleton
class KatalogQuelle @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cache: List<KatalogEintrag>? = null

    suspend fun eintraege(): List<KatalogEintrag> = cache ?: withContext(Dispatchers.IO) {
        context.assets.open(DATEI).bufferedReader().use { json.decodeFromString<List<KatalogEintrag>>(it.readText()) }
    }.also { cache = it }

    private companion object {
        const val DATEI = "katalog.json"
    }
}
