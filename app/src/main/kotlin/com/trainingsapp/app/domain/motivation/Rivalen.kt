package com.trainingsapp.app.domain.motivation

import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.SetEntry
import com.trainingsapp.app.data.model.istZeitsatz
import com.trainingsapp.app.domain.history.SatzTrendRechner
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

enum class LigaStufe(val anzeigename: String) {
    BRONZE("Bronze"),
    SILBER(tr("Silber", "Silver")),
    GOLD("Gold"),
    PLATIN(tr("Platin", "Platinum")),
    DIAMANT(tr("Diamant", "Diamond")),
    ;

    fun aufsteigen(): LigaStufe = entries.getOrElse(ordinal + 1) { DIAMANT }
    fun absteigen(): LigaStufe = entries.getOrElse(ordinal - 1) { BRONZE }
}

enum class LigaBewegung { KEINE, AUFSTIEG, KLASSENERHALT, ABSTIEG }

enum class SpruchLage { VORNE, KNAPP, HINTEN, AUFSTIEG, ABSTIEG }

data class RivalenSpruch(
    val rivaleName: String,
    val istWochenfuehrender: Boolean,
    val lage: SpruchLage,
    val text: String,
)

/** [simuliert]: Gegner sind deterministisch berechnet, nicht echt — die Oberfläche kennzeichnet sie. */
data class LigaPlatz(
    val name: String,
    val xp: Int,
    val istDu: Boolean,
    val simuliert: Boolean,
    val profilKurz: String? = null,
)

data class Liga(
    val stufe: LigaStufe,
    val vorwocheBewegung: LigaBewegung,
    val plaetze: List<LigaPlatz>,
    val spruch: RivalenSpruch,
) {
    /** Rang des Nutzers, 1 = vorn. */
    val platz: Int get() = plaetze.indexOfFirst { it.istDu } + 1

    val standText: String
        get() = when {
            platz <= Rivalen.AUFSTIEG_BIS_PLATZ && stufe == LigaStufe.DIAMANT -> tr("Platz $platz in Diamant – Spitzenplatz", "Rank $platz in Diamond – top of the league")
            platz <= Rivalen.AUFSTIEG_BIS_PLATZ -> tr("Platz $platz – Aufstieg in Sicht", "Rank $platz – promotion in sight")
            platz < Rivalen.ABSTIEG_AB_PLATZ -> tr("Platz $platz – sicherer Platz in ${stufe.anzeigename}", "Rank $platz – safe in ${stufe.anzeigename}")
            stufe == LigaStufe.BRONZE -> tr("Platz $platz in Bronze – dranbleiben", "Rank $platz in Bronze – keep at it")
            else -> tr("Platz $platz – Abstiegszone", "Rank $platz – relegation zone")
        }
}

data class Rivale(
    val id: Int,
    val name: String,
    val profilKurz: String,
    /** Stärke relativ zum 4-Wochen-XP-Schnitt des Nutzers. */
    val xpFaktor: Double,
    /** Stärke relativ zum 1RM des Nutzers vor 4 Wochen. */
    val kraftFaktor: Double,
    /** Langsamer wöchentlicher Zuwachs seit Trainingsbeginn (gedeckelt durch [maxTrend]). */
    val trendJeWoche: Double,
    val maxTrend: Double,
    /** Schwerpunkt Kraft (0..1); der Rest ist Ausdauer-Anteil. */
    val kraftAnteil: Double,
) {
    fun xpTrend(wochenSeitStart: Long): Double =
        1.0 + (wochenSeitStart.coerceAtLeast(0L) * trendJeWoche).coerceAtMost(maxTrend)

    fun kraftTrend(wochen: Long): Double =
        1.0 + (wochen.coerceAtLeast(0L) * trendJeWoche * 0.25).coerceAtMost(maxTrend * 0.25)
}

