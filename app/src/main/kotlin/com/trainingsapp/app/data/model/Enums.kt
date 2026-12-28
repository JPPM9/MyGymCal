package com.trainingsapp.app.data.model

import com.trainingsapp.app.core.common.tr

enum class MuscleGroup(val anzeigename: String) {
    BRUST(tr("Brust", "Chest")),
    RUECKEN(tr("Rücken", "Back")),
    BEINE(tr("Beine", "Legs")),
    SCHULTERN(tr("Schultern", "Shoulders")),
    ARME(tr("Arme", "Arms")),
    BAUCH(tr("Bauch", "Abs")),
    GANZKOERPER(tr("Ganzkörper", "Full body")),
}

enum class ExerciseCategory(val anzeigename: String) {
    FREIHANTEL(tr("Freihantel", "Free weights")),
    MASCHINE(tr("Maschine", "Machine")),
    KABELZUG(tr("Kabelzug", "Cable")),
    EIGENGEWICHT(tr("Eigengewicht", "Body weight")),
    SONSTIGES(tr("Sonstiges", "Other")),
}

/** Womit eine Übung gemacht wird bzw. was ein Ort bietet. Feiner als [ExerciseCategory]: Lang- und Kurzhantel sind getrennt. */
enum class Geraet(val anzeigename: String) {
    LANGHANTEL(tr("Langhantel", "Barbell")),
    KURZHANTEL(tr("Kurzhantel", "Dumbbell")),
    KABELZUG(tr("Kabelzug", "Cable")),
    MASCHINE(tr("Maschine", "Machine")),
    KETTLEBELL("Kettlebell"),
    BAND("Band"),
    KOERPERGEWICHT(tr("Körpergewicht", "Body weight")),
    SONSTIGES(tr("Sonstiges", "Other")),
}

enum class Weekday(val anzeigename: String, val kurzform: String) {
    MONTAG(tr("Montag", "Monday"), tr("Mo", "Mon")),
    DIENSTAG(tr("Dienstag", "Tuesday"), tr("Di", "Tue")),
    MITTWOCH(tr("Mittwoch", "Wednesday"), tr("Mi", "Wed")),
    DONNERSTAG(tr("Donnerstag", "Thursday"), tr("Do", "Thu")),
    FREITAG(tr("Freitag", "Friday"), tr("Fr", "Fri")),
    SAMSTAG(tr("Samstag", "Saturday"), tr("Sa", "Sat")),
    SONNTAG(tr("Sonntag", "Sunday"), tr("So", "Sun")),
}

enum class BodyMetricQuelle(val anzeigename: String) {
    MANUELL(tr("Manuell", "Manual")),
    RENPHO(tr("Renpho-Import", "Renpho import")),
    HEALTH_CONNECT("Health Connect"),
}

enum class GoalTyp(val anzeigename: String) {
    KOERPERGEWICHT(tr("Körpergewicht", "Body weight")),
    KOERPERFETT(tr("Körperfett", "Body fat")),
    UEBUNGS_PR(tr("Übungs-Bestleistung", "Personal best")),
    MANUELL(tr("Manuell", "Manual")),
}

enum class GoalRichtung(val anzeigename: String) {
    AUFWAERTS(tr("Steigern", "Increase")),
    ABWAERTS(tr("Reduzieren", "Reduce")),
}

/** Sicheres Lesen aus DB/Backup: unbekannte Namen (z. B. aus neuerer Version) liefern null statt Absturz. */
internal inline fun <reified E : Enum<E>> enumOderNull(wert: String?): E? =
    wert?.let { name -> enumValues<E>().firstOrNull { it.name == name } }

/** Sicheres Lesen mit Standardwert statt `valueOf`-Absturz. */
internal inline fun <reified E : Enum<E>> enumOder(wert: String?, standard: E): E =
    enumOderNull<E>(wert) ?: standard
