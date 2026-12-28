package com.trainingsapp.app.ui.feature.bodymetrics.edit

import com.trainingsapp.app.core.common.formatOrEmpty
import com.trainingsapp.app.core.common.parseGermanDouble
import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.model.BodyMetricQuelle
import java.time.LocalDate

data class BodyMetricEditForm(
    val datum: LocalDate = LocalDate.now(),
    val gewicht: String = "",
    val koerperfett: String = "",
    val muskelmasse: String = "",
    val bauchumfang: String = "",
    val brustumfang: String = "",
    val armumfang: String = "",
    val oberschenkelumfang: String = "",
    val wadenumfang: String = "",
    val hueftumfang: String = "",
    val schulterumfang: String = "",
    val notizen: String = "",
)

data class BodyMetricEditUiState(
    val id: Long? = null,
    val form: BodyMetricEditForm = BodyMetricEditForm(),
    /** Für dieses Datum existiert bereits ein anderer Eintrag als der gerade bearbeitete —
     * Formular wurde damit befüllt, Speichern aktualisiert diesen bestehenden Eintrag. */
    val hinweisVorhandenerEintrag: Boolean = false,
    val fehler: String? = null,
    val isSaved: Boolean = false,
) {
    val isNew: Boolean get() = id == null
}

fun BodyMetricEditForm.hatMindestensEinenMesswert(): Boolean = listOf(
    gewicht, koerperfett, muskelmasse, bauchumfang, brustumfang,
    armumfang, oberschenkelumfang, wadenumfang, hueftumfang, schulterumfang,
).any { it.isNotBlank() }

fun BodyMetricEditForm.toEntry(id: Long): BodyMetricEntry = BodyMetricEntry(
    id = id,
    datum = datum,
    gewichtKg = gewicht.parseGermanDouble(),
    koerperfettProzent = koerperfett.parseGermanDouble(),
    muskelmasseKg = muskelmasse.parseGermanDouble(),
    bauchumfangCm = bauchumfang.parseGermanDouble(),
    brustumfangCm = brustumfang.parseGermanDouble(),
    armumfangCm = armumfang.parseGermanDouble(),
    oberschenkelumfangCm = oberschenkelumfang.parseGermanDouble(),
    wadenumfangCm = wadenumfang.parseGermanDouble(),
    hueftumfangCm = hueftumfang.parseGermanDouble(),
    schulterumfangCm = schulterumfang.parseGermanDouble(),
    // Bearbeiten "entwertet" die Renpho-Herkunft bewusst — der Wert stimmt danach
    // nicht mehr zwangsläufig mit dem Original-Import überein.
    quelle = BodyMetricQuelle.MANUELL,
    notizen = notizen.ifBlank { null },
)

fun BodyMetricEntry.toForm(): BodyMetricEditForm = BodyMetricEditForm(
    datum = datum,
    gewicht = gewichtKg.formatOrEmpty(),
    koerperfett = koerperfettProzent.formatOrEmpty(),
    muskelmasse = muskelmasseKg.formatOrEmpty(),
    bauchumfang = bauchumfangCm.formatOrEmpty(),
    brustumfang = brustumfangCm.formatOrEmpty(),
    armumfang = armumfangCm.formatOrEmpty(),
    oberschenkelumfang = oberschenkelumfangCm.formatOrEmpty(),
    wadenumfang = wadenumfangCm.formatOrEmpty(),
    hueftumfang = hueftumfangCm.formatOrEmpty(),
    schulterumfang = schulterumfangCm.formatOrEmpty(),
    notizen = notizen.orEmpty(),
)
