package com.trainingsapp.app.ui

import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trainingsapp.app.core.navigation.AppRoute
import com.trainingsapp.app.core.navigation.TopLevelDestination
import com.trainingsapp.app.core.navigation.openReiter
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReiterNavigationTest {

    @Test
    fun startOeffnetNachDenEinstellungenDieStartseite() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val nav = NavHostController(instrumentation.targetContext)
            nav.navigatorProvider.addNavigator(ComposeNavigator())
            nav.graph = nav.createGraph(startDestination = AppRoute.Dashboard) {
                composable<AppRoute.Dashboard> {}
                composable<AppRoute.PlanList> {}
                composable<AppRoute.Fortschritt> {}
                composable<AppRoute.Calories> {}
                composable<AppRoute.Settings> {}
            }
            nav.navigate(AppRoute.Settings)

            for (ziel in listOf(
                TopLevelDestination.PLAENE, TopLevelDestination.KALORIEN,
                TopLevelDestination.DASHBOARD, TopLevelDestination.PLAENE, TopLevelDestination.DASHBOARD,
            )) {
                nav.openReiter(ziel)
                assertTrue("$ziel: ${nav.currentDestination?.route}", nav.currentDestination!!.hasRoute(ziel.route::class))
            }
        }
    }
}
