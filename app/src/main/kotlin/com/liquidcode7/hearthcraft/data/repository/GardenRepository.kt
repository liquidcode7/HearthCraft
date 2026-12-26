package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.GardenBedDao
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.nextBedPrice
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GardenRepository @Inject constructor(
    private val dao: GardenBedDao,
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val sessions: SessionRepository,
    private val transactions: Transactions
) {
    fun observeBeds(): Flow<List<GardenBed>> = dao.observeAll()

    /** A new game begins with one bed, already planted. */
    suspend fun plantFirstBed(garden: Garden) {
        dao.upsert(GardenBed(id = 0, garden.startingCrop, readyAt = garden.stopsToGrow))
    }

    /** Puts a crop in a bed, in place of whatever was there. Does nothing without a clipping of it. */
    suspend fun plant(garden: Garden, bedId: Int, ingredientId: String): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        val bed = dao.get(bedId) ?: return@run false
        val canGrow = ingredientId == garden.startingCrop || ingredientId in state.cuttings
        if (!canGrow || bed.ingredientId == ingredientId) return@run false
        dao.upsert(GardenBed(bedId, ingredientId, nextHarvest(garden, state)))
        true
    }

    /** Brings in a ripe bed and returns what was growing there, or null if it isn't ready. The bed grows on by itself. */
    suspend fun harvest(garden: Garden, bedId: Int): String? = transactions.run {
        val state = player.get() ?: return@run null
        val bed = dao.get(bedId) ?: return@run null
        val ingredientId = bed.ingredientId ?: return@run null
        if (state.stopsWalked < bed.readyAt) return@run null
        inventory.addIngredient(ingredientId, garden.harvest)
        dao.upsert(bed.copy(readyAt = nextHarvest(garden, state)))
        ingredientId
    }

    suspend fun buyBed(garden: Garden): Boolean = transactions.run {
        val beds = dao.getAll().size
        val price = nextBedPrice(garden, beds) ?: return@run false
        if (!player.spendMoney(price)) return@run false
        dao.upsert(GardenBed(id = beds))
        true
    }

    private suspend fun nextHarvest(garden: Garden, state: PlayerState): Int = state.stopsWalked + stopsUnderway() + garden.stopsToGrow

    // A bed planted while the player is out doesn't grow from stops they set out on before planting it.
    private suspend fun stopsUnderway(): Int {
        val outing = sessions.activeGathering()?.takeIf { it.pendingResultJson == null } ?: return 0
        return Json.decodeFromString<List<Stop>>(outing.stopsJson).size
    }
}
