package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Errand
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.askedNow
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.plus
import com.liquidcode7.hearthcraft.data.model.plusOne
import com.liquidcode7.hearthcraft.data.model.takes
import javax.inject.Inject
import javax.inject.Singleton

/** What people at the Pony need, and what helping them or winning a fight opens. Every change is one save. */
@Singleton
class ErrandRepository @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val transactions: Transactions
) {
    /** Hands over one meal. It stays handed over, so the rest can come later. */
    suspend fun giveMeal(errand: Errand, plate: Serving): Boolean = transactions.run {
        val home = openHome(errand) ?: return@run false
        val given = home.given[errand.id].orEmpty()
        if (!errand.takes(plate.recipeId, plate.grade, given)) return@run false
        if (!inventory.takeServings(listOf(plate))) return@run false
        player.changeHome { it.copy(given = it.given + (errand.id to given + plate.recipeId)) }
        true
    }

    /** Leaves a meal out with something hot in it. [heatId] is an add-in or an ingredient, and is used up. */
    suspend fun leaveHot(errand: Errand, plate: Serving, heatId: String): Boolean = transactions.run {
        val home = openHome(errand) ?: return@run false
        val isOnShelf = (home.addIns[heatId] ?: 0) > 0
        if (heatId !in errand.heat || home.given[errand.id].orEmpty().size >= errand.meals) return@run false
        if (!isOnShelf && inventory.ingredientQty(heatId) == 0) return@run false
        if (!inventory.takeServings(listOf(plate))) return@run false
        if (!isOnShelf) inventory.removeIngredient(heatId, 1)
        player.changeHome {
            it.copy(given = it.given + (errand.id to listOf(plate.recipeId)), addIns = if (isOnShelf) it.addIns.plus(heatId, -1) else it.addIns)
        }
        true
    }

    /** Finishes an errand that has everything it wants, and gives the reward. An ingredient is handed over now. */
    suspend fun finish(errand: Errand, errands: List<Errand>, land: Land, visitsToTrust: Int): Boolean = transactions.run {
        val home = openHome(errand) ?: return@run false
        if (!errand.isReady(home, inventory.ingredientQty(errand.ingredientId))) return@run false
        if (errand.quantity > 0) inventory.removeIngredient(errand.ingredientId, errand.quantity)
        player.changeHome {
            it.copy(
                helped = it.helped + errand.id, asked = it.asked - errand.id, given = it.given - errand.id,
                addIns = errand.addIns.entries.fold(it.addIns) { shelf, (id, count) -> shelf.plus(id, count) }
            ).askedNow(errands, visitsToTrust)
        }
        if (errand.yeastId.isNotEmpty()) player.giveYeast(errand.yeastId)
        openPlaces(land, errand.id)
        true
    }

    /** Remembers a win and everything it opens. Call it where the fight is paid out, so it counts once. */
    suspend fun won(fightId: String, errands: List<Errand>, land: Land, visitsToTrust: Int) = transactions.run {
        player.changeHome { it.copy(wins = it.wins.plusOne(fightId)).askedNow(errands, visitsToTrust) }
        openPlaces(land, fightId)
    }

    private suspend fun openPlaces(land: Land, done: String) =
        player.openPlaces(land.places.filter { it.opensWith == done }.map { it.id })

    private suspend fun openHome(errand: Errand): Household? = player.get()?.home?.takeIf { errand.id in it.asked }
}

/** Whether everything it wants is there. [inPantry] is how much of its ingredient the player has. */
fun Errand.isReady(home: Household, inPantry: Int): Boolean =
    home.given[id].orEmpty().size >= meals && inPantry >= quantity && (fightId.isEmpty() || fightId in home.wins)
