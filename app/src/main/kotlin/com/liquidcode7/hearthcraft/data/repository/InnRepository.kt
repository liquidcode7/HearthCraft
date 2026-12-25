package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Inn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InnRepository @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val transactions: Transactions
) {
    /** Serves [count] of one plate and takes the coins, as one save. Does nothing if there aren't that many. */
    suspend fun serve(inn: Inn, plate: Serving, count: Int): Boolean = transactions.run {
        if (!inventory.takeServings(List(count) { plate })) return@run false
        player.addMoney(inn.coins[plate.grade] * count)
        player.addCookingXp(inn.cookXp * count)
        true
    }
}
