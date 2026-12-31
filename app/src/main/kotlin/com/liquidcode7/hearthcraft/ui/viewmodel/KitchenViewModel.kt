package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.pairsKnown
import com.liquidcode7.hearthcraft.data.model.isPair
import com.liquidcode7.hearthcraft.data.model.FireNow
import com.liquidcode7.hearthcraft.data.model.Perk
import com.liquidcode7.hearthcraft.data.model.Perks
import com.liquidcode7.hearthcraft.data.model.DOUBLE_BATCH
import com.liquidcode7.hearthcraft.data.model.COOKING_PLACES
import com.liquidcode7.hearthcraft.data.model.potMs
import com.liquidcode7.hearthcraft.data.model.servingsNow
import com.liquidcode7.hearthcraft.data.model.extrasKept
import com.liquidcode7.hearthcraft.data.model.xpFromSkills
import com.liquidcode7.hearthcraft.data.model.isFresh
import kotlinx.coroutines.flow.asStateFlow
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.extraFor
import com.liquidcode7.hearthcraft.data.model.hasForThePot
import com.liquidcode7.hearthcraft.data.model.takenForThePot
import com.liquidcode7.hearthcraft.data.model.hasKitchenAt
import com.liquidcode7.hearthcraft.data.model.cookingPlacesAt
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.worker.Promised
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.data.model.xpFrom
import com.liquidcode7.hearthcraft.data.model.LevelProgress
import com.liquidcode7.hearthcraft.data.model.cookingLevel
import com.liquidcode7.hearthcraft.data.model.cookingXp
import com.liquidcode7.hearthcraft.data.model.isTopLevel
import com.liquidcode7.hearthcraft.data.repository.PipeWeedRepository
import com.liquidcode7.hearthcraft.data.model.pipesForTheCook
import com.liquidcode7.hearthcraft.data.model.Pipe
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.TapPerk
import com.liquidcode7.hearthcraft.data.model.tapPercent
import com.liquidcode7.hearthcraft.data.model.tapUsed
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.cookPot
import com.liquidcode7.hearthcraft.data.model.skill
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.data.repository.DonePot
import com.liquidcode7.hearthcraft.data.repository.donePots
import com.liquidcode7.hearthcraft.worker.CookingWorker
import com.liquidcode7.hearthcraft.worker.enqueueAndWait
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/** The places to show, by number, and the ones they can put something new on. */
data class CampDetail(val places: List<Int>, val canUse: List<Int>, val gold: Int)

/** Which dish is open, and how the player means to cook it. */
data class PotChoice(
    val dishId: String? = null,   // null means the book is showing
    val withCare: Boolean = false,
    val jarId: Int? = null,     // what they're smoking while it cooks, or null for nothing
    val extras: List<String> = emptyList(),  // what goes in from the spice shelf
    val isBig: Boolean = false     // a double batch
)

