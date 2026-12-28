package com.trainingsapp.app.domain.insights

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.Aktivitaet
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.Sportart
import com.trainingsapp.app.data.model.TrainingsZiel
import com.trainingsapp.app.data.model.WorkoutSession
import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.data.model.totalVolume
import com.trainingsapp.app.domain.history.SatzTrendRechner
import com.trainingsapp.app.domain.nutrition.WochenrueckblickRechner
import com.trainingsapp.app.domain.records.Rekordregel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.IsoFields
import kotlin.math.abs
import kotlin.math.roundToInt

/** Reihenfolge = Priorität: Handlungsrelevantes zuerst, Stärken zuletzt. */
enum class WochenHinweisArt { WOCHENZIEL, VERNACHLAESSIGT, RUECKGANG, AUSDAUER, STAERKE }

/** Eine Aussage der Wochenanalyse: Befund, konkreter Tipp und die Daten, auf denen sie beruht. */
data class WochenHinweis(
    val art: WochenHinweisArt,
    val befund: String,
    val tipp: String,
    val grundlage: String,
)

data class Wochenanalyse(
    val wochenStart: LocalDate,
    val kalenderwoche: Int,
    /** Sonntag: die gerade endende Woche, sonst die zuletzt abgeschlossene. */
    val laufend: Boolean,
    val einheiten: Int,
    val wochenziel: Int?,
    val saetze: Int,
    val saetzeVorwoche: Int,
    val volumenKg: Double,
    val volumenVorwocheKg: Double,
    /** Übungen mit neuem Höchstgewicht oder stärkstem Satz in dieser Woche. */
    val rekorde: List<String>,
    /** Joggen, Radfahren, Fußball, Schwimmen aus den eingetragenen Aktivitäten. */
    val ausdauerMinuten: Int,
    /** Höchstens [WochenanalyseRechner.MAX_HINWEISE], nach Priorität. */
    val hinweise: List<WochenHinweis>,
)

/**
 * Wochenanalyse des Trainings: Einheiten, Sätze, Volumen, Stärke je Muskelgruppe, Rekorde und Ausdauer, jeweils mit
 * Tipp und Datengrundlage. Die Woche folgt dem Wochenrückblick der Ernährung. Neutral formuliert, keine Wertung und
 * keine medizinischen Aussagen; von der Ernährung zählt nur, ob das Ziel ein Defizit ist.
 */
object WochenanalyseRechner {

    const val MAX_HINWEISE = 5

    /** Eine einzelne Übung braucht mindestens diese Änderung, damit sie als Aussage taugt. */
    private const val MIN_AENDERUNG_PROZENT = 3
    private const val VERGLEICHS_WOCHEN = 4L
    private const val MAX_VERNACHLAESSIGT = 2
    private const val MAX_STAERKEN = 2

    private val AUSDAUER_SPORT = setOf(Sportart.JOGGEN, Sportart.RADFAHREN, Sportart.FUSSBALL, Sportart.SCHWIMMEN)

    // shortcut: Fußball selbst zählt nicht als Lauf-/Ausdauereinheit des Athletik-Hinweises; bei Bedarf ergänzen.
    private val LAUF_SPORT = setOf(Sportart.JOGGEN, Sportart.RADFAHREN, Sportart.SCHWIMMEN)

    private class Staerke(val gruppe: MuscleGroup, val prozent: Int, val vorher: Int, val jetzt: Int, val namen: List<String>) {
        fun detail() = (if (namen.size == 1) namen.single() else tr("Ø aus ${namen.size} Übungen", "avg of ${namen.size} exercises")) + ", 1RM $vorher → $jetzt kg"
    }

