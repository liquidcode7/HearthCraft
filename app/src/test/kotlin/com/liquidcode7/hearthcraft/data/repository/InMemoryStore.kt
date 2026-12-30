package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.dao.CombatReportDao
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.HohCookingSession
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PackedMeal
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.CookingSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.EncounterSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.GatheringSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.GardenBedDao
import com.liquidcode7.hearthcraft.data.db.dao.HohCookingSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.InventoryDao
import com.liquidcode7.hearthcraft.data.db.dao.PackedMealDao
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.db.dao.PipeWeedDao
import com.liquidcode7.hearthcraft.data.db.dao.PreparedFoodDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.lang.reflect.Proxy

private data class Saved(
    val food: List<PreparedFood> = emptyList(),
    val packed: Map<String, PackedMeal> = emptyMap(),
    val cooking: Map<Int, CookingSession> = emptyMap(),
    val hohCooking: HohCookingSession? = null,
    val encounters: Map<String, EncounterSession> = emptyMap(),
    val gathering: GatheringSession? = null,
    val beds: Map<Int, GardenBed> = emptyMap(),
    val leafBeds: Map<Int, LeafBed> = emptyMap(),
    val leafJars: Map<Int, LeafJar> = emptyMap(),
    val ingredients: Map<String, InventoryItem> = emptyMap()
)

/**
 * Stands in for the database. Everything saved is one immutable value, so undoing a
 * failed transaction is just putting the old value back. That's what Room does on a
 * device, and an exception inside a transaction stands in for the app dying there.
 */
class InMemoryStore {
    private var saved = Saved()

    val transactions = object : Transactions {
        override suspend fun <T> run(block: suspend () -> T): T {
            val before = saved
            return try {
                block()
            } catch (e: Throwable) {
                saved = before
                throw e
            }
        }
    }

    private val foodDao = object : PreparedFoodDao {
        private fun matches(f: PreparedFood, id: String, grade: Int, extras: String) =
            f.recipeId == id && f.grade == grade && f.extras == extras

        private fun change(id: String, grade: Int, extras: String, by: Int) {
            saved = saved.copy(food = saved.food.map {
                if (matches(it, id, grade, extras)) it.copy(quantity = it.quantity + by) else it
            })
        }

        override fun observeAll(): Flow<List<PreparedFood>> = flowOf(saved.food)
        override suspend fun get(id: String, grade: Int, extras: String) = saved.food.find { matches(it, id, grade, extras) }
        override suspend fun getAllGradesOf(id: String) =
            saved.food.filter { it.recipeId == id }.sortedBy { it.grade }
        override suspend fun upsert(food: PreparedFood) {
            saved = saved.copy(food = saved.food.filterNot { matches(it, food.recipeId, food.grade, food.extras) } + food)
        }
        override suspend fun addOne(id: String, grade: Int, extras: String) = change(id, grade, extras, by = 1)
        override suspend fun removeOne(id: String, grade: Int, extras: String) = change(id, grade, extras, by = -1)
        override suspend fun totalQuantity(id: String) = saved.food.filter { it.recipeId == id }.sumOf { it.quantity }
        override suspend fun deleteIfEmpty(id: String, grade: Int, extras: String) {
            saved = saved.copy(food = saved.food.filterNot { matches(it, id, grade, extras) && it.quantity <= 0 })
        }
    }

    private val cookingDao = object : CookingSessionDao {
        override suspend fun start(session: CookingSession) {
            saved = saved.copy(cooking = saved.cooking + (session.id to session))
        }
        override fun observeSlot(slot: Int) = flowOf(saved.cooking[slot])
        override suspend fun getSlot(slot: Int) = saved.cooking[slot]
        override suspend fun clearSlot(slot: Int) { saved = saved.copy(cooking = saved.cooking - slot) }
    }

    private val hohCookingDao = object : HohCookingSessionDao {
        override suspend fun start(session: HohCookingSession) { saved = saved.copy(hohCooking = session) }
        override fun observe() = flowOf(saved.hohCooking)
        override suspend fun get() = saved.hohCooking
        override suspend fun clear() { saved = saved.copy(hohCooking = null) }
    }

    private val encounterDao = object : EncounterSessionDao {
        override suspend fun upsert(session: EncounterSession) {
            saved = saved.copy(encounters = saved.encounters + (session.bandId to session))
        }
        override fun observe(bandId: String) = flowOf(saved.encounters[bandId])
        override suspend fun get(bandId: String) = saved.encounters[bandId]
        override suspend fun clear(bandId: String) { saved = saved.copy(encounters = saved.encounters - bandId) }
    }

