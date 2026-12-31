package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.cookingXp
import com.liquidcode7.hearthcraft.data.model.LitLamp
import com.liquidcode7.hearthcraft.data.model.thanksFrom
import com.liquidcode7.hearthcraft.data.model.rewardFor
import com.liquidcode7.hearthcraft.data.model.Puzzle
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.OldSupper
import com.liquidcode7.hearthcraft.data.model.Guess
import com.liquidcode7.hearthcraft.data.model.answer
import com.liquidcode7.hearthcraft.data.model.saidOf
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
data class ErrandDetail(val errand: Errand, val given: List<String>, val canGive: List<PreparedFoodDetail>, val have: Int, val isReady: Boolean, val canLeave: List<PreparedFoodDetail> = emptyList(), val heat: List<SpiceDetail> = emptyList(), val reward: String = errand.reward)

/** Tonight's supper. [on] is what's being eaten now, or null while the slate is clean. */
data class SlateDetail(val on: Supper?, val dishName: String, val lastDish: String)

/** Something they can put in a guess at the old supper. */
data class SpiceDetail(val id: String, val name: String, val have: Int)

/** The supper nobody can remember, while they're still working it out. [clues] is what's remembered, and [tried] is every guess and what was said. */
data class OldSupperDetail(val supper: OldSupper, val clues: List<String>, val tried: List<Pair<String, String>>, val guesses: List<Guess>, val plates: List<PreparedFoodDetail>, val spices: List<SpiceDetail>)

/** Something a guest can't work out. [tried] is each ingredient and what was said, and [canTry] what's in the pantry that might be it. */
data class PuzzleDetail(val puzzle: Puzzle, val tried: List<Pair<String, String>>, val canTry: List<SpiceDetail>)

/** The lamp in the window. [meals] is the plainest plate of each dish to spare, and [hasMeals] whether there's anything cooked at all. */
data class LampDetail(val lit: LitLamp?, val dishName: String, val story: String, val meals: List<PreparedFoodDetail>, val hasMeals: Boolean)

/** How a night with the lamp lit went, for the player to read. */
data class Morning(val visitor: String, val words: String, val gains: List<String>)

/** [shut] is the door, while the inn hasn't opened, and [gift] is the same door while there's something to take from it. */
data class InnDetail(val inn: Inn, val shut: ClosedPlace?, val gift: ClosedPlace?, val errands: List<ErrandDetail>, val slate: SlateDetail?, val news: List<String>, val visits: Map<String, Int>, val oldSupper: OldSupperDetail? = null, val puzzle: PuzzleDetail? = null, val lamp: LampDetail? = null)

