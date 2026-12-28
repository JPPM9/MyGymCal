package com.trainingsapp.app.data.model

import com.trainingsapp.app.core.common.tr

enum class Geschlecht(val anzeigename: String) {
    MANN(tr("Mann", "Male")),
    FRAU(tr("Frau", "Female")),
}

enum class BerufAktivitaet(val anzeigename: String, val palFaktor: Double) {
    SITZEND(tr("Überwiegend sitzend (Büro)", "Mostly sitting (office)"), 1.25),
    STEHEND(tr("Überwiegend stehend (Verkauf, Lehre)", "Mostly standing (sales, teaching)"), 1.4),
    KOERPERLICH(tr("Körperlich aktiv (Handwerk)", "Physically active (trades)"), 1.55),
    SCHWER(tr("Schwere körperliche Arbeit (Bau)", "Heavy physical work (construction)"), 1.75),
}

enum class Sportart(val anzeigename: String, val met: Double) {
    FUSSBALL(tr("Fußball", "Football"), 8.0),
    GYM(tr("Krafttraining (Gym)", "Strength training (gym)"), 5.0),
    JOGGEN(tr("Joggen", "Running"), 9.0),
    RADFAHREN(tr("Radfahren", "Cycling"), 7.0),
    SCHWIMMEN(tr("Schwimmen", "Swimming"), 7.0),
    BASKETBALL("Basketball", 7.5),
    TENNIS("Tennis", 7.0),
    WANDERN(tr("Wandern", "Hiking"), 5.0),
    SONSTIGES(tr("Sonstiges", "Other"), 6.0),
    ;

    /** kcal je kg und Stunde zusätzlich zur Ruhe: 1 MET ist der Ruheumsatz, und der steckt schon im Alltagsumsatz. */
    fun kcalJeKgUndStunde(intensitaet: Intensitaet = Intensitaet.MODERAT): Double = met * intensitaet.faktor - 1.0
}

enum class Intensitaet(val anzeigename: String, val faktor: Double) {
    LOCKER(tr("Locker", "Easy"), 0.8),
    MODERAT(tr("Moderat", "Moderate"), 1.0),
    INTENSIV(tr("Intensiv", "Intense"), 1.25),
}

enum class Ernaehrungsziel(val anzeigename: String, val beschreibung: String) {
    ERHALT(tr("Halten", "Maintain"), tr("Gewicht und Leistung stabil halten.", "Keep weight and performance stable.")),
    LEAN_BULK("Lean Bulk", tr("Langsamer Muskelaufbau mit minimalem Fettzuwachs (+10 %).", "Slow muscle gain with minimal fat gain (+10%).")),
    CLEAN_BULK("Clean Bulk", tr("Zügiger Muskelaufbau, moderater Fettzuwachs (+15–20 %).", "Faster muscle gain, moderate fat gain (+15–20%).")),
    CUT("Cut", tr("Fettabbau bei möglichst vollem Muskelerhalt (−20–25 %).", "Fat loss while keeping as much muscle as possible (−20–25%).")),
    MINI_CUT("Mini Cut", tr("Kurzes, aggressives Defizit (−30 %), max. 4–6 Wochen.", "Short, aggressive deficit (−30%), 4–6 weeks at most.")),
    RECOMP("Recomp", tr("Gleichzeitig Fett abbauen und Muskeln aufbauen (leichtes Defizit, viel Protein).", "Lose fat and build muscle at the same time (slight deficit, high protein).")),
}
