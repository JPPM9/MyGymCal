package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.local.dao.WochenregelDao
import com.trainingsapp.app.data.local.entity.WochenregelEntity
import com.trainingsapp.app.di.ApplicationScope
import com.trainingsapp.app.domain.motivation.Wochenregel
import com.trainingsapp.app.domain.motivation.gueltigIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hält die Regeln der laufenden Woche fest, solange die App läuft: bei jeder Änderung an Plänen oder Profil und bei
 * jedem neuen Training oder jeder Aktivität. Der letzte Stand der Woche zählt; vergangene Wochen werden nie angefasst.
 */
@Singleton
class WochenregelMerker @Inject constructor(
    private val dao: WochenregelDao,
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val activityLogRepository: ActivityLogRepository,
    private val userProfileRepository: UserProfileRepository,
    private val trainingPlanRepository: TrainingPlanRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    fun starte() {
        scope.launch {
            combine(
                trainingPlanRepository.observeActivePlans(),
                userProfileRepository.observeProfile(),
                // Nur als Anstoß: so bekommt auch eine neue Woche ohne Planänderung ihren Stand.
                workoutSessionRepository.observeCompletedSessions(),
                activityLogRepository.observeAll(),
                dao.observeAll(),
            ) { plaene, profil, _, _, gespeichert ->
                val montag = LocalDate.now().with(DayOfWeek.MONDAY)
                val regel = Wochenregel.aus(plaene, profil?.training)
                val bisher = gespeichert.associate { it.wochenStart to it.asModel() }.gueltigIn(montag)
                WochenregelEntity.aus(montag, regel).takeIf { regel != bisher }
            }.collect { neu -> neu?.let { dao.upsert(it) } }
        }
    }
}
