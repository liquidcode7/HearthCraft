package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.sellsBeds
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

    /** The first bed in every land is free, with nothing in it. Does nothing if they have one there. */
    suspend fun digFirstBed(landId: String = BREE_LAND) = transactions.run {
        val beds = dao.getAll()
        if (beds.none { it.landId == landId }) dig(beds, landId)
    }

    private suspend fun dig(beds: List<GardenBed>, landId: String) =
        dao.upsert(GardenBed(id = (beds.maxOfOrNull { it.id } ?: -1) + 1, landId = landId))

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
        dao.upsert(GardenBed(bedId, lastCropId = ingredientId, landId = bed.landId))
        ingredientId
    }

    suspend fun buyBed(garden: Garden, land: Land): Boolean = transactions.run {
        val done = player.get()?.home?.done ?: return@run false
        val beds = dao.getAll()
        val price = nextBedPrice(garden, land, beds.count { it.landId == land.id }) ?: return@run false
        if (!land.sellsBeds(done) || !player.spendMoney(price)) return@run false
        dig(beds, land.id)
        true
    }
}
