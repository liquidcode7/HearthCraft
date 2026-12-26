package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.GardenBedDao
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.plantsNeeded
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

    /** Plants an empty bed. Does nothing if there isn't enough to plant. */
    suspend fun plant(garden: Garden, bedId: Int, ingredientId: String): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        val bed = dao.get(bedId) ?: return@run false
        val owned = inventory.ingredientQty(ingredientId)
        val plants = plantsNeeded(garden, ingredientId, owned)
        if (bed.ingredientId != null || owned < plants) return@run false
        inventory.removeIngredient(ingredientId, plants)
        dao.upsert(GardenBed(bedId, ingredientId, state.stopsWalked + stopsUnderway() + garden.stopsToGrow))
        true
    }

    /**
     * Brings in a ripe bed and returns what was growing there, or null if it isn't ready.
     * With [plantAgain], the same crop goes straight back in.
     */
    suspend fun harvest(garden: Garden, bedId: Int, plantAgain: Boolean = false): GardenBed? = transactions.run {
        val state = player.get() ?: return@run null
        val bed = dao.get(bedId) ?: return@run null
        val ingredientId = bed.ingredientId ?: return@run null
        if (state.stopsWalked < bed.readyAt) return@run null
        inventory.addIngredient(ingredientId, garden.harvest)
        dao.upsert(GardenBed(bedId))
        if (plantAgain) plant(garden, bedId, ingredientId)
        bed
    }

    /** Puts [stops] of work into a new bed. Work left over carries on another day. */
    suspend fun dig(garden: Garden, stops: Int) {
        val beds = dao.getAll().size
        val state = player.get() ?: return
        if (stops == 0 || beds >= garden.mostBeds) return
        val work = state.stopsDug + stops
        val isFinished = work >= garden.stopsToDig
        if (isFinished) dao.upsert(GardenBed(id = beds))
        player.setStopsDug(if (isFinished) 0 else work)
    }

    // A bed planted while the player is out doesn't grow from stops they set out on before planting it.
    private suspend fun stopsUnderway(): Int {
        val outing = sessions.activeGathering()?.takeIf { it.pendingResultJson == null } ?: return 0
        return Json.decodeFromString<List<Stop>>(outing.stopsJson).size
    }
}
