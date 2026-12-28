package com.trainingsapp.app.ui.feature.session.active

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.data.model.Location
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.domain.session.SatzAktion
import com.trainingsapp.app.domain.session.Supersatz
import com.trainingsapp.app.domain.session.SupersatzSchritt
import com.trainingsapp.app.domain.session.SupersatzUebung
import com.trainingsapp.app.domain.session.UebungsListe
import com.trainingsapp.app.domain.session.UebungsStatus
import com.trainingsapp.app.domain.session.AufwaermErkennung
import com.trainingsapp.app.domain.progression.NextStepAdvisor
import com.trainingsapp.app.domain.progression.NaechsterSchritt
import com.trainingsapp.app.domain.history.SatzTrendRechner
import com.trainingsapp.app.domain.history.SatzTrend
import com.trainingsapp.app.domain.history.TrendRichtung
import com.trainingsapp.app.data.model.PlanExercise
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.domain.achievements.AchievementDefinition
import com.trainingsapp.app.domain.motivation.AbschlussStand
import com.trainingsapp.app.domain.motivation.RivalenVergleich
import com.trainingsapp.app.domain.equipment.PlateCalculator
import java.time.Instant

data class NeuerPersonalRecord(
    val exerciseName: String,
    val gewichtsPr: Boolean,
    /** Höheres geschätztes 1RM als jeder frühere Arbeitssatz (siehe Rekordregel). */
    val staerksterSatz: Boolean,
)

/** Eine Übung der Einheit: [status] AKTIV = voller Block, FERTIG = Block ohne Satzformular, sonst kompakte Zeile mit den bereits geloggten Sätzen. */
data class UebungsBlock(
    val planExercise: PlanExercise,
    val status: UebungsStatus = UebungsStatus.AKTIV,
    /** Name der Ersatzübung bei [UebungsStatus.ERSETZT]. */
    val ersetztDurchName: String? = null,
)

data class UebungsAktion(val nummer: Long, val text: String, val rueckgaengig: Boolean)

data class SprungZiel(val nummer: Long, val exerciseId: Long)

data class RestTimerState(
    val exerciseName: String,
    val gesamtSekunden: Int,
    val verbleibendSekunden: Int,
) {
    val istAbgelaufen: Boolean get() = verbleibendSekunden <= 0
    val fortschritt: Float
        get() = if (gesamtSekunden <= 0) 0f else verbleibendSekunden.toFloat() / gesamtSekunden
}

