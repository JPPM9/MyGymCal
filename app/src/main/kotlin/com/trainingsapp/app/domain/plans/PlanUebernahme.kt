package com.trainingsapp.app.domain.plans

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.local.SeedData
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.mapper.asExternalModel
import com.trainingsapp.app.data.repository.ExerciseRepository
import com.trainingsapp.app.data.repository.TrainingPlanRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Legt aus einem Vorschlag normale Trainingspläne an — einen pro Trainingstag, mit den
 * Wochentagen aus dem Vorschlag. Mit `ersetzen` werden gleichnamige Pläne stattdessen
 * aktualisiert: Sie behalten ihre ID, Historie und Statistik bleiben also verknüpft. Fehlende
 * Übungen werden gezielt aus dem Standard-Katalog ergänzt (nicht der ganze Katalog).
 */
class PlanUebernahme @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val trainingPlanRepository: TrainingPlanRepository,
) {

    suspend fun uebernehmen(
        vorschlag: PlanVorschlag,
        ersetzen: Boolean = false,
        altePlaeneArchivieren: Boolean = false,
    ): List<Long> = trainingPlanRepository.inTransaktion {
        val uebungenNachName = exerciseRepository.observeAll().first()
            .associateBy { it.name.trim().lowercase() }
            .toMutableMap()
        // Alle benötigten Übungen vorab auflösen, damit bei einer fehlenden Katalog-Übung kein halber Plan entsteht.
        val aufgeloesteUebungen = vorschlag.tage.associateWith { tag ->
            tag.uebungen.map { uebungFuer(it.name, uebungenNachName) }
        }
        val bestehend = trainingPlanRepository.observeActivePlans().first()
        val vergebeneNamen = bestehend.map { it.name.trim().lowercase() }.toMutableSet()

        val neueIds = vorschlag.tage.map { tag ->
            val beschreibung = "Vorschlag: ${vorschlag.vorlage.name}"
            val vorhanden = bestehend.firstOrNull { it.name.trim().equals(tag.name.trim(), ignoreCase = true) }
            val planId = if (ersetzen && vorhanden != null) {
                trainingPlanRepository.upsertPlan(vorhanden.copy(beschreibung = beschreibung, wochentage = tag.wochentage.toSet()))
            } else {
                val planName = eindeutigerName(tag.name, vergebeneNamen)
                vergebeneNamen += planName.lowercase()
                trainingPlanRepository.upsertPlan(
                    TrainingPlan(name = planName, beschreibung = beschreibung, wochentage = tag.wochentage.toSet()),
                )
            }
            val uebungenDesTags = aufgeloesteUebungen.getValue(tag)
            val planUebungen = tag.uebungen.mapIndexed { index, uebung ->
                PlanExercise(
                    planId = planId,
                    exercise = uebungenDesTags[index],
                    reihenfolge = index,
                    zielSaetze = uebung.saetze,
                    zielWiederholungen = uebung.wiederholungen,
                    pausenSekunden = uebung.pausenSekunden,
                )
            }
            trainingPlanRepository.savePlanExercises(planId, planUebungen)
            planId
        }
        if (altePlaeneArchivieren) {
            val aktive = trainingPlanRepository.observeActivePlans().first().map { it.id }
            trainingPlanRepository.archivieren(PlanArchiv.zuArchivieren(aktive, neueIds))
        }
        neueIds
    }

    companion object {
        /** Aktive Pläne, die beim Übernehmen mit [ersetzen] aktualisiert würden. */
        fun gleichnamigePlaene(vorschlag: PlanVorschlag, bestehend: List<TrainingPlan>): List<TrainingPlan> =
            bestehend.filter { plan -> vorschlag.tage.any { it.name.trim().equals(plan.name.trim(), ignoreCase = true) } }
    }

    private suspend fun uebungFuer(name: String, vorhanden: MutableMap<String, Exercise>): Exercise {
        val schluessel = name.trim().lowercase()
        vorhanden[schluessel]?.let { return it }
        val vorlage = SeedData.exercises.firstOrNull { it.name.trim().lowercase() == schluessel }?.asExternalModel()
            ?: error(tr("Übung „$name“ fehlt im Standard-Katalog", "Exercise “$name” is missing from the standard catalogue"))
        val id = exerciseRepository.upsert(vorlage)
        return vorlage.copy(id = id).also { vorhanden[schluessel] = it }
    }

    private fun eindeutigerName(basis: String, vergeben: Set<String>): String {
        if (basis.lowercase() !in vergeben) return basis
        return (2..99).map { "$basis $it" }.first { it.lowercase() !in vergeben }
    }
}
