package com.trainingsapp.app.core.navigation

import com.trainingsapp.app.ui.feature.profile.ProfilRoute
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.trainingsapp.app.core.designsystem.theme.Motion
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.trainingsapp.app.ui.feature.bodymetrics.edit.BodyMetricEditRoute
import com.trainingsapp.app.ui.feature.bodymetrics.list.BodyMetricListRoute
import com.trainingsapp.app.ui.feature.calories.KalorienRoute
import com.trainingsapp.app.ui.feature.dashboard.DashboardRoute
import com.trainingsapp.app.ui.feature.exercises.edit.ExerciseEditRoute
import com.trainingsapp.app.ui.feature.fortschritt.FortschrittAnsicht
import com.trainingsapp.app.ui.feature.fortschritt.FortschrittRoute
import com.trainingsapp.app.ui.feature.goals.edit.GoalEditRoute
import com.trainingsapp.app.ui.feature.goals.list.GoalListRoute
import com.trainingsapp.app.ui.feature.history.detail.SessionDetailRoute
import com.trainingsapp.app.ui.feature.locations.LocationsRoute
import com.trainingsapp.app.ui.feature.plans.edit.PlanEditRoute
import com.trainingsapp.app.ui.feature.plans.list.PlaeneRoute
import com.trainingsapp.app.ui.feature.plans.suggestions.PlanSuggestionsRoute
import com.trainingsapp.app.ui.feature.profile.TrainingProfileRoute
import com.trainingsapp.app.ui.feature.quellen.QuellenScreen
import com.trainingsapp.app.ui.feature.session.active.ActiveSessionRoute
import com.trainingsapp.app.ui.feature.settings.SettingsRoute

/**
 * Navigiert nur, wenn die aktuelle Destination noch RESUMED ist — verhindert, dass ein
 * schneller Doppel-Tap (z. B. auf eine Listen-Karte) zweimal `navigate()` auslöst, bevor die
 * erste Navigation abgeschlossen ist (von Google empfohlenes Muster gegen genau solche
 * Absturz-/Doppel-Navigations-Fälle in Navigation-Compose).
 */
private fun NavController.navigateSafely(route: Any) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        navigate(route)
    }
}

private fun NavController.navigateSafely(route: Any, builder: NavOptionsBuilder.() -> Unit) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        navigate(route, builder)
    }
}

private fun NavController.openTopLevel(route: Any, restoreSavedState: Boolean = true) {
    navigateSafely(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = restoreSavedState
    }
}

