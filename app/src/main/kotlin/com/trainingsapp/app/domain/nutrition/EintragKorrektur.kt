package com.trainingsapp.app.domain.nutrition

import com.trainingsapp.app.data.model.EssensEintrag
import com.trainingsapp.app.data.model.Lebensmittel
import com.trainingsapp.app.data.model.Mahlzeit
import com.trainingsapp.app.data.model.Menge
import com.trainingsapp.app.data.model.Mengen
import com.trainingsapp.app.data.model.Naehrwerte
import java.time.LocalDate

/** Korrekturen an bestehenden Tagebuch-Einträgen und an eigenen Lebensmitteln — reine Funktionen. */
object EintragKorrektur {

    /** Nährwerte je 100 g, so wie der Eintrag sie festgehalten hat; null bei „Schnell-Kalorien“ (ohne Menge). */
    fun je100g(eintrag: EssensEintrag): Naehrwerte? =
        eintrag.gramm.takeIf { it > 0 }?.let { eintrag.naehrwerte * (100.0 / it) }

    /**
     * Das Lebensmittel, mit dem sich die Menge eines Eintrags neu berechnen lässt. Die Nährwerte je 100 g stammen aus dem
     * Eintrag selbst — eine spätere Änderung am Lebensmittel soll beim Korrigieren der Menge nicht still mitwandern.
     * Die Portion kommt vom gespeicherten Lebensmittel, sonst aus dem Eintrag (z. B. 2 Stück = 110 g → 1 Stück = 55 g).
     */
    fun rechenbasis(eintrag: EssensEintrag, gespeichert: Lebensmittel?): Lebensmittel? {
        val werte = je100g(eintrag) ?: return null
        val portionAusEintrag = eintrag.einheit.takeIf { it != Mengen.GRAMM && it != Mengen.MILLILITER && eintrag.menge > 0 }
        val portionName = gespeichert?.portionName ?: portionAusEintrag
        val portionGramm = gespeichert?.portionGramm ?: portionAusEintrag?.let { eintrag.gramm / eintrag.menge }
        return Lebensmittel(
            id = eintrag.lebensmittelId ?: 0,
            name = eintrag.name,
            je100g = werte,
            portionName = portionName?.takeIf { portionGramm != null },
            portionGramm = portionGramm?.takeIf { portionName != null },
            quelle = gespeichert?.quelle ?: com.trainingsapp.app.data.model.LebensmittelQuelle.EIGEN,
            katalogId = gespeichert?.katalogId,
        )
    }

    /** Eintrag mit neuer Menge, Mahlzeit und Tag. Null, wenn die Einheit zur Rechenbasis nicht passt. */
    fun mitNeuerMenge(
        eintrag: EssensEintrag,
        basis: Lebensmittel,
        menge: Menge,
        mahlzeit: Mahlzeit,
        datum: LocalDate,
    ): EssensEintrag? {
        val neu = Tagebuch.eintrag(basis, menge, mahlzeit, datum) ?: return null
        return neu.copy(id = eintrag.id, lebensmittelId = eintrag.lebensmittelId, erstelltAm = eintrag.erstelltAm)
    }

    /** „Schnell-Kalorien“ korrigieren: kcal, Mahlzeit und Tag; eingetragene Makros bleiben. */
    fun schnellKalorienNeu(eintrag: EssensEintrag, kcal: Double, mahlzeit: Mahlzeit, datum: LocalDate): EssensEintrag =
        eintrag.copy(naehrwerte = eintrag.naehrwerte.copy(kcal = kcal), mahlzeit = mahlzeit, datum = datum)

    /**
     * Ein bestehender Eintrag mit den korrigierten Werten eines eigenen Lebensmittels: gleiche Menge, neue Nährwerte
     * und neuer Name. Ändert sich die Portionsgröße, bleibt die eingetragene Stückzahl und die Grammzahl wird neu berechnet.
     */
    fun mitKorrigiertemLebensmittel(eintrag: EssensEintrag, lebensmittel: Lebensmittel): EssensEintrag {
        val gramm = when (eintrag.einheit) {
            Mengen.GRAMM, Mengen.MILLILITER -> eintrag.gramm
            lebensmittel.portionName -> lebensmittel.portionGramm?.let { eintrag.menge * it } ?: eintrag.gramm
            else -> eintrag.gramm
        }
        return eintrag.copy(
            name = lebensmittel.name,
            gramm = gramm,
            naehrwerte = Tagebuch.fuerMenge(lebensmittel.je100g, gramm),
        )
    }
}
