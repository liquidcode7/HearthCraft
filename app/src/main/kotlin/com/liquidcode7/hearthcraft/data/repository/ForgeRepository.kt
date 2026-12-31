package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.ForgeRules
import com.liquidcode7.hearthcraft.data.model.Forging
import com.liquidcode7.hearthcraft.data.model.Gear
import com.liquidcode7.hearthcraft.data.model.GearPattern
import com.liquidcode7.hearthcraft.data.model.GearRules
import com.liquidcode7.hearthcraft.data.model.GearSlot
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.SmithMove
import com.liquidcode7.hearthcraft.data.model.anvil
import com.liquidcode7.hearthcraft.data.model.canDo
import com.liquidcode7.hearthcraft.data.model.canMakeQuickly
import com.liquidcode7.hearthcraft.data.model.gradeOf
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.making
import com.liquidcode7.hearthcraft.data.model.smithing
import com.liquidcode7.hearthcraft.data.model.takingOff
import com.liquidcode7.hearthcraft.data.model.wearing
import javax.inject.Inject
import javax.inject.Singleton

/** Making gear and putting it on. Every change is one save, so closing the app never loses a piece or pays for it twice. */
@Singleton
class ForgeRepository @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val transactions: Transactions
) {
    /** Pays for a piece and puts it on the anvil. [meal] is for the smith. */
    suspend fun start(pattern: GearPattern, meal: Serving, rules: ForgeRules, seed: Long): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        if (!pay(state, pattern, meal, rules)) return@run false
        player.changeHome { it.copy(forging = Forging(pattern.id, seed, rules.movesByMeal[meal.grade], rules.smithing(it.smithingXp).level)) }
        true
    }

    /** One move. The last one takes the piece off the anvil and gives it back. */
    suspend fun work(move: SmithMove, rules: ForgeRules): Gear? = transactions.run {
        val piece = player.get()?.home?.forging ?: return@run null
        if (!rules.canDo(move, rules.anvil(piece), piece.level)) return@run null
        val next = piece.copy(done = piece.done + move)
        val now = rules.anvil(next)
        if (!now.isDone) { player.changeHome { it.copy(forging = next) }; return@run null }
        val grade = rules.gradeOf(now)
        finish(piece.pattern, grade, rules.xp[grade.ordinal], rules)
    }

    /** A Fine one, for the same price, once they've made a Superb one. */
    suspend fun makeQuickly(pattern: GearPattern, meal: Serving, rules: ForgeRules): Gear? = transactions.run {
        val state = player.get() ?: return@run null
        if (!state.home.canMakeQuickly(pattern) || !pay(state, pattern, meal, rules)) return@run null
        finish(pattern.id, Grade.FINE, rules.quickXp, rules)
    }

    suspend fun wear(memberId: String, gearId: Int, gear: GearRules) = transactions.run { player.changeHome { it.wearing(memberId, gearId, gear) } }

    suspend fun takeOff(memberId: String, slot: GearSlot, gear: GearRules) = transactions.run { player.changeHome { it.takingOff(memberId, slot, gear) } }

    private suspend fun finish(pattern: String, grade: Grade, xp: Int, rules: ForgeRules): Gear? {
        player.changeHome { it.making(pattern, grade, xp, rules) }
        return player.get()?.home?.gear?.last()
    }

    /** Takes everything at once, or nothing. */
    private suspend fun pay(state: PlayerState, pattern: GearPattern, meal: Serving, rules: ForgeRules): Boolean {
        if (state.home.forging != null || !rules.isOpen(pattern, state.home) || state.money < pattern.gold) return false
        if (pattern.takes.any { (id, count) -> inventory.ingredientQty(id) < count } || !inventory.takeServings(listOf(meal))) return false
        pattern.takes.forEach { (id, count) -> inventory.removeIngredient(id, count) }
        player.addMoney(-pattern.gold)
        return true
    }
}
