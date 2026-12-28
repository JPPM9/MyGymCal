package com.trainingsapp.app.ui.feature.locations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.data.model.Location
import com.trainingsapp.app.data.preferences.TrainingPreferencesRepository
import com.trainingsapp.app.data.repository.LocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LocationsUiState(
    val orte: List<Location> = emptyList(),
    val aktuellerOrtId: Long? = null,
    val isLoading: Boolean = true,
)

@HiltViewModel
class LocationsViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    private val trainingPreferencesRepository: TrainingPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<LocationsUiState> = combine(
        locationRepository.observeAll(),
        trainingPreferencesRepository.aktuellerOrtId,
    ) { orte, aktuell ->
        // Ein gelöschter Ort bleibt sonst als Auswahl in den Einstellungen stehen.
        LocationsUiState(orte, aktuell?.takeIf { id -> orte.any { it.id == id } }, isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocationsUiState())

    fun speichern(id: Long, name: String, geraete: Set<Geraet>) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val neuId = locationRepository.save(Location(id = id, name = name.trim(), geraete = geraete))
            // Der erste Ort wird gleich zum aktuellen — sonst wirkt das Anlegen ohne sichtbare Folge.
            if (id == 0L && uiState.value.orte.isEmpty()) trainingPreferencesRepository.setAktuellerOrt(neuId)
        }
    }

    fun loeschen(ort: Location) {
        viewModelScope.launch {
            locationRepository.delete(ort)
            if (uiState.value.aktuellerOrtId == ort.id) trainingPreferencesRepository.setAktuellerOrt(null)
        }
    }

    fun alsAktuellenWaehlen(id: Long?) {
        viewModelScope.launch { trainingPreferencesRepository.setAktuellerOrt(id) }
    }
}
