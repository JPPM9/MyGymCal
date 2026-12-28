package com.trainingsapp.app.ui.feature.fortschritt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.app.data.model.totalVolume
import com.trainingsapp.app.data.model.wochenserie
import com.trainingsapp.app.data.repository.AchievementRepository
import com.trainingsapp.app.data.repository.MotivationQuelle
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.achievements.AchievementChecker
import com.trainingsapp.app.domain.achievements.AchievementDefinition
import com.trainingsapp.app.domain.achievements.AchievementDefinitions
import com.trainingsapp.app.domain.achievements.ErfolgsFortschritt
import com.trainingsapp.app.domain.insights.Wochenziel
import com.trainingsapp.app.domain.motivation.Motivation
import com.trainingsapp.app.domain.records.PersonalRecordsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class ErfolgAnzeige(
    val definition: AchievementDefinition,
    val freigeschaltetAm: Instant?,
    val fortschritt: ErfolgsFortschritt,
)

@HiltViewModel
class FortschrittViewModel @Inject constructor(
    motivationQuelle: MotivationQuelle,
    achievementRepository: AchievementRepository,
    workoutSessionRepository: WorkoutSessionRepository,
    trainingPlanRepository: TrainingPlanRepository,
    userProfileRepository: UserProfileRepository,
) : ViewModel() {

    private val heute = MutableStateFlow(LocalDate.now())
    val heuteDatum: StateFlow<LocalDate> = heute.asStateFlow()

    val motivation: StateFlow<Motivation?> = motivationQuelle.motivation(heute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val erfolge: StateFlow<List<ErfolgAnzeige>> = combine(
        achievementRepository.observeUnlocked(),
        workoutSessionRepository.observeCompletedSessions(),
        workoutSessionRepository.observeAllSetsForCompletedSessions(),
        combine(trainingPlanRepository.observeActivePlans(), userProfileRepository.observeProfile()) { plaene, profil ->
            Wochenziel.aus(profil?.training, plaene)?.einheiten
        },
    ) { unlocked, sessions, sets, wochenziel ->
        val freigeschaltetAm = unlocked.associate { it.achievementId to it.freigeschaltetAm }
        val sessionTage = sessions.map { it.startZeit.atZone(ZoneId.systemDefault()).toLocalDate() }
        val laengsteSerie = wochenserie(sessionTage, wochenziel).laengste
        val uebungenMitPr = PersonalRecordsCalculator.proUebung(sets).size
        val volumen = sets.totalVolume()
        AchievementDefinitions.ALLE.map { definition ->
            ErfolgAnzeige(
                definition = definition,
                freigeschaltetAm = freigeschaltetAm[definition.id],
                fortschritt = AchievementChecker.fortschritt(
                    definition = definition,
                    abgeschlosseneTrainings = sessions.size,
                    laengsteSerieJe = laengsteSerie,
                    anzahlUebungenMitPr = uebungenMitPr,
                    gesamtvolumenKg = volumen,
                ),
            )
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun aktualisiereDatum() {
        heute.value = LocalDate.now()
    }
}
