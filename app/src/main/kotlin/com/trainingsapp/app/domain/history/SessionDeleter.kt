package com.trainingsapp.app.domain.history

import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.achievements.AchievementSync
import javax.inject.Inject

/**
 * Löscht Trainings vollständig. Statistik, Rekorde, Ziele und Dashboard lesen live aus der DB
 * und passen sich von selbst an — nur die gespeicherten Erfolge müssen neu geprüft werden.
 */
class SessionDeleter @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val achievementSync: AchievementSync,
) {
    suspend fun loesche(sessionIds: Collection<Long>) {
        if (sessionIds.isEmpty()) return
        workoutSessionRepository.deleteSessions(sessionIds.toList())
        achievementSync.entferneNichtMehrErfuellte()
    }
}