@HiltViewModel
class KitchenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameData: GameDataRepository,
    private val inventory: InventoryRepository,
    private val sessions: SessionRepository,
    private val player: PlayerRepository,
    private val pipeWeed: PipeWeedRepository,
    private val transactions: Transactions,
    private val testMode: TestMode
) : ViewModel() {

    val rules: Cooking = gameData.cooking

    val cooking: StateFlow<List<CookingSession>> = sessions.observeCooking().keep(emptyList())

    /** Pots that are done and haven't been seen yet. */
    val donePots: StateFlow<List<DonePot>> = player.observe().map { it?.donePots.orEmpty() }.keep(emptyList())
    fun potsSeen(count: Int) { viewModelScope.launch { transactions.run { player.potsSeen(count) } } }


    /** Where they can cook, and the gold for another barrel. */
    val camp: StateFlow<CampDetail> = combine(player.observe(), cooking, ticking(A_MINUTE_MS)) { state, pots, now ->
        // A pot that was on when they left Bree still finishes.
        val here = if (state == null) listOf(0) else cookingPlacesAt(state, now)
        CampDetail((here + pots.map { it.id }).distinct().sorted(), here, state?.money ?: 0)
    }
        .keep(CampDetail(places = listOf(0), canUse = listOf(0), gold = 0))

    private val choice = MutableStateFlow(PotChoice())

    /** Every dish they know, and any two of them together. */
    private val everything: StateFlow<List<BookEntry>> = combine(
        inventory.observeIngredients(), player.observeDiscoveredIds(), player.observe(), inventory.observePreparedFood()
    ) { pantry, known, state, cooked ->
        kitchenBook(gameData.recipes, known + pairsKnown(gameData.recipes, known).map { it.id }, pantry, state?.cookingXp ?: 0, rules, cooked)
    }.keep(emptyList())

    val book: StateFlow<List<BookEntry>> = everything.map { entries -> entries.filterNot { it.dish.isPair } }.keep(emptyList())

    val pages: StateFlow<List<LandPage>> = book.map { pagesOf(it, gameData.lands) }.keep(emptyList())

    val level: StateFlow<LevelProgress> = player.observe().map { cookingLevel(rules, it?.cookingXp ?: 0) }.keep(cookingLevel(rules, xp = 0))

    /** The open dish, or null while the book is showing. */
    val pot: StateFlow<PotState?> = combine(choice, everything, player.observe(), cooking) { picked, entries, state, pots ->
        val entry = entries.find { it.dish.id == picked.dishId } ?: return@combine null
        val now = System.currentTimeMillis()
        val perks = state?.let { gameData.perksOf(it.home) } ?: Perks()
        val busy = pots.map { it.id }
        val next = state?.let { cookingPlacesAt(it, now).firstOrNull { place -> place !in busy } }
        potState(
            entry, picked.withCare, state != null && hasKitchenAt(state, now), rules,
            FireNow(perks, next?.let { state.home.lastCooked[it] }, isBusy = busy.isNotEmpty(), aleFaster = gameData.ale.tapPercent(state?.home ?: Household(), TapPerk.CAREFUL_FASTER)), picked.isBig,
            skillXp = if (state == null) 0 else xpFromSkills(perks, picked.withCare, picked.extras.isNotEmpty(), entry.dish.isFresh(state.home, testMode.today()))
        )
    }.keep(null)

    /** Extras that weren't used up after all, from the last pot that went on. */
    private val _kept = MutableStateFlow<List<AddIn>>(emptyList())
    val kept: StateFlow<List<AddIn>> = _kept.asStateFlow()

    // Quick or careful stays picked, so cooking the same way again is one tap. Extras don't, so none are used by accident.
    fun open(dish: Recipe) { choice.value = choice.value.copy(dishId = dish.id, jarId = null, extras = emptyList(), isBig = false) }

    /** What else could go in the open pot. */
    val beside: StateFlow<List<Recipe>> = combine(choice, player.observeDiscoveredIds(), player.observe()) { picked, known, state ->
        if (picked.dishId == null || state == null) emptyList()
        else besideThis(picked.dishId, gameData.recipes, known, state.home, hasKitchenAt(state, System.currentTimeMillis()))
    }.keep(emptyList())

    /** One of those, or a plain dish again. Everything else about the pot stays as it was. */
    fun chooseBeside(dishId: String) { choice.value = choice.value.copy(dishId = dishId) }
    fun close() { choice.value = choice.value.copy(dishId = null) }
    fun chooseCare(withCare: Boolean) { choice.value = choice.value.copy(withCare = withCare) }

    /** Extras there's only one of come out of a double batch. */
    fun chooseSize(isBig: Boolean) {
        viewModelScope.launch {
            val home = player.get()?.home ?: return@launch
            val enough = choice.value.extras.filter { id -> home.hasForThePot(listOfNotNull(extra(id)), if (isBig) DOUBLE_BATCH else 1) }
            choice.value = choice.value.copy(isBig = isBig, extras = enough)
        }
    }

    /** What could go in the open pot from the spice shelf. */
    val extras: StateFlow<PotExtras?> = combine(choice, player.observe()) { picked, state ->
        state?.let { extrasFor(it.home, picked.extras, gameData.extras, if (picked.isBig) DOUBLE_BATCH else 1) }
    }.keep(null)

    /** Puts one in, or takes it out again. */
    fun tapExtra(id: String) {
        val now = choice.value
        if (id in now.extras) choice.value = now.copy(extras = now.extras - id)
        else if (extras.value?.offered?.any { it.addIn.id == id && it.isOpen } == true) choice.value = now.copy(extras = now.extras + id)
    }

    fun extra(id: String): AddIn? = gameData.extras.find { it.id == id }

    fun choosePipe(jarId: Int?) { choice.value = choice.value.copy(jarId = jarId) }

    /** What the cook could smoke with the open dish. Only with care, and not at the top level, when there's no more XP to get. */
    val pipes: StateFlow<List<Pipe>> = combine(pot, pipeWeed.observeJars(), ticking(A_MINUTE_MS)) { open, jars, now ->
        if (open == null || !open.withCare || open.entry.isTopLevel) emptyList() else gameData.pipeWeed.pipesForTheCook(jars, now)
    }.keep(emptyList())

    val pickedPipe: StateFlow<Pipe?> = combine(pipes, choice) { offered, picked -> offered.find { it.jarId == picked.jarId } }.keep(null)

    /** Where to go for anything the open dish is short of. */
    val sources: StateFlow<Map<String, Source>> = combine(pot, player.observe()) { open, state ->
        open?.lines.orEmpty().filter { !it.isEnough }
            .associate { it.id to sourceOf(it.id, gameData.landOf(state?.home ?: Household()), countsFrom(state?.explored.orEmpty()), gameData.lands) }
    }.keep(emptyMap())

    fun ingredientName(id: String): String = gameData.ingredients.find { it.id == id }?.name ?: id
    fun dishName(id: String): String = gameData.recipes.find { it.id == id }?.name ?: id

    private val cookingMutex = Mutex()

    fun startCooking() {
        val picked = choice.value
        val pipe = pickedPipe.value
        // Closed first, so the second half of a double tap finds nothing to cook.
        val dish = gameData.recipes.find { it.id == picked.dishId } ?: return
        close()
        viewModelScope.launch {
            cookingMutex.withLock { transactions.run { cook(dish, picked, pipe) } }
        }
    }

    // Takes the ingredients and extras, fills the slot and starts the timer as one save.
    private suspend fun cook(dish: Recipe, picked: PotChoice, pipe: Pipe?) {
        val withCare = picked.withCare
        val state = player.get() ?: return
        val now = System.currentTimeMillis()
        if (dish.isPair && besideThis(dish.id, gameData.recipes, player.getDiscoveredRecipeIds(), state.home, hasKitchenAt(state, now)).none { it.id == dish.id }) return
        val slot = cookingPlacesAt(state, now).firstOrNull { sessions.activeCookingSlot(it) == null } ?: return
        val perks = gameData.perksOf(state.home)
        val isBig = picked.isBig && perks[Perk.BIG_POT] > 0
        val pots = if (isBig) DOUBLE_BATCH else 1
        val lines = potLines(dish.ingredients, inventory.allIngredients()).forPots(pots)
        if (!lines.all { it.isEnough }) return
        val extras = picked.extras.mapNotNull(::extra)
        if (!state.home.hasForThePot(extras, pots)) return
        val extra = extraFor(extras, gameData.extras)
        if (extra == null && extras.isNotEmpty()) return      // they can't go in together
        val xp = state.cookingXp
        val isBusy = (0 until COOKING_PLACES).any { sessions.activeCookingSlot(it) != null }
        val fire = FireNow(perks, state.home.lastCooked[slot], isBusy, gameData.ale.tapPercent(state.home, TapPerk.CAREFUL_FASTER))
        // Settled now, not when the pot is done, so restarting the app can't roll it again.
        val grade = cookPot(rules, skill(rules, xp, withCare, hasKitchenAt(state, now), dish.fromLevel))
        val durationMs = testMode.timer(potMs(rules, withCare, xp, dish, fire, isBig))

        inventory.takeLines(lines)
        val kept = extrasKept(extras, pots, perks)
        player.changeHome { it.takenForThePot(extras, pots, kept).copy(lastCooked = it.lastCooked + (slot to dish.id)) }
        if (withCare) player.changeHome { it.tapUsed(gameData.ale, TapPerk.CAREFUL_FASTER) }
        _kept.value = kept
        val fromPipe = if (pipe != null && withCare && pipeWeed.smoke(pipe.jarId, 1)) pipe.age.extraXp else 0
        val learned = if (isTopLevel(rules, xp, dish.fromLevel)) 0 else xpFrom(rules, grade, withCare) + fromPipe + xpFromSkills(perks, withCare, extras.isNotEmpty(), dish.isFresh(state.home, testMode.today()))
        val request = CookingWorker.buildRequest(
            dish.id, durationMs, slot, Promised(grade, learned, servingsNow(rules, withCare, pots, perks))
        )
        sessions.startCookingInSlot(
            CookingSession(
                id = slot,
                recipeId = dish.id,
                startedAtMs = System.currentTimeMillis(),
                durationMs = durationMs,
                workRequestId = request.id.toString(),
                extras = extra?.id.orEmpty()
            )
        )
        WorkManager.getInstance(context).enqueueAndWait(request)
    }

    private fun <T> Flow<T>.keep(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)
}
