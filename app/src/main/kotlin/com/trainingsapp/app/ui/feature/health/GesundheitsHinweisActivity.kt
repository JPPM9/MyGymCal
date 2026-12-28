package com.trainingsapp.app.ui.feature.health

import com.trainingsapp.app.core.common.tr
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.designsystem.theme.TrainingsAppTheme

/**
 * Wird von Health Connect geöffnet, wenn der Nutzer wissen will, wozu die App Zugriff verlangt
 * (Berechtigungsdialog bzw. Datenschutz-Übersicht des Systems).
 */
class GesundheitsHinweisActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TrainingsAppTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                    ) {
                        Text(tr("Wozu braucht die App Health Connect?", "Why does the app need Health Connect?"), style = MaterialTheme.typography.titleLarge)
                        Text(
                            tr("Die App liest deine Schritte, deinen Schlaf und dein Körpergewicht — und zwar nur lesend.", "The app reads your steps, sleep and body weight, and only reads them."),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                        Text(
                            tr("• Schritte und Schlaf (Durchschnitt der letzten 14 Tage) verbessern deine Kalorien- und Wasserempfehlung.\n", "• Steps and sleep (average of the last 14 days) improve your calorie and water recommendation.\n") +
                                tr("• Das neueste Gewicht erscheint in deinen Körperdaten, ohne dass du es abtippen musst.", "• Your latest weight appears in your body data without typing it in."),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        Text(
                            tr("Die Daten verlassen dein Gerät nur in deinen Sicherungen. Die App hat keinen Internetzugriff, schreibt nichts nach ", "The data only leaves your device in your backups. The app has no internet access, writes nothing to ") +
                                tr("Health Connect und gibt nichts weiter. Du kannst die Verbindung jederzeit in den Einstellungen ", "Health Connect and shares nothing. You can disconnect at any time in the settings ") +
                                tr("der App oder in Health Connect trennen.", "of the app or in Health Connect."),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }
        }
    }
}
