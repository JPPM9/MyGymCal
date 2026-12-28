package com.trainingsapp.app.ui.feature.session.common

import com.trainingsapp.app.core.common.tr
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.extendedColors

/**
 * Satzzeile mit Wischgesten: nach links löschen, nach rechts duplizieren. Die Geste ist eine
 * Abkürzung — Löschen und Duplizieren gibt es auch über Buttons bzw. TalkBack-Aktionen.
 * Eine Richtung ohne Aktion (null) lässt sich nicht wischen. Die Zeile muss sich auf der
 * Kartenfläche abheben, damit der farbige Hintergrund nur beim Wischen sichtbar wird.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WischbareSatzZeile(
    onLoeschen: (() -> Unit)?,
    onDuplizieren: (() -> Unit)?,
    modifier: Modifier = Modifier,
    loeschenText: String = tr("Satz löschen", "Delete set"),
    duplizierenText: String = tr("Satz duplizieren", "Duplicate set"),
    inhalt: @Composable () -> Unit,
) {
    val loeschen by rememberUpdatedState(onLoeschen)
    val duplizieren by rememberUpdatedState(onDuplizieren)
    // Die Aktion läuft in einem eigenen Effekt statt in confirmValueChange: Der Rückruf kann während
    // eines Wisch-Vorgangs mehrfach feuern (dann gäbe es mehrere Kopien), der Zustandswechsel nur einmal.
    val zustand = rememberSwipeToDismissBoxState()
    LaunchedEffect(zustand.currentValue) {
        when (zustand.currentValue) {
            SwipeToDismissBoxValue.EndToStart -> loeschen?.invoke()
            SwipeToDismissBoxValue.StartToEnd -> duplizieren?.invoke()
            SwipeToDismissBoxValue.Settled -> return@LaunchedEffect
        }
        zustand.snapTo(SwipeToDismissBoxValue.Settled)
    }
    val ext = MaterialTheme.extendedColors
    val colors = MaterialTheme.colorScheme

    SwipeToDismissBox(
        state = zustand,
        modifier = modifier.semantics {
            customActions = listOfNotNull(
                onDuplizieren?.let { aktion -> CustomAccessibilityAction(duplizierenText) { aktion(); true } },
                onLoeschen?.let { aktion -> CustomAccessibilityAction(loeschenText) { aktion(); true } },
            )
        },
        enableDismissFromStartToEnd = onDuplizieren != null,
        enableDismissFromEndToStart = onLoeschen != null,
        backgroundContent = {
            val richtung = zustand.dismissDirection
            val (flaeche, inhaltFarbe, icon, ausrichtung) = when (richtung) {
                SwipeToDismissBoxValue.EndToStart -> Quad(ext.declineContainer, ext.decline, AppIcons.Delete, Alignment.CenterEnd)
                SwipeToDismissBoxValue.StartToEnd -> Quad(colors.secondaryContainer, colors.onSecondaryContainer, AppIcons.Duplicate, Alignment.CenterStart)
                SwipeToDismissBoxValue.Settled -> return@SwipeToDismissBox
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(flaeche)
                    .padding(horizontal = Dimens.SpaceM),
                contentAlignment = ausrichtung,
            ) {
                Icon(icon, contentDescription = null, tint = inhaltFarbe)
            }
        },
    ) {
        // Nur beim Wischen deckend: in Ruhe soll die (im Glas-Design durchscheinende) Karte darunter sichtbar bleiben.
        val gewischt = zustand.dismissDirection != SwipeToDismissBoxValue.Settled
        Box(Modifier.background(if (gewischt) ext.flaecheDicht else Color.Transparent)) { inhalt() }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
