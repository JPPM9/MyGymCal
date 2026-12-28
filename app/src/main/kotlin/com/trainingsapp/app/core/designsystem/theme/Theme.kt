package com.trainingsapp.app.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.trainingsapp.app.data.preferences.Aussehen

@Composable
fun TrainingsAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    aussehen: Aussehen = Aussehen(),
    content: @Composable () -> Unit,
) {
    val (farben, erweitert) = remember(aussehen, darkTheme) { farbenVon(aussehen, darkTheme) }
    val stil = remember(aussehen.design) { stilVon(aussehen.design) }
    val typografie = remember(stil) { typografieVon(stil) }
    val formen = remember(stil) { formenVon(stil) }

    CompositionLocalProvider(LocalExtendedColors provides erweitert, LocalStil provides stil) {
        MaterialTheme(colorScheme = farben, typography = typografie, shapes = formen, content = content)
    }
}
