package com.trainingsapp.app.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

internal fun formenVon(stil: Stil) = Shapes(
    extraSmall = RoundedCornerShape(8.dp * stil.ecken),
    small = RoundedCornerShape(12.dp * stil.ecken),
    medium = RoundedCornerShape(16.dp * stil.ecken),
    large = RoundedCornerShape(20.dp * stil.ecken),
    extraLarge = RoundedCornerShape(24.dp * stil.ecken),
)

/** Knöpfe, Chips und Suchfelder: Pille oder, je nach Design, kleine Ecken. */
val pillenForm: Shape
    @Composable @ReadOnlyComposable
    get() = if (LocalStil.current.pillen) CircleShape else RoundedCornerShape(6.dp)

/** Punkte und Balken. */
val punktForm: Shape = CircleShape
