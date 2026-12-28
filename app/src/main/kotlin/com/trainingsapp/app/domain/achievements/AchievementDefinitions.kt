package com.trainingsapp.app.domain.achievements

import com.trainingsapp.app.core.common.tr

enum class AchievementKategorie(val anzeigename: String) {
    TRAININGS(tr("Trainings", "Workouts")),
    SERIE(tr("Serie", "Streak")),
    REKORDE(tr("Rekorde", "Records")),
    VOLUMEN(tr("Volumen", "Volume")),
}

data class AchievementDefinition(
    val id: String,
    val titel: String,
    val beschreibung: String,
    val kategorie: AchievementKategorie,
    val zielwert: Int,
)

/** Fest im Code hinterlegter Erfolgs-Katalog — keine DB-Tabelle nötig, nur der
 * Freischalt-Status pro ID wird persistiert (siehe UnlockedAchievementEntity). Neue
 * Erfolge hinzuzufügen ist dadurch nur ein neuer Listeneintrag. */
object AchievementDefinitions {
    val ALLE = listOf(
        AchievementDefinition(
            id = "erstes_training",
            titel = tr("Erster Schritt", "First step"),
            beschreibung = tr("Erstes Training abgeschlossen", "Completed your first workout"),
            kategorie = AchievementKategorie.TRAININGS,
            zielwert = 1,
        ),
        AchievementDefinition(
            id = "zehn_trainings",
            titel = tr("Dabeibleiber", "Keeping at it"),
            beschreibung = tr("10 Trainings abgeschlossen", "Completed 10 workouts"),
            kategorie = AchievementKategorie.TRAININGS,
            zielwert = 10,
        ),
        AchievementDefinition(
            id = "fuenfzig_trainings",
            titel = tr("Routinier", "Regular"),
            beschreibung = tr("50 Trainings abgeschlossen", "Completed 50 workouts"),
            kategorie = AchievementKategorie.TRAININGS,
            zielwert = 50,
        ),
        AchievementDefinition(
            id = "hundert_trainings",
            titel = tr("Hundertschaft", "The hundred"),
            beschreibung = tr("100 Trainings abgeschlossen", "Completed 100 workouts"),
            kategorie = AchievementKategorie.TRAININGS,
            zielwert = 100,
        ),
        AchievementDefinition(
            // Die IDs stammen aus der früheren Tagesserie (7 und 30 Tage) und bleiben, damit Erreichtes erhalten bleibt.
            id = "serie_7",
            titel = tr("Ein Monat dran", "One month strong"),
            beschreibung = tr("4 Wochen in Folge das Trainingsziel erreicht", "Reached the training goal 4 weeks in a row"),
            kategorie = AchievementKategorie.SERIE,
            zielwert = 4,
        ),
        AchievementDefinition(
            id = "serie_30",
            titel = tr("Ein Vierteljahr dran", "Three months strong"),
            beschreibung = tr("12 Wochen in Folge das Trainingsziel erreicht", "Reached the training goal 12 weeks in a row"),
            kategorie = AchievementKategorie.SERIE,
            zielwert = 12,
        ),
        AchievementDefinition(
            id = "erste_pr",
            titel = tr("Erster Rekord", "First record"),
            beschreibung = tr("Ersten persönlichen Rekord aufgestellt", "Set your first personal record"),
            kategorie = AchievementKategorie.REKORDE,
            zielwert = 1,
        ),
        AchievementDefinition(
            id = "zehn_prs",
            titel = tr("Rekordsammler", "Record collector"),
            beschreibung = tr("Persönliche Rekorde in 10 verschiedenen Übungen", "Personal records in 10 different exercises"),
            kategorie = AchievementKategorie.REKORDE,
            zielwert = 10,
        ),
        AchievementDefinition(
            id = "hundert_tonnen",
            titel = tr("Erste 100 Tonnen", "First 100 tonnes"),
            beschreibung = tr("100.000 kg Gesamtvolumen bewegt", "Moved 100,000 kg in total"),
            kategorie = AchievementKategorie.VOLUMEN,
            zielwert = 100_000,
        ),
        AchievementDefinition(
            id = "fuenfhundert_tonnen",
            titel = tr("Schwergewicht", "Heavyweight"),
            beschreibung = tr("500.000 kg Gesamtvolumen bewegt", "Moved 500,000 kg in total"),
            kategorie = AchievementKategorie.VOLUMEN,
            zielwert = 500_000,
        ),
    )
}
