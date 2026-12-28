package com.trainingsapp.app.data.model

import com.trainingsapp.app.core.common.tr

enum class TrainingsZiel(val anzeigename: String) {
    MUSKELAUFBAU(tr("Muskelaufbau", "Build muscle")),
    KRAFT(tr("Kraft", "Strength")),
    FITNESS(tr("Allgemeine Fitness", "General fitness")),
    ABNEHMEN(tr("Abnehmen", "Lose weight")),
    FUSSBALL_ATHLETIK(tr("Muskeln, Definition und Athletik", "Muscle, definition and athleticism")),
}

enum class Trainingserfahrung(val anzeigename: String, val beschreibung: String) {
    EINSTEIGER(tr("Einsteiger", "Beginner"), tr("unter 6 Monate", "under 6 months")),
    FORTGESCHRITTEN(tr("Fortgeschritten", "Intermediate"), tr("6 Monate bis 2 Jahre", "6 months to 2 years")),
    ERFAHREN(tr("Erfahren", "Experienced"), tr("über 2 Jahre", "over 2 years")),
}

enum class Ausruestung(val anzeigename: String) {
    STUDIO(tr("Fitnessstudio", "Gym")),
    HANTELN_ZUHAUSE(tr("Hanteln zuhause", "Dumbbells at home")),
    EIGENGEWICHT(tr("Nur Eigengewicht", "Body weight only")),
}

/**
 * Angaben für Planvorschläge. Alles optional, damit das Profil schrittweise ausgefüllt werden
 * kann — Vorschläge gibt es erst, wenn [istVollstaendig] ist.
 */
data class TrainingProfile(
    val ziel: TrainingsZiel? = null,
    val einheitenProWoche: Int? = null,
    val erfahrung: Trainingserfahrung? = null,
    val bevorzugteTage: Set<Weekday> = emptySet(),
    /** Tage mit Vereinstraining/Spiel — nur beim Ziel [TrainingsZiel.FUSSBALL_ATHLETIK] relevant. */
    val fussballTage: Set<Weekday> = emptySet(),
    val minutenProEinheit: Int? = null,
    val ausruestung: Ausruestung? = null,
    /** Muskelgruppen, die die Vorschläge zusätzlich betonen sollen. */
    val fokus: Set<MuscleGroup> = emptySet(),
) {
    val istVollstaendig: Boolean
        get() = ziel != null && einheitenProWoche != null && erfahrung != null &&
            minutenProEinheit != null && ausruestung != null

    val istLeer: Boolean get() = this == TrainingProfile()

    companion object {
        val EINHEITEN_OPTIONEN = 2..6
        val MINUTEN_OPTIONEN = listOf(30, 45, 60, 90)
        /** Ganzkörper ist kein sinnvoller Fokus — er ist ohnehin in jedem Plan. */
        val FOKUS_OPTIONEN = MuscleGroup.entries - MuscleGroup.GANZKOERPER
    }
}
