package com.trainingsapp.app.ui.feature.settings

import java.time.LocalDate
import com.trainingsapp.app.data.health.GesundheitsStatus
import com.trainingsapp.app.data.preferences.Aussehen
import com.trainingsapp.app.data.preferences.STANDARD_PAUSE_SEKUNDEN_VORGABE
import com.trainingsapp.app.data.preferences.ThemePreference
import com.trainingsapp.app.domain.equipment.PlateCalculator

data class SettingsUiState(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val aussehen: Aussehen = Aussehen(),
    val profilName: String = "",
    val stangenGewichtKg: Double = PlateCalculator.STANDARD_STANGE_KG,
    val standardPauseSekunden: Int = STANDARD_PAUSE_SEKUNDEN_VORGABE,
    val sessionBenachrichtigungAktiv: Boolean = true,
    /** null = Health Connect gibt es auf diesem Gerät nicht → Karte ausgeblendet. */
    val gesundheitsStatus: GesundheitsStatus = GesundheitsStatus.NICHT_VERFUEGBAR,
    val healthConnectAktiv: Boolean = false,
    val letzterAbgleich: LocalDate? = null,
    val message: String? = null,
)