/** 1RM-Vergleich einer trainierten Übung am Trainingsende: Dein heutiges 1RM gegen das berechnete Rivalen-1RM. */
data class RivalenVergleich(
    val uebung: String,
    val rivaleName: String,
    val duKg: Int,
    val rivaleKg: Int,
) {
    val diffKg: Int get() = duKg - rivaleKg

    val text: String
        get() = when {
            diffKg > 0 -> tr("$rivaleName (simuliert) ≈ $rivaleKg kg 1RM · du +$diffKg kg vorn", "$rivaleName (simulated) ≈ $rivaleKg kg 1RM · you lead by $diffKg kg")
            diffKg < 0 -> tr("$rivaleName (simuliert) ≈ $rivaleKg kg 1RM · ${abs(diffKg)} kg dahinter", "$rivaleName (simulated) ≈ $rivaleKg kg 1RM · you are ${abs(diffKg)} kg behind")
            else -> tr("$rivaleName (simuliert) ≈ $rivaleKg kg 1RM · gleichauf", "$rivaleName (simulated) ≈ $rivaleKg kg 1RM · level")
        }
}

/**
 * Fünf simulierte Offline-Rivalen mit eigenem Profil, Wochentrend, Stufen-Liga (Bronze bis Diamant) und Sprüchen.
 * Alles wird deterministisch aus Kalenderwoche und Historie berechnet, nichts gespeichert.
 */
object Rivalen {
    const val KALTSTART_XP_PRO_WOCHE = 300.0
    const val MIN_XP_PRO_WOCHE = 100.0
    const val MAX_UEBUNGS_VERGLEICHE = 3

    /** Nur Platz 1 steigt auf, nur der letzte Platz steigt ab: gegen die starken Rivalen bleibt Bleiben der Normalfall. */
    const val AUFSTIEG_BIS_PLATZ = 1
    const val ABSTIEG_AB_PLATZ = 6
    private const val STREUUNG = 0.08
    private const val VERGLEICHS_WOCHEN = 4L

    val ALLE = listOf(
        Rivale(0, tr("Neuling", "Rookie"), tr("lernt schnell", "learns fast"), xpFaktor = 0.78, kraftFaktor = 0.94, trendJeWoche = 0.015, maxTrend = 0.24, kraftAnteil = 0.65),
        Rivale(1, tr("Kicker", "Striker"), tr("viel Ausdauer", "lots of endurance"), xpFaktor = 0.90, kraftFaktor = 0.98, trendJeWoche = 0.004, maxTrend = 0.08, kraftAnteil = 0.40),
        Rivale(2, tr("Kraftpaket", "Powerhouse"), tr("stark, wenig Ausdauer", "strong, little endurance"), xpFaktor = 1.02, kraftFaktor = 1.08, trendJeWoche = 0.005, maxTrend = 0.10, kraftAnteil = 0.90),
        Rivale(3, tr("Rivale", "Rival"), tr("knapp voraus", "just ahead"), xpFaktor = 1.12, kraftFaktor = 1.06, trendJeWoche = 0.005, maxTrend = 0.10, kraftAnteil = 0.75),
        Rivale(4, tr("Profi", "Pro"), tr("deutlich voraus", "clearly ahead"), xpFaktor = 1.22, kraftFaktor = 1.14, trendJeWoche = 0.003, maxTrend = 0.06, kraftAnteil = 0.80),
    )

    fun basis(wochenSchnitt: Double?): Double = wochenSchnitt?.coerceAtLeast(MIN_XP_PRO_WOCHE) ?: KALTSTART_XP_PRO_WOCHE

    /** Fortlaufender Wochenindex ohne Sprung oder Kollision bei KW 52/53 am Jahreswechsel. */
    internal fun wochenIndex(datum: LocalDate): Long =
        Math.floorDiv(datum.with(DayOfWeek.MONDAY).toEpochDay(), 7L)

    internal fun hash(wochenStart: LocalDate, salz: Int): Long {
        var x = wochenIndex(wochenStart) * -7046029254386353131L + (salz + 1L) * -4658895280553007687L
        x = (x xor (x ushr 30)) * -4658895280553007687L
        x = (x xor (x ushr 27)) * -7723592293110705685L
        return (x xor (x ushr 31)) and Long.MAX_VALUE
    }

