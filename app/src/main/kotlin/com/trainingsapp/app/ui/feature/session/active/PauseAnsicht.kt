package com.trainingsapp.app.ui.feature.session.active

import com.trainingsapp.app.core.designsystem.component.AppSecondaryButton
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.component.AppPrimaryButton
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.Motion
import com.trainingsapp.app.core.designsystem.theme.appHintergrund
import com.trainingsapp.app.core.designsystem.theme.numberHero
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv

/** Ein Atemzug: vier Sekunden ein, vier Sekunden aus. */
private const val ATEMZUG_MS = 8_000

/** Die laufende Pause bildschirmfüllend: Ring mit Restzeit, darin ein ruhig „atmender“ Kreis. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PauseAnsicht(timer: RestTimerState, naechstes: String?, onAdjust: (Int) -> Unit, onSkip: () -> Unit, onSchliessen: () -> Unit) {
    val aktiv = rememberAnimationenAktiv()
    val farben = MaterialTheme.colorScheme
    val stand by animateFloatAsState(timer.fortschritt, Motion.spec(Motion.LANG_MS, aktiv = aktiv), label = "PauseRing")
    val min = timer.verbleibendSekunden / 60
    val sek = (timer.verbleibendSekunden % 60).toString().padStart(2, '0')
    Dialog(onDismissRequest = onSchliessen, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.fillMaxSize().appHintergrund().verticalScroll(rememberScrollState()).padding(Dimens.SpaceL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceL, Alignment.CenterVertically),
        ) {
            Text(standardText(timer.exerciseName), style = MaterialTheme.typography.titleLarge, color = farben.onSurface, textAlign = TextAlign.Center)
            // Ohne „Animationen entfernen“ atmet der Kreis, sonst steht er still.
            val phase = if (aktiv && !timer.istAbgelaufen) {
                rememberInfiniteTransition(label = "Atmen").animateFloat(0f, 2f, infiniteRepeatable(tween(ATEMZUG_MS, easing = LinearEasing)), label = "Atem")
            } else {
                null
            }
            // Höchstens 260 dp, auf schmalen Fenstern kleiner.
            Box(Modifier.widthIn(max = 260.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val dicke = 12.dp.toPx()
                    val ecke = Offset(dicke / 2, dicke / 2)
                    val mass = Size(size.width - dicke, size.height - dicke)
                    drawArc(farben.outlineVariant, 0f, 360f, false, ecke, mass, style = Stroke(dicke))
                    if (stand > 0f) drawArc(farben.primary, -90f, 360f * stand, false, ecke, mass, style = Stroke(dicke, cap = StrokeCap.Round))
                }
                Box(
                    Modifier
                        .fillMaxSize(0.8f)
                        .graphicsLayer {
                            val p = phase?.value ?: 1f
                            val groesse = 0.6f + 0.4f * (if (p < 1f) p else 2f - p)
                            scaleX = groesse
                            scaleY = groesse
                        }
                        .background(farben.primary.copy(alpha = 0.14f), CircleShape),
                )
                Text(
                    if (timer.istAbgelaufen) tr("Weiter", "Go") else "$min:$sek",
                    // In dp statt sp: die Ziffern sind schon sehr groß und müssen in den Ring passen.
                    style = MaterialTheme.typography.numberHero.copy(fontSize = with(LocalDensity.current) { 52.dp.toSp() }),
                    color = farben.onSurface,
                    maxLines = 1,
                    modifier = if (timer.istAbgelaufen) Modifier else Modifier.semantics { contentDescription = tr("$min Minuten $sek Sekunden Pause", "$min min $sek sec rest") },
                )
            }
            val einatmen by remember(phase) { derivedStateOf { (phase?.value ?: 0f) < 1f } }
            Text(
                when {
                    timer.istAbgelaufen -> tr("Pause vorbei", "Rest is over")
                    phase == null -> tr("Ruhig atmen", "Breathe calmly")
                    einatmen -> tr("Einatmen", "Breathe in")
                    else -> tr("Ausatmen", "Breathe out")
                },
                style = MaterialTheme.typography.titleMedium,
                color = farben.onSurfaceVariant,
                // TalkBack sagt nur das Pausenende an, nicht jeden Atemzug.
                modifier = if (timer.istAbgelaufen) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
            )
            naechstes?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = farben.onSurface, textAlign = TextAlign.Center) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                if (!timer.istAbgelaufen) AppSecondaryButton("−30 s", { onAdjust(-30) })
                AppSecondaryButton("+30 s", { onAdjust(30) })
                AppSecondaryButton(tr("Verkleinern", "Minimise"), onSchliessen)
            }
            AppPrimaryButton(if (timer.istAbgelaufen) tr("Schließen", "Close") else tr("Überspringen", "Skip"), onSkip)
        }
    }
}
