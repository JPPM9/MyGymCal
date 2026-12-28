package com.trainingsapp.app.domain.calories

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.ActivityEntry
import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.Geschlecht
import com.trainingsapp.app.data.model.UserProfile
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt

/** Aufschlüsselung des Gesamtumsatzes (alle Werte in kcal/Tag). */
data class TdeeBreakdown(
    val grundumsatz: Int,
    val bmrFormel: String,
    val alltagsUmsatz: Int,
    val schritteZuschlag: Int,
    val sportUmsatz: Int,
    val gesamtumsatz: Int,
    /** Verwendeter Körperfettanteil in %, falls angegeben oder aus Umfängen geschätzt. */
    val verwendeterKfa: Double?,
    val kfaGeschaetzt: Boolean,
    /** Übernommene Korrektur aus dem Gewichtstrend; in [gesamtumsatz] schon enthalten. */
    val anpassung: Int = 0,
)

/** Kalorien- und Makro-Empfehlung für ein Ernährungsziel. */
data class ZielEmpfehlung(
    val ziel: Ernaehrungsziel,
    val kalorien: Int,
    val differenzZuTdee: Int,
    val proteinGramm: Int,
    val fettGramm: Int,
    val kohlenhydrateGramm: Int,
    /** Verteilung auf Trainings- und Ruhetage bei gleichem Wochenschnitt; null, wenn sie nicht sinnvoll ist. */
    val tagesaufteilung: Tagesaufteilung? = null,
) {
    /** Tagesziel für heute: das des Trainings- bzw. Ruhetags, ohne Aufteilung oder unbekanntem Tag der Durchschnitt. */
    fun kalorienFuer(trainingstag: Boolean?): Int = when {
        tagesaufteilung == null || trainingstag == null -> kalorien
        trainingstag -> tagesaufteilung.trainingstagKalorien
        else -> tagesaufteilung.ruhetagKalorien
    }
}

/**
 * Trainingstage bekommen etwas mehr, Ruhetage etwas weniger — die Differenz geht über die Kohlenhydrate,
 * Protein und Fett bleiben gleich. Über die Woche ergibt sich wieder genau das Ziel.
 */
data class Tagesaufteilung(
    val trainingstagKalorien: Int,
    val trainingstagKohlenhydrate: Int,
    val ruhetagKalorien: Int,
    val ruhetagKohlenhydrate: Int,
)

data class CalorieResult(
    val tdee: TdeeBreakdown,
    val ziele: List<ZielEmpfehlung>,
    val wasserbedarfLiter: Double,
)

object CalorieCalculator {

    /**
     * Körperfett-Schätzung nach der US-Navy-Methode aus Bauch-, Hals- (und bei Frauen
     * Hüft-)Umfang. Liefert null, wenn die nötigen Umfänge fehlen oder unplausibel sind.
     */
    fun estimateBodyFatNavy(
        geschlecht: Geschlecht,
        koerpergroesseCm: Double?,
        bauchumfangCm: Double?,
        halsumfangCm: Double?,
        hueftumfangCm: Double?,
    ): Double? {
        val groesse = koerpergroesseCm ?: return null
        val bauch = bauchumfangCm ?: return null
        val hals = halsumfangCm ?: return null
        val kfa = when (geschlecht) {
            Geschlecht.MANN -> {
                if (bauch <= hals) return null
                495.0 / (1.0324 - 0.19077 * log10(bauch - hals) + 0.15456 * log10(groesse)) - 450.0
            }
            Geschlecht.FRAU -> {
                val huefte = hueftumfangCm ?: return null
                if (bauch + huefte <= hals) return null
                495.0 / (1.29579 - 0.35004 * log10(bauch + huefte - hals) + 0.22100 * log10(groesse)) - 450.0
            }
        }
        return kfa.takeIf { it in 2.0..60.0 }
    }

    private const val BASIS_TOLERANZ_KCAL = 150

    /** Kalorien-Unterschied zwischen Trainings- und Ruhetag (kcal) — bewusst moderat, keine Radikalumstellung. */
    const val TAGESUNTERSCHIED_KCAL = 150