    /** ±8 % je Woche und Rivale, deterministisch aus Kalenderwoche und Rivalen-ID. */
    internal fun streuung(wochenStart: LocalDate, rivale: Rivale): Double {
        val h = hash(wochenStart, rivale.id)
        return 1.0 + STREUUNG * (2.0 * (h % 1000L) / 999.0 - 1.0)
    }

    /** In der laufenden Woche sammeln die Rivalen anteilig über die Tage (Mo = 1/7 … So = voll). */
    fun wochenXp(
        rivale: Rivale,
        wochenStart: LocalDate,
        basis: Double,
        heute: LocalDate,
        wochenSeitStart: Long = 0L,
    ): Int {
        val laufend = heute.with(DayOfWeek.MONDAY) == wochenStart
        val anteil = if (laufend) heute.dayOfWeek.value / 7.0 else 1.0
        return (basis * rivale.xpFaktor * rivale.xpTrend(wochenSeitStart) * streuung(wochenStart, rivale) * anteil).roundToInt()
    }

    fun liga(
        duXp: Int,
        wochenStart: LocalDate,
        basis: Double,
        heute: LocalDate,
        stufe: LigaStufe = LigaStufe.BRONZE,
        vorwocheBewegung: LigaBewegung = LigaBewegung.KEINE,
        wochenSeitStart: Long = 0L,
    ): Liga {
        val plaetze = plaetze(duXp, wochenStart, basis, wochenSeitStart, heute)
        val spruch = waehleSpruch(plaetze, stufe, vorwocheBewegung, wochenStart, basis)
        return Liga(
            stufe = stufe,
            vorwocheBewegung = vorwocheBewegung,
            plaetze = plaetze,
            spruch = spruch,
        )
    }

    /**
     * Spielt Auf- und Abstiege (Platz 1 steigt, Platz 6 fällt) ab [ersteWoche] bis [dieseWoche] nach.
     */
    // shortcut: Liga-Stufe und Vorwochen werden aus der aktuellen Historie nachgerechnet (Plan-/Profilwechsel ändert auch vergangene Wochen), eigene Wochen-Snapshots speichern falls feste Saison-Historie gewünscht wird.
    fun ligaAusHistorie(
        xpJeWoche: Map<LocalDate, Int>,
        ersteWoche: LocalDate,
        dieseWoche: LocalDate,
        heute: LocalDate,
        hatHistorie: Boolean,
    ): Liga {
        if (!hatHistorie) {
            return liga(
                duXp = 0,
                wochenStart = dieseWoche,
                basis = basis(null),
                heute = heute,
            )
        }
        var stufe = LigaStufe.BRONZE
        var letzteBewegung = LigaBewegung.KEINE

        generateSequence(ersteWoche) { it.plusWeeks(1) }
            .takeWhile { it.isBefore(dieseWoche) }
            .forEach { woche ->
                val wochenSeitStart = ChronoUnit.WEEKS.between(ersteWoche, woche)
                val schnitt = rollenderSchnitt(xpJeWoche, ersteWoche, woche)
                val rangliste = plaetze(
                    duXp = xpJeWoche[woche] ?: 0,
                    wochenStart = woche,
                    basis = basis(schnitt),
                    wochenSeitStart = wochenSeitStart,
                    heute = heute,
                )
                val platz = rangliste.indexOfFirst { it.istDu } + 1
                val neueStufe = when {
                    platz <= AUFSTIEG_BIS_PLATZ -> stufe.aufsteigen()
                    platz >= ABSTIEG_AB_PLATZ -> stufe.absteigen()
                    else -> stufe
                }
                letzteBewegung = when {
                    neueStufe.ordinal > stufe.ordinal -> LigaBewegung.AUFSTIEG
                    neueStufe.ordinal < stufe.ordinal -> LigaBewegung.ABSTIEG
                    else -> LigaBewegung.KLASSENERHALT
                }
                stufe = neueStufe
            }

        val wochenSeitStart = ChronoUnit.WEEKS.between(ersteWoche, dieseWoche)
        val schnitt = rollenderSchnitt(xpJeWoche, ersteWoche, dieseWoche)
        return liga(
            duXp = xpJeWoche[dieseWoche] ?: 0,
            wochenStart = dieseWoche,
            basis = basis(schnitt),
            heute = heute,
            stufe = stufe,
            vorwocheBewegung = letzteBewegung,
            wochenSeitStart = wochenSeitStart,
        )
    }

