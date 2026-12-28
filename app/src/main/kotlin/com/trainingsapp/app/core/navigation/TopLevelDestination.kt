package com.trainingsapp.app.core.navigation

import com.trainingsapp.app.core.common.tr
import androidx.compose.ui.graphics.vector.ImageVector
import com.trainingsapp.app.core.designsystem.icons.AppIcons

enum class TopLevelDestination(
    val route: AppRoute,
    val icon: ImageVector,
    val label: String,
) {
    DASHBOARD(AppRoute.Dashboard, AppIcons.Dashboard, tr("Start", "Home")),
    PLAENE(AppRoute.PlanList, AppIcons.Plans, tr("Pläne", "Plans")),
    FORTSCHRITT(AppRoute.Fortschritt(), AppIcons.Statistics, tr("Fortschritt", "Progress")),
    KALORIEN(AppRoute.Calories, AppIcons.Calories, tr("Kalorien", "Calories")),
}
