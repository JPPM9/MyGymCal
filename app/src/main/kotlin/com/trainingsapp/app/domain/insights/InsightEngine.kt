package com.trainingsapp.app.domain.insights

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.core.common.formatKg
import com.trainingsapp.app.core.common.formatVolumen
import com.trainingsapp.app.core.common.toGermanDateShort
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.TrainingPlan
import com.trainingsapp.app.data.model.TrainingProfile
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.model.totalVolume
import com.trainingsapp.app.domain.progression.UebungsFortschrittRechner
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/** Reihenfolge = Priorität: Was zuerst kommt, ist am ehesten handlungsrelevant. */
enum class InsightArt { PAUSE, PLATEAU, WOCHENZIEL, FORTSCHRITT, VOLUMEN }

enum class InsightTon { POSITIV, NEUTRAL, HINWEIS }

/** Eine Empfehlung mit ihrer Datengrundlage — nie eine Aussage ohne Bezug auf die eigenen Daten. */
data class Insight(
    val art: InsightArt,
    val ton: InsightTon,
    val titel: String,
    val text: String,
    val grundlage: String,
    /** Bei [InsightArt.PLATEAU] die betroffene Übung. */
    val exerciseId: Long? = null,
)

/** Woher das Wochenziel stammt — wird in der Datengrundlage genannt. */
data class Wochenziel(val einheiten: Int, val quelle: String) {
    companion object {
        /** Profil vor Plänen: erst die gewünschten Einheiten, sonst die Wochentage der aktiven Pläne. */
        fun aus(profil: TrainingProfile?, plaene: List<TrainingPlan>): Wochenziel? {
            val ausPlaenen = plaene.sumOf { it.wochentage.size }.takeIf { it > 0 }
            return when {
                profil?.einheitenProWoche != null -> Wochenziel(profil.einheitenProWoche, tr("aus deinem Trainingsprofil", "from your training profile"))
                ausPlaenen != null -> Wochenziel(ausPlaenen, tr("aus den Wochentagen deiner Pläne", "from the days of your plans"))
                else -> null
            }
        }
    }
}

/**
 * Regelbasierte Empfehlungen aus abgeschlossenen Trainings. Keine medizinischen oder
 * pauschalen Aussagen: Jede Regel bezieht sich auf konkrete eigene Einheiten.
 */
object InsightEngine {

    const val PAUSE_AB_TAGEN = 7
    const val PLATEAU_EINHEITEN = 3
    private const val VOLUMEN_SCHWELLE_PROZENT = 5

    fun berechne(
        sessions: List<WorkoutSession>,
        sets: List<SetEntry>,
        wochenziel: Wochenziel?,
        heute: LocalDate = LocalDate.now(),
        /** Sätze, in denen nach Stagnation gesucht wird. */
        stagnationAus: List<SetEntry> = sets,
    ): List<Insight> = listOfNotNull(
        pause(sessions, heute),
        plateau(stagnationAus.filterNot { it.istZeitsatz }),
        wochenziel(sessions, wochenziel, heute),
        fortschritt(sets.filterNot { it.istZeitsatz }, heute),
        volumen(sessions, sets, heute),
    ).sortedBy { it.art.ordinal }

    private fun WorkoutSession.datum(): LocalDate = startZeit.atZone(ZoneId.systemDefault()).toLocalDate()

    private fun pause(sessions: List<WorkoutSession>, heute: LocalDate): Insight? {
        val letzte = sessions.maxOfOrNull { it.datum() } ?: return null
        val tage = ChronoUnit.DAYS.between(letzte, heute)
        if (tage < PAUSE_AB_TAGEN) return null
        return Insight(
            art = InsightArt.PAUSE,
            ton = InsightTon.HINWEIS,
            titel = tr("Zeit für ein Training", "Time for a workout"),
            text = tr("Dein letztes Training ist $tage Tage her.", "Your last workout was $tage days ago."),
            grundlage = tr("Letzte Einheit am ${letzte.toGermanDateShort()}", "Last workout on ${letzte.toGermanDateShort()}"),
        )
    }

    /** Je stagnierender Übung der beste Satz der letzten Einheit: gleiches Gewicht und gleiche Wiederholungen dreimal. */
    fun stagnierende(sets: List<SetEntry>): List<SetEntry> =
        sets.filter { it.satzTyp.zaehltFuerPr }.groupBy { it.exerciseId }.mapNotNull { (_, saetze) ->
            val proSession = saetze.groupBy { it.sessionId }.values
                .sortedBy { einheit -> einheit.minOf { it.timestamp } }
                .takeLast(PLATEAU_EINHEITEN)
                .map { einheit -> einheit.maxWith(compareBy({ it.gewichtKg }, { it.wiederholungen })) }
            proSession.lastOrNull()?.takeIf {
                proSession.size == PLATEAU_EINHEITEN && proSession.map { s -> s.gewichtKg to s.wiederholungen }.distinct().size == 1
            }
        }

    private fun plateau(sets: List<SetEntry>): Insight? {
        val satz = stagnierende(sets).maxByOrNull { it.timestamp } ?: return null
        return Insight(
            art = InsightArt.PLATEAU,
            ton = InsightTon.HINWEIS,
            titel = tr("${standardText(satz.exerciseName)} stagniert", "${standardText(satz.exerciseName)} has stalled"),
            text = tr("Seit $PLATEAU_EINHEITEN Einheiten bei ${satz.gewichtKg.formatKg()} kg × ${satz.wiederholungen}. ", "At ${satz.gewichtKg.formatKg()} kg × ${satz.wiederholungen} for $PLATEAU_EINHEITEN workouts. ") +
                tr("Versuch eine Wiederholung mehr pro Satz oder einen zusätzlichen Satz, bevor du das Gewicht erhöhst.", "Try one more rep per set or an extra set before adding weight."),
            grundlage = tr("Bester Satz der letzten $PLATEAU_EINHEITEN Einheiten", "Best set of the last $PLATEAU_EINHEITEN workouts"),
            exerciseId = satz.exerciseId,
        )
    }

