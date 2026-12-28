package com.trainingsapp.app.data.repository

import com.trainingsapp.app.data.local.dao.SetEntryDao
import com.trainingsapp.app.data.local.dao.WorkoutSessionDao
import com.trainingsapp.app.data.local.entity.WorkoutSessionEntity
import com.trainingsapp.app.data.model.OffeneSession
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.model.WorkoutSessionDetail
import com.trainingsapp.app.data.model.mapper.asEntity
import com.trainingsapp.app.data.model.mapper.asExternalModel
import com.trainingsapp.app.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

interface WorkoutSessionRepository {
    fun observeCompletedSessions(): Flow<List<WorkoutSession>>
    fun observeMostRecentCompleted(): Flow<WorkoutSession?>
    fun observeOpenSession(): Flow<OffeneSession?>
    fun observeSessionDetail(sessionId: Long): Flow<WorkoutSessionDetail?>
    fun observeAllSetsForCompletedSessions(): Flow<List<SetEntry>>
    suspend fun getSession(sessionId: Long): WorkoutSession?

    /**
     * Einmal frisch aus der DB. Für Einmal-Lesungen nicht `observe…().first()` nehmen:
     * die geteilten Flows liefern dort den letzten zwischengespeicherten Stand.
     */
    suspend fun getCompletedSessions(): List<WorkoutSession>
    suspend fun getSetsForCompletedSessions(): List<SetEntry>

    /** Sätze abgeschlossener Trainings plus die der laufenden Session — Basis der PR-Erkennung. */
    suspend fun getSetsForExerciseIncluding(exerciseId: Long, currentSessionId: Long): List<SetEntry>

    /** Letzter Arbeitssatz aus einem abgeschlossenen Training. */
    suspend fun getLastSetForExercise(exerciseId: Long): SetEntry?
    suspend fun getBestWeight(exerciseId: Long, currentSessionId: Long): Double?

    /** Sätze der Übung aus dem letzten abgeschlossenen Training vor [before] (für Trend-Pfeile). */
    suspend fun getPreviousSessionSets(exerciseId: Long, before: Instant, excludeSessionId: Long): List<SetEntry>
    suspend fun startSession(planId: Long?, planName: String?): Long
    suspend fun logSet(set: SetEntry): Long
    suspend fun updateSet(set: SetEntry)
    suspend fun deleteSet(set: SetEntry)
    suspend fun finishSession(sessionId: Long, notizen: String?, endZeit: Instant = Instant.now())

    /** Löscht die Sessions samt Sätzen. Erfolge neu prüfen: siehe SessionDeleter. */
    suspend fun deleteSessions(ids: List<Long>)
}

class OfflineWorkoutSessionRepository @Inject constructor(
    private val workoutSessionDao: WorkoutSessionDao,
    private val setEntryDao: SetEntryDao,
    @ApplicationScope applicationScope: CoroutineScope,
) : WorkoutSessionRepository {

    private val completedSessions = workoutSessionDao.observeCompleted()
        .map { entities -> entities.map { it.asExternalModel() } }
        .shareIn(applicationScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    private val allSetsForCompleted = setEntryDao.observeAllForCompletedSessions()
        .map { entities -> entities.map { it.asExternalModel() } }
        .shareIn(applicationScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    override fun observeCompletedSessions(): Flow<List<WorkoutSession>> = completedSessions

    override fun observeMostRecentCompleted(): Flow<WorkoutSession?> =
        workoutSessionDao.observeMostRecentCompleted().map { it?.asExternalModel() }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeOpenSession(): Flow<OffeneSession?> =
        workoutSessionDao.observeActiveSession().flatMapLatest { entity ->
            if (entity == null) {
                flowOf(null)
            } else {
                setEntryDao.observeForSession(entity.id).map { sets ->
                    OffeneSession(
                        session = entity.asExternalModel(),
                        anzahlSaetze = sets.size,
                        letzteAktivitaet = sets.maxOfOrNull { it.timestamp } ?: entity.startZeit,
                    )
                }
            }
        }

    override fun observeSessionDetail(sessionId: Long): Flow<WorkoutSessionDetail?> =
        combine(
            workoutSessionDao.observeById(sessionId),
            setEntryDao.observeForSession(sessionId),
        ) { sessionEntity, setEntities ->
            sessionEntity?.let {
                WorkoutSessionDetail(it.asExternalModel(), setEntities.map { set -> set.asExternalModel() })
            }
        }

    override fun observeAllSetsForCompletedSessions(): Flow<List<SetEntry>> = allSetsForCompleted

    override suspend fun getSession(sessionId: Long): WorkoutSession? = workoutSessionDao.getById(sessionId)?.asExternalModel()

    override suspend fun getCompletedSessions(): List<WorkoutSession> =
        workoutSessionDao.observeCompleted().first().map { it.asExternalModel() }

    override suspend fun getSetsForCompletedSessions(): List<SetEntry> =
        setEntryDao.observeAllForCompletedSessions().first().map { it.asExternalModel() }

    override suspend fun getSetsForExerciseIncluding(exerciseId: Long, currentSessionId: Long): List<SetEntry> =
        setEntryDao.getForExerciseInklusiveSession(exerciseId, currentSessionId).map { it.asExternalModel() }

    override suspend fun getLastSetForExercise(exerciseId: Long): SetEntry? =
        setEntryDao.getLastForExercise(exerciseId)?.asExternalModel()

    override suspend fun getBestWeight(exerciseId: Long, currentSessionId: Long): Double? =
        setEntryDao.getMaxGewicht(exerciseId, currentSessionId)

    override suspend fun getPreviousSessionSets(exerciseId: Long, before: Instant, excludeSessionId: Long): List<SetEntry> =
        setEntryDao.getPreviousSessionSets(exerciseId, before, excludeSessionId).map { it.asExternalModel() }

    override suspend fun startSession(planId: Long?, planName: String?): Long =
        workoutSessionDao.upsert(
            WorkoutSessionEntity(planId = planId, planName = planName, startZeit = Instant.now()),
        )

    override suspend fun logSet(set: SetEntry): Long = setEntryDao.upsert(set.asEntity())

    // Gleicher DAO-Aufruf wie logSet — REPLACE ersetzt bei vorhandener (nicht-0) id die
    // bestehende Zeile in-place, statt eine neue anzulegen. Eigene Methode nur für Klarheit
    // am Aufrufort (Satz bearbeiten vs. neuen Satz loggen).
    override suspend fun updateSet(set: SetEntry) {
        require(set.id != 0L) { "updateSet erwartet einen bereits existierenden Satz (id != 0)" }
        setEntryDao.upsert(set.asEntity())
    }

    override suspend fun deleteSet(set: SetEntry) = setEntryDao.delete(set.asEntity())

    override suspend fun finishSession(sessionId: Long, notizen: String?, endZeit: Instant) {
        val entity = workoutSessionDao.getById(sessionId) ?: return
        val dauer = Duration.between(entity.startZeit, endZeit).seconds.toInt().coerceAtLeast(0)
        workoutSessionDao.update(
            entity.copy(
                endZeit = endZeit,
                dauerSekunden = dauer,
                notizen = notizen,
                istAbgeschlossen = true,
            ),
        )
    }

    override suspend fun deleteSessions(ids: List<Long>) {
        if (ids.isNotEmpty()) workoutSessionDao.deleteByIds(ids)
    }
}
