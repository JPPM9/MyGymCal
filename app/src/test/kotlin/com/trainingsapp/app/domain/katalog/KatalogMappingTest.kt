package com.trainingsapp.app.domain.katalog

import com.trainingsapp.app.data.model.ExerciseCategory
import com.trainingsapp.app.data.model.Geraet
import com.trainingsapp.app.data.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KatalogMappingTest {

    private val eintrag = KatalogEintrag(
        id = "Barbell_Curl",
        name = "Barbell Curl",
        muscle = "biceps",
        equipment = "barbell",
        level = "beginner",
        instructions = listOf("Stand up straight.", "Curl the bar."),
    )

    @Test fun muskelnLandenInDenRichtigenGruppen() {
        assertEquals(KatalogMapping.Muskel(MuscleGroup.BRUST, null), KatalogMapping.muskel("chest"))
        assertEquals(KatalogMapping.Muskel(MuscleGroup.RUECKEN, "Latissimus"), KatalogMapping.muskel("lats"))
        assertEquals(KatalogMapping.Muskel(MuscleGroup.BEINE, "Gesäß"), KatalogMapping.muskel("glutes"))
        assertEquals(KatalogMapping.Muskel(MuscleGroup.SCHULTERN, "Nacken/Trapez"), KatalogMapping.muskel("traps"))
        assertEquals(KatalogMapping.Muskel(MuscleGroup.ARME, "Unterarme"), KatalogMapping.muskel("Forearms"))
        assertEquals(KatalogMapping.Muskel(MuscleGroup.BAUCH, null), KatalogMapping.muskel("abdominals"))
    }

    @Test fun unbekannterMuskelWirdGanzkoerper() {
        assertEquals(MuscleGroup.GANZKOERPER, KatalogMapping.muskel("something new").gruppe)
    }

    @Test fun geraeteWerdenAbgebildet() {
        assertEquals(KatalogMapping.Ausstattung(Geraet.LANGHANTEL, ExerciseCategory.FREIHANTEL), KatalogMapping.ausstattung("e-z curl bar"))
        assertEquals(KatalogMapping.Ausstattung(Geraet.KABELZUG, ExerciseCategory.KABELZUG), KatalogMapping.ausstattung("cable"))
        assertEquals(KatalogMapping.Ausstattung(Geraet.KOERPERGEWICHT, ExerciseCategory.EIGENGEWICHT), KatalogMapping.ausstattung("body only"))
        assertEquals(KatalogMapping.Ausstattung(Geraet.BAND, ExerciseCategory.SONSTIGES), KatalogMapping.ausstattung("bands"))
    }

    @Test fun fehlendesGeraetBleibtUnbekanntStattFalscherZuordnung() {
        assertNull(KatalogMapping.ausstattung(null).geraet)
        assertEquals(ExerciseCategory.SONSTIGES, KatalogMapping.ausstattung(null).kategorie)
    }

    @Test fun anleitungWirdNummeriert() {
        assertEquals("1. Stand up straight.\n2. Curl the bar.", KatalogMapping.anleitung(eintrag))
        assertNull(KatalogMapping.anleitung(eintrag.copy(instructions = emptyList())))
    }

    @Test fun uebungBehaeltKatalogIdUndEigenenNamen() {
        val uebung = KatalogMapping.zuUebung(eintrag, "  Langhantel-Curls ")
        assertEquals("Langhantel-Curls", uebung.name)
        assertEquals("Barbell_Curl", uebung.katalogId)
        assertEquals(MuscleGroup.ARME, uebung.muskelgruppe)
        assertEquals("Bizeps", uebung.untergruppe)
        assertEquals(Geraet.LANGHANTEL, uebung.geraet)
    }
}
