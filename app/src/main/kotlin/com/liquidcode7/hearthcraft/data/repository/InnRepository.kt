package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.GuestThanks
import com.liquidcode7.hearthcraft.data.model.TapPerk
import com.liquidcode7.hearthcraft.data.model.guestGold
import com.liquidcode7.hearthcraft.data.model.tapPercent
import com.liquidcode7.hearthcraft.data.model.tapUsed
import com.liquidcode7.hearthcraft.data.model.Guess
import com.liquidcode7.hearthcraft.data.model.answer
import com.liquidcode7.hearthcraft.data.model.plus
import com.liquidcode7.hearthcraft.data.model.with
import com.liquidcode7.hearthcraft.data.model.at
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
     * player, and may ask for something. The right [ale] on tap makes them pay more. Does nothing if it isn't what they wanted.
     */
    suspend fun serveGuest(inn: Inn, errands: List<Errand>, plate: Serving, thanks: GuestThanks = GuestThanks(), ale: Ale? = null): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        val here = state.at(inn)
        val guest = here.guest?.takeIf { it.dishId == plate.recipeId } ?: return@run false
        if (!inventory.takeServings(listOf(plate))) return@run false
        player.change { it.with(inn, here.copy(guestName = "")) }     // the dish stays, so the next one wants something else
        player.addMoney(inn.guestGold(plate.grade, ale?.tapPercent(state.home, TapPerk.GUESTS_PAY) ?: 0))
        if (ale != null) player.changeHome { it.tapUsed(ale, TapPerk.GUESTS_PAY) }
        player.learn(plate.recipeId, thanks.xp)
        if (thanks.addInId != null) player.changeHome { it.copy(addIns = it.addIns.plus(thanks.addInId, 1)) }
        player.changeHome { it.copy(visits = it.visits.plusOne(guest.name), heard = it.heard.plusOne(guest.name)).let { home -> if (inn.landId == BREE_LAND) home.askedNow(errands, inn.visitsToTrust) else home } }
        true
    }

    /** Fills the chair if it's empty. Whoever is already waiting stays. */
    suspend fun welcomeGuest(inn: Inn, recipes: List<Recipe>) {
        val state = player.get() ?: return
        val here = state.at(inn)
        if (here.guest != null) return
        // People ask for what's cooked where they are. Nobody in Bree has heard of anything from further along the Road.
        val known = player.getDiscoveredRecipeIds()
        val dishes = recipes.filter { it.id in known && it.recipeClass == FOOD_CLASS && it.landId == inn.landId }.map { it.id }
        nextGuest(inn, state.home, dishes, lastDish = here.guestDishId)?.let { guest ->
            player.change { it.with(inn, here.copy(guestName = guest.name, guestDishId = guest.dishId)) }
        }
    }

    /** Puts one dish on the slate for the common room. The plates go now, and the gold is there when they've eaten. */
    suspend fun startSupper(inn: Inn, plate: Serving, count: Int, durationMs: Long, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        val here = state.at(inn)
        if (here.supper != null || SUPPER_SLATE !in state.home.helped || count !in 1..inn.supper.servings) return@run false
        if (!inventory.takeServings(List(count) { plate })) return@run false
        val gold = inn.supperGold(plate.recipeId, plate.grade, count, here.lastSupper)
        player.change { it.with(inn, here.copy(supper = Supper(plate.recipeId, count, gold, now + durationMs), lastSupper = plate.recipeId)) }
        true
    }

    /** Takes the gold from a supper that's over, once. */
    suspend fun collectSupper(inn: Inn, now: Long = System.currentTimeMillis()): Int? = transactions.run {
        val here = player.get()?.at(inn) ?: return@run null
        val supper = here.supper?.takeIf { it.readyAt <= now } ?: return@run null
        player.change { it.with(inn, here.copy(supper = null)) }
        player.addMoney(supper.gold)
        supper.gold
    }

    /** Tries one [ingredientId] on the puzzle, and uses it up. The same one can't be tried twice. */
    suspend fun tryPuzzle(inn: Inn, ingredientId: String): Boolean = transactions.run {
        val puzzle = inn.puzzle ?: return@run false
        val state = player.get() ?: return@run false
        val here = state.at(inn)
        if (puzzle.id in state.home.done || ingredientId !in puzzle.tries || ingredientId in here.tried || inventory.ingredientQty(ingredientId) == 0) return@run false
        inventory.removeIngredient(ingredientId, 1)
        player.change { it.with(inn, here.copy(tried = here.tried + ingredientId)) }
        if (ingredientId == puzzle.answer) player.changeHome { it.copy(learned = it.learned + puzzle.id) }
        true
    }

    /**
     * Serves a guess at the supper they can't remember. The plate is paid for like any other, right or wrong, and the spice
     * is used up. Returns whether that was it, or null if nothing was served. The same guess can't be made twice.
     */
    suspend fun tryOldSupper(inn: Inn, plate: Serving, spiceId: String): Boolean? = transactions.run {
        val supper = inn.oldSupper ?: return@run null
        val state = player.get() ?: return@run null
        val here = state.at(inn)
        val guess = Guess(plate.recipeId, spiceId)
        if (supper.gives in state.home.done || guess in here.guesses) return@run null
        if (guess.dishId !in supper.dishes || spiceId !in supper.spices || (state.home.addIns[spiceId] ?: 0) == 0) return@run null
        if (!inventory.takeServings(listOf(plate))) return@run null
        val isIt = guess == supper.answer(state.home)
        player.change { it.with(inn, here.copy(guesses = here.guesses + guess)) }
        player.changeHome { it.copy(addIns = it.addIns.plus(spiceId, -1), learned = if (isIt) it.learned + supper.gives else it.learned) }
        player.addMoney(inn.gold[plate.grade])
        isIt
    }
}
