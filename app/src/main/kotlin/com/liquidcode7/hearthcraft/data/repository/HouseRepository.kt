package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.HomeBuild
import com.liquidcode7.hearthcraft.data.model.House
import com.liquidcode7.hearthcraft.data.model.LONG_TABLE
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.doneSoFar
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.plus
import com.liquidcode7.hearthcraft.engine.Outcome
import javax.inject.Inject
import javax.inject.Singleton

/** Building up the house, what it makes, and the add-ins on its shelf. Every change is one save. */
@Singleton
class HouseRepository @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val combat: CombatRepository,
    private val transactions: Transactions
) {
    /** [firstWaitMs] is how long until something that starts itself is first ready. */
    suspend fun build(build: HomeBuild, land: Land, firstWaitMs: Long, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        if (!build.isOpen(doneSoFar(state, land)) || !player.buildAtHome(build.id, build.price)) return@run false
        if (build.makes?.startsItself == true) player.changeHome { it.copy(readyAt = it.readyAt + (build.id to now + firstWaitMs)) }
        true
    }

    /** Puts in what it takes. Does nothing if it's busy or there isn't enough. */
    suspend fun start(build: HomeBuild, waitMs: Long, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val home = player.get()?.home ?: return@run false
        val makes = build.makes ?: return@run false
        if (build.id !in home.built || build.id in home.readyAt || inventory.ingredientQty(makes.takes) < makes.takesQuantity) return@run false
        inventory.removeIngredient(makes.takes, makes.takesQuantity)
        player.changeHome { it.copy(readyAt = it.readyAt + (build.id to now + waitMs)) }
        true
    }

    /** Brings in what's ready, once. The orchard and the cellar start again by themselves. */
    suspend fun collect(build: HomeBuild, nextWaitMs: Long, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val makes = build.makes ?: return@run false
        val readyAt = player.get()?.home?.readyAt?.get(build.id) ?: return@run false
        if (now < readyAt) return@run false
        if (!makes.isAddIn) inventory.addIngredient(makes.id, makes.quantity)
        player.changeHome {
            it.copy(
                readyAt = if (makes.startsItself) it.readyAt + (build.id to now + nextWaitMs) else it.readyAt - build.id,
                addIns = if (makes.isAddIn) it.addIns.plus(makes.id, makes.quantity) else it.addIns
            )
        }
        true
    }

    /** Sits everyone down to [plates] after a win, once for each fight. [giveXp] is what it adds for each of them. */
    suspend fun shareTable(house: House, bandId: String, plates: List<Serving>, winXp: Int, giveXp: suspend (Int) -> Unit): Boolean = transactions.run {
        val report = combat.get(bandId) ?: return@run false
        val home = player.get()?.home ?: return@run false
        if (report.outcome != Outcome.VICTORY.name || report.xpGranted == 0 || home.tableSharedFor == report.createdAtMs) return@run false
        if (LONG_TABLE !in home.built || plates.size != house.tableMeals || !inventory.takeServings(plates)) return@run false
        val xp = house.tableXp(winXp)
        player.changeHome { it.copy(tableSharedFor = report.createdAtMs) }
        combat.save(report.copy(xpGranted = report.xpGranted + xp))
        giveXp(xp)
        true
    }

    suspend fun pickAddIn(memberId: String, addInId: String?) = transactions.run {
        player.changeHome { it.copy(packed = if (addInId == null) it.packed - memberId else it.packed + (memberId to addInId)) }
    }
}

fun House.tableXp(winXp: Int): Int = winXp * tableXpPercent / 100
