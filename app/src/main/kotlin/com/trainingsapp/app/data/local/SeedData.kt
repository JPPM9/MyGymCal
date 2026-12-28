package com.trainingsapp.app.data.local

import com.trainingsapp.app.domain.equipment.GeraetAbleitung
import com.trainingsapp.app.data.local.entity.ExerciseEntity
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.MuscleGroup

/** Standard-Katalog gängiger Gym-Übungen. Wird bei leerer Übungstabelle automatisch
 * eingespielt und kann über die Einstellungen jederzeit nachgerüstet werden. */
object SeedData {
    /** Der Katalog mit abgeleitetem Gerät — siehe [GeraetAbleitung]. */
    val exercises: List<ExerciseEntity> by lazy {
        katalog.map { if (it.geraet != null) it else it.copy(geraet = GeraetAbleitung.ableiten(it.name, it.kategorie)) }
    }

    private val katalog = listOf(
        // Brust
        ExerciseEntity(name = "Bankdrücken (Langhantel)", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Bankdrücken (Kurzhantel)", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Schrägbankdrücken (Langhantel)", muskelgruppe = MuscleGroup.BRUST, untergruppe = "Obere Brust", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Schrägbankdrücken (Kurzhantel)", muskelgruppe = MuscleGroup.BRUST, untergruppe = "Obere Brust", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Negativ-Bankdrücken", muskelgruppe = MuscleGroup.BRUST, untergruppe = "Untere Brust", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Fliegende (Kurzhantel)", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Fliegende am Kabelzug", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.KABELZUG),
        ExerciseEntity(name = "Butterfly", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.MASCHINE),
        ExerciseEntity(name = "Brustpresse", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.MASCHINE),
        ExerciseEntity(name = "Liegestütze", muskelgruppe = MuscleGroup.BRUST, kategorie = ExerciseCategory.EIGENGEWICHT),
        // Eigengewichts-Grundübungen für Trainingspläne ohne Geräte (ab Etappe 5)
        ExerciseEntity(name = "Kniebeugen (Körpergewicht)", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Quadrizeps", kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Glute Bridge", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Gesäß", kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Umgekehrtes Rudern", muskelgruppe = MuscleGroup.RUECKEN, untergruppe = "Oberer Rücken", kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Pike-Liegestütze", muskelgruppe = MuscleGroup.SCHULTERN, kategorie = ExerciseCategory.EIGENGEWICHT),

        // Rücken
        ExerciseEntity(name = "Kreuzheben", muskelgruppe = MuscleGroup.RUECKEN, untergruppe = "Unterer Rücken", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Klimmzüge", muskelgruppe = MuscleGroup.RUECKEN, untergruppe = "Latissimus", kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Latzug (breiter Griff)", muskelgruppe = MuscleGroup.RUECKEN, untergruppe = "Latissimus", kategorie = ExerciseCategory.KABELZUG),
        ExerciseEntity(name = "Latzug (enger Griff)", muskelgruppe = MuscleGroup.RUECKEN, untergruppe = "Latissimus", kategorie = ExerciseCategory.KABELZUG),
        ExerciseEntity(name = "Langhantelrudern", muskelgruppe = MuscleGroup.RUECKEN, untergruppe = "Oberer Rücken", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Kurzhantelrudern (einarmig)", muskelgruppe = MuscleGroup.RUECKEN, untergruppe = "Oberer Rücken", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Rudern am Kabelzug", muskelgruppe = MuscleGroup.RUECKEN, untergruppe = "Oberer Rücken", kategorie = ExerciseCategory.KABELZUG),
        ExerciseEntity(name = "T-Bar Rudern", muskelgruppe = MuscleGroup.RUECKEN, untergruppe = "Oberer Rücken", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Rudermaschine", muskelgruppe = MuscleGroup.RUECKEN, kategorie = ExerciseCategory.MASCHINE),
        ExerciseEntity(name = "Hyperextensions", muskelgruppe = MuscleGroup.RUECKEN, untergruppe = "Unterer Rücken", kategorie = ExerciseCategory.EIGENGEWICHT),

        // Schultern
        ExerciseEntity(name = "Schulterdrücken (Langhantel)", muskelgruppe = MuscleGroup.SCHULTERN, kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Schulterdrücken (Kurzhantel)", muskelgruppe = MuscleGroup.SCHULTERN, kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Arnold Press", muskelgruppe = MuscleGroup.SCHULTERN, kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Seitheben", muskelgruppe = MuscleGroup.SCHULTERN, untergruppe = "Seitliche Schulter", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Seitheben am Kabelzug", muskelgruppe = MuscleGroup.SCHULTERN, untergruppe = "Seitliche Schulter", kategorie = ExerciseCategory.KABELZUG),
        ExerciseEntity(name = "Vorgebeugtes Seitheben", muskelgruppe = MuscleGroup.SCHULTERN, untergruppe = "Hintere Schulter", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Face Pulls", muskelgruppe = MuscleGroup.SCHULTERN, untergruppe = "Hintere Schulter", kategorie = ExerciseCategory.KABELZUG),
        ExerciseEntity(name = "Frontheben", muskelgruppe = MuscleGroup.SCHULTERN, untergruppe = "Vordere Schulter", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Shrugs", muskelgruppe = MuscleGroup.SCHULTERN, untergruppe = "Nacken/Trapez", kategorie = ExerciseCategory.FREIHANTEL),

        // Beine
        ExerciseEntity(name = "Kniebeugen (Langhantel)", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Quadrizeps", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Frontkniebeugen", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Quadrizeps", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Goblet Squat", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Quadrizeps", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Beinpresse", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Quadrizeps", kategorie = ExerciseCategory.MASCHINE),
        ExerciseEntity(name = "Ausfallschritte", muskelgruppe = MuscleGroup.BEINE, kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Bulgarian Split Squats", muskelgruppe = MuscleGroup.BEINE, kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Rumänisches Kreuzheben", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Beinbeuger", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Beinstrecker", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Quadrizeps", kategorie = ExerciseCategory.MASCHINE),
        ExerciseEntity(name = "Beinbeuger (liegend)", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Beinbeuger", kategorie = ExerciseCategory.MASCHINE),
        ExerciseEntity(name = "Hip Thrust", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Gesäß", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Wadenheben (stehend)", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Waden", kategorie = ExerciseCategory.MASCHINE),
        ExerciseEntity(name = "Wadenheben (sitzend)", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Waden", kategorie = ExerciseCategory.MASCHINE),

        // Athletik (Fußball-Plan): Sprünge und Sprints mit niedrigen Wiederholungen und vollen Pausen
        ExerciseEntity(name = "Box Jumps", muskelgruppe = MuscleGroup.BEINE, kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Sprungkniebeugen", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Quadrizeps", kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Broad Jumps", muskelgruppe = MuscleGroup.BEINE, kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Nordic Curls", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Beinbeuger", kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Kurzsprints (30 m)", muskelgruppe = MuscleGroup.GANZKOERPER, kategorie = ExerciseCategory.EIGENGEWICHT),

        // Arme
        ExerciseEntity(name = "Bizeps-Curls (Langhantel)", muskelgruppe = MuscleGroup.ARME, untergruppe = "Bizeps", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Bizeps-Curls (Kurzhantel)", muskelgruppe = MuscleGroup.ARME, untergruppe = "Bizeps", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Hammer-Curls", muskelgruppe = MuscleGroup.ARME, untergruppe = "Bizeps", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Scott-Curls", muskelgruppe = MuscleGroup.ARME, untergruppe = "Bizeps", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Bizeps-Curls am Kabelzug", muskelgruppe = MuscleGroup.ARME, untergruppe = "Bizeps", kategorie = ExerciseCategory.KABELZUG),
        ExerciseEntity(name = "Trizepsdrücken am Kabelzug", muskelgruppe = MuscleGroup.ARME, untergruppe = "Trizeps", kategorie = ExerciseCategory.KABELZUG),
        ExerciseEntity(name = "French Press", muskelgruppe = MuscleGroup.ARME, untergruppe = "Trizeps", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Enges Bankdrücken", muskelgruppe = MuscleGroup.ARME, untergruppe = "Trizeps", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Überkopf-Trizepsstrecken", muskelgruppe = MuscleGroup.ARME, untergruppe = "Trizeps", kategorie = ExerciseCategory.FREIHANTEL),
        ExerciseEntity(name = "Dips", muskelgruppe = MuscleGroup.ARME, untergruppe = "Trizeps", kategorie = ExerciseCategory.EIGENGEWICHT),

        // Bauch
        ExerciseEntity(name = "Crunches", muskelgruppe = MuscleGroup.BAUCH, kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Beinheben (hängend)", muskelgruppe = MuscleGroup.BAUCH, kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Plank", muskelgruppe = MuscleGroup.BAUCH, kategorie = ExerciseCategory.EIGENGEWICHT, istZeitbasiert = true),
        ExerciseEntity(name = "Seitstütz", muskelgruppe = MuscleGroup.BAUCH, kategorie = ExerciseCategory.EIGENGEWICHT, istZeitbasiert = true),
        ExerciseEntity(name = "Russian Twists", muskelgruppe = MuscleGroup.BAUCH, kategorie = ExerciseCategory.EIGENGEWICHT),
        ExerciseEntity(name = "Cable Crunches", muskelgruppe = MuscleGroup.BAUCH, kategorie = ExerciseCategory.KABELZUG),
        ExerciseEntity(name = "Pallof Press", muskelgruppe = MuscleGroup.BAUCH, kategorie = ExerciseCategory.KABELZUG),

        // Zeitbasiert: Halteübungen und Cardio — Sätze zählen Sekunden statt Wiederholungen
        ExerciseEntity(name = "Wandsitzen", muskelgruppe = MuscleGroup.BEINE, untergruppe = "Quadrizeps", kategorie = ExerciseCategory.EIGENGEWICHT, istZeitbasiert = true),
        ExerciseEntity(name = "Dead Hang", muskelgruppe = MuscleGroup.RUECKEN, kategorie = ExerciseCategory.EIGENGEWICHT, istZeitbasiert = true),
        ExerciseEntity(name = "Laufband", muskelgruppe = MuscleGroup.GANZKOERPER, kategorie = ExerciseCategory.MASCHINE, istZeitbasiert = true),
        ExerciseEntity(name = "Fahrradergometer", muskelgruppe = MuscleGroup.GANZKOERPER, kategorie = ExerciseCategory.MASCHINE, istZeitbasiert = true),
        ExerciseEntity(name = "Rudergerät", muskelgruppe = MuscleGroup.GANZKOERPER, kategorie = ExerciseCategory.MASCHINE, istZeitbasiert = true),
        ExerciseEntity(name = "Intervall-Läufe", muskelgruppe = MuscleGroup.GANZKOERPER, kategorie = ExerciseCategory.EIGENGEWICHT, istZeitbasiert = true),
        ExerciseEntity(name = "Seilspringen", muskelgruppe = MuscleGroup.GANZKOERPER, kategorie = ExerciseCategory.EIGENGEWICHT, istZeitbasiert = true),
    )
}
