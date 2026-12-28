package com.trainingsapp.app.ui.feature

import androidx.lifecycle.SavedStateHandle
import com.trainingsapp.app.data.model.BodyMetricEntry
import com.trainingsapp.app.data.model.Ernaehrungsziel
import com.trainingsapp.app.data.model.UserProfile
import com.trainingsapp.app.data.repository.BodyMetricRepository
import com.trainingsapp.app.data.repository.UserProfileRepository
import com.trainingsapp.app.ui.feature.bodymetrics.edit.BodyMetricEditViewModel
import com.trainingsapp.app.ui.feature.calories.CaloriesForm
import com.trainingsapp.app.ui.feature.calories.CaloriesViewModel
import java.lang.reflect.Proxy
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Zwei Fehler, bei denen die App still Daten überschrieben hat. */
@OptIn(ExperimentalCoroutinesApi::class)
class AuditBefundeTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Für Repositorys, von denen hier nur leere Listen gebraucht werden. */
    private inline fun <reified T> leer(): T = Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, methode, _ ->
        if (methode.returnType == Flow::class.java) flowOf(emptyList<Any>()) else error("nicht erwartet: ${methode.name}")
    } as T

    private class Koerperdaten(vararg eintraege: BodyMetricEntry) : BodyMetricRepository {
        val zeilen = eintraege.associateBy { it.id }.toMutableMap()
        override fun observeAll() = flowOf(zeilen.values.toList())
        override fun observeLatest() = flowOf(zeilen.values.maxByOrNull { it.datum })
        override suspend fun getForDate(datum: LocalDate) = zeilen.values.firstOrNull { it.datum == datum }
        override suspend fun getById(id: Long) = zeilen[id]
        override suspend fun upsert(entry: BodyMetricEntry): Long {
            val id = entry.id.takeIf { it > 0 } ?: (zeilen.keys.maxOrNull() ?: 0L) + 1
            zeilen[id] = entry.copy(id = id)
            return id
        }
        override suspend fun delete(entry: BodyMetricEntry) { zeilen.remove(entry.id) }
        override suspend fun importBatch(entries: List<BodyMetricEntry>) = 0
    }

    private val heute = LocalDate.now()
    private val gestern = heute.minusDays(1)

    @Test
    fun `Datumswechsel verschiebt den Eintrag von heute nicht`() = runTest(dispatcher) {
        val daten = Koerperdaten(BodyMetricEntry(id = 1, datum = heute, gewichtKg = 80.0))
        val viewModel = BodyMetricEditViewModel(daten, SavedStateHandle())
        advanceUntilIdle()

        viewModel.onDatumChange(gestern)
        advanceUntilIdle()
        assertEquals("", viewModel.uiState.value.form.gewicht)
        viewModel.updateForm { it.copy(gewicht = "81") }
        viewModel.save()
        advanceUntilIdle()

        assertEquals(mapOf(heute to 80.0, gestern to 81.0), daten.zeilen.values.associate { it.datum to it.gewichtKg })
    }

    @Test
    fun `Ein geöffneter Eintrag lässt sich weiter auf einen freien Tag verlegen`() = runTest(dispatcher) {
        val belegt = heute.minusDays(2)
        val daten = Koerperdaten(BodyMetricEntry(id = 1, datum = heute, gewichtKg = 80.0), BodyMetricEntry(id = 2, datum = belegt, gewichtKg = 82.0))
        val viewModel = BodyMetricEditViewModel(daten, SavedStateHandle(mapOf("entryId" to 1L)))
        advanceUntilIdle()

        // Auch nach einem Umweg über einen belegten Tag und zurück.
        for (tag in listOf(belegt, heute, gestern)) {
            viewModel.onDatumChange(tag)
            advanceUntilIdle()
        }
        viewModel.save()
        advanceUntilIdle()

        assertEquals(mapOf(belegt to 82.0, gestern to 80.0), daten.zeilen.values.associate { it.datum to it.gewichtKg })
    }

    private class Profil(start: UserProfile) : UserProfileRepository {
        val stand = MutableStateFlow<UserProfile?>(start)
        override fun observeProfile() = stand
        override fun observeActivities() = flowOf(emptyList<com.trainingsapp.app.data.model.ActivityEntry>())
        var speichernDarf = CompletableDeferred(Unit)
        override suspend fun saveProfile(profile: UserProfile) {
            speichernDarf.await()
            stand.value = profile
        }
        override suspend fun saveTrainingProfile(training: com.trainingsapp.app.data.model.TrainingProfile) {}
        override suspend fun saveKalorienAnpassung(kcal: Int?, seit: LocalDate?, basis: Int?) {}
        override suspend fun upsertActivity(entry: com.trainingsapp.app.data.model.ActivityEntry) {}
        override suspend fun deleteActivity(entry: com.trainingsapp.app.data.model.ActivityEntry) {}
    }

    private fun TestScope.rechner(profil: Profil): CaloriesViewModel {
        val viewModel = CaloriesViewModel(profil, Koerperdaten(), leer(), leer(), leer(), leer(), backgroundScope)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `Zurück im Rechner zeigt importierte und gelöschte Daten`() = runTest(dispatcher) {
        val profil = Profil(UserProfile(gewichtKg = 80.0))
        val viewModel = rechner(profil)

        profil.stand.value = UserProfile(gewichtKg = 70.0)
        viewModel.aktualisiereDatum()
        advanceUntilIdle()
        assertEquals("70", viewModel.uiState.value.form.gewicht)

        profil.stand.value = null
        viewModel.aktualisiereDatum()
        advanceUntilIdle()
        assertEquals(CaloriesForm(), viewModel.uiState.value.form)
    }

    @Test
    fun `Zurück im Rechner behält ein Ziel, das gerade gespeichert wird`() = runTest(dispatcher) {
        val profil = Profil(UserProfile(gewichtKg = 80.0))
        val viewModel = rechner(profil)

        profil.speichernDarf = CompletableDeferred()
        viewModel.onZielAuswaehlen(Ernaehrungsziel.CUT)
        viewModel.aktualisiereDatum()
        advanceUntilIdle()
        profil.speichernDarf.complete(Unit)
        advanceUntilIdle()

        assertEquals(Ernaehrungsziel.CUT, viewModel.uiState.value.form.aktivesZiel)
        assertEquals(Ernaehrungsziel.CUT, profil.stand.value?.aktivesZiel)
    }

    @Test
    fun `Zurück im Rechner schreibt eine halbe Eingabe nicht um`() = runTest(dispatcher) {
        val viewModel = rechner(Profil(UserProfile(gewichtKg = 80.0)))

        viewModel.updateForm { it.copy(gewicht = "71,") }
        advanceUntilIdle()
        viewModel.aktualisiereDatum()
        advanceUntilIdle()

        assertEquals("71,", viewModel.uiState.value.form.gewicht)
    }
}
