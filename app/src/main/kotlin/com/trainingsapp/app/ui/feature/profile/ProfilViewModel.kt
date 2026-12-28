package com.trainingsapp.app.ui.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.data.preferences.ThemePreferencesRepository
import com.trainingsapp.app.data.repository.BodyMetricRepository
import com.trainingsapp.app.data.repository.MotivationQuelle
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.motivation.Motivation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class ProfilUiState(
    val name: String = "",
    val motivation: Motivation? = null,
    val anzahlTrainings: Int = 0,
    val dabeiSeit: LocalDate? = null,
    val koerper: UserProfile? = null,
    /** Neuester Eintrag der Körperdaten, sonst das Gewicht aus dem Rechner. */
    val gewichtKg: Double? = null,
)

@HiltViewModel
class ProfilViewModel @Inject constructor(
    private val themePreferencesRepository: ThemePreferencesRepository,
    motivationQuelle: MotivationQuelle,
    workoutSessionRepository: WorkoutSessionRepository,
    userProfileRepository: UserProfileRepository,
    bodyMetricRepository: BodyMetricRepository,
) : ViewModel() {

    private val heute = MutableStateFlow(LocalDate.now())

    fun aktualisiereDatum() {
        heute.value = LocalDate.now()
    }

    val uiState: StateFlow<ProfilUiState> = combine(
        themePreferencesRepository.profilName,
        motivationQuelle.motivation(heute),
        workoutSessionRepository.observeCompletedSessions(),
        userProfileRepository.observeProfile(),
        bodyMetricRepository.observeLatest(),
    ) { name, motivation, sessions, koerper, messung ->
        ProfilUiState(
            name = name,
            motivation = motivation,
            anzahlTrainings = sessions.size,
            dabeiSeit = sessions.minOfOrNull { it.startZeit }?.atZone(ZoneId.systemDefault())?.toLocalDate(),
            koerper = koerper,
            gewichtKg = messung?.gewichtKg ?: koerper?.gewichtKg,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfilUiState())

    fun speichereName(name: String) {
        viewModelScope.launch { themePreferencesRepository.setProfilName(name) }
    }
}