    private fun wochenziel(sessions: List<WorkoutSession>, ziel: Wochenziel?, heute: LocalDate): Insight? {
        if (ziel == null || ziel.einheiten <= 0) return null
        val wochenStart = heute.with(DayOfWeek.MONDAY)
        val geschafft = sessions.count { !it.datum().isBefore(wochenStart) && !it.datum().isAfter(heute) }
        return if (geschafft >= ziel.einheiten) {
            Insight(
                art = InsightArt.WOCHENZIEL,
                ton = InsightTon.POSITIV,
                titel = tr("Wochenziel erreicht", "Weekly goal reached"),
                text = tr("$geschafft von ${einheiten(ziel.einheiten)} diese Woche.", "$geschafft of ${einheiten(ziel.einheiten)} this week."),
                grundlage = tr("Ziel ${ziel.quelle}", "Goal ${ziel.quelle}"),
            )
        } else {
            val offen = ziel.einheiten - geschafft
            Insight(
                art = InsightArt.WOCHENZIEL,
                ton = InsightTon.NEUTRAL,
                titel = tr("$geschafft von ${einheiten(ziel.einheiten)} diese Woche", "$geschafft of ${einheiten(ziel.einheiten)} this week"),
                text = if (offen == 1) tr("Noch eine Einheit bis Sonntag.", "One more workout by Sunday.") else tr("Noch $offen Einheiten bis Sonntag.", "$offen more workouts by Sunday."),
                grundlage = tr("Ziel ${ziel.quelle}", "Goal ${ziel.quelle}"),
            )
        }
    }

    private fun einheiten(anzahl: Int) = if (anzahl == 1) tr("1 Einheit", "1 workout") else tr("$anzahl Einheiten", "$anzahl workouts")

    /** Größte Steigerung des besten Gewichts gegenüber dem Stand vor mindestens 4 Wochen. */
    private fun fortschritt(sets: List<SetEntry>, heute: LocalDate): Insight? {
        val bester = sets.map { it.exerciseId }.distinct().mapNotNull { exerciseId ->
            val f = UebungsFortschrittRechner.berechne(sets, exerciseId, heute)
            val vorher = f.vorVierWochen ?: return@mapNotNull null
            val jetzt = f.letztes ?: return@mapNotNull null
            val diff = jetzt.gewichtKg - vorher.gewichtKg
            if (diff <= 0.0 || vorher.gewichtKg <= 0.0) return@mapNotNull null
            Triple(standardText(sets.first { it.exerciseId == exerciseId }.exerciseName), vorher, diff / vorher.gewichtKg to diff)
        }.maxByOrNull { it.third.first } ?: return null
        val (name, vorher, relativUndKg) = bester
        return Insight(
            art = InsightArt.FORTSCHRITT,
            ton = InsightTon.POSITIV,
            titel = "$name: +${relativUndKg.second.formatKg()} kg",
            text = tr("Seit dem ${vorher.datum.toGermanDateShort()} (${vorher.gewichtKg.formatKg()} kg × ${vorher.wiederholungen}).", "Since ${vorher.datum.toGermanDateShort()} (${vorher.gewichtKg.formatKg()} kg × ${vorher.wiederholungen})."),
            grundlage = tr("Bester Arbeitssatz im letzten Training gegenüber vor 4 Wochen", "Best working set of the last workout compared to 4 weeks ago"),
        )
    }

    /** Letzte abgeschlossene Woche gegenüber der davor — die laufende Woche wäre noch unvollständig. */
    private fun volumen(sessions: List<WorkoutSession>, sets: List<SetEntry>, heute: LocalDate): Insight? {
        val dieseWoche = heute.with(DayOfWeek.MONDAY)
        val letzteWoche = dieseWoche.minusWeeks(1)
        val vorletzteWoche = dieseWoche.minusWeeks(2)
        val wocheJeSession = sessions.associate { it.id to it.datum().with(DayOfWeek.MONDAY) }
        fun volumenIn(woche: LocalDate) = sets.filter { wocheJeSession[it.sessionId] == woche }.totalVolume()
        val letzte = volumenIn(letzteWoche)
        val vorletzte = volumenIn(vorletzteWoche)
        if (letzte <= 0.0 || vorletzte <= 0.0) return null
        val prozent = ((letzte - vorletzte) / vorletzte * 100).roundToInt()
        if (abs(prozent) < VOLUMEN_SCHWELLE_PROZENT) return null
        return Insight(
            art = InsightArt.VOLUMEN,
            ton = if (prozent > 0) InsightTon.POSITIV else InsightTon.NEUTRAL,
            titel = if (prozent > 0) tr("Mehr Volumen als die Woche davor", "More volume than the week before") else tr("Weniger Volumen als die Woche davor", "Less volume than the week before"),
            text = tr("Letzte Woche ${if (prozent > 0) "+" else "−"}${abs(prozent)} % (${letzte.formatVolumen()} kg statt ${vorletzte.formatVolumen()} kg).", "Last week ${if (prozent > 0) "+" else "−"}${abs(prozent)} % (${letzte.formatVolumen()} kg instead of ${vorletzte.formatVolumen()} kg)."),
            grundlage = tr("Gewicht × Wiederholungen aller Sätze ohne Aufwärmsätze, Wochen Mo–So", "Weight × reps of all sets without warm-ups, weeks Mon–Sun"),
        )
    }
}
