package com.trainingsapp.app.ui.feature.bodymetrics.list

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.importer.renpho.RenphoParseResult
import com.trainingsapp.app.data.model.BodyMetricEntry
import java.time.LocalDate

enum class ChartMetric(val anzeigename: String) {
    GEWICHT(tr("Gewicht", "Weight")),
    KOERPERFETT(tr("Körperfett", "Body fat")),
    MUSKELMASSE(tr("Muskelmasse", "Muscle mass")),
}

sealed interface BodyMetricListUiState {
    data object Loading : BodyMetricListUiState
    data class Success(
        val entries: List<BodyMetricEntry>,
        val selectedMetric: ChartMetric = ChartMetric.GEWICHT,
        val renphoParseResult: RenphoParseResult? = null,
        val renphoFehler: String? = null,
    ) : BodyMetricListUiState
}

fun List<BodyMetricEntry>.pointsFor(metric: ChartMetric): List<Pair<LocalDate, Double>> = when (metric) {
    ChartMetric.GEWICHT -> mapNotNull { entry -> entry.gewichtKg?.let { entry.datum to it } }
    ChartMetric.KOERPERFETT -> mapNotNull { entry -> entry.koerperfettProzent?.let { entry.datum to it } }
    ChartMetric.MUSKELMASSE -> mapNotNull { entry -> entry.muskelmasseKg?.let { entry.datum to it } }
}
