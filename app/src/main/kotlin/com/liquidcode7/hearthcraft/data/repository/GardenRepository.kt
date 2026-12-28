package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.GardenBedDao
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.growingMinutes
import com.liquidcode7.hearthcraft.data.model.nextBedPrice
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GardenRepository @Inject constructor(
    private val dao: GardenBedDao,
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val transactions: Transactions
) {
    fun observeBeds(): Flow<List<GardenBed>> = dao.observeAll()

    /** A new game begins with one bed, and nothing in it. */
    suspend fun digFirstBed() {
        dao.upsert(GardenBed(id = 0))
    }

    /** Puts a crop in a bed, in place of whatever was there. Does nothing without a clipping of it. [timer] is how long a wait really runs, for Test mode. */
    suspend fun plant(garden: Garden, bedId: Int, ingredientId: String, now: Long = System.currentTimeMillis(), timer: (Long) -> Long = { it }): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        val bed = dao.get(bedId) ?: return@run false
        if (ingredientId !in state.cuttings || bed.ingredientId == ingredientId) return@run false
        val growingMs = growingMinutes(garden, ingredientId, bed.lastCropId) * 60_000L
        dao.upsert(bed.copy(ingredientId = ingredientId, readyAt = now + timer(growingMs)))
        true
    }

    /** Brings in a ripe bed and returns what was growing there, or null if it isn't ready. That leaves the bed bare. */
    suspend fun harvest(garden: Garden, bedId: Int, now: Long = System.currentTimeMillis()): String? = transactions.run {
        val bed = dao.get(bedId) ?: return@run null
        val ingredientId = bed.ingredientId ?: return@run null
        if (now < bed.readyAt) return@run null
        inventory.addIngredient(ingredientId, garden.harvest)
        dao.upsert(GardenBed(bedId, lastCropId = ingredientId))
        ingredientId
    }

    suspend fun buyBed(garden: Garden): Boolean = transactions.run {
        val beds = dao.getAll().size
        val price = nextBedPrice(garden, beds) ?: return@run false
        if (!player.spendMoney(price)) return@run false
        dao.upsert(GardenBed(id = beds))
        true
    }
}
