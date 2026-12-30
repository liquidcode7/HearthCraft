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
import com.liquidcode7.hearthcraft.data.model.DayOf
import com.liquidcode7.hearthcraft.data.model.HEDGEROW
import com.liquidcode7.hearthcraft.data.model.basketsOn
import com.liquidcode7.hearthcraft.data.model.canPlant
import com.liquidcode7.hearthcraft.data.model.harvestXpFor
import com.liquidcode7.hearthcraft.data.model.picking
import com.liquidcode7.hearthcraft.data.model.plus
import kotlin.random.Random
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

    /** Puts a crop in a bed, in place of whatever was there. Does nothing without a clipping of it, or the skill for a hedge. [timer] is how long a wait really runs, for Test mode. */
    suspend fun plant(garden: Garden, bedId: Int, ingredientId: String, now: Long = System.currentTimeMillis(), timer: (Long) -> Long = { it }): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        val bed = dao.get(bedId) ?: return@run false
        if (!garden.canPlant(ingredientId, state) || bed.ingredientId == ingredientId) return@run false
        val growingMs = growingMinutes(garden, ingredientId, bed.lastCropId) * 60_000L
        dao.upsert(bed.copy(ingredientId = ingredientId, readyAt = now + timer(growingMs)))
        true
    }

    /** Brings in a ripe bed and returns what was growing there, or null if it isn't ready. That leaves the bed bare, unless it comes again. */
    suspend fun harvest(
        garden: Garden, bedId: Int, now: Long = System.currentTimeMillis(), today: Long = dayNumber(now, isFast = false),
        random: Random = Random.Default, timer: (Long) -> Long = { it }
    ): String? = transactions.run {
        val bed = dao.get(bedId) ?: return@run null
        val ingredientId = bed.ingredientId ?: return@run null
        if (now < bed.readyAt) return@run null
        val gives = garden.gives(ingredientId)
        if (ingredientId !in HEDGEROW) inventory.addIngredient(ingredientId, gives)
        val xp = garden.harvestXpFor(ingredientId, bed.lastCropId)
        player.changeHome {
            val shelf = if (ingredientId in HEDGEROW) it.addIns.plus(ingredientId, gives) else it.addIns
            it.copy(addIns = shelf, gardeningXp = it.gardeningXp + xp).picking(ingredientId, today)
        }
        val bare = GardenBed(bedId, lastCropId = ingredientId, landId = bed.landId)
        val comesAgain = random.nextInt(100) < garden.comesAgainChance && player.get()?.let { garden.canPlant(ingredientId, it) } == true
        dao.upsert(if (comesAgain) bare.copy(ingredientId = ingredientId, readyAt = now + timer(growingMinutes(garden, ingredientId, ingredientId) * 60_000L)) else bare)
        ingredientId
    }

    /** Trades a basket of something they can grow for gold, as many times a day as their skill allows. */
    suspend fun tradeBasket(garden: Garden, ingredientId: String, today: Long): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        val traded = state.home.basketsOn(today)
        if (traded >= garden.basketsADay || ingredientId !in state.cuttings || inventory.ingredientQty(ingredientId) < garden.basket.takes) return@run false
        inventory.removeIngredient(ingredientId, garden.basket.takes)
        player.addMoney(garden.basket.gold)
        player.changeHome { it.copy(baskets = DayOf(today, traded + 1)) }
        true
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
