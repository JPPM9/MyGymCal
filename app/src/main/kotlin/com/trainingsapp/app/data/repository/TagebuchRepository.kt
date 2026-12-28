package com.trainingsapp.app.data.repository

import com.trainingsapp.app.domain.nutrition.EintragKorrektur
import com.trainingsapp.app.data.local.AppDatabase
import androidx.room.withTransaction
import com.trainingsapp.app.data.model.TagesSumme
import com.trainingsapp.app.data.local.dao.FoodEntryDao
import com.trainingsapp.app.data.local.dao.FoodItemDao
import com.trainingsapp.app.data.local.entity.FoodEntryEntity
import com.trainingsapp.app.data.local.entity.FoodItemEntity
import com.trainingsapp.app.data.model.EssensEintrag
import com.trainingsapp.app.data.model.Lebensmittel
import com.trainingsapp.app.data.model.Naehrwerte
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

interface TagebuchRepository {
    fun observeEintraege(datum: LocalDate): Flow<List<EssensEintrag>>
    fun observeZuletzt(limit: Int = 200): Flow<List<EssensEintrag>>
    fun observeLebensmittel(): Flow<List<Lebensmittel>>

    /** Eine Summe je Tag mit Einträgen, ältester zuerst — Grundlage der Kalorien-Statistik. */
    fun observeTagessummen(): Flow<List<TagesSumme>>

    suspend fun fuegeEintragHinzu(eintrag: EssensEintrag): Long

    /** Legt einen gelöschten Eintrag mit seiner alten ID wieder an („Rückgängig“). */
    suspend fun stelleEintragWiederHer(eintrag: EssensEintrag)
    suspend fun loescheEintrag(id: Long)

    /** Speichert ein Lebensmittel. Bei [Lebensmittel.katalogId] gibt es nie zwei Zeilen: die vorhandene wird geliefert. */
    suspend fun speichereLebensmittel(lebensmittel: Lebensmittel): Lebensmittel
    suspend fun loescheLebensmittel(id: Long)
    suspend fun setzeFavorit(id: Long, favorit: Boolean)

    /** Merkt sich Portion und zuletzt benutzte Einheit eines gespeicherten Lebensmittels. */
    suspend fun merkeEinheiten(id: Long, portionName: String?, portionGramm: Double?, standardEinheit: String?)

    suspend fun lebensmittel(id: Long): Lebensmittel?

    /** Ersetzt einen bestehenden Eintrag (gleiche ID) — für Korrekturen von Menge, Mahlzeit oder Tag. */
    suspend fun aktualisiereEintrag(eintrag: EssensEintrag)

    /** Wie viele Tagebuch-Einträge ein gespeichertes Lebensmittel nutzen. */
    suspend fun anzahlEintraege(lebensmittelId: Long): Int

    /**
     * Speichert ein korrigiertes eigenes Lebensmittel. Mit [eintraegeMitkorrigieren] übernehmen auch alle bisherigen
     * Einträge die neuen Werte und den neuen Namen — beides in einem Schritt, damit Tagebuch und Statistik stimmen.
     */
    suspend fun aktualisiereLebensmittel(lebensmittel: Lebensmittel, eintraegeMitkorrigieren: Boolean)
}

