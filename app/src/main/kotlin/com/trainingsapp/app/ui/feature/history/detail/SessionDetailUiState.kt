package com.trainingsapp.app.ui.feature.history.detail

import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.WorkoutSessionDetail
import com.trainingsapp.app.domain.history.SatzTrend
import com.trainingsapp.app.domain.records.SessionRekord

sealed interface SessionDetailUiState {
    data object Loading : SessionDetailUiState
    data object NotFound : SessionDetailUiState
    data class Success(
        val detail: WorkoutSessionDetail,
        /** Trend je Satz-ID gegenüber demselben Satz im vorherigen Training der Übung. */
        val trends: Map<Long, SatzTrend> = emptyMap(),
        /** In dieser Einheit aufgestellte Rekorde. */
        val rekorde: List<SessionRekord> = emptyList(),
        /** Vermutlich nicht markierte Aufwärmsätze je Übungs-ID. */
        val aufwaermVerdacht: Map<Long, List<SetEntry>> = emptyMap(),
    ) : SessionDetailUiState
}
