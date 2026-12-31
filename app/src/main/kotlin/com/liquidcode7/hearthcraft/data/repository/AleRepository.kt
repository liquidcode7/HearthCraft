package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AleAge
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.Cask
import com.liquidcode7.hearthcraft.data.model.Keg
import com.liquidcode7.hearthcraft.data.model.Mix
import com.liquidcode7.hearthcraft.data.model.Yeast
import com.liquidcode7.hearthcraft.data.model.goesIn
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isFamous
import com.liquidcode7.hearthcraft.data.model.isReal
import com.liquidcode7.hearthcraft.data.model.keeping
import com.liquidcode7.hearthcraft.data.model.tapping
import com.liquidcode7.hearthcraft.data.model.usesOf
import com.liquidcode7.hearthcraft.data.model.writtenDown
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.data.model.orderGold
import com.liquidcode7.hearthcraft.data.model.aleStepHere
import com.liquidcode7.hearthcraft.data.model.brewery
import com.liquidcode7.hearthcraft.data.model.lookAtHome
import com.liquidcode7.hearthcraft.data.model.nextBarrelPrice
import com.liquidcode7.hearthcraft.data.model.roundXp
import com.liquidcode7.hearthcraft.data.model.yeastsOf
import com.liquidcode7.hearthcraft.engine.Outcome
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/** What the judges made of a cask. */
data class Verdict(val age: AleAge, val hasWon: Boolean)

/** The competition at the inn where they are, its barrels, and what happens to a cask. Every change is one save. */
@Singleton
class AleRepository @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val combat: CombatRepository,
    private val transactions: Transactions
) {
    /** Enters the competition. Everyone who does gets a plain recipe. */
    suspend fun enter(): Boolean = transactions.run {
        if (player.get()?.aleStepHere != AleStep.COMPETITION) return@run false
        player.changeBrewery { it.copy(progress = AleStep.ENTERED.ordinal) }
        true
    }

    /** Looks for yeast on what was just picked at home. Returns it if there was some. */
    suspend fun lookAtHome(ale: Ale, pickedId: String, today: Long, random: Random = Random.Default): Yeast? = transactions.run {
        val search = ale.lookAtHome(player.get() ?: return@run null, pickedId, today, random)
        if (search.didLook) player.lookedForYeast(search.found?.id, today)
        search.found
    }

    /** Fills an empty barrel. Does nothing without a barrel, everything that goes in it, and a yeast they've found. */
    suspend fun brew(ale: Ale, mix: Mix, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        if (state.aleStepHere < AleStep.ENTERED || state.brewery.casks.size >= state.brewery.barrels) return@run false
        if (ale.yeastsOf(state).none { it.id == mix.yeastId } || !ale.isReal(mix)) return@run false
        val needs = ale.goesIn(mix)
        if (needs.any { (id, quantity) -> inventory.ingredientQty(id) < quantity }) return@run false
        needs.forEach { (id, quantity) -> inventory.removeIngredient(id, quantity) }
        player.changeBrewery { it.copy(casks = it.casks + Cask(mix, now)) }
        player.changeHome { it.writtenDown(ale, mix, now) }
        true
    }

    /** Puts a cask before the judges. Win or lose, there's enough left for some rounds, and half of it for the tap. Null if it can't be entered. */
    suspend fun judge(ale: Ale, cask: Cask, now: Long = System.currentTimeMillis(), random: Random = Random.Default): Verdict? = transactions.run {
        val age = takeCask(ale, cask, AleStep.ENTERED, now) ?: return@run null
        val hasWon = random.nextInt(100) < age.winChance
        player.addRounds(ale.roundsInACask)
        player.changeHome { it.keeping(Keg(cask.mix, age.grade, ale.usesOf(cask.mix, age) / 2)) }
        if (hasWon) {
            player.changeBrewery { it.copy(progress = AleStep.SELLS_ALE.ordinal) }
            player.addMoney(ale.prize)
        }
        Verdict(age, hasWon)
    }

    /** Sells the whole cask for what it's worth by now, and returns the gold. */
    suspend fun sell(ale: Ale, cask: Cask, now: Long = System.currentTimeMillis()): Int? = transactions.run {
        val gold = takeCask(ale, cask, AleStep.SELLS_ALE, now)?.gold ?: return@run null
        player.addMoney(gold)
        gold
    }

    /** Sells the inn the cask it's waiting for, for more than usual. It won't want another for a few days. */
    suspend fun fillOrder(ale: Ale, cask: Cask, now: Long = System.currentTimeMillis()): Int? = transactions.run {
        if (now < (player.get()?.brewery?.orderFrom ?: 0)) return@run null
        val home = player.get()?.home ?: return@run null
        val gold = takeCask(ale, cask, AleStep.SELLS_ALE, now)?.let { ale.orderGold(it, ale.isFamous(cask.mix, home)) } ?: return@run null
        player.addMoney(gold)
        player.changeBrewery { it.copy(orderFrom = now + ale.orderDays * 24 * HOUR_MS) }
        gold
    }

    /** Keeps the cask for the company and the tap instead of selling it. */
    suspend fun keep(ale: Ale, cask: Cask, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val age = takeCask(ale, cask, AleStep.SELLS_ALE, now) ?: return@run false
        player.addRounds(ale.roundsInACask)
        player.changeHome { it.keeping(Keg(cask.mix, age.grade, ale.usesOf(cask.mix, age))) }
        true
    }

    /** Puts one they've kept on tap. What's left of the old one is kept. */
    suspend fun putOnTap(keg: Keg) = transactions.run { player.changeHome { it.tapping(keg) } }

    /** Empties the barrel, unless the ale isn't fit to drink, it's gone already, or they aren't at [step]. */
    private suspend fun takeCask(ale: Ale, cask: Cask, step: AleStep, now: Long): AleAge? {
        val state: PlayerState = player.get() ?: return null
        if (state.aleStepHere != step || cask !in state.brewery.casks) return null
        val age = ale.ageOf(cask, now) ?: return null
        player.changeBrewery { it.copy(casks = it.casks - cask) }
        return age
    }

    suspend fun buyBarrel(ale: Ale): Boolean = transactions.run {
        val price = player.get()?.let { ale.nextBarrelPrice(it.brewery.barrels) } ?: return@run false
        player.buyBarrel(price)
    }

    /** Shares a round after a win, once for each fight. [giveXp] is what it adds for each of them. */
    suspend fun shareRound(ale: Ale, bandId: String, giveXp: suspend (Int) -> Unit): Boolean = transactions.run {
        val report = combat.get(bandId) ?: return@run false
        if (report.outcome != Outcome.VICTORY.name || report.sharedRound || report.xpGranted == 0) return@run false
        if ((player.get()?.aleRounds ?: 0) == 0) return@run false
        val xp = ale.roundXp(report.xpGranted)
        player.addRounds(-1)
        combat.save(report.copy(sharedRound = true, xpGranted = report.xpGranted + xp))
        giveXp(xp)
        true
    }
}