    /**
     * @param trainingstageProWoche Trainingstage pro Woche (siehe [Trainingstage.proWoche]); aus ihnen und den
     * Ruhetagen entsteht die Aufteilung. Ohne Angabe oder bei 0/7 Tagen gibt es keine.
     */
    fun calculate(
        profile: UserProfile,
        activities: List<ActivityEntry>,
        trainingstageProWoche: Int? = null,
    ): CalorieResult? {
        val alter = profile.alterJahre ?: return null
        val groesse = profile.koerpergroesseCm ?: return null
        val gewicht = profile.gewichtKg ?: return null

        // Körperfettanteil: angegeben > aus Umfängen geschätzt > unbekannt
        val kfaGemessen = profile.koerperfettProzent
        val kfaGeschaetzt = if (kfaGemessen == null) {
            estimateBodyFatNavy(
                profile.geschlecht, groesse, profile.bauchumfangCm, profile.halsumfangCm, profile.hueftumfangCm,
            )
        } else {
            null
        }
        val kfa = kfaGemessen ?: kfaGeschaetzt

        // Grundumsatz: Katch-McArdle wenn KFA bekannt (präziser bei muskulösen Personen),
        // sonst Mifflin-St Jeor.
        val (bmr, formel) = if (kfa != null) {
            val magermasse = gewicht * (1 - kfa / 100.0)
            370.0 + 21.6 * magermasse to tr("Katch-McArdle (über Magermasse)", "Katch-McArdle (from lean mass)")
        } else {
            val basis = 10.0 * gewicht + 6.25 * groesse - 5.0 * alter
            when (profile.geschlecht) {
                Geschlecht.MANN -> basis + 5.0
                Geschlecht.FRAU -> basis - 161.0
            } to "Mifflin-St Jeor"
        }

        // Alltag (Beruf) über PAL-Faktor; Sport wird separat addiert, damit er nicht doppelt zählt.
        val alltagsUmsatz = bmr * profile.berufAktivitaet.palFaktor

        // Schritte über dem Alltagssockel von 5000 als zusätzlicher NEAT-Zuschlag
        // (~0,035 kcal pro Schritt, auf das Körpergewicht normiert).
        val schritteZuschlag = profile.schritteProTag
            ?.let { ((it - 5000).coerceAtLeast(0)) * 0.035 * (gewicht / 70.0) }
            ?: 0.0

        // Sport: (MET × Intensität − 1) × Gewicht × Stunden (die Ruhe steckt schon im Alltagsumsatz), von Woche auf Tag umgelegt.
        val sportKcalProWoche = activities.sumOf { entry ->
            entry.sportart.kcalJeKgUndStunde(entry.intensitaet) * gewicht * entry.stundenProWoche
        }
        val sportUmsatz = sportKcalProWoche / 7.0

        val geschaetzt = alltagsUmsatz + schritteZuschlag + sportUmsatz
        // Die Korrektur gleicht den Fehler EINER Schätzung aus. Ändern sich Beruf, Schritte oder Körperdaten deutlich,
        // ruht sie, statt zur neuen Schätzung addiert zu werden. Sport steckt nicht in der Basis, weil der Tagesverbrauch
        // ohne ihn rechnet. Kein Verbrauch unter dem Grundumsatz, auch nicht durch eine Korrektur.
        val alltag = (alltagsUmsatz + schritteZuschlag).roundToInt()
        val passt = profile.kcalAnpassungBasis?.let { abs(alltag - it) <= BASIS_TOLERANZ_KCAL } ?: true
        val anpassung = (if (passt) profile.kcalAnpassung ?: 0 else 0).coerceAtLeast((bmr - geschaetzt).roundToInt().coerceAtMost(0))
        val tdee = geschaetzt + anpassung

        val breakdown = TdeeBreakdown(
            grundumsatz = bmr.roundToInt(),
            bmrFormel = formel,
            alltagsUmsatz = alltagsUmsatz.roundToInt(),
            schritteZuschlag = schritteZuschlag.roundToInt(),
            sportUmsatz = sportUmsatz.roundToInt(),
            gesamtumsatz = tdee.roundToInt(),
            verwendeterKfa = kfa,
            kfaGeschaetzt = kfaGemessen == null && kfaGeschaetzt != null,
            anpassung = anpassung,
        )

        val ziele = Ernaehrungsziel.entries.map { ziel ->
            zielEmpfehlung(ziel, tdee, gewicht, grundumsatz = bmr, trainingstageProWoche = trainingstageProWoche, anpassung = anpassung)
        }

        // Wasserbedarf: ~35 ml/kg Grundbedarf + ~0,5 l je Stunde Sport (auf den Tag umgelegt).
        val sportStundenProTag = activities.sumOf { it.stundenProWoche } / 7.0
        val wasser = (35.0 * gewicht + 500.0 * sportStundenProTag) / 1000.0

        return CalorieResult(
            tdee = breakdown,
            ziele = ziele,
            wasserbedarfLiter = (wasser * 10).roundToInt() / 10.0,
        )
    }