data class ActiveSessionUiState(
    val sessionId: Long,
    val planName: String? = null,
    val startZeit: Instant? = null,
    /** Die Übungen dieser Einheit in Reihenfolge — Plan, Tausch, Entfernen und Hinzufügen schon eingerechnet. */
    val bloecke: List<UebungsBlock> = emptyList(),
    /** Letzte Änderung der Übungsliste — die Oberfläche zeigt dazu die Leiste (mit „Rückgängig“, wenn möglich). */
    val uebungsAktion: UebungsAktion? = null,
    /** Ziel eines Sprungs („Schon im Training“): scrollen und, falls kompakt, aufklappen. */
    val sprungZiel: SprungZiel? = null,
    val loggedSets: List<SetEntry> = emptyList(),
    /** Letzter historischer Satz je Übung (aus früheren Sessions), für die Vorbelegung. */
    val lastHistoricSets: Map<Long, SetEntry> = emptyMap(),
    /** Sätze je Übung aus dem letzten abgeschlossenen Training — Basis für Trends und „Letztes Mal“. */
    val previousSets: Map<Long, List<SetEntry>> = emptyMap(),
    /** Diese Einheit liegt in einer leichteren Woche. */
    val istLeichteWoche: Boolean = false,
    /** Dasselbe aus dem Training davor — erkennt, ob ein Gewicht zweimal hintereinander zu schwer war. */
    val davorSets: Map<Long, List<SetEntry>> = emptyMap(),
    /** Bisheriges Bestgewicht je Übung (ohne Aufwärmsätze), damit man beim Loggen weiß, wo man steht. */
    val bestWeights: Map<Long, Double?> = emptyMap(),
    val isLoading: Boolean = true,
    val isFinished: Boolean = false,
    /** Dauer der Session in Sekunden, erst nach dem Beenden gesetzt (für die Zusammenfassung). */
    val dauerSekunden: Int? = null,
    val neuerPr: NeuerPersonalRecord? = null,
    /** Alle PRs dieser Session (nicht nur der zuletzt noch nicht bestätigte), für die Zusammenfassung. */
    val sessionPrs: List<NeuerPersonalRecord> = emptyList(),
    val neueErfolge: List<AchievementDefinition> = emptyList(),
    /** XP dieser Einheit (inkl. Tagesziel & Herausforderungen), Level/Liga-Stand und Rivalen-1RM-Vergleich. */
    val xpGewonnen: Int? = null,
    val abschlussStand: AbschlussStand? = null,
    val rivalenVergleiche: List<RivalenVergleich> = emptyList(),
    val stangenGewichtKg: Double = PlateCalculator.STANDARD_STANGE_KG,
    /** Läuft nach jedem Arbeitssatz: Plan-Pause oder Standard-Pause aus den Einstellungen. */
    val restTimer: RestTimerState? = null,
    /** Beim Aufwärm-Hinweis mit „Nein“ beantwortete Sätze (siehe AufwaermErkennung.schluessel). */
    val bestaetigteArbeitssaetze: Set<String> = emptySet(),
    /** Alle aktiven Übungen — Auswahl für „Ersatz“ — und der gewählte Ort, der sie auf Machbares einschränkt. */
    val alleUebungen: List<Exercise> = emptyList(),
    val ort: Location? = null,
    /** Berechtigungsfrage schon gestellt? Null, solange der gespeicherte Wert noch nicht gelesen ist. */
    val benachrichtigungGefragt: Boolean? = null,
    /** Zuletzt gelöschter oder duplizierter Satz — die Oberfläche zeigt dazu „Rückgängig“. */
    val satzAktion: SatzAktion? = null,
) {
    val planExercises: List<PlanExercise> get() = bloecke.map { it.planExercise }

    /** Es gibt keine aktive oder abgeschlossene Übung mehr (nur noch kompakte Zeilen oder gar nichts) — Leerzustand mit „Übung hinzufügen“. */
    val ohneAktiveUebung: Boolean get() = bloecke.none { it.status == UebungsStatus.AKTIV || it.status == UebungsStatus.FERTIG }

    /** Vermutlich nicht markierte Aufwärmsätze dieser Übung — Grundlage für den Hinweis in der Karte. */
    fun aufwaermVerdachtFor(exerciseId: Long): List<SetEntry> =
        AufwaermErkennung.verdaechtige(setsFor(exerciseId), previousSets[exerciseId].orEmpty(), bestaetigteArbeitssaetze)

    fun setsFor(exerciseId: Long): List<SetEntry> = loggedSets.filter { it.exerciseId == exerciseId }

    /** Doppelte Progression aus dem letzten Training — null ohne Zielbereich im Plan oder ohne Vortraining. */
    fun naechsterSchrittFor(planExercise: PlanExercise): NaechsterSchritt? =
        // Die doppelte Progression kennt Wiederholungen und Gewicht — bei Haltezeiten gibt es keinen Vorschlag.
        if (planExercise.exercise.istZeitbasiert) {
            null
        } else if (istLeichteWoche) {
            NextStepAdvisor.leichteWoche(previousSets[planExercise.exercise.id].orEmpty(), planExercise.exercise.kategorie)
        } else NextStepAdvisor.vorschlag(
            vorherigeSaetze = previousSets[planExercise.exercise.id].orEmpty(),
            zielWiederholungen = planExercise.zielWiederholungen,
            kategorie = planExercise.exercise.kategorie,
            davorSaetze = davorSets[planExercise.exercise.id].orEmpty(),
        )

    /** Namen der anderen noch offenen Übungen desselben Supersatzes. */
    fun supersatzPartner(block: UebungsBlock): List<String> {
        val gruppe = block.planExercise.supersatzGruppe
        if (gruppe == null || block.status != UebungsStatus.AKTIV) return emptyList()
        return bloecke.filter { it != block && it.status == UebungsStatus.AKTIV && it.planExercise.supersatzGruppe == gruppe }
            .map { standardText(it.planExercise.exercise.name) }
    }

    /**
     * Geschaffte Supersatz-Runden: Aufwärm- und Dropsätze zählen nicht als Runde, und eine Ersatzübung führt die
     * Runden der ersetzten Übung fort (beide stammen aus derselben Plan-Übung).
     */
    fun supersatzRunden(exerciseId: Long): Int {
        val planId = bloecke.firstOrNull { it.planExercise.exercise.id == exerciseId }?.planExercise?.id
        return bloecke.filter {
            it.planExercise.exercise.id == exerciseId || (it.status == UebungsStatus.ERSETZT && it.planExercise.id == planId)
        }.sumOf { block -> setsFor(block.planExercise.exercise.id).count { it.satzTyp.zaehltFuerPr } }
    }

    /** Wohin es im Supersatz geht, sobald [exerciseId] bei [runden] Runden steht (siehe [Supersatz.nachSatz]). */
    fun supersatzSchritt(exerciseId: Long, runden: Int): SupersatzSchritt? = Supersatz.nachSatz(
        bloecke.map { block ->
            val id = block.planExercise.exercise.id
            SupersatzUebung(
                id = id,
                gruppe = block.planExercise.supersatzGruppe,
                aktiv = block.status == UebungsStatus.AKTIV,
                saetze = if (id == exerciseId) runden else supersatzRunden(id),
            )
        },
        exerciseId,
    )

    /** Pause nach der Runde: die längste geplante der Gruppe, egal welche Übung die Runde beendet. */
    fun supersatzPause(gruppe: Int?): Int? = bloecke
        .filter { !it.status.istKompakt && it.planExercise.supersatzGruppe == gruppe }
        .mapNotNull { it.planExercise.pausenSekunden }.maxOrNull()

    /** Hat die App selbst zu weniger Gewicht geraten, gilt das nicht als Rückgang. */
    fun trendsFor(planExercise: PlanExercise): Map<Long, SatzTrend> {
        val exerciseId = planExercise.exercise.id
        val trends = SatzTrendRechner.trends(setsFor(exerciseId), previousSets[exerciseId].orEmpty())
        if (naechsterSchrittFor(planExercise)?.leichter != true) return trends
        return trends.mapValues { (_, t) -> if (t.gewichtDiffKg < 0 && t.richtung == TrendRichtung.RUNTER) t.copy(richtung = TrendRichtung.GLEICH) else t }
    }

    /** Erster Arbeitssatz vom letzten Training, sonst der letzte bekannte Satz — Bezug für die Vorbelegung. */
    fun letztesMalFor(exerciseId: Long): SetEntry? =
        previousSets[exerciseId].orEmpty().firstOrNull { it.satzTyp.zaehltFuerPr } ?: lastHistoricSets[exerciseId]

    /** Die ausgeklappte Übung: die gewählte oder die erste aktive (siehe [UebungsListe.aktuelleUebung]). */
    fun aktuelleUebung(gewaehlt: Long?): Long? =
        UebungsListe.aktuelleUebung(bloecke.map { it.planExercise.exercise.id to it.status }, gewaehlt)
}
