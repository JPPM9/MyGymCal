package com.trainingsapp.app.ui.feature.session.common

import com.trainingsapp.app.core.common.planText
import com.trainingsapp.app.core.common.tr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.trainingsapp.app.core.common.saetzeText
import com.trainingsapp.app.core.common.toGermanDateTime
import com.trainingsapp.app.domain.session.OpenSessionManager
import com.trainingsapp.app.domain.session.StartErgebnis

/**
 * Rückfrage, wenn beim Start eines Trainings noch ein anderes offen ist. Ein vor Stunden
 * liegen gelassenes Training wird zum Speichern statt zum Fortsetzen angeboten.
 */
@Composable
fun OpenSessionConflictDialog(
    konflikt: StartErgebnis.OffeneSessionVorhanden,
    onFortsetzen: () -> Unit,
    onSpeichernUndNeuStarten: () -> Unit,
    onVerwerfenUndNeuStarten: () -> Unit,
    onAbbrechen: () -> Unit,
) {
    val offen = konflikt.offen
    val name = offen.session.planName?.let(::planText) ?: tr("Freies Training", "Quick workout")
    val vergessen = OpenSessionManager.istVergessen(offen)
    val hatSaetze = offen.anzahlSaetze > 0
    AlertDialog(
        onDismissRequest = onAbbrechen,
        title = { Text(tr("Es ist noch ein Training offen", "Another workout is still open")) },
        text = {
            Text(
                tr("„$name“ vom ${offen.session.startZeit.toGermanDateTime()} (${offen.anzahlSaetze.saetzeText()}) ", "“$name” from ${offen.session.startZeit.toGermanDateTime()} (${offen.anzahlSaetze.saetzeText()}) ") +
                    tr("wurde nicht beendet. ", "was not finished. ") +
                    when {
                        !hatSaetze -> tr("Es enthält noch keine Sätze", "It has no sets yet")
                        vergessen -> tr("Speichern übernimmt es mit dem letzten Satz als Ende in die Historie.", "Saving adds it to the history with the last set as its end.")
                        else -> tr("Beim Verwerfen gehen seine Sätze verloren", "Discarding loses its sets")
                    },
            )
        },
        confirmButton = {
            when {
                !vergessen -> TextButton(onClick = onFortsetzen) { Text(tr("Fortsetzen", "Resume")) }
                hatSaetze -> TextButton(onClick = onSpeichernUndNeuStarten) { Text(tr("Speichern & „${planText(konflikt.plan.name)}“ starten", "Save & start “${planText(konflikt.plan.name)}”")) }
                else -> TextButton(onClick = onVerwerfenUndNeuStarten) { Text(tr("„${planText(konflikt.plan.name)}“ starten", "Start “${planText(konflikt.plan.name)}”")) }
            }
        },
        dismissButton = {
            if (hatSaetze || !vergessen) {
                TextButton(onClick = onVerwerfenUndNeuStarten) { Text(tr("Verwerfen & neu starten", "Discard & start new")) }
            }
            TextButton(onClick = onAbbrechen) { Text(tr("Abbrechen", "Cancel")) }
        },
    )
}
