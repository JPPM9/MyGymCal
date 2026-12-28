package com.trainingsapp.app.ui

import kotlinx.coroutines.launch
import com.trainingsapp.app.data.health.GesundheitsSync
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.preferences.Aussehen
import com.trainingsapp.app.data.preferences.ThemePreference
import com.trainingsapp.app.data.preferences.ThemePreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    themePreferencesRepository: ThemePreferencesRepository,
    private val gesundheitsSync: GesundheitsSync,
) : ViewModel() {

    init {
        // Höchstens einmal pro Tag und nur, wenn der Nutzer Health Connect eingeschaltet hat.
        viewModelScope.launch { runCatching { gesundheitsSync.abgleichenFallsFaellig() } }
    }

    /** null, bis der gespeicherte Wert gelesen ist; sonst blitzt beim Start kurz das andere Design auf. */
    val aussehen: StateFlow<Aussehen?> = themePreferencesRepository.aussehen
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val themePreference: StateFlow<ThemePreference> = themePreferencesRepository.themePreference
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemePreference.SYSTEM,
        )
}
