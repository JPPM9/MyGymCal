package com.trainingsapp.app.ui.feature.session.active

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.theme.Motion
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv

/** Kurze Bestätigung über dem Knopf „Satz loggen“: grüne Fläche, das Häkchen zeichnet sich. Fängt keine Tipps ab. */
@Composable
internal fun GespeichertHaken(modifier: Modifier = Modifier) {
    val ext = MaterialTheme.extendedColors
    val aktiv = rememberAnimationenAktiv()
    val anteil = remember { Animatable(0f) }
    LaunchedEffect(Unit) { anteil.animateTo(1f, Motion.spec(Motion.MITTEL_MS, aktiv = aktiv)) }
    Box(
        modifier = modifier
            .background(ext.successContainer, RoundedCornerShape(Dimens.RadiusM))
            .semantics {
                contentDescription = tr("Satz gespeichert", "Set saved")
                liveRegion = LiveRegionMode.Polite
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(28.dp)) {
            val haken = Path().apply {
                moveTo(size.width * 0.12f, size.height * 0.55f)
                lineTo(size.width * 0.40f, size.height * 0.80f)
                lineTo(size.width * 0.90f, size.height * 0.24f)
            }
            val mass = PathMeasure().apply { setPath(haken, false) }
            val gezeichnet = Path()
            mass.getSegment(0f, mass.length * anteil.value, gezeichnet, true)
            drawPath(gezeichnet, ext.success, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