    private fun rollenderSchnitt(xpJeWoche: Map<LocalDate, Int>, ersteWoche: LocalDate, woche: LocalDate): Double? {
        val vorherige = (1L..VERGLEICHS_WOCHEN).map { woche.minusWeeks(it) }.filter { !it.isBefore(ersteWoche) }
        return vorherige.takeIf { it.isNotEmpty() }?.map { xpJeWoche[it] ?: 0 }?.average()
    }

    private fun plaetze(
        duXp: Int,
        wochenStart: LocalDate,
        basis: Double,
        wochenSeitStart: Long,
        heute: LocalDate,
    ): List<LigaPlatz> {
        val eintraege = ALLE.map { rivale ->
            LigaPlatz(
                name = rivale.name,
                xp = wochenXp(rivale, wochenStart, basis, heute, wochenSeitStart),
                istDu = false,
                simuliert = true,
                profilKurz = rivale.profilKurz,
            )
        } + LigaPlatz(name = tr("Du", "You"), xp = duXp, istDu = true, simuliert = false)
        return eintraege.sortedWith(compareByDescending<LigaPlatz> { it.xp }.thenByDescending { it.istDu })
    }

    fun spruchText(rivale: Rivale, lage: SpruchLage, wochenStart: LocalDate): String {
        val bausteine = SPRUECHE.getValue(rivale.id).getValue(lage)
        val index = (hash(wochenStart, rivale.id * 17 + lage.ordinal) % bausteine.size).toInt()
        return bausteine[index]
    }

    private fun waehleSpruch(
        plaetze: List<LigaPlatz>,
        stufe: LigaStufe,
        vorwocheBewegung: LigaBewegung,
        wochenStart: LocalDate,
        basis: Double,
    ): RivalenSpruch {
        val duPlatz = plaetze.indexOfFirst { it.istDu } + 1
        val duXp = plaetze.first { it.istDu }.xp
        val sprecherPlatz = plaetze.first { it.simuliert }
        val rivale = ALLE.first { it.name == sprecherPlatz.name }
        val istWochenfuehrender = plaetze.first().name == rivale.name
        val abstand = sprecherPlatz.xp - duXp
        val knappGrenze = maxOf(15, (basis * 0.05).roundToInt())

        val lage = when {
            vorwocheBewegung == LigaBewegung.AUFSTIEG && duXp == 0 -> SpruchLage.AUFSTIEG
            vorwocheBewegung == LigaBewegung.ABSTIEG && duXp == 0 -> SpruchLage.ABSTIEG
            abs(abstand) <= knappGrenze -> SpruchLage.KNAPP
            duPlatz <= AUFSTIEG_BIS_PLATZ && stufe != LigaStufe.DIAMANT && duXp > sprecherPlatz.xp -> SpruchLage.AUFSTIEG
            duPlatz >= ABSTIEG_AB_PLATZ && stufe != LigaStufe.BRONZE && duXp < sprecherPlatz.xp -> SpruchLage.ABSTIEG
            sprecherPlatz.xp > duXp -> SpruchLage.VORNE
            else -> SpruchLage.HINTEN
        }
        return RivalenSpruch(
            rivaleName = rivale.name,
            istWochenfuehrender = istWochenfuehrender,
            lage = lage,
            text = spruchText(rivale, lage, wochenStart),
        )
    }

    private class Stand1rm(val datum: LocalDate, val einsRm: Double, val ersterZeitpunktMs: Long)

