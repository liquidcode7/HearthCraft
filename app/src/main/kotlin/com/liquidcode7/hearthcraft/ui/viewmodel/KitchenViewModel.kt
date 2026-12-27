package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.servingsFrom
import com.liquidcode7.hearthcraft.worker.Promised
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.data.model.xpFrom
import com.liquidcode7.hearthcraft.data.model.LevelProgress
import com.liquidcode7.hearthcraft.data.model.cookingLevel
import com.liquidcode7.hearthcraft.data.model.cookingXp
import com.liquidcode7.hearthcraft.data.model.isTopLevel
import com.liquidcode7.hearthcraft.data.repository.PipeWeedRepository
import com.liquidcode7.hearthcraft.data.model.pipesFor
import com.liquidcode7.hearthcraft.data.model.Smoker
import com.liquidcode7.hearthcraft.data.model.Pipe
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Camp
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

data class CampDetail(val hasSecondFire: Boolean, val hasKitchen: Boolean, val gold: Int)

/** Which dish is open, and how the player means to cook it. */
data class PotChoice(
    val dishId: String? = null,   // null means the book is showing
    val withCare: Boolean = false,
    val jarId: Int? = null      // what they're smoking while it cooks, or null for nothing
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

    val session0: StateFlow<CookingSession?> = sessions.observeCookingSlot(0).keep(null)
    val session1: StateFlow<CookingSession?> = sessions.observeCookingSlot(1).keep(null)

    /** Pots that are done and haven't been seen yet. */
    val donePots: StateFlow<List<DonePot>> = player.observe().map { it?.donePots.orEmpty() }.keep(emptyList())
    fun potsSeen(count: Int) { viewModelScope.launch { transactions.run { player.potsSeen(count) } } }

    /** What the camp has, and the gold to add to it. */
    val camp: StateFlow<CampDetail> = player.observe()
        .map { CampDetail(it?.hasSecondFire == true, it?.hasKitchen == true, it?.money ?: 0) }
        .keep(CampDetail(hasSecondFire = false, hasKitchen = false, gold = 0))
    val campPrices: Camp = gameData.camp

    fun buildSecondFire() { viewModelScope.launch { transactions.run { player.buildSecondFire(campPrices.secondFire) } } }
    fun buildKitchen() { viewModelScope.launch { transactions.run { player.buildKitchen(campPrices.kitchen) } } }

    private val choice = MutableStateFlow(PotChoice())

    val book: StateFlow<List<BookEntry>> = combine(
        inventory.observeIngredients(), player.observeDiscoveredIds(), player.observe(), inventory.observePreparedFood()
    ) { pantry, known, state, cooked ->
        kitchenBook(gameData.recipes, known, pantry, state?.cookingXp ?: 0, rules, cooked)
    }.keep(emptyList())

    val level: StateFlow<LevelProgress> = player.observe().map { cookingLevel(rules, it?.cookingXp ?: 0) }.keep(cookingLevel(rules, xp = 0))

    /** The open dish, or null while the book is showing. */
    val pot: StateFlow<PotState?> = combine(choice, book, player.observe()) { picked, entries, state ->
        entries.find { it.dish.id == picked.dishId }?.let { potState(it, picked.withCare, state?.hasKitchen == true, rules) }
    }.keep(null)

    // Quick or careful stays picked, so cooking the same way again is one tap.
    fun open(dish: Recipe) { choice.value = choice.value.copy(dishId = dish.id, jarId = null) }
    fun close() { choice.value = choice.value.copy(dishId = null) }
    fun chooseCare(withCare: Boolean) { choice.value = choice.value.copy(withCare = withCare) }

    fun choosePipe(jarId: Int?) { choice.value = choice.value.copy(jarId = jarId) }

    /** What the cook could smoke with the open dish. Only with care, and not at the top level, when there's no more XP to get. */
    val pipes: StateFlow<List<Pipe>> = combine(pot, pipeWeed.observeJars(), ticking(A_MINUTE_MS)) { open, jars, now ->
        if (open == null || !open.withCare || open.entry.isTopLevel) emptyList() else gameData.pipeWeed.pipesFor(Smoker.COOK, jars, now)
    }.keep(emptyList())

    val pickedPipe: StateFlow<Pipe?> = combine(pipes, choice) { offered, picked -> offered.find { it.jarId == picked.jarId } }.keep(null)

    /** Where to go for anything the open dish is short of. */
    val sources: StateFlow<Map<String, Source>> = combine(pot, player.observe()) { open, state ->
        open?.entry?.lines.orEmpty().filter { !it.isEnough }
            .associate { it.id to sourceOf(it.id, gameData.land, countsFrom(state?.explored.orEmpty())) }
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
            cookingMutex.withLock { transactions.run { cook(dish, picked.withCare, pipe) } }
        }
    }

    // Takes the ingredients, fills the slot and starts the timer as one save.
    private suspend fun cook(dish: Recipe, withCare: Boolean, pipe: Pipe?) {
        val state = player.get() ?: return
        val fires = if (state.hasSecondFire) listOf(0, 1) else listOf(0)
        val slot = fires.firstOrNull { sessions.activeCookingSlot(it) == null } ?: return
        val lines = potLines(dish.ingredients, inventory.allIngredients())
        if (!lines.all { it.isEnough }) return
        val xp = state.cookingXp
        // Settled now, not when the pot is done, so restarting the app can't roll it again.
        val grade = cookPot(rules, skill(rules, xp, withCare, state.hasKitchen))
        val durationMs = testMode.timer(cookMinutes(rules, withCare, xp) * 60_000L)

        inventory.takeLines(lines)
        val fromPipe = if (pipe != null && withCare && pipeWeed.smoke(pipe.jarId, 1)) pipe.age.extraXp else 0
        val learned = if (isTopLevel(rules, xp)) 0 else xpFrom(rules, grade, withCare) + fromPipe
        val request = CookingWorker.buildRequest(
            dish.id, durationMs, slot, Promised(grade, learned, servingsFrom(rules, withCare))
        )
        sessions.startCookingInSlot(
            CookingSession(
                id = slot,
                recipeId = dish.id,
                startedAtMs = System.currentTimeMillis(),
                durationMs = durationMs,
                workRequestId = request.id.toString()
            )
        )
        WorkManager.getInstance(context).enqueueAndWait(request)
    }

    private fun <T> Flow<T>.keep(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)
}
