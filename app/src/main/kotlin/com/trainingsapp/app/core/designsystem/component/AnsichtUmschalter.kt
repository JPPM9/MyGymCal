package com.trainingsapp.app.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.Motion
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv

/**
 * ViewTabs („Tagebuch | Statistik | Rechner“, „Pläne | Übungen“, „Verlauf | Statistik | Liga“):
 * gleich breite Textreiter, 48 dp hoch, ohne Fläche. Aktiv: `primary` mit 2-dp-Unterstrich; inaktiv `onSurfaceVariant`.
 */
@Composable
fun <T> AnsichtUmschalter(
    optionen: List<T>,
    gewaehlt: T,
    beschriftung: (T) -> String,
    onWaehlen: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val aktivAnim = rememberAnimationenAktiv()
    Row(modifier = modifier.fillMaxWidth().selectableGroup()) {
        optionen.forEach { option ->
            val aktiv = option == gewaehlt
            val textFarbe by animateColorAsState(
                targetValue = if (aktiv) colors.primary else colors.onSurfaceVariant,
                animationSpec = Motion.spec(Motion.KURZ_MS, aktiv = aktivAnim),
                label = "ReiterTextFarbe",
            )
            val strichFarbe by animateColorAsState(
                targetValue = if (aktiv) colors.primary else Color.Transparent,
                animationSpec = Motion.spec(Motion.KURZ_MS, aktiv = aktivAnim),
                label = "ReiterStrichFarbe",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.TouchTarget)
                    .selectable(selected = aktiv, role = Role.Tab, onClick = { onWaehlen(option) }),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.weight(1f, fill = false).heightIn(min = 46.dp), contentAlignment = Alignment.Center) {
                    Text(
                        beschriftung(option),
                        style = MaterialTheme.typography.titleMedium,
                        color = textFarbe,
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(strichFarbe),
                )
            }
        }
    }
}

/** Kurzes Überblenden zwischen den Teilansichten eines Reiters (150 ms; ohne Bewegung bei „Animationen entfernen“). */
@Composable
fun <T> AnimierterAnsichtWechsel(
    ansicht: T,
    modifier: Modifier = Modifier,
    inhalt: @Composable (T) -> Unit,
) {
    val aktiv = rememberAnimationenAktiv()
    AnimatedContent(
        targetState = ansicht,
        modifier = modifier,
        transitionSpec = { Motion.ueberblenden(aktiv) },
        label = "AnsichtWechsel",
    ) { ziel ->
        inhalt(ziel)
    }
}
