package com.trainingsapp.app.ui.feature.bodymetrics.edit

import com.trainingsapp.app.core.common.tr
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.repository.BodyMetricRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class BodyMetricEditViewModel @Inject constructor(
    private val bodyMetricRepository: BodyMetricRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialEntryId: Long? = savedStateHandle.get<Long>("entryId")?.takeIf { it > 0 }
    private var currentEntryId: Long? = initialEntryId

    private val _uiState = MutableStateFlow(BodyMetricEditUiState(id = initialEntryId))
    val uiState: StateFlow<BodyMetricEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            if (initialEntryId != null) {
                bodyMetricRepository.getById(initialEntryId)?.let { entry ->
                    _uiState.update { it.copy(form = entry.toForm()) }
                }
            } else {
                loadOrKeepForDate(_uiState.value.form.datum)
            }
        }
    }

    fun onDatumChange(datum: LocalDate) {
        viewModelScope.launch { loadOrKeepForDate(datum) }
    }

    /** Der bearbeitete Eintrag wurde über sein Datum geladen, nicht vom Nutzer geöffnet. */
    private var ausDatumGeladen = false

    /** Kern der Merge-Logik: Ein Unique-Index auf `datum` + REPLACE-on-conflict würde
     * sonst bei einem zweiten Eintrag am selben Tag den ersten komplett überschreiben
     * (inkl. bereits erfasster Werte). Deshalb wird beim Datumswechsel immer zuerst
     * geprüft, ob für diesen Tag schon ein Eintrag existiert, und dieser geladen. */
    private suspend fun loadOrKeepForDate(datum: LocalDate) {
        val existing = bodyMetricRepository.getForDate(datum)
        if (existing != null && existing.id != currentEntryId) {
            currentEntryId = existing.id
            ausDatumGeladen = existing.id != initialEntryId
            _uiState.update {
                it.copy(id = existing.id, form = existing.toForm(), hinweisVorhandenerEintrag = true)
            }
        } else if (existing == null && ausDatumGeladen) {
            // Die Werte gehören zum anderen Tag: dessen Eintrag nicht verschieben, sondern neu anfangen.
            currentEntryId = null
            ausDatumGeladen = false
            _uiState.value = BodyMetricEditUiState(form = BodyMetricEditForm(datum = datum))
        } else {
            _uiState.update {
                it.copy(form = it.form.copy(datum = datum), hinweisVorhandenerEintrag = false)
            }
        }
    }

    fun updateForm(transform: (BodyMetricEditForm) -> BodyMetricEditForm) {
        _uiState.update { it.copy(form = transform(it.form), fehler = null) }
    }

    fun save() {
        val state = _uiState.value
        if (!state.form.hatMindestensEinenMesswert()) {
            _uiState.update { it.copy(fehler = tr("Mindestens ein Messwert erforderlich", "Enter at least one value")) }
            return
        }
        viewModelScope.launch {
            bodyMetricRepository.upsert(state.form.toEntry(id = currentEntryId ?: 0))
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    fun delete() {
        val id = currentEntryId ?: return
        viewModelScope.launch {
            bodyMetricRepository.getById(id)?.let { bodyMetricRepository.delete(it) }
            _uiState.update { it.copy(isSaved = true) }
        }
    }
}