    private val gatheringDao = object : GatheringSessionDao {
        override fun observe() = flowOf(saved.gathering)
        override suspend fun get() = saved.gathering
        override suspend fun start(session: GatheringSession) { saved = saved.copy(gathering = session) }
        override suspend fun clear() { saved = saved.copy(gathering = null) }
        override suspend fun setPendingResult(json: String) {
            saved = saved.copy(gathering = saved.gathering?.copy(pendingResultJson = json))
        }
        override suspend fun clearPendingResult() {
            saved = saved.copy(gathering = saved.gathering?.copy(pendingResultJson = null))
        }
    }

    private val bedDao = object : GardenBedDao {
        override fun observeAll() = flowOf(saved.beds.values.toList())
        override suspend fun getAll() = saved.beds.values.toList()
        override suspend fun get(id: Int) = saved.beds[id]
        override suspend fun upsert(bed: GardenBed) { saved = saved.copy(beds = saved.beds + (bed.id to bed)) }
    }

    private val pipeWeedDao = object : PipeWeedDao {
        override fun observeBeds() = flowOf(saved.leafBeds.values.toList())
        override suspend fun beds() = saved.leafBeds.values.toList()
        override suspend fun saveBed(bed: LeafBed) { saved = saved.copy(leafBeds = saved.leafBeds + (bed.id to bed)) }
        override fun observeJars() = flowOf(saved.leafJars.values.toList())
        override suspend fun jars() = saved.leafJars.values.toList()
        override suspend fun saveJar(jar: LeafJar) { saved = saved.copy(leafJars = saved.leafJars + (jar.id to jar)) }
        override suspend fun removeJar(id: Int) { saved = saved.copy(leafJars = saved.leafJars - id) }
    }

    private val ingredientDao = object : InventoryDao {
        private fun change(id: String, by: Int) {
            val item = saved.ingredients[id] ?: return
            saved = saved.copy(ingredients = saved.ingredients + (id to item.copy(quantity = item.quantity + by)))
        }
        override fun observeAll() = flowOf(saved.ingredients.values.toList())
        override suspend fun getAll() = saved.ingredients.values.toList()
        override suspend fun get(id: String) = saved.ingredients[id]
        override suspend fun upsert(item: InventoryItem) {
            saved = saved.copy(ingredients = saved.ingredients + (item.ingredientId to item))
        }
        override suspend fun addQuantity(id: String, amount: Int) = change(id, amount)
        override suspend fun removeQuantity(id: String, amount: Int) = change(id, -amount)
        override suspend fun deleteIfEmpty(id: String) {
            if ((saved.ingredients[id]?.quantity ?: 0) <= 0) saved = saved.copy(ingredients = saved.ingredients - id)
        }
    }

    private val packedDao = object : PackedMealDao {
        override fun observeAll() = flowOf(saved.packed.values.toList())
        override suspend fun upsert(meal: PackedMeal) { saved = saved.copy(packed = saved.packed + (meal.memberId to meal)) }
        override suspend fun remove(memberId: String) { saved = saved.copy(packed = saved.packed - memberId) }
    }

    val inventory = InventoryRepository(ingredientDao, foodDao, notUsedHere(), packedDao)
    val sessions = SessionRepository(
        gatheringDao, cookingDao, encounterDao, notUsedHere(), hohCookingDao, transactions
    )
    fun pipeWeed(player: PlayerRepository) = PipeWeedRepository(pipeWeedDao, player, transactions)
    fun inn(player: PlayerRepository) = InnRepository(inventory, player, transactions)
    var report: CombatReport? = null
    private val reportDao = object : CombatReportDao {
        override suspend fun upsert(report: CombatReport) { this@InMemoryStore.report = report }
        override suspend fun get(bandId: String) = report
        override fun observe(bandId: String) = flowOf(report)
        override suspend fun clear(bandId: String) { report = null }
    }
    val combat = CombatRepository(reportDao)
    fun brewery(player: PlayerRepository) = AleRepository(inventory, player, combat, transactions)
    fun garden(player: PlayerRepository) = GardenRepository(bedDao, inventory, player, transactions)
}

/** A DAO the test never touches. Calling anything on it fails the test. */
private inline fun <reified T> notUsedHere(): T = Proxy.newProxyInstance(
    T::class.java.classLoader, arrayOf(T::class.java)
) { _, method, _ -> error("Test touched ${T::class.simpleName}.${method.name}") } as T
