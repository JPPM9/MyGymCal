package com.trainingsapp.app.core.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Grund der ganzen App, einmal an der Wurzel gezeichnet; die Screens darüber sind durchsichtig. */
@Composable
fun Modifier.appHintergrund(): Modifier {
    val lichter = MaterialTheme.extendedColors.lichter
    // Weicher Übergang beim Wechsel von Design oder Hell/Dunkel.
    val farbe by animateColorAsState(
        MaterialTheme.colorScheme.background, Motion.spec(Motion.LANG_MS, aktiv = rememberAnimationenAktiv()), label = "Hintergrund",
    )
    val grund = background(farbe)
    if (lichter.isEmpty()) return grund
    return grund.drawWithCache {
        val radius = (size.width * 0.85f).coerceAtLeast(1f)
        val mitten = listOf(Offset(size.width * 0.9f, size.height * 0.04f), Offset(0f, size.height * 0.52f), Offset(size.width, size.height * 0.92f))
        val verlaeufe = lichter.zip(mitten) { farbe, mitte ->
            Brush.radialGradient(listOf(farbe, farbe.copy(alpha = 0f)), center = mitte, radius = radius)
        }
        onDrawBehind { verlaeufe.forEach { drawRect(it) } }
    }
}

/** Karten-, Hero- oder Leistenfläche: zugeschnitten, gefüllt und je nach Design mit feinem Rand. */
@Composable
fun Modifier.appFlaeche(form: Shape, fuellung: Brush = MaterialTheme.extendedColors.flaecheBrush): Modifier {
    val ext = MaterialTheme.extendedColors
    return clip(form).background(fuellung).then(if (ext.rand != Color.Transparent) Modifier.border(1.dp, ext.rand, form) else Modifier)
}
