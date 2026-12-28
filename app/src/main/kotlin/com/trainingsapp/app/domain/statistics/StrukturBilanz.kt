package com.trainingsapp.app.domain.statistics

import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.data.model.Exercise
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.data.model.SetEntry
import java.time.Duration
import java.time.Instant

enum class Bewegungsmuster { DRUECKEN, ZIEHEN, BEINE, SONSTIGE }

/** Zählende Sätze der letzten [tage] Tage nach Bewegungsmuster — Grundlage der Strukturbilanz. */
data class StrukturBilanz(
    val tage: Int,
    val druecken: Int,
    val ziehen: Int,
    val beine: Int,
) {
    val oberkoerper: Int get() = druecken + ziehen
    val hatDaten: Boolean get() = druecken + ziehen + beine > 0

    /** Auffälligkeiten als Satz mit Zahlen — leer, solange das Verhältnis unauffällig oder die Datenlage dünn ist. */
    val hinweise: List<String>
        get() = buildList {
            if (oberkoerper >= MIN_SAETZE) {
                val mehr = maxOf(druecken, ziehen)
                val weniger = minOf(druecken, ziehen)
                if (mehr >= weniger * AUFFAELLIG_FAKTOR) {
                    val ueberwiegt = if (druecken > ziehen) tr("Drücken", "Push") else tr("Ziehen", "Pull")
                    add(tr("$ueberwiegt überwiegt: $druecken Sätze Drücken zu $ziehen Sätze Ziehen in den letzten $tage Tagen.", "$ueberwiegt dominates: push to pull sets $druecken : $ziehen in the last $tage days."))
                }
            }
            if (oberkoerper >= MIN_SAETZE && beine * 2 < oberkoerper) {
                add(tr("Beine bekommen weniger als halb so viele Sätze wie der Oberkörper ($beine zu $oberkoerper).", "Legs get less than half as many sets as the upper body ($beine to $oberkoerper)."))
            }
        }

    companion object {
        /** Unter dieser Satzzahl sagt ein Verhältnis zu wenig aus. */
        const val MIN_SAETZE = 12
        const val AUFFAELLIG_FAKTOR = 1.5
    }
}

/**
 * Teilt Übungen in Drücken, Ziehen und Beine ein. Grundlage ist die Muskelgruppe, bei Armen und Schultern
 * die Untergruppe: Trizeps drückt, Bizeps zieht; hintere Schulter und Trapez ziehen. Bauch, Ganzkörper und
 * Übungen ohne passende Untergruppe bleiben außen vor — lieber nichts zuordnen als falsch zählen.
 */
object StrukturBilanzRechner {

    const val STANDARD_TAGE = 28

    private val ZIEH_SCHULTER = setOf("hintere schulter", "nacken/trapez")

    fun muster(uebung: Exercise): Bewegungsmuster {
        val untergruppe = uebung.untergruppe?.trim()?.lowercase()
        return when (uebung.muskelgruppe) {
            MuscleGroup.BRUST -> Bewegungsmuster.DRUECKEN
            MuscleGroup.RUECKEN -> Bewegungsmuster.ZIEHEN
            MuscleGroup.SCHULTERN -> if (untergruppe in ZIEH_SCHULTER) Bewegungsmuster.ZIEHEN else Bewegungsmuster.DRUECKEN
            MuscleGroup.ARME -> when (untergruppe) {
                "trizeps" -> Bewegungsmuster.DRUECKEN
                "bizeps" -> Bewegungsmuster.ZIEHEN
                // Eigene Übungen haben oft keine Untergruppe — dann entscheidet der Name.
                else -> musterAusName(uebung.name)
            }
            MuscleGroup.BEINE -> Bewegungsmuster.BEINE
            MuscleGroup.BAUCH, MuscleGroup.GANZKOERPER -> Bewegungsmuster.SONSTIGE
        }
    }

    private fun musterAusName(name: String): Bewegungsmuster {
        val n = name.lowercase()
        return when {
            "trizeps" in n || "dip" in n || "french" in n || "skull" in n -> Bewegungsmuster.DRUECKEN
            "bizeps" in n || "curl" in n -> Bewegungsmuster.ZIEHEN
            else -> Bewegungsmuster.SONSTIGE
        }
    }

    fun berechne(
        sets: List<SetEntry>,
        uebungen: Map<Long, Exercise>,
        jetzt: Instant = Instant.now(),
        tage: Int = STANDARD_TAGE,
    ): StrukturBilanz {
        val grenze = jetzt.minus(Duration.ofDays(tage.toLong()))
        val jeMuster = sets
            .filter { it.satzTyp.zaehltFuerVolumen && it.timestamp.isAfter(grenze) && !it.timestamp.isAfter(jetzt) }
            .mapNotNull { satz -> uebungen[satz.exerciseId]?.let(::muster) }
            .groupingBy { it }
            .eachCount()
        return StrukturBilanz(
            tage = tage,
            druecken = jeMuster[Bewegungsmuster.DRUECKEN] ?: 0,
            ziehen = jeMuster[Bewegungsmuster.ZIEHEN] ?: 0,
            beine = jeMuster[Bewegungsmuster.BEINE] ?: 0,
        )
    }
}