    /**
     * Bis zu [MAX_UEBUNGS_VERGLEICHE] Zeilen für trainierte Übungen der Einheit [sessionId]:
     * Rivalen-1RM = dein 1RM vor mindestens 4 Wochen × [Rivale.kraftFaktor] × [Rivale.kraftTrend].
     * Nur Arbeitssätze mit Zusatzgewicht; Zeit- und Körpergewichtsübungen entfallen.
     */
    fun uebungsVergleiche(
        sets: List<SetEntry>,
        sessionId: Long,
        ausgelasseneUebungIds: Set<Long> = emptySet(),
    ): List<RivalenVergleich> {
        val zone = ZoneId.systemDefault()
        val kandidaten = sets.filter {
            it.satzTyp.zaehltFuerPr && !it.istZeitsatz && it.gewichtKg > 0.0 && it.exerciseId !in ausgelasseneUebungIds
        }
            .groupBy { it.exerciseId }
            .mapNotNull { (exerciseId, saetze) ->
                val jeEinheit = saetze.groupBy { it.sessionId }.mapValues { (_, s) ->
                    val erster = s.minOf { it.timestamp }
                    Stand1rm(
                        datum = erster.atZone(zone).toLocalDate(),
                        einsRm = s.maxOf { SatzTrendRechner.geschaetztes1rm(it.gewichtKg, it.wiederholungen) },
                        ersterZeitpunktMs = erster.toEpochMilli(),
                    )
                }
                val jetzt = jeEinheit[sessionId] ?: return@mapNotNull null
                val grenze = jetzt.datum.minusDays(Duell.VERGLEICH_TAGE)
                val damals = jeEinheit.filterKeys { it != sessionId }.values
                    .filter { !it.datum.isAfter(grenze) }
                    .maxByOrNull { it.datum } ?: return@mapNotNull null
                val duKg = jetzt.einsRm.roundToInt()
                if (damals.einsRm.roundToInt() <= 0 || duKg <= 0) return@mapNotNull null
                val wochen = ChronoUnit.WEEKS.between(
                    damals.datum.with(DayOfWeek.MONDAY),
                    jetzt.datum.with(DayOfWeek.MONDAY),
                ).coerceAtLeast(4L)
                UebungsKandidat(
                    exerciseId = exerciseId,
                    name = standardText(saetze.first().exerciseName),
                    duKg = duKg,
                    damals1rm = damals.einsRm,
                    wochen = wochen,
                    reihenfolgeMs = jetzt.ersterZeitpunktMs,
                )
            }
            .sortedWith(compareBy<UebungsKandidat> { it.reihenfolgeMs }.thenBy { it.name })
            .take(MAX_UEBUNGS_VERGLEICHE)

        val vergeben = mutableSetOf<Int>()
        return kandidaten.map { k ->
            val pool = ALLE.filter { it.id !in vergeben }.ifEmpty { ALLE }
            val gewaehlt = pool.minWith(
                compareBy<Rivale> { abs(rivalen1rmKg(k.damals1rm, it, k.wochen) - k.duKg) }
                    .thenBy { it.id },
            )
            vergeben += gewaehlt.id
            RivalenVergleich(
                uebung = k.name,
                rivaleName = gewaehlt.name,
                duKg = k.duKg,
                rivaleKg = rivalen1rmKg(k.damals1rm, gewaehlt, k.wochen),
            )
        }
    }

    internal fun rivalen1rmKg(damals1rm: Double, rivale: Rivale, wochen: Long): Int =
        (damals1rm * rivale.kraftFaktor * rivale.kraftTrend(wochen)).roundToInt().coerceAtLeast(1)

    private class UebungsKandidat(
        val exerciseId: Long,
        val name: String,
        val duKg: Int,
        val damals1rm: Double,
        val wochen: Long,
        val reihenfolgeMs: Long,
    )