/** Tipp auf einen Reiter der unteren Leiste. */
fun NavController.openReiter(ziel: TopLevelDestination) {
    // Auf einem Nebenbildschirm (Einstellungen, Quellen …) gehört kein Reiter zur Ansicht: wer einen
    // Reiter antippt, will dessen Anfang — der gespeicherte Zustand würde den Nebenbildschirm zurückholen.
    val aufReiter = TopLevelDestination.entries.any { tab ->
        currentDestination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
    }
    navigate(ziel.route) {
        popUpTo(graph.findStartDestination().id) { saveState = aufReiter }
        launchSingleTop = true
        // Start liegt immer unten im Stapel. Unter seiner Id speichert Navigation den Stand anderer Reiter,
        // Wiederherstellen würde also „Pläne“ statt der Startseite öffnen.
        restoreState = aufReiter && ziel != TopLevelDestination.DASHBOARD
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val aktiv = rememberAnimationenAktiv()
    NavHost(
        navController = navController,
        startDestination = AppRoute.Dashboard,
        modifier = modifier,
        enterTransition = {
            if (!aktiv) {
                EnterTransition.None
            } else {
                fadeIn(tween(Motion.MITTEL_MS, easing = Motion.EinblendenEasing)) +
                    slideInHorizontally(tween(Motion.MITTEL_MS, easing = Motion.StandardEasing)) { it / 16 }
            }
        },
        exitTransition = {
            if (!aktiv) ExitTransition.None else fadeOut(tween(Motion.KURZ_MS, easing = Motion.AusblendenEasing))
        },
        popEnterTransition = {
            if (!aktiv) {
                EnterTransition.None
            } else {
                fadeIn(tween(Motion.MITTEL_MS, easing = Motion.EinblendenEasing)) +
                    slideInHorizontally(tween(Motion.MITTEL_MS, easing = Motion.StandardEasing)) { -it / 16 }
            }
        },
        popExitTransition = {
            if (!aktiv) {
                ExitTransition.None
            } else {
                fadeOut(tween(Motion.KURZ_MS, easing = Motion.AusblendenEasing)) +
                    slideOutHorizontally(tween(Motion.MITTEL_MS, easing = Motion.StandardEasing)) { it / 16 }
            }
        },
    ) {
        composable<AppRoute.Dashboard> {
            DashboardRoute(
                onSessionStarted = { sessionId -> navController.navigateSafely(AppRoute.ActiveSession(sessionId)) },
                onOpenSettings = { navController.navigateSafely(AppRoute.Settings) },
                onOpenProfil = { navController.navigateSafely(AppRoute.Profil) },
                onOpenLiga = { navController.openTopLevel(AppRoute.Fortschritt(FortschrittAnsicht.LIGA.name), restoreSavedState = false) },
                onOpenWochenrueckblick = {
                    navController.openTopLevel(AppRoute.Fortschritt(FortschrittAnsicht.STATISTIK.name), restoreSavedState = false)
                },
                onOpenTrainingProfile = { navController.navigateSafely(AppRoute.TrainingProfile) },
                onOpenOrte = { navController.navigateSafely(AppRoute.Orte) },
                onOpenPlaene = { navController.openTopLevel(AppRoute.PlanList) },
            )
        }
        composable<AppRoute.Quellen> {
            QuellenScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable<AppRoute.Orte> {
            LocationsRoute(onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.PlanList> {
            // Reiter „Pläne“: Trainingspläne und Übungen hinter einem Umschalter.
            PlaeneRoute(
                onAddPlan = { archivieren -> navController.navigateSafely(AppRoute.PlanEdit(altePlaeneArchivieren = archivieren)) },
                onEditPlan = { planId -> navController.navigateSafely(AppRoute.PlanEdit(planId)) },
                onSessionStarted = { sessionId -> navController.navigateSafely(AppRoute.ActiveSession(sessionId)) },
                onOpenSuggestions = { navController.navigateSafely(AppRoute.PlanSuggestions) },
                onAddExercise = { navController.navigateSafely(AppRoute.ExerciseEdit()) },
                onEditExercise = { exerciseId -> navController.navigateSafely(AppRoute.ExerciseEdit(exerciseId)) },
            )
        }
        composable<AppRoute.PlanSuggestions> {
            PlanSuggestionsRoute(
                onNavigateBack = { navController.popBackStack() },
                onOpenProfile = { navController.navigateSafely(AppRoute.TrainingProfile) },
                onApplied = {
                    // Zurück zur Planliste, egal ob über Pläne, Einstellungen oder Dashboard gekommen.
                    navController.navigate(AppRoute.PlanList) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = false }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable<AppRoute.TrainingProfile> {
            TrainingProfileRoute(
                onNavigateBack = { navController.popBackStack() },
                onOpenSuggestions = {
                    // Kam der Nutzer von den Vorschlägen, dorthin zurück statt sie doppelt zu stapeln.
                    if (navController.previousBackStackEntry?.destination?.hasRoute(AppRoute.PlanSuggestions::class) == true) {
                        navController.popBackStack()
                    } else {
                        navController.navigateSafely(AppRoute.PlanSuggestions)
                    }
                },
            )
        }
        composable<AppRoute.PlanEdit> {
            PlanEditRoute(onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.ExerciseEdit> {
            ExerciseEditRoute(onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.Fortschritt> { backStackEntry ->
            val route = backStackEntry.toRoute<AppRoute.Fortschritt>()
            FortschrittRoute(
                startAnsichtName = route.ansicht,
                onOpenSession = { sessionId -> navController.navigateSafely(AppRoute.SessionDetail(sessionId)) },
                onStartTraining = { navController.openTopLevel(AppRoute.PlanList) },
                onOpenBodyMetrics = { navController.navigateSafely(AppRoute.BodyMetricList) },
                onOpenGoals = { navController.navigateSafely(AppRoute.GoalList) },
                onOpenUebung = { id -> navController.navigateSafely(AppRoute.ExerciseEdit(id)) },
            )
        }
        composable<AppRoute.SessionDetail> {
            SessionDetailRoute(onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.ActiveSession> {
            ActiveSessionRoute(onSessionFinished = { navController.popBackStack() })
        }

        composable<AppRoute.Calories> {
            KalorienRoute(
                onOpenBodyMetrics = { navController.navigateSafely(AppRoute.BodyMetricList) },
                onOpenGoals = { navController.navigateSafely(AppRoute.GoalList) },
            )
        }

        composable<AppRoute.BodyMetricList> {
            BodyMetricListRoute(
                onAddEntry = { navController.navigateSafely(AppRoute.BodyMetricEdit()) },
                onEditEntry = { entryId -> navController.navigateSafely(AppRoute.BodyMetricEdit(entryId)) },
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.BodyMetricEdit> {
            BodyMetricEditRoute(onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.GoalList> {
            GoalListRoute(
                onAddGoal = { navController.navigateSafely(AppRoute.GoalEdit()) },
                onEditGoal = { goalId -> navController.navigateSafely(AppRoute.GoalEdit(goalId)) },
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.GoalEdit> {
            GoalEditRoute(onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.Profil> {
            ProfilRoute(
                onNavigateBack = { navController.popBackStack() },
                onOpenLiga = { navController.openTopLevel(AppRoute.Fortschritt(FortschrittAnsicht.LIGA.name), restoreSavedState = false) },
                onOpenTrainingProfile = { navController.navigateSafely(AppRoute.TrainingProfile) },
                onOpenKoerperdaten = { navController.navigateSafely(AppRoute.BodyMetricList) },
                onOpenZiele = { navController.navigateSafely(AppRoute.GoalList) },
                onOpenKalorien = { navController.openTopLevel(AppRoute.Calories) },
                onOpenSettings = { navController.navigateSafely(AppRoute.Settings) },
            )
        }

        composable<AppRoute.Settings> {
            SettingsRoute(
                onNavigateBack = { navController.popBackStack() },
                onOpenProfil = { navController.navigateSafely(AppRoute.Profil) },
                onOpenOrte = { navController.navigateSafely(AppRoute.Orte) },
                onOpenQuellen = { navController.navigateSafely(AppRoute.Quellen) },
            )
        }
    }
}
