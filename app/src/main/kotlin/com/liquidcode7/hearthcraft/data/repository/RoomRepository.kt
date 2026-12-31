package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.HouseRoom
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.RoomQuest
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.isRightFor
import com.liquidcode7.hearthcraft.data.model.visiting
import javax.inject.Inject
import javax.inject.Singleton

/** Walking around a great house, and helping the people in it. Every change is one save. */
@Singleton
class RoomRepository @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val transactions: Transactions
) {
    suspend fun visit(room: HouseRoom) = transactions.run { player.changeHome { it.visiting(room) } }

    /** Hands over everything at once, or nothing. [plates] are the meals, for someone who wants meals. */
    suspend fun give(quest: RoomQuest, plates: List<Serving>, recipes: List<Recipe>): Boolean = transactions.run {
        val home = player.get()?.home ?: return@run false
        if (!quest.isOpen(home.done) || !quest.isRightFor(plates, recipes)) return@run false
        if (quest.takes.any { (id, count) -> inventory.ingredientQty(id) < count }) return@run false
        if (!inventory.takeServings(plates)) return@run false
        quest.takes.forEach { (id, count) -> inventory.removeIngredient(id, count) }
        player.changeHome { it.copy(learned = it.learned + quest.id) }
        true
    }
}
