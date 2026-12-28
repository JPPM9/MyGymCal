package com.trainingsapp.app.core.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable data object Dashboard : AppRoute
    @Serializable data object PlanList : AppRoute
    /** [altePlaeneArchivieren]: nach dem Speichern eines neuen Plans die übrigen aktiven Pläne archivieren. */
    @Serializable data class PlanEdit(val planId: Long = 0L, val altePlaeneArchivieren: Boolean = false) : AppRoute
    @Serializable data class ExerciseEdit(val exerciseId: Long = 0L) : AppRoute
    /** [ansicht]: optionale Startansicht des Reiters („VERLAUF“, „STATISTIK“, „LIGA“); null = Standard/gemerkter Stand. */
    @Serializable data class Fortschritt(val ansicht: String? = null) : AppRoute
    @Serializable data class SessionDetail(val sessionId: Long) : AppRoute
    @Serializable data class ActiveSession(val sessionId: Long) : AppRoute
    @Serializable data object Calories : AppRoute
    @Serializable data object BodyMetricList : AppRoute
    @Serializable data class BodyMetricEdit(val entryId: Long = 0L) : AppRoute
    @Serializable data object GoalList : AppRoute
    @Serializable data class GoalEdit(val goalId: Long = 0L) : AppRoute
    @Serializable data object Settings : AppRoute
    @Serializable data object Profil : AppRoute
    @Serializable data object TrainingProfile : AppRoute
    @Serializable data object PlanSuggestions : AppRoute
    @Serializable data object Orte : AppRoute
    @Serializable data object Quellen : AppRoute
}
