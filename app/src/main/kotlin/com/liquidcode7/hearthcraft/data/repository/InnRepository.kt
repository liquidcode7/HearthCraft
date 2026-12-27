package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.agedIn
import com.liquidcode7.hearthcraft.data.model.aleStep
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.data.model.nextGuest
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

    /** Gives one plate to the hungry guest, who pays and leaves. Does nothing if it isn't what they asked for. */
    suspend fun serveGuest(inn: Inn, plate: Serving): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        if (state.guestName.isEmpty() || state.guestDishId != plate.recipeId) return@run false
        if (!inventory.takeServings(listOf(plate))) return@run false
        player.guestLeaves()
        player.addMoney(inn.gold[plate.grade] * inn.guestGoldTimes)
        true
    }

    /** Takes the recipe the Pony offers when it runs dry. */
    suspend fun takeRecipe(): Boolean = transactions.run {
        if (player.get()?.aleStep != AleStep.PONY_IS_DRY) return@run false
        player.setAleStep(AleStep.HAS_RECIPE)
        true
    }

    suspend fun buildCellar(ale: Ale): Boolean = transactions.run { player.buildCellar(ale.cellarPrice) }
    suspend fun buyBarrels(ale: Ale): Boolean = transactions.run { player.buyBarrels(ale.barrelsPrice) }

    /** Brews a cask. Does nothing without a cellar, or if there's one aging already, or not enough to make it from. */
    suspend fun fillCask(ale: Ale, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        if (state.aleStep < AleStep.HAS_CELLAR) return@run false
        if (state.caskFilledAt > 0 || inventory.ingredientQty(ale.ingredientId) < ale.quantity) return@run false
        inventory.removeIngredient(ale.ingredientId, ale.quantity)
        player.setCask(now)
        true
    }

    /**
     * Sells the whole cask for what it's worth by now, and returns the gold. Null if it isn't fit to drink.
     * The first one out of the cellar pays extra, and ends the Pony's trouble.
     */
    suspend fun tapCask(ale: Ale, now: Long = System.currentTimeMillis()): Int? = transactions.run {
        val state = player.get()?.takeIf { it.caskFilledAt > 0 } ?: return@run null
        val price = ale.agedIn(state.hasGoodBarrels).ageOf(state.caskFilledAt, now)?.gold ?: return@run null
        val isFirst = state.aleStep == AleStep.HAS_CELLAR
        val gold = if (isFirst) price * ale.firstCaskTimes else price
        player.setCask(0)
        if (isFirst) player.setAleStep(AleStep.SUPPLIES_PONY)
        player.addMoney(gold)
        gold
    }

    /** Fills the chair if it's empty. Whoever is already waiting stays. */
    suspend fun welcomeGuest(inn: Inn, recipes: List<Recipe>) {
        val state = player.get() ?: return
        if (state.guestName.isNotEmpty()) return
        val known = player.getDiscoveredRecipeIds()
        val dishes = recipes.filter { it.id in known && it.recipeClass == FOOD_CLASS }.map { it.id }
        nextGuest(inn, dishes, lastDish = state.guestDishId)?.let { player.seatGuest(it) }
    }
}