    /** Null, solange es noch kein abgeschlossenes Training gibt. [planGruppen]: Muskelgruppen der aktiven Pläne. */
    fun berechne(
        sessions: List<WorkoutSession>,
        sets: List<SetEntry>,
        uebungen: Map<Long, Exercise>,
        aktivitaeten: List<Aktivitaet>,
        wochenziel: Wochenziel?,
        planGruppen: Set<MuscleGroup>,
        ziel: TrainingsZiel?,
        heute: LocalDate = LocalDate.now(),
        /** Ziel „Cut“: Bei Rückgang gehört das Abnehmtempo zur Erklärung. */
        imDefizit: Boolean = false,
    ): Wochenanalyse? {
        if (sessions.isEmpty()) return null
        val start = WochenrueckblickRechner.rueckblickWoche(heute)
        val vorStart = start.minusWeeks(1)
        val kw = start.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        val vorKw = vorStart.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

        val wocheJeSession = sessions.associate {
            it.id to it.startZeit.atZone(ZoneId.systemDefault()).toLocalDate().with(DayOfWeek.MONDAY)
        }
        val einheiten = sessions.count { wocheJeSession[it.id] == start }
        fun saetzeIn(woche: LocalDate) = sets.filter { wocheJeSession[it.sessionId] == woche }
        val diese = saetzeIn(start)
        val vorher = saetzeIn(vorStart)

        val aktivitaetenWoche = aktivitaeten.filter { it.datum >= start && it.datum < start.plusWeeks(1) }
        val rekorde = rekorde(diese, sets.filter { wocheJeSession[it.sessionId]?.let { w -> w < start } == true })
        val grundlageStaerke = tr("Geschätztes 1RM nach Epley aus den besten Arbeitssätzen, KW $kw gegenüber KW $vorKw", "Estimated 1RM (Epley) from the best working sets, week $kw compared to week $vorKw")

        val laufend = start == heute.with(DayOfWeek.MONDAY)
        val wochenWort = if (laufend) tr("diese Woche", "this week") else tr("letzte Woche", "last week")
        val zielWoche = if (laufend) tr("nächste Woche", "next week") else tr("diese Woche", "this week")
        val staerken = staerken(diese, vorher, uebungen)
        val handlung = buildList {
            wochenzielHinweis(wochenziel, einheiten, laufend, heute == start.plusDays(6))?.let(::add)
            addAll(vernachlaessigt(wocheJeSession, sets, uebungen, planGruppen, start, kw, wochenWort, zielWoche))
            staerken.filter { it.prozent < 0 }.minByOrNull { it.prozent }?.let { s ->
                add(
                    WochenHinweis(
                        WochenHinweisArt.RUECKGANG,
                        "${s.gruppe.anzeigename}: −${abs(s.prozent)} % (${s.detail()}).",
                        tr("Halte $zielWoche das Gewicht der Vorwoche und achte auf genug Erholung zwischen den Einheiten.", "Keep the previous week's weight $zielWoche and get enough recovery between workouts.") +
                            if (imDefizit) tr(" Du isst gerade im Defizit: Langsameres Abnehmen schont meist die Kraft.", " You are in a calorie deficit: losing weight more slowly usually protects strength.") else "",
                        grundlageStaerke,
                    ),
                )
            }
            if (ziel == TrainingsZiel.FUSSBALL_ATHLETIK && aktivitaetenWoche.none { it.sportart in LAUF_SPORT }) {
                add(
                    WochenHinweis(
                        WochenHinweisArt.AUSDAUER,
                        if (laufend) {
                            tr("Diese Woche ist kein Lauf und keine Ausdauereinheit eingetragen.", "No run or endurance workout logged this week.")
                        } else {
                            tr("Letzte Woche war kein Lauf und keine Ausdauereinheit eingetragen.", "No run or endurance workout was logged last week.")
                        },
                        tr("Plane einen Intervall-Lauf, z. B. 6 × 1 Min. zügig im Wechsel mit 2 Min. locker, und trage ihn als Aktivität ein.", "Plan an interval run, e.g. 6 × 1 min fast alternating with 2 min easy, and log it as an activity."),
                        tr("Eingetragene Aktivitäten KW $kw, Ziel Athletik", "Logged activities week $kw, goal athletic training"),
                    ),
                )
            }
        }
        val gelungen = staerken.filter { it.prozent > 0 }.sortedByDescending { it.prozent }.take(MAX_STAERKEN).map { s ->
            WochenHinweis(
                WochenHinweisArt.STAERKE,
                "${s.gruppe.anzeigename}: +${s.prozent} % (${s.detail()}).",
                tr("Weiter so: $zielWoche +2,5 kg im ersten Satz.", "Keep going: +2.5 kg in the first set $zielWoche."),
                grundlageStaerke,
            )
        }
        // Die größte Steigerung bleibt immer erhalten: Die Analyse soll nicht nur aus Verbesserungspotenzial bestehen.
        val hinweise = (handlung.take(MAX_HINWEISE - minOf(1, gelungen.size)) + gelungen).take(MAX_HINWEISE)

        return Wochenanalyse(
            wochenStart = start,
            kalenderwoche = kw,
            laufend = laufend,
            einheiten = einheiten,
            wochenziel = wochenziel?.einheiten?.takeIf { it > 0 },
            saetze = diese.count { it.satzTyp.zaehltFuerVolumen },
            saetzeVorwoche = vorher.count { it.satzTyp.zaehltFuerVolumen },
            volumenKg = diese.totalVolume(),
            volumenVorwocheKg = vorher.totalVolume(),
            rekorde = rekorde,
            ausdauerMinuten = aktivitaetenWoche.filter { it.sportart in AUSDAUER_SPORT }.sumOf { it.minuten },
            hinweise = hinweise,
        )
    }

