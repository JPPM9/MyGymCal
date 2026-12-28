package com.trainingsapp.app.domain.achievements

import com.trainingsapp.app.data.model.totalVolume
import com.trainingsapp.app.data.model.wochenserie
import com.trainingsapp.app.data.repository.AchievementRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.data.repository.WorkoutSessionRepository
import com.trainingsapp.app.domain.insights.Wochenziel
import com.trainingsapp.app.domain.records.PersonalRecordsCalculator
import kotlinx.coroutines.flow.first
import java.time.ZoneId
import javax.inject.Inject

/**
 * Hält die freigeschalteten Erfolge mit den abgeschlossenen Trainings in Einklang:
 * nach dem Beenden kommen neue hinzu, nach dem Löschen fallen nicht mehr erfüllte weg.
 */
class AchievementSync @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val achievementRepository: AchievementRepository,
    private val trainingPlanRepository: TrainingPlanRepository,
    private val userProfileRepository: UserProfileRepository,
) {

    /** Schaltet neu erfüllte Erfolge frei und liefert sie für die Anzeige zurück. */
    suspend fun schalteNeueFrei(): List<AchievementDefinition> {
        val neue = erfuellteErfolge().filter { it.id !in achievementRepository.getUnlockedIds() }
        if (neue.isNotEmpty()) achievementRepository.unlockAll(neue.map { it.id })
        return neue
    }

    /**
     * Entfernt freigeschaltete Erfolge, deren Bedingung nach dem Löschen nicht mehr erfüllt ist. Serien-Erfolge bleiben,
     * solange es Trainings gibt: Sie hängen am heutigen Wochenziel, und ein höheres Ziel soll nichts Erreichtes nehmen.
     */
    suspend fun entferneNichtMehrErfuellte() {
        val erfuellt = erfuellteErfolge().map { it.id }.toSet()
        val behalten = if (workoutSessionRepository.getCompletedSessions().isEmpty()) emptySet() else SERIEN_IDS
        val verloren = achievementRepository.getUnlockedIds() - erfuellt - behalten
        achievementRepository.lockAll(verloren.toList())
    }

    /** Nach einem Import: Erfolge auf den neuen Verlauf setzen (Sicherungen bis Format 3 bringen keine mit). */
    suspend fun gleicheAb() {
        entferneNichtMehrErfuellte()
        schalteNeueFrei()
    }

    private suspend fun erfuellteErfolge(): List<AchievementDefinition> {
        val sessions = workoutSessionRepository.getCompletedSessions()
        val sets = workoutSessionRepository.getSetsForCompletedSessions()
        val sessionTage = sessions.map { it.startZeit.atZone(ZoneId.systemDefault()).toLocalDate() }
        val wochenziel = Wochenziel.aus(
            userProfileRepository.observeProfile().first()?.training,
            trainingPlanRepository.observeActivePlans().first(),
        )?.einheiten
        return AchievementChecker.checkNewUnlocks(
            abgeschlosseneTrainings = sessions.size,
            laengsteSerieJe = wochenserie(sessionTage, wochenziel).laengste,
            anzahlUebungenMitPr = PersonalRecordsCalculator.proUebung(sets).size,
            gesamtvolumenKg = sets.totalVolume(),
            bereitsFreigeschaltet = emptySet(),
        )
    }

    private companion object {
        val SERIEN_IDS = AchievementDefinitions.ALLE.filter { it.kategorie == AchievementKategorie.SERIE }.map { it.id }.toSet()
    }
}
