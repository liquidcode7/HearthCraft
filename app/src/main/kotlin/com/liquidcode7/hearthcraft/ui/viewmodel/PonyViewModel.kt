package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.repository.HouseRepository
import com.liquidcode7.hearthcraft.data.model.ClosedPlace
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.doorOf
import com.liquidcode7.hearthcraft.data.model.at
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.model.Errand
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.SUPPER_SLATE
import com.liquidcode7.hearthcraft.data.model.Supper
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.newsNow
import com.liquidcode7.hearthcraft.data.model.supperGold
import com.liquidcode7.hearthcraft.data.model.takes
import com.liquidcode7.hearthcraft.data.repository.ErrandRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InnRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.Serving
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.data.repository.isReady
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** An open errand. [given] is the dishes handed over so far, and [canGive] the plates in the pantry that would do. */
data class ErrandDetail(val errand: Errand, val given: List<String>, val canGive: List<PreparedFoodDetail>, val have: Int, val isReady: Boolean)

/** Tonight's supper. [on] is what's being eaten now, or null while the slate is clean. */
data class SlateDetail(val on: Supper?, val dishName: String, val lastDish: String)

/** [shut] is the door, while the inn hasn't opened, and [gift] is the same door while there's something to take from it. */
data class InnDetail(val inn: Inn, val shut: ClosedPlace?, val gift: ClosedPlace?, val errands: List<ErrandDetail>, val slate: SlateDetail?, val news: List<String>, val visits: Map<String, Int>)

/** The people at the inn where they are, the Pony or another: what they need, what they've heard, and what they're having for supper. */
@HiltViewModel
class PonyViewModel @Inject constructor(
    private val gameData: GameDataRepository,
    private val errands: ErrandRepository,
    private val houseWork: HouseRepository,
    private val guests: InnRepository,
    private val testMode: TestMode,
    player: PlayerRepository,
    inventory: InventoryRepository
) : ViewModel() {
    private val pony: Inn = gameData.inns.first()
    private val inn: Inn get() = detail.value?.inn ?: pony

    val detail: StateFlow<InnDetail?> = combine(
        player.observe(), inventory.observeIngredients(), inventory.observePreparedFood(), inventory.observePacked()
    ) { state, pantry, stock, packed ->
        if (state == null) return@combine null
        val home = state.home
        val meals = preparedMeals(stock, gameData.recipes)
        val spare = notHeld(meals, mealsHeld(packed, meals))
        val land = gameData.landOf(home)
        val inn = gameData.innIn(land)
        val here = state.at(inn)
        val door = inn.doorOf(land)
        InnDetail(
            inn = inn,
            shut = door?.takeIf { !inn.isOpen(land, home.done) },
            gift = door?.takeIf { it.gives.isNotEmpty() && it.gives !in home.done },
            // Everyone who asks for help is in Bree.
            errands = (if (inn == pony) home.asked else emptyList()).mapNotNull { id -> gameData.errands.find { it.id == id } }.map { errand ->
                val given = home.given[errand.id].orEmpty()
                val have = pantry.find { it.ingredientId == errand.ingredientId }?.quantity ?: 0
                ErrandDetail(errand, given.map(::dishName), spare.filter { errand.takes(it.recipeId, it.grade, given) }, have, errand.isReady(home, have))
            },
            slate = if (SUPPER_SLATE !in home.helped) null else SlateDetail(here.supper, here.supper?.let { dishName(it.dishId) }.orEmpty(), here.lastSupper),
            news = inn.newsNow(home.done),
            visits = home.visits
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun dishName(id: String): String = gameData.recipes.find { it.id == id }?.name ?: id

    private val _finished = MutableStateFlow<Errand?>(null)
    /** The errand that's just been finished, until the player has read how it went. */
    val finished: StateFlow<Errand?> = _finished.asStateFlow()
    fun finishedSeen() { _finished.value = null }

    /** Hands over a meal. The last one finishes the errand. */
    fun give(errand: Errand, food: PreparedFoodDetail) {
        viewModelScope.launch { if (errands.giveMeal(errand, Serving(food.recipeId, food.grade))) tryToFinish(errand) }
    }

    fun finish(errand: Errand) { viewModelScope.launch { tryToFinish(errand) } }

    private suspend fun tryToFinish(errand: Errand) {
        if (errands.finish(errand, gameData.errands, gameData.bree, pony.visitsToTrust)) _finished.value = errand
    }

    fun servingsFor(food: PreparedFoodDetail): Int = food.quantity.coerceAtMost(inn.supper.servings)
    fun supperGold(food: PreparedFoodDetail, lastDish: String): Int = inn.supperGold(food.recipeId, food.grade, servingsFor(food), lastDish)

    fun takeFrom(door: ClosedPlace) { viewModelScope.launch { houseWork.learn(door.gives) } }

    fun startSupper(food: PreparedFoodDetail) {
        viewModelScope.launch {
            guests.startSupper(inn, Serving(food.recipeId, food.grade), servingsFor(food), testMode.timer(inn.supper.minutes * A_MINUTE_MS))
        }
    }
    fun collectSupper() { viewModelScope.launch { guests.collectSupper(inn) } }
}