    private fun wochenzielHinweis(ziel: Wochenziel?, einheiten: Int, laufend: Boolean, istSonntag: Boolean): WochenHinweis? {
        if (ziel == null || ziel.einheiten <= 0) return null
        val grundlage = tr("Einheiten dieser Woche, Ziel ${ziel.quelle}", "Workouts this week, goal ${ziel.quelle}")
        return if (einheiten >= ziel.einheiten) {
            WochenHinweis(
                WochenHinweisArt.WOCHENZIEL,
                tr("Du hast dein Wochenziel erreicht ($einheiten von ${ziel.einheiten} Einheiten).", "You reached your weekly goal ($einheiten of ${ziel.einheiten} workouts)."),
                tr("Zeit für die nächste Herausforderung: Steigere bei einer Übung das Gewicht oder die Wiederholungen.", "Time for the next challenge: increase the weight or reps of one exercise."),
                grundlage,
            )
        } else {
            WochenHinweis(
                WochenHinweisArt.WOCHENZIEL,
                tr("$einheiten von ${ziel.einheiten} Einheiten geschafft.", "$einheiten of ${ziel.einheiten} workouts done."),
                when {
                    istSonntag -> tr("Heute ist noch Zeit für eine weitere Einheit.", "There is still time for another workout today.")
                    laufend -> tr("Plane die erste Einheit der neuen Woche gleich ein; auch eine kürzere hält den Rhythmus.", "Schedule the first workout of the new week now. Even a short one keeps the rhythm.")
                    else -> tr("Plane die erste Einheit diese Woche gleich ein; auch eine kürzere hält den Rhythmus.", "Schedule the first workout of this week now. Even a short one keeps the rhythm.")
                },
                grundlage,
            )
        }
    }

    /** Mittleres bestes 1RM der Übungen, die in beiden Wochen trainiert wurden, je Muskelgruppe. */
    private fun staerken(diese: List<SetEntry>, vorher: List<SetEntry>, uebungen: Map<Long, Exercise>): List<Staerke> {
        fun bestes1rm(sets: List<SetEntry>) = sets
            .filter { it.satzTyp.zaehltFuerPr && !it.istZeitsatz && it.gewichtKg > 0.0 }
            .groupBy { it.exerciseId }
            .mapValues { (_, s) -> s.maxOf { SatzTrendRechner.geschaetztes1rm(it.gewichtKg, it.wiederholungen) } }
        val jetzt = bestes1rm(diese)
        val davor = bestes1rm(vorher)
        return jetzt.keys.intersect(davor.keys)
            .mapNotNull { id -> uebungen[id]?.takeIf { it.muskelgruppe != MuscleGroup.GANZKOERPER && !it.istZeitbasiert } }
            .groupBy { it.muskelgruppe }
            .mapNotNull { (gruppe, liste) ->
                val jetztMittel = liste.map { jetzt.getValue(it.id) }.average()
                val davorMittel = liste.map { davor.getValue(it.id) }.average()
                val prozent = ((jetztMittel - davorMittel) / davorMittel * 100).roundToInt()
                val deutlich = abs(prozent) >= MIN_AENDERUNG_PROZENT || (liste.size >= 2 && prozent != 0)
                if (!deutlich) return@mapNotNull null
                Staerke(gruppe, prozent, davorMittel.roundToInt(), jetztMittel.roundToInt(), liste.map { it.name }.sorted())
            }
    }

