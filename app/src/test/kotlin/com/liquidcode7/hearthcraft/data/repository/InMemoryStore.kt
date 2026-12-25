package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.GrowingSlot
import com.liquidcode7.hearthcraft.data.db.HohCookingSession
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.CookingSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.EncounterSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.GatheringSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.GrowingSlotDao
import com.liquidcode7.hearthcraft.data.db.dao.HohCookingSessionDao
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
    val slots: Map<String, GrowingSlot> = emptyMap()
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
        private fun matches(f: PreparedFood, id: String, grade: Int, rank: Int) =
            f.recipeId == id && f.grade == grade && f.rank == rank

        private fun change(id: String, grade: Int, rank: Int, by: Int) {
            saved = saved.copy(food = saved.food.map {
                if (matches(it, id, grade, rank)) it.copy(quantity = it.quantity + by) else it
            })
        }

        override fun observeAll(): Flow<List<PreparedFood>> = flowOf(saved.food)
        override suspend fun get(id: String, grade: Int, rank: Int) = saved.food.find { matches(it, id, grade, rank) }
        override suspend fun getAllGradesOf(id: String) =
            saved.food.filter { it.recipeId == id }.sortedWith(compareBy({ it.grade }, { it.rank }))
        override suspend fun upsert(food: PreparedFood) {
            saved = saved.copy(food = saved.food.filterNot { matches(it, food.recipeId, food.grade, food.rank) } + food)
        }
        override suspend fun addOne(id: String, grade: Int, rank: Int) = change(id, grade, rank, by = 1)
        override suspend fun removeOne(id: String, grade: Int, rank: Int) = change(id, grade, rank, by = -1)
        override suspend fun totalQuantity(id: String) = saved.food.filter { it.recipeId == id }.sumOf { it.quantity }
        override suspend fun deleteIfEmpty(id: String, grade: Int, rank: Int) {
            saved = saved.copy(food = saved.food.filterNot { matches(it, id, grade, rank) && it.quantity <= 0 })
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

    private val slotDao = object : GrowingSlotDao {
        private fun change(id: String, how: (GrowingSlot) -> GrowingSlot) {
            val slot = saved.slots[id] ?: return
            saved = saved.copy(slots = saved.slots + (id to how(slot)))
        }
        override fun observe(id: String) = flowOf(saved.slots[id])
        override fun observeByType(type: String) = flowOf(saved.slots.values.filter { it.type == type })
        override suspend fun get(id: String) = saved.slots[id]
        override suspend fun upsert(slot: GrowingSlot) { saved = saved.copy(slots = saved.slots + (slot.id to slot)) }
        override suspend fun delete(id: String) { saved = saved.copy(slots = saved.slots - id) }
        override suspend fun setPendingResult(id: String, json: String) = change(id) { it.copy(pendingResultJson = json) }
        override suspend fun clearPendingResult(id: String) = change(id) { it.copy(pendingResultJson = null) }
        override suspend fun updatePlantedAt(id: String, ms: Long) = change(id) { it.copy(plantedAtMs = ms) }
    }

    val inventory = InventoryRepository(notUsedHere(), foodDao, notUsedHere())
    val sessions = SessionRepository(
        gatheringDao, cookingDao, notUsedHere(), encounterDao, notUsedHere(), hohCookingDao, transactions
    )
    val growing = GrowingRepository(slotDao, transactions)
}

/** A DAO the test never touches. Calling anything on it fails the test. */
private inline fun <reified T> notUsedHere(): T = Proxy.newProxyInstance(
    T::class.java.classLoader, arrayOf(T::class.java)
) { _, method, _ -> error("Test touched ${T::class.simpleName}.${method.name}") } as T
