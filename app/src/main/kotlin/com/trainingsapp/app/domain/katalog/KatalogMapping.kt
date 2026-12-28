package com.trainingsapp.app.domain.katalog

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.data.model.MuscleGroup
import kotlinx.serialization.Serializable

/** Ein Eintrag der mitgelieferten Übungsdatenbank (englisch, nur Text). */
@Serializable
data class KatalogEintrag(
    val id: String,
    val name: String,
    val muscle: String,
    val equipment: String? = null,
    val level: String? = null,
    val instructions: List<String> = emptyList(),
)

/** Übersetzt Muskel und Gerät der Datenbank in die Begriffe der App. Reine Funktionen, ohne Android. */
object KatalogMapping {

    data class Muskel(val gruppe: MuscleGroup, val untergruppe: String?)

    data class Ausstattung(val geraet: Geraet?, val kategorie: ExerciseCategory)

    fun muskel(muscle: String): Muskel = when (muscle.lowercase()) {
        "chest" -> Muskel(MuscleGroup.BRUST, null)
        "lats" -> Muskel(MuscleGroup.RUECKEN, "Latissimus")
        "middle back" -> Muskel(MuscleGroup.RUECKEN, "Oberer Rücken")
        "lower back" -> Muskel(MuscleGroup.RUECKEN, "Unterer Rücken")
        "traps", "neck" -> Muskel(MuscleGroup.SCHULTERN, "Nacken/Trapez")
        "shoulders" -> Muskel(MuscleGroup.SCHULTERN, null)
        "quadriceps" -> Muskel(MuscleGroup.BEINE, "Quadrizeps")
        "hamstrings" -> Muskel(MuscleGroup.BEINE, "Beinbeuger")
        "glutes" -> Muskel(MuscleGroup.BEINE, "Gesäß")
        "calves" -> Muskel(MuscleGroup.BEINE, "Waden")
        "adductors" -> Muskel(MuscleGroup.BEINE, "Adduktoren")
        "abductors" -> Muskel(MuscleGroup.BEINE, "Abduktoren")
        "biceps" -> Muskel(MuscleGroup.ARME, "Bizeps")
        "triceps" -> Muskel(MuscleGroup.ARME, "Trizeps")
        "forearms" -> Muskel(MuscleGroup.ARME, "Unterarme")
        "abdominals" -> Muskel(MuscleGroup.BAUCH, null)
        else -> Muskel(MuscleGroup.GANZKOERPER, null)
    }

    /** Unbekanntes Gerät bleibt `null` — dann blendet der Ortsfilter die Übung nie aus. */
    fun ausstattung(equipment: String?): Ausstattung = when (equipment?.lowercase()) {
        "barbell", "e-z curl bar" -> Ausstattung(Geraet.LANGHANTEL, ExerciseCategory.FREIHANTEL)
        "dumbbell" -> Ausstattung(Geraet.KURZHANTEL, ExerciseCategory.FREIHANTEL)
        "kettlebells" -> Ausstattung(Geraet.KETTLEBELL, ExerciseCategory.FREIHANTEL)
        "cable" -> Ausstattung(Geraet.KABELZUG, ExerciseCategory.KABELZUG)
        "machine" -> Ausstattung(Geraet.MASCHINE, ExerciseCategory.MASCHINE)
        "bands" -> Ausstattung(Geraet.BAND, ExerciseCategory.SONSTIGES)
        "body only" -> Ausstattung(Geraet.KOERPERGEWICHT, ExerciseCategory.EIGENGEWICHT)
        "medicine ball", "exercise ball", "foam roll", "other" -> Ausstattung(Geraet.SONSTIGES, ExerciseCategory.SONSTIGES)
        else -> Ausstattung(null, ExerciseCategory.SONSTIGES)
    }

    fun stufe(level: String?): String? = when (level?.lowercase()) {
        "beginner" -> tr("Einsteiger", "Beginner")
        "intermediate" -> tr("Fortgeschritten", "Intermediate")
        "expert" -> tr("Erfahren", "Experienced")
        else -> null
    }

    /** Die Anleitung als nummerierter Text (die Datenbank liefert sie englisch). */
    fun anleitung(eintrag: KatalogEintrag): String? =
        eintrag.instructions.takeIf { it.isNotEmpty() }
            ?.mapIndexed { i, schritt -> "${i + 1}. $schritt" }
            ?.joinToString("\n")

    /** Die App-Übung zu einem Katalogeintrag; [name] ist der (meist eingedeutschte) Name des Nutzers. */
    fun zuUebung(eintrag: KatalogEintrag, name: String): Exercise {
        val muskel = muskel(eintrag.muscle)
        val ausstattung = ausstattung(eintrag.equipment)
        return Exercise(
            name = name.trim(),
            muskelgruppe = muskel.gruppe,
            untergruppe = muskel.untergruppe,
            kategorie = ausstattung.kategorie,
            geraet = ausstattung.geraet,
            anleitung = anleitung(eintrag),
            katalogId = eintrag.id,
        )
    }
}
