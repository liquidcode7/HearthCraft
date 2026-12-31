package com.liquidcode7.hearthcraft.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.model.Anvil
import com.liquidcode7.hearthcraft.data.model.Forging
import com.liquidcode7.hearthcraft.data.model.Gear
import com.liquidcode7.hearthcraft.data.model.GearPattern
import com.liquidcode7.hearthcraft.data.model.LevelProgress
import com.liquidcode7.hearthcraft.data.model.SmithMove
import com.liquidcode7.hearthcraft.data.model.anvil
import com.liquidcode7.hearthcraft.data.model.canDo
import com.liquidcode7.hearthcraft.data.model.canMakeQuickly
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isKnown
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.smithing
import com.liquidcode7.hearthcraft.data.repository.ForgeRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A pattern the smith has shown them. [isOpen] is false until they're good enough. */
data class PatternDetail(val pattern: GearPattern, val lines: List<PotLine>, val isOpen: Boolean, val canBeQuick: Boolean, val hasGold: Boolean) {
    val canPay: Boolean get() = isOpen && hasGold && lines.all { it.isEnough }
}

/** A meal the smith could have, and how many moves it's good for. */
data class SmithMeal(val meal: PreparedFoodDetail, val moves: Int)

/** What's on the anvil, and what can be done to it. */
data class AtTheAnvil(val piece: Forging, val pattern: GearPattern, val now: Anvil, val moves: List<Pair<SmithMove, Boolean>>)

data class ForgeState(val level: LevelProgress, val patterns: List<PatternDetail>, val meals: List<SmithMeal>, val atAnvil: AtTheAnvil?)

@HiltViewModel
class ForgeViewModel @Inject constructor(
    private val gameData: GameDataRepository,
    private val work: ForgeRepository,
    player: PlayerRepository,
    inventory: InventoryRepository
) : ViewModel() {
    val rules = gameData.forge
    val gear = gameData.gear

    /** Null until the smith is ready to make something with them. */
    val forge: StateFlow<ForgeState?> = combine(
        player.observe(), inventory.observeIngredients(), inventory.observePreparedFood(), inventory.observePacked()
    ) { state, pantry, stock, packed ->
        val home = state?.home ?: return@combine null
        val shown = gear.patterns.filter { rules.opensWith[it.slot].let { needs -> needs == null || needs in home.done } }
        if (shown.isEmpty()) return@combine null
        val meals = preparedMeals(stock, gameData.recipes, gameData.extras)
        ForgeState(
            level = rules.smithing(home.smithingXp),
            patterns = shown.sortedWith(compareBy({ it.slot }, { it.level })).map { pattern ->
                PatternDetail(
                    pattern, pattern.takes.map { (id, count) -> PotLine(nameOf(id), count, pantry.find { it.ingredientId == id }?.quantity ?: 0) },
                    isOpen = rules.isOpen(pattern, home), canBeQuick = home.canMakeQuickly(pattern), hasGold = state.money >= pattern.gold
                )
            },
            // One for each quality: whatever they have the most of, and nothing with an extra in it if that can be helped.
            meals = notHeld(meals, mealsHeld(packed, meals)).filter { it.quantity > 0 }.groupBy { it.grade }.toSortedMap(reverseOrder())
                .map { (grade, same) -> SmithMeal(same.sortedWith(compareBy({ it.serving.extras.isNotEmpty() }, { -it.quantity })).first(), rules.movesByMeal[grade]) },
            atAnvil = home.forging?.let { piece ->
                val now = rules.anvil(piece)
                AtTheAnvil(piece, gear.patterns.first { it.id == piece.pattern }, now, SmithMove.entries.filter { rules.isKnown(it, piece.level) }.map { it to rules.canDo(it, now, piece.level) })
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun nameOf(id: String): String = gameData.ingredients.find { it.id == id }?.name ?: id

    private val _made = MutableStateFlow<Gear?>(null)
    /** What just came off the anvil, until the player has seen it. */
    val made: StateFlow<Gear?> = _made.asStateFlow()
    fun madeSeen() { _made.value = null }

    fun start(pattern: GearPattern, meal: SmithMeal) { viewModelScope.launch { work.start(pattern, meal.meal.serving, rules, Random.nextLong()) } }
    fun work(move: SmithMove) { viewModelScope.launch { work.work(move, rules)?.let { _made.value = it } } }
    fun makeQuickly(pattern: GearPattern, meal: SmithMeal) { viewModelScope.launch { work.makeQuickly(pattern, meal.meal.serving, rules)?.let { _made.value = it } } }
}
