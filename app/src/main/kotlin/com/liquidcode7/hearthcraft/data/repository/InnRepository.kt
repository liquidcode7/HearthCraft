package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Errand
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.SUPPER_SLATE
import com.liquidcode7.hearthcraft.data.model.Supper
import com.liquidcode7.hearthcraft.data.model.askedNow
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.nextGuest
import com.liquidcode7.hearthcraft.data.model.plusOne
import com.liquidcode7.hearthcraft.data.model.supperGold
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InnRepository @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val transactions: Transactions
) {
    /** Serves [count] of one plate and takes the gold, as one save. Does nothing if there aren't that many. */
    suspend fun serve(inn: Inn, plate: Serving, count: Int): Boolean = transactions.run {
        if (!inventory.takeServings(List(count) { plate })) return@run false
        player.addMoney(inn.gold[plate.grade] * count)
        true
    }

    /**
     * Gives one plate to the hungry guest, who pays and leaves. Once they've been fed enough times they trust the
     * player, and may ask for something. Does nothing if it isn't what they wanted.
     */
    suspend fun serveGuest(inn: Inn, errands: List<Errand>, plate: Serving): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        if (state.guestName.isEmpty() || state.guestDishId != plate.recipeId) return@run false
        if (!inventory.takeServings(listOf(plate))) return@run false
        player.guestLeaves()
        player.addMoney(inn.gold[plate.grade] * inn.guestGoldTimes)
        player.changeHome { it.copy(visits = it.visits.plusOne(state.guestName)).askedNow(errands, inn.visitsToTrust) }
        true
    }

    /** Fills the chair if it's empty. Whoever is already waiting stays. */
    suspend fun welcomeGuest(inn: Inn, recipes: List<Recipe>) {
        val state = player.get() ?: return
        if (state.guestName.isNotEmpty()) return
        // Nobody in Bree has heard of anything from further along the Road.
        val known = player.getDiscoveredRecipeIds()
        val dishes = recipes.filter { it.id in known && it.recipeClass == FOOD_CLASS && it.landId == BREE_LAND }.map { it.id }
        nextGuest(inn, state.home, dishes, lastDish = state.guestDishId)?.let { player.seatGuest(it) }
    }

    /** Puts one dish on the slate for the common room. The plates go now, and the gold is there when they've eaten. */
    suspend fun startSupper(inn: Inn, plate: Serving, count: Int, durationMs: Long, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val home = player.get()?.home ?: return@run false
        if (home.supper != null || SUPPER_SLATE !in home.helped || count !in 1..inn.supper.servings) return@run false
        if (!inventory.takeServings(List(count) { plate })) return@run false
        val gold = inn.supperGold(plate.recipeId, plate.grade, count, home.lastSupper)
        player.changeHome { it.copy(supper = Supper(plate.recipeId, count, gold, now + durationMs), lastSupper = plate.recipeId) }
        true
    }

    /** Takes the gold from a supper that's over, once. */
    suspend fun collectSupper(now: Long = System.currentTimeMillis()): Int? = transactions.run {
        val supper = player.get()?.home?.supper?.takeIf { it.readyAt <= now } ?: return@run null
        player.changeHome { it.copy(supper = null) }
        player.addMoney(supper.gold)
        supper.gold
    }
}
