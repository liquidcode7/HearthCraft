package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.HohCookingSession
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.CookingSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.EncounterSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.GatheringSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.GardenBedDao
import com.liquidcode7.hearthcraft.data.db.dao.HohCookingSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.InventoryDao
import com.liquidcode7.hearthcraft.data.db.dao.PreparedFoodDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.lang.reflect.Proxy

private data class Saved(
    val food: List<PreparedFood> = emptyList(),
    val cooking: Map<Int, CookingSession> = emptyMap(),
    val hohCooking: HohCookingSession? = null,
    val encounters: Map<String, EncounterSession> = emptyMap(),
    val gathering: GatheringSession? = null,
    val beds: Map<Int, GardenBed> = emptyMap(),
    val ingredients: Map<Pair<String, Int>, InventoryItem> = emptyMap()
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
        private fun matches(f: PreparedFood, id: String, grade: Int) =
            f.recipeId == id && f.grade == grade

        private fun change(id: String, grade: Int, by: Int) {
            saved = saved.copy(food = saved.food.map {
                if (matches(it, id, grade)) it.copy(quantity = it.quantity + by) else it
            })
        }

        override fun observeAll(): Flow<List<PreparedFood>> = flowOf(saved.food)
        override suspend fun get(id: String, grade: Int) = saved.food.find { matches(it, id, grade) }
        override suspend fun getAllGradesOf(id: String) =
            saved.food.filter { it.recipeId == id }.sortedBy { it.grade }
        override suspend fun upsert(food: PreparedFood) {
            saved = saved.copy(food = saved.food.filterNot { matches(it, food.recipeId, food.grade) } + food)
        }
        override suspend fun addOne(id: String, grade: Int) = change(id, grade, by = 1)
        override suspend fun removeOne(id: String, grade: Int) = change(id, grade, by = -1)
        override suspend fun totalQuantity(id: String) = saved.food.filter { it.recipeId == id }.sumOf { it.quantity }
        override suspend fun deleteIfEmpty(id: String, grade: Int) {
            saved = saved.copy(food = saved.food.filterNot { matches(it, id, grade) && it.quantity <= 0 })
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

    private val ingredientDao = object : InventoryDao {
        private fun change(id: String, grade: Int, by: Int) {
            val item = saved.ingredients[id to grade] ?: return
            saved = saved.copy(ingredients = saved.ingredients + ((id to grade) to item.copy(quantity = item.quantity + by)))
        }
        override fun observeAll() = flowOf(saved.ingredients.values.toList())
        override suspend fun getAll() = saved.ingredients.values.toList()
        override suspend fun get(id: String, grade: Int) = saved.ingredients[id to grade]
        override suspend fun getAllGradesOf(id: String) = getAll().filter { it.ingredientId == id }.sortedBy { it.grade }
        override suspend fun totalQuantity(id: String) = getAllGradesOf(id).sumOf { it.quantity }
        override suspend fun upsert(item: InventoryItem) {
            saved = saved.copy(ingredients = saved.ingredients + ((item.ingredientId to item.grade) to item))
        }
        override suspend fun addQuantity(id: String, grade: Int, amount: Int) = change(id, grade, amount)
        override suspend fun removeQuantity(id: String, grade: Int, amount: Int) = change(id, grade, -amount)
        override suspend fun deleteIfEmpty(id: String, grade: Int) {
            if ((saved.ingredients[id to grade]?.quantity ?: 0) <= 0) saved = saved.copy(ingredients = saved.ingredients - (id to grade))
        }
    }

    val inventory = InventoryRepository(ingredientDao, foodDao, notUsedHere())
    val sessions = SessionRepository(
        gatheringDao, cookingDao, encounterDao, notUsedHere(), hohCookingDao, transactions
    )
    fun garden(player: PlayerRepository) = GardenRepository(bedDao, inventory, player, sessions, transactions)
}

/** A DAO the test never touches. Calling anything on it fails the test. */
private inline fun <reified T> notUsedHere(): T = Proxy.newProxyInstance(
    T::class.java.classLoader, arrayOf(T::class.java)
) { _, method, _ -> error("Test touched ${T::class.simpleName}.${method.name}") } as T
