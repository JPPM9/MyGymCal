package com.trainingsapp.app.data.preferences

import com.trainingsapp.app.core.common.tr

/** Aussehen der ganzen App: Farben, Schrift, Ecken und Flächen wechseln gemeinsam (Werte siehe theme/Designs.kt). */
enum class AppDesign(val anzeigename: String) {
    RUHIG(tr("Ruhig", "Calm")),
    GLAS(tr("Glas", "Glass")),
    SPORT("Sport"),
    NATUR(tr("Natur", "Nature")),
    NATUREFIT("NatureFit"),
    MONOFIT("MonoFit"),
}

/** Akzentfarbe über jedem Design; [STANDARD] ist die eigene Farbe des Designs. */
enum class Akzent(val anzeigename: String) {
    STANDARD("Standard"),
    ORANGE("Orange"),
    GRUEN(tr("Grün", "Green")),
    TUERKIS(tr("Türkis", "Turquoise")),
    BLAU(tr("Blau", "Blue")),
    VIOLETT(tr("Violett", "Purple")),
    PINK("Pink"),
}

data class Aussehen(val design: AppDesign = AppDesign.RUHIG, val akzent: Akzent = Akzent.STANDARD)
