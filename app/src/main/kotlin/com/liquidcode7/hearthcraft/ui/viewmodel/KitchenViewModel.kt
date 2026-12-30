package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.extraFor
import com.liquidcode7.hearthcraft.data.model.hasForThePot
import com.liquidcode7.hearthcraft.data.model.takenForThePot
import com.liquidcode7.hearthcraft.data.model.hasKitchenAt
import com.liquidcode7.hearthcraft.data.model.cookingPlacesAt
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.servingsFrom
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
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.cookPot
import com.liquidcode7.hearthcraft.data.model.cookMinutes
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
    val extras: List<String> = emptyList()  // what goes in from the spice shelf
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

    val book: StateFlow<List<BookEntry>> = combine(
        inventory.observeIngredients(), player.observeDiscoveredIds(), player.observe(), inventory.observePreparedFood()
    ) { pantry, known, state, cooked ->
        kitchenBook(gameData.recipes, known, pantry, state?.cookingXp ?: 0, rules, cooked)
    }.keep(emptyList())

    val pages: StateFlow<List<LandPage>> = book.map { pagesOf(it, gameData.lands) }.keep(emptyList())

    val level: StateFlow<LevelProgress> = player.observe().map { cookingLevel(rules, it?.cookingXp ?: 0) }.keep(cookingLevel(rules, xp = 0))

    /** The open dish, or null while the book is showing. */
    val pot: StateFlow<PotState?> = combine(choice, book, player.observe()) { picked, entries, state ->
        entries.find { it.dish.id == picked.dishId }?.let { potState(it, picked.withCare, state != null && hasKitchenAt(state, System.currentTimeMillis()), rules) }
    }.keep(null)

    // Quick or careful stays picked, so cooking the same way again is one tap. Extras don't, so none are used by accident.
    fun open(dish: Recipe) { choice.value = choice.value.copy(dishId = dish.id, jarId = null, extras = emptyList()) }
    fun close() { choice.value = choice.value.copy(dishId = null) }
    fun chooseCare(withCare: Boolean) { choice.value = choice.value.copy(withCare = withCare) }

    /** What could go in the open pot from the spice shelf. */
    val extras: StateFlow<PotExtras?> = combine(choice, player.observe()) { picked, state ->
        state?.let { extrasFor(it.home, picked.extras, gameData.extras) }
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
        open?.entry?.lines.orEmpty().filter { !it.isEnough }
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
            cookingMutex.withLock { transactions.run { cook(dish, picked.withCare, pipe, picked.extras) } }
        }
    }

    // Takes the ingredients and extras, fills the slot and starts the timer as one save.
    private suspend fun cook(dish: Recipe, withCare: Boolean, pipe: Pipe?, extraIds: List<String>) {
        val state = player.get() ?: return
        val now = System.currentTimeMillis()
        val slot = cookingPlacesAt(state, now).firstOrNull { sessions.activeCookingSlot(it) == null } ?: return
        val lines = potLines(dish.ingredients, inventory.allIngredients())
        if (!lines.all { it.isEnough }) return
        val extras = extraIds.mapNotNull(::extra)
        if (!state.home.hasForThePot(extras)) return
        val extra = extraFor(extras, gameData.extras)
        if (extra == null && extras.isNotEmpty()) return      // they can't go in together
        val xp = state.cookingXp
        // Settled now, not when the pot is done, so restarting the app can't roll it again.
        val grade = cookPot(rules, skill(rules, xp, withCare, hasKitchenAt(state, now), dish.fromLevel))
        val durationMs = testMode.timer(cookMinutes(rules, withCare, xp, dish.fromLevel) * 60_000L)

        inventory.takeLines(lines)
        if (extras.isNotEmpty()) player.changeHome { it.takenForThePot(extras) }
        val fromPipe = if (pipe != null && withCare && pipeWeed.smoke(pipe.jarId, 1)) pipe.age.extraXp else 0
        val learned = if (isTopLevel(rules, xp, dish.fromLevel)) 0 else xpFrom(rules, grade, withCare) + fromPipe
        val request = CookingWorker.buildRequest(
            dish.id, durationMs, slot, Promised(grade, learned, servingsFrom(rules, withCare))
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