class OfflineTagebuchRepository @Inject constructor(
    private val database: AppDatabase,
    private val foodItemDao: FoodItemDao,
    private val foodEntryDao: FoodEntryDao,
) : TagebuchRepository {

    override fun observeEintraege(datum: LocalDate): Flow<List<EssensEintrag>> =
        foodEntryDao.observeForDate(datum).map { liste -> liste.map { it.asModel() } }

    override fun observeZuletzt(limit: Int): Flow<List<EssensEintrag>> =
        foodEntryDao.observeRecent(limit).map { liste -> liste.map { it.asModel() } }

    override fun observeTagessummen(): Flow<List<TagesSumme>> = foodEntryDao.observeTagessummen().map { zeilen ->
        zeilen.map { TagesSumme(it.datum, Naehrwerte(it.kcal, it.protein, it.fett, it.kh), it.eintraege, it.mitLebensmittel > 0) }
    }

    override fun observeLebensmittel(): Flow<List<Lebensmittel>> =
        foodItemDao.observeAll().map { liste -> liste.map { it.asModel() } }

    override suspend fun fuegeEintragHinzu(eintrag: EssensEintrag): Long = foodEntryDao.insert(eintrag.asEntity())

    override suspend fun stelleEintragWiederHer(eintrag: EssensEintrag) {
        foodEntryDao.insert(eintrag.asEntity())
    }

    override suspend fun loescheEintrag(id: Long) = foodEntryDao.delete(id)

    override suspend fun speichereLebensmittel(lebensmittel: Lebensmittel): Lebensmittel {
        lebensmittel.katalogId?.let { schluessel ->
            foodItemDao.getByKatalogId(schluessel)?.let { return it.asModel() }
        }
        return if (lebensmittel.id == 0L) {
            lebensmittel.copy(id = foodItemDao.insert(lebensmittel.asEntity()))
        } else {
            foodItemDao.update(lebensmittel.asEntity())
            lebensmittel
        }
    }

    override suspend fun loescheLebensmittel(id: Long) = foodItemDao.delete(id)

    override suspend fun setzeFavorit(id: Long, favorit: Boolean) = foodItemDao.setFavorit(id, favorit)

    override suspend fun merkeEinheiten(id: Long, portionName: String?, portionGramm: Double?, standardEinheit: String?) =
        foodItemDao.aktualisiereEinheiten(id, portionName, portionGramm, standardEinheit)

    override suspend fun lebensmittel(id: Long): Lebensmittel? = foodItemDao.getById(id)?.asModel()

    override suspend fun aktualisiereEintrag(eintrag: EssensEintrag) = foodEntryDao.update(eintrag.asEntity())

    override suspend fun anzahlEintraege(lebensmittelId: Long): Int = foodEntryDao.countForFood(lebensmittelId)

    override suspend fun aktualisiereLebensmittel(lebensmittel: Lebensmittel, eintraegeMitkorrigieren: Boolean) {
        database.withTransaction {
            foodItemDao.update(lebensmittel.asEntity())
            if (eintraegeMitkorrigieren) {
                val korrigiert = foodEntryDao.getForFood(lebensmittel.id)
                    .map { EintragKorrektur.mitKorrigiertemLebensmittel(it.asModel(), lebensmittel).asEntity() }
                foodEntryDao.updateAll(korrigiert)
            }
        }
    }
}

internal fun FoodItemEntity.asModel() = Lebensmittel(
    id = id,
    name = name,
    je100g = Naehrwerte(kcal100, protein100, fett100, kh100),
    ballaststoffe100g = ballast100,
    zucker100g = zucker100,
    portionGramm = portionGramm,
    portionName = portionName,
    standardEinheit = standardEinheit,
    quelle = quelle,
    katalogId = katalogId,
    istFavorit = istFavorit,
)

internal fun Lebensmittel.asEntity() = FoodItemEntity(
    id = id,
    name = name,
    kcal100 = je100g.kcal,
    protein100 = je100g.protein,
    fett100 = je100g.fett,
    kh100 = je100g.kohlenhydrate,
    ballast100 = ballaststoffe100g,
    zucker100 = zucker100g,
    portionGramm = portionGramm,
    portionName = portionName,
    standardEinheit = standardEinheit,
    quelle = quelle,
    katalogId = katalogId,
    istFavorit = istFavorit,
)

internal fun FoodEntryEntity.asModel() = EssensEintrag(
    id = id,
    datum = datum,
    mahlzeit = mahlzeit,
    lebensmittelId = foodId,
    name = name,
    gramm = gramm,
    menge = if (menge > 0) menge else gramm,
    einheit = einheit,
    naehrwerte = Naehrwerte(kcal, protein, fett, kh),
    erstelltAm = erstelltAm,
)

internal fun EssensEintrag.asEntity() = FoodEntryEntity(
    id = id,
    datum = datum,
    mahlzeit = mahlzeit,
    foodId = lebensmittelId,
    name = name,
    gramm = gramm,
    menge = menge,
    einheit = einheit,
    kcal = naehrwerte.kcal,
    protein = naehrwerte.protein,
    fett = naehrwerte.fett,
    kh = naehrwerte.kohlenhydrate,
    erstelltAm = erstelltAm,
)