    /** Gruppen aus den Plänen mit 0 Sätzen oder weniger als der Hälfte des Schnitts der 4 Wochen davor. */
    private fun vernachlaessigt(
        wocheJeSession: Map<Long, LocalDate>,
        sets: List<SetEntry>,
        uebungen: Map<Long, Exercise>,
        planGruppen: Set<MuscleGroup>,
        start: LocalDate,
        kw: Int,
        wochenWort: String,
        zielWoche: String,
    ): List<WochenHinweis> {
        val saetzeJeGruppe = sets.filter { it.satzTyp.zaehltFuerVolumen }.mapNotNull { satz ->
            val woche = wocheJeSession[satz.sessionId] ?: return@mapNotNull null
            uebungen[satz.exerciseId]?.muskelgruppe?.let { woche to it }
        }
        fun anzahl(gruppe: MuscleGroup, von: LocalDate, bis: LocalDate) =
            saetzeJeGruppe.count { (woche, g) -> g == gruppe && woche >= von && woche < bis }
        return (planGruppen - MuscleGroup.GANZKOERPER).mapNotNull { gruppe ->
            val schnitt = anzahl(gruppe, start.minusWeeks(VERGLEICHS_WOCHEN), start) / VERGLEICHS_WOCHEN.toDouble()
            val aktuell = anzahl(gruppe, start, start.plusWeeks(1))
            if (schnitt > 0.0 && aktuell < schnitt / 2) Triple(gruppe, aktuell, schnitt) else null
        }.sortedByDescending { (_, aktuell, schnitt) -> schnitt - aktuell }
            .take(MAX_VERNACHLAESSIGT)
            .map { (gruppe, aktuell, schnitt) ->
                val name = gruppe.anzeigename
                WochenHinweis(
                    WochenHinweisArt.VERNACHLAESSIGT,
                    if (aktuell == 0) {
                        tr("$name: $wochenWort kein Training (Ø ${schnitt.roundToInt()} Sätze in den 4 Wochen davor).", "$name: no training $wochenWort (avg ${schnitt.roundToInt()} sets in the 4 weeks before).")
                    } else {
                        tr("$name: $wochenWort weniger Training ($aktuell statt Ø ${schnitt.roundToInt()} Sätze).", "$name: less training $wochenWort ($aktuell instead of avg ${schnitt.roundToInt()} sets).")
                    },
                    tr("Plane $zielWoche eine zusätzliche Einheit mit Übungen für $name.", "Plan an extra workout $zielWoche with exercises for: $name."),
                    tr("Sätze ohne Aufwärmsätze, KW $kw gegenüber dem Schnitt der 4 Wochen davor", "Sets without warm-ups, week $kw compared to the average of the 4 weeks before"),
                )
            }
    }

    /** Übungen, bei denen ein Satz der Woche Höchstgewicht oder stärksten Satz aller früheren übertrifft. */
    private fun rekorde(diese: List<SetEntry>, frueher: List<SetEntry>): List<String> {
        val fruehereJeUebung = frueher.filter { it.satzTyp.zaehltFuerPr }.groupBy { it.exerciseId }
        return diese.filter { it.satzTyp.zaehltFuerPr }.groupBy { it.exerciseId }.mapNotNull { (id, saetze) ->
            val bisher = fruehereJeUebung[id].orEmpty()
            val bester = Rekordregel.staerksterSatz(saetze) ?: return@mapNotNull null
            val istRekord = Rekordregel.istStaerksterSatz(bester.gewichtKg, bester.wiederholungen, bisher, bester.dauerSekunden) ||
                Rekordregel.istHoechstgewicht(saetze.maxOf { it.gewichtKg }, bisher)
            if (istRekord) standardText(bester.exerciseName) else null
        }.sorted()
    }
}