    private fun zielEmpfehlung(
        ziel: Ernaehrungsziel,
        tdee: Double,
        gewichtKg: Double,
        grundumsatz: Double,
        trainingstageProWoche: Int?,
        anpassung: Int,
    ): ZielEmpfehlung {
        val (kalorienFaktor, proteinProKg, fettProKg) = when (ziel) {
            Ernaehrungsziel.ERHALT -> Triple(1.0, 1.8, 1.0)
            Ernaehrungsziel.LEAN_BULK -> Triple(1.10, 2.0, 1.0)
            Ernaehrungsziel.CLEAN_BULK -> Triple(1.175, 2.0, 1.0)
            Ernaehrungsziel.CUT -> Triple(0.78, 2.4, 0.8)
            Ernaehrungsziel.MINI_CUT -> Triple(0.70, 2.5, 0.8)
            Ernaehrungsziel.RECOMP -> Triple(0.95, 2.4, 0.9)
        }
        // Eine Korrektur drückt nie unter den Grundumsatz; ein Ziel, das schon darunter liegt, wird nicht noch tiefer.
        val kalorien = (tdee * kalorienFaktor).coerceAtLeast(minOf((tdee - anpassung) * kalorienFaktor, grundumsatz))
        val protein = proteinProKg * gewichtKg
        val fett = fettProKg * gewichtKg
        // Rest der Kalorien geht in Kohlenhydrate (4 kcal/g Protein & KH, 9 kcal/g Fett).
        val kohlenhydrate = ((kalorien - protein * 4.0 - fett * 9.0) / 4.0).coerceAtLeast(0.0)
        return ZielEmpfehlung(
            ziel = ziel,
            kalorien = kalorien.roundToInt(),
            differenzZuTdee = (kalorien - tdee).roundToInt(),
            proteinGramm = protein.roundToInt(),
            fettGramm = fett.roundToInt(),
            kohlenhydrateGramm = kohlenhydrate.roundToInt(),
            tagesaufteilung = tagesaufteilung(kalorien, protein, fett, grundumsatz, trainingstageProWoche),
        )
    }

    /**
     * Trainingstag = Ziel + Δ·r/7, Ruhetag = Ziel − Δ·t/7 (t Trainings-, r Ruhetage): Der Wochenschnitt bleibt das
     * Ziel, der Unterschied beider Tage ist genau Δ. Fällt der Ruhetag unter den Grundumsatz, wird nicht aufgeteilt —
     * lieber ein einheitliches Ziel als ein Tag unter dem Minimum.
     */
    internal fun tagesaufteilung(
        zielKalorien: Double,
        proteinGramm: Double,
        fettGramm: Double,
        grundumsatz: Double,
        trainingstageProWoche: Int?,
    ): Tagesaufteilung? {
        val t = trainingstageProWoche ?: return null
        if (t !in 1..6) return null
        val r = 7 - t
        val training = zielKalorien + TAGESUNTERSCHIED_KCAL * r / 7.0
        val ruhe = zielKalorien - TAGESUNTERSCHIED_KCAL * t / 7.0
        if (ruhe < grundumsatz) return null
        fun kohlenhydrate(kalorien: Double) = ((kalorien - proteinGramm * 4.0 - fettGramm * 9.0) / 4.0).coerceAtLeast(0.0).roundToInt()
        return Tagesaufteilung(
            trainingstagKalorien = training.roundToInt(),
            trainingstagKohlenhydrate = kohlenhydrate(training),
            ruhetagKalorien = ruhe.roundToInt(),
            ruhetagKohlenhydrate = kohlenhydrate(ruhe),
        )
    }
}