    private val SPRUECHE: Map<Int, Map<SpruchLage, List<String>>> = mapOf(
        // 0: Neuling
        0 to mapOf(
            SpruchLage.VORNE to listOf(
                tr("Ich hab diese Woche schon gut gesammelt — kommst du noch mit?", "I have collected plenty this week. Can you keep up?"),
                tr("Jede Einheit bringt mich weiter. Mal sehen, wie deine Woche läuft.", "Every workout moves me forward. Let's see how your week goes."),
            ),
            SpruchLage.KNAPP to listOf(
                tr("Fast gleichauf. Eine Einheit entscheidet bei uns beiden.", "Almost level. One workout decides it between us."),
                tr("Nur ein paar Punkte zwischen uns — bleibt spannend.", "Only a few points between us. Exciting."),
            ),
            SpruchLage.HINTEN to listOf(
                tr("Stark vorgelegt, da schaue ich mir gern was ab.", "Strong start, I am taking notes."),
                tr("Du ziehst davon — ich bleibe Satz für Satz dran.", "You are pulling away. I will follow set by set."),
            ),
            SpruchLage.AUFSTIEG to listOf(
                tr("Aufstiegskurs. Stark, wie konstant du durchziehst.", "On course for promotion. Impressive how consistent you are."),
                tr("Die nächste Stufe ruft schon — saubere Woche von dir.", "The next tier is calling. Solid week from you."),
            ),
            SpruchLage.ABSTIEG to listOf(
                tr("Neue Runde, ruhiger Aufbau — schon eine Einheit dreht das Bild.", "New round, steady start. One workout can change the picture."),
                tr("Kein Stress: ein Training bringt sofort wieder Schwung rein.", "No stress: one workout gets things moving again."),
            ),
        ),
        // 1: Kicker
        1 to mapOf(
            SpruchLage.VORNE to listOf(
                tr("Laufschuhe und Training sitzen diese Woche — ich lege schon mal vor.", "Running and lifting are going well this week. I am setting the pace."),
                tr("Mein Wochenrhythmus steht. Holst du auf der Zielgeraden noch auf?", "My weekly rhythm is set. Will you catch up on the home stretch?"),
            ),
            SpruchLage.KNAPP to listOf(
                tr("Kopf an Kopf wie in der Nachspielzeit.", "Neck and neck, like stoppage time."),
                tr("Kaum Abstand zwischen uns — der nächste aktive Tag zählt.", "Hardly any gap between us. The next active day counts."),
            ),
            SpruchLage.HINTEN to listOf(
                tr("Starkes Tempo von dir, da komme ich gerade kaum hinterher.", "Great pace, I can barely keep up."),
                tr("Platz eins hast du dir diese Woche echt erarbeitet.", "You really earned first place this week."),
            ),
            SpruchLage.AUFSTIEG to listOf(
                tr("Aufstiegsplatz gesichert, wenn du das Tempo hältst.", "Promotion is yours if you keep this pace."),
                tr("Auf Kurs nach oben — starker Lauf diese Woche.", "On the way up. Strong run this week."),
            ),
            SpruchLage.ABSTIEG to listOf(
                tr("Noch ist alles offen: 20 Minuten Bewegung oder eine Einheit helfen sofort.", "Everything is still open: 20 minutes of activity or one workout helps right away."),
                tr("Nach einer ruhigeren Phase geht es mit frischen Beinen wieder vorwärts.", "After a quieter phase, fresh legs take you forward again."),
            ),
        ),
        // 2: Kraftpaket
        2 to mapOf(
            SpruchLage.VORNE to listOf(
                tr("Schwere Sätze sind im Buch — jetzt bist du am Zug.", "Heavy sets are in the book. Your move."),
                tr("Konstant am Eisen zahlt sich aus. Legst du noch nach?", "Consistent lifting pays off. Will you add more?"),
            ),
            SpruchLage.KNAPP to listOf(
                tr("Eine Hantelscheibe Unterschied — enger geht es kaum.", "One plate of difference. It hardly gets closer."),
                tr("Punkt für Punkt auf Augenhöhe. Saubere Arbeit.", "Level, point for point. Clean work."),
            ),
            SpruchLage.HINTEN to listOf(
                tr("Respekt, dein Volumen spricht diese Woche für sich.", "Respect, your volume speaks for itself this week."),
                tr("Du führst verdient — ich sammle ruhig meine nächsten Sätze.", "You lead and you earned it. I am calmly collecting my next sets."),
            ),
            SpruchLage.AUFSTIEG to listOf(
                tr("Mit der Leistung gehörst du eine Stufe höher.", "With that performance you belong one tier higher."),
                tr("Starke Sätze, starker Platz — der Aufstieg ist greifbar.", "Strong sets, strong rank. Promotion is within reach."),
            ),
            SpruchLage.ABSTIEG to listOf(
                tr("Grundübungen, saubere Sätze — damit kletterst du schnell wieder hoch.", "Compound lifts and clean sets will take you back up quickly."),
                tr("Jede Woche startet bei null. Eine solide Einheit reicht für den Anfang.", "Every week starts at zero. One solid workout is enough to begin."),
            ),
        ),
        // 3: Rivale
        3 to mapOf(
            SpruchLage.VORNE to listOf(
                tr("Ich liege ein Stück vorn — genau unser gewohntes Duell.", "I am slightly ahead. Just our usual duel."),
                tr("Gute Woche bisher. Schaffst du noch den Konter?", "Good week so far. Can you counter?"),
            ),
            SpruchLage.KNAPP to listOf(
                tr("Auf Augenhöhe wie immer — jeder Satz zählt.", "Level as always. Every set counts."),
                tr("Nur wenige XP dazwischen. Wer setzt den Schlusspunkt?", "Only a few XP apart. Who has the last word?"),
            ),
            SpruchLage.HINTEN to listOf(
                tr("Diesmal hast du die Nase vorn — sauber durchgezogen.", "This time you are in front. Well done."),
                tr("Starker Vorsprung von dir. Nächste Woche greife ich wieder an.", "Strong lead. I will attack again next week."),
            ),
            SpruchLage.AUFSTIEG to listOf(
                tr("Platz an der Spitze — die nächste Liga hast du im Blick.", "Top spot. The next league is in view."),
                tr("Stark nach oben gearbeitet, weiter so.", "You worked your way up, keep going."),
            ),
            SpruchLage.ABSTIEG to listOf(
                tr("Abhaken und dranbleiben — dein Schnitt bringt dich bald wieder vor.", "Shake it off and keep at it. Your average will bring you back soon."),
                tr("Noch genug Tage übrig, um Plätze gutzumachen.", "Enough days left to gain places."),
            ),
        ),
        // 4: Profi
        4 to mapOf(
            SpruchLage.VORNE to listOf(
                tr("Konstanz schlägt alles — meine Punkte für heute stehen.", "Consistency beats everything. My points for today are in."),
                tr("Ruhig und planmäßig vorn. Schauen wir, was deine Woche noch bringt.", "Calmly ahead, as planned. Let's see what your week still brings."),
            ),
            SpruchLage.KNAPP to listOf(
                tr("Stark herangekämpft — hier oben wird die Luft dünn.", "You fought your way up. The air is thin up here."),
                tr("Fast gleichauf mit der Spitze. Reife Leistung.", "Almost level with the top. Great performance."),
            ),
            SpruchLage.HINTEN to listOf(
                tr("Stark abgeliefert — selbst mein Schnitt reicht gerade nicht für dich.", "Well delivered. Even my average is not enough right now."),
                tr("Platz eins vor mir muss man sich verdienen. Hut ab.", "First place ahead of me has to be earned. Hats off."),
            ),
            SpruchLage.AUFSTIEG to listOf(
                tr("Reif für die nächste Stufe — das Tempo stimmt.", "Ready for the next tier. The pace is right."),
                tr("Wer oben mitspielt, steigt verdient auf.", "Those who play at the top deserve promotion."),
            ),
            SpruchLage.ABSTIEG to listOf(
                tr("Auch ruhigere Wochen gehören zum Training. Dranbleiben genügt.", "Quiet weeks are part of training. Just keep at it."),
                tr("Schritt für Schritt zurück in die Spur — Konstanz gewinnt langfristig.", "Back on track step by step. Consistency wins in the long run."),
            ),
        ),
    )
}
