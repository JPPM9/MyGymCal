package com.trainingsapp.app.data.importer.renpho

import com.trainingsapp.app.core.common.tr
import android.content.Context
import android.net.Uri
import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.repository.BodyMetricRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RenphoImportManager @Inject constructor(
    private val bodyMetricRepository: BodyMetricRepository,
    @ApplicationContext private val context: Context,
) {
    // Im Hintergrund: eine Datei aus der Cloud kann lange brauchen.
    suspend fun parseFile(uri: Uri): RenphoParseResult = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        } ?: error(tr("Konnte Datei nicht lesen", "Could not read the file"))
        RenphoCsvParser.parse(text)
    }

    suspend fun commit(eintraege: List<BodyMetricEntry>): Int = bodyMetricRepository.importBatch(eintraege)
}
