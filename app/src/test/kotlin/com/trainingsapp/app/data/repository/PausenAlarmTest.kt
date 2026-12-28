package com.trainingsapp.app.data.repository

import androidx.datastore.preferences.core.preferencesOf
import com.trainingsapp.app.data.preferences.SettingsKeys
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PausenAlarmTest {

    private val pause = SettingsKeys.SESSION_PAUSE to "7:5000:90:Rudern: eng"

    @Test
    fun `der Alarm der laufenden Pause gilt`() = assertTrue(SettingsKeys.alarmNochAktuell(preferencesOf(pause), 5000))

    @Test
    fun `ein ueberholter Alarm bleibt still`() {
        assertFalse(SettingsKeys.alarmNochAktuell(preferencesOf(), 5000))
        assertFalse(SettingsKeys.alarmNochAktuell(preferencesOf(pause), 4000))
        assertFalse(SettingsKeys.alarmNochAktuell(preferencesOf(pause, SettingsKeys.SESSION_NOTIFICATION to false), 5000))
    }
}
