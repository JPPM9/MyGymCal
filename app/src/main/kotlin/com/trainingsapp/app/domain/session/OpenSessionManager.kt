package com.trainingsapp.app.domain.session

import com.trainingsapp.app.core.notification.PausenAlarmPlaner
import com.trainingsapp.app.data.model.OffeneSession
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.achievements.AchievementSync
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

sealed interface StartErgebnis {
    data class Gestartet(val sessionId: Long) : StartErgebnis

    /** Es gibt noch ein nie beendetes Training — der Nutzer entscheidet, was damit passiert. */
    data class OffeneSessionVorhanden(val offen: OffeneSession, val plan: TrainingPlan) : StartErgebnis
}

/**
 * Regeln rund um begonnene, nie beendete Trainings: Start nur ohne offene Session,
 * offene Session verwerfen oder nachträglich speichern. Gemeinsam genutzt von Dashboard und Planliste.
 */
class OpenSessionManager @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val achievementSync: AchievementSync,
    private val pausenAlarmPlaner: PausenAlarmPlaner,
) {

    suspend fun starte(plan: TrainingPlan): StartErgebnis {
        val offen = workoutSessionRepository.observeOpenSession().first()
        return if (offen != null) {
            StartErgebnis.OffeneSessionVorhanden(offen, plan)
        } else {
            StartErgebnis.Gestartet(workoutSessionRepository.startSession(plan.id, plan.name))
        }
    }

    suspend fun neuStarten(plan: TrainingPlan): Long = workoutSessionRepository.startSession(plan.id, plan.name)

    /** Offene Sessions zählen in keiner Auswertung — Erfolge müssen daher nicht neu geprüft werden. */
    suspend fun verwerfen(sessionId: Long) {
        pausenAlarmPlaner.abbrechen() // eine noch laufende Pause soll nicht mehr klingeln
        workoutSessionRepository.deleteSessions(listOf(sessionId))
    }

    /**
     * Beendet eine liegen gebliebene Session mit dem Zeitpunkt des letzten Satzes als Ende —
     * sonst würde die Dauer bis "jetzt" gerechnet (z. B. 26 Stunden) und Statistiken verfälschen.
     */
    suspend fun speichern(offen: OffeneSession) {
        pausenAlarmPlaner.abbrechen()
        workoutSessionRepository.finishSession(offen.session.id, notizen = null, endZeit = offen.letzteAktivitaet)
        achievementSync.schalteNeueFrei()
    }

    companion object {
        /** Ab dieser Pause seit dem letzten Satz gilt ein Training als vergessen statt unterbrochen. */
        val VERGESSEN_NACH: Duration = Duration.ofHours(4)

        fun istVergessen(offen: OffeneSession, jetzt: Instant = Instant.now()): Boolean =
            Duration.between(offen.letzteAktivitaet, jetzt) > VERGESSEN_NACH
    }
}