/** The people at the inn where they are, the Pony or another: what they need, what they've heard, and what they're having for supper. */
@HiltViewModel
class PonyViewModel @Inject constructor(
    private val gameData: GameDataRepository,
    private val errands: ErrandRepository,
    private val houseWork: HouseRepository,
    private val guests: InnRepository,
    private val testMode: TestMode,
    private val player: PlayerRepository,
    inventory: InventoryRepository
) : ViewModel() {
    private val pony: Inn = gameData.inns.first()
    private val inn: Inn get() = detail.value?.inn ?: pony

    val detail: StateFlow<InnDetail?> = combine(
        player.observe(), inventory.observeIngredients(), inventory.observePreparedFood(), inventory.observePacked()
    ) { state, pantry, stock, packed ->
        if (state == null) return@combine null
        val home = state.home
        val meals = preparedMeals(stock, gameData.recipes, gameData.extras)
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
                ErrandDetail(
                    errand, given.map(::dishName), onePerQuality(spare.filter { errand.takes(it.recipeId, it.grade, given) }), have, errand.isReady(home, have),
                    // The worst plate of each dish will do. It's going to be ruined.
                    canLeave = if (errand.heat.isEmpty() || given.isNotEmpty()) emptyList() else spare.worstOfEach(),
                    heat = errand.heat.map { id -> SpiceDetail(id, nameOf(id), (home.addIns[id] ?: 0) + (pantry.find { it.ingredientId == id }?.quantity ?: 0)) }.filter { it.have > 0 },
                    reward = errand.rewardFor(home)
                )
            },
            slate = if (SUPPER_SLATE !in home.helped) null else SlateDetail(here.supper, here.supper?.let { dishName(it.dishId) }.orEmpty(), here.lastSupper),
            news = inn.newsNow(home.done),
            visits = home.visits,
            lamp = inn.lamp?.let { lamp ->
                LampDetail(here.lamp, here.lamp?.let { dishName(it.dishId) }.orEmpty(), lamp.story, spare.worstOfEach(), hasMeals = meals.isNotEmpty())
            },
            oldSupper = inn.oldSupper?.takeIf { it.gives !in home.done }?.let { oldSupper(it, state, inn, spare) },
            puzzle = inn.puzzle?.takeIf { it.id !in home.done }?.let { puzzle ->
                val tried = here.tried
                PuzzleDetail(
                    puzzle, tried.map { nameOf(it) to puzzle.tries.getValue(it) },
                    pantry.filter { it.ingredientId in puzzle.tries && it.ingredientId !in tried && it.quantity > 0 }.map { SpiceDetail(it.ingredientId, nameOf(it.ingredientId), it.quantity) }
                )
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun oldSupper(supper: OldSupper, state: PlayerState, inn: Inn, spare: List<PreparedFoodDetail>): OldSupperDetail {
        val answer = supper.answer(state.home)
        val guesses = state.at(inn).guesses
        return OldSupperDetail(
            supper = supper,
            clues = listOf(supper.dishes.getValue(answer.dishId), supper.spices.getValue(answer.spiceId)),
            tried = guesses.map { "${dishName(it.dishId)} with ${spiceName(it.spiceId).lowercase()}" to supper.saidOf(it, answer) },
            guesses = guesses,
            // The worst plate of each dish will do. Nobody remembers how good it was.
            plates = spare.filter { it.recipeId in supper.dishes }.worstOfEach(),
            spices = supper.spices.keys.map { SpiceDetail(it, spiceName(it), state.home.addIns[it] ?: 0) }.filter { it.have > 0 }
        )
    }

    private fun List<PreparedFoodDetail>.worstOfEach() = plainestFirst(this).distinctBy { it.recipeId }
    private fun nameOf(id: String): String = gameData.addIns.find { it.id == id }?.name ?: gameData.ingredients.find { it.id == id }?.name ?: id
    private fun spiceName(id: String): String = gameData.addIns.find { it.id == id }?.name ?: id
    private fun dishName(id: String): String = gameData.recipes.find { it.id == id }?.name ?: id

    private val _finished = MutableStateFlow<Errand?>(null)
    /** The errand that's just been finished, until the player has read how it went. */
    val finished: StateFlow<Errand?> = _finished.asStateFlow()
    fun finishedSeen() { _finished.value = null }

    /** Hands over a meal. The last one finishes the errand. */
    fun give(errand: Errand, food: PreparedFoodDetail) {
        viewModelScope.launch { if (errands.giveMeal(errand, food.serving)) tryToFinish(errand) }
    }

    /** Leaves a meal out, with something hot in it. */
    fun leaveHot(errand: Errand, food: PreparedFoodDetail, heat: SpiceDetail) {
        viewModelScope.launch { errands.leaveHot(errand, food.serving, heat.id) }
    }

    private val _solved = MutableStateFlow<Puzzle?>(null)
    /** The puzzle, once it's been worked out, until the player has read how it went. */
    val solved: StateFlow<Puzzle?> = _solved.asStateFlow()
    fun solvedSeen() { _solved.value = null }

    fun tryPuzzle(ingredient: SpiceDetail) {
        val here = inn
        viewModelScope.launch { if (guests.tryPuzzle(here, ingredient.id) && ingredient.id == here.puzzle?.answer) _solved.value = here.puzzle }
    }

    fun finish(errand: Errand) { viewModelScope.launch { tryToFinish(errand) } }

    private suspend fun tryToFinish(errand: Errand) {
        val reward = detail.value?.errands?.find { it.errand.id == errand.id }?.reward ?: errand.reward
        if (errands.finish(errand, gameData.errands, gameData.bree, pony.visitsToTrust)) _finished.value = errand.copy(reward = reward)
    }

    private val _remembered = MutableStateFlow<OldSupper?>(null)
    /** The old supper, once it's been worked out, until the player has read how it went. */
    val remembered: StateFlow<OldSupper?> = _remembered.asStateFlow()
    fun rememberedSeen() { _remembered.value = null }

    fun tryOldSupper(food: PreparedFoodDetail, spice: SpiceDetail) {
        val here = inn
        viewModelScope.launch { if (guests.tryOldSupper(here, food.serving, spice.id) == true) _remembered.value = here.oldSupper }
    }

    private val _morning = MutableStateFlow<Morning?>(null)
    /** Who came in the night, until the player has read about it. */
    val morning: StateFlow<Morning?> = _morning.asStateFlow()
    fun morningSeen() { _morning.value = null }

    fun lightLamp(food: PreparedFoodDetail) {
        val here = inn
        viewModelScope.launch { guests.lightLamp(here, food.serving, testMode.timer((here.lamp?.minutes ?: 0) * A_MINUTE_MS)) }
    }

    fun answerLamp() {
        val here = inn
        viewModelScope.launch {
            val state = player.get() ?: return@launch
            val land = gameData.landOf(state.home)
            val dish = state.at(here).lamp?.let { lamp -> gameData.recipes.find { it.id == lamp.dishId } } ?: return@launch
            val xp = land.thanksFrom(state.home, gameData.cooking, state.cookingXp, dish).xp
            val night = guests.answerLamp(here, land, xp) ?: return@launch
            _morning.value = Morning(night.visitor, night.words, listOfNotNull(
                night.gift.ifEmpty { null },
                night.addInId?.let { "They left something for the spice shelf: ${spiceName(it)}." },
                if (night.xp > 0) "+${night.xp} cooking XP" else null
            ))
        }
    }

    fun servingsFor(food: PreparedFoodDetail): Int = food.quantity.coerceAtMost(inn.supper.servings)
    fun supperGold(food: PreparedFoodDetail, lastDish: String): Int = inn.supperGold(food.recipeId, food.grade, servingsFor(food), lastDish)

    fun takeFrom(door: ClosedPlace) { viewModelScope.launch { houseWork.learn(door.gives) } }

    fun startSupper(food: PreparedFoodDetail) {
        viewModelScope.launch {
            guests.startSupper(inn, food.serving, servingsFor(food), testMode.timer(inn.supper.minutes * A_MINUTE_MS))
        }
    }
    fun collectSupper() { viewModelScope.launch { guests.collectSupper(inn) } }
}
