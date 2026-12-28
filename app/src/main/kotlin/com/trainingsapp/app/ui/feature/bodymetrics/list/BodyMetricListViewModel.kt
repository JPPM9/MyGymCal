package com.trainingsapp.app.ui.feature.bodymetrics.list

import com.trainingsapp.app.core.common.tr
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.importer.renpho.RenphoImportManager
import com.trainingsapp.app.data.importer.renpho.RenphoParseResult
import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.repository.BodyMetricRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BodyMetricListViewModel @Inject constructor(
    private val bodyMetricRepository: BodyMetricRepository,
    private val renphoImportManager: RenphoImportManager,
) : ViewModel() {

    private val selectedMetric = MutableStateFlow(ChartMetric.GEWICHT)
    private val renphoParseResult = MutableStateFlow<RenphoParseResult?>(null)
    private val renphoFehler = MutableStateFlow<String?>(null)

    val uiState: StateFlow<BodyMetricListUiState> = combine(
        bodyMetricRepository.observeAll(),
        selectedMetric,
        renphoParseResult,
        renphoFehler,
    ) { entries, metric, parseResult, fehler ->
        BodyMetricListUiState.Success(
            entries = entries,
            selectedMetric = metric,
            renphoParseResult = parseResult,
            renphoFehler = fehler,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BodyMetricListUiState.Loading,
    )

    fun onMetricSelected(metric: ChartMetric) {
        selectedMetric.value = metric
    }

    fun deleteEntry(entry: BodyMetricEntry) {
        viewModelScope.launch { bodyMetricRepository.delete(entry) }
    }

    fun onRenphoFileSelected(uri: Uri) {
        viewModelScope.launch {
            runCatching { renphoImportManager.parseFile(uri) }
                .onSuccess { renphoParseResult.value = it }
                .onFailure { renphoFehler.value = tr("Datei konnte nicht gelesen werden: ${it.message}", "Could not read the file: ${it.message}") }
        }
    }

    fun confirmRenphoImport() {
        val result = renphoParseResult.value ?: return
        viewModelScope.launch {
            renphoImportManager.commit(result.eintraege)
            renphoParseResult.value = null
        }
    }

    fun dismissRenphoImport() {
        renphoParseResult.value = null
    }

    fun dismissRenphoError() {
        renphoFehler.value = null
    }
}
