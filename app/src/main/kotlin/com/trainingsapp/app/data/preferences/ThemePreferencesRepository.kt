package com.trainingsapp.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

const val PROFIL_NAME_MAX = 30

enum class ThemePreference { SYSTEM, LIGHT, DARK }

interface ThemePreferencesRepository {
    val themePreference: Flow<ThemePreference>
    suspend fun setThemePreference(preference: ThemePreference)
    val aussehen: Flow<Aussehen>
    suspend fun setDesign(design: AppDesign)
    suspend fun setAkzent(akzent: Akzent)

    /** Name für Begrüßung und Profil; leer = nicht angegeben. */
    val profilName: Flow<String>
    suspend fun setProfilName(name: String)
}

class DataStoreThemePreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : ThemePreferencesRepository {

    override val themePreference: Flow<ThemePreference> = context.dataStore.data.map { prefs ->
        SettingsKeys.leseTheme(prefs)
    }

    override suspend fun setThemePreference(preference: ThemePreference) {
        context.dataStore.edit { it[SettingsKeys.THEME_PREFERENCE] = preference.name }
    }

    override val aussehen: Flow<Aussehen> = context.dataStore.data.map { SettingsKeys.leseAussehen(it) }

    override suspend fun setDesign(design: AppDesign) {
        context.dataStore.edit { it[SettingsKeys.DESIGN] = design.name }
    }

    override suspend fun setAkzent(akzent: Akzent) {
        context.dataStore.edit { it[SettingsKeys.AKZENT] = akzent.name }
    }

    override val profilName: Flow<String> = context.dataStore.data.map { it[SettingsKeys.PROFIL_NAME].orEmpty() }

    override suspend fun setProfilName(name: String) {
        context.dataStore.edit { it[SettingsKeys.PROFIL_NAME] = name.trim().take(PROFIL_NAME_MAX) }
    }
}
