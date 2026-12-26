package com.liquidcode7.hearthcraft.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.STAPLE_KIND
import com.liquidcode7.hearthcraft.data.model.dishFor
import com.liquidcode7.hearthcraft.data.model.potIngredients
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository.Companion.pairing
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.data.repository.nameWhileCooking
import com.liquidcode7.hearthcraft.worker.Care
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

/** Which dish is open, and what the player has picked for it. */
data class PotChoice(
    val dishId: String? = null,   // null means the book is showing
    val staple: String? = null,
    val grades: Map<String, Grade> = emptyMap()
)

@HiltViewModel
class KitchenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameData: GameDataRepository,
    private val inventory: InventoryRepository,
    private val sessions: SessionRepository,
    private val player: PlayerRepository,
    private val transactions: Transactions
) : ViewModel() {

    val staples: List<Ingredient> = gameData.ingredients.filter { it.kind == STAPLE_KIND }

    val session0: StateFlow<CookingSession?> = sessions.observeCookingSlot(0).keep(null)
    val session1: StateFlow<CookingSession?> = sessions.observeCookingSlot(1).keep(null)

    val cookingXpProgress: StateFlow<XpProgress> = player.observe()
        .map { xpProgress(it?.cookingXp ?: 0) }
        .keep(XpProgress(1, 0, 100))

    val knownIds: StateFlow<Set<String>> = player.observeDiscoveredIds().keep(emptySet())

    private val choice = MutableStateFlow(PotChoice())

    val book: StateFlow<List<BookEntry>> = combine(
        choice, inventory.observeIngredients(), player.observeDiscoveredIds(), player.observeDiscoveredIngredientIds()
    ) { picks, pantry, known, found ->
        kitchenBook(gameData.recipes, gameData.ingredients, known, found, pantry, picks.grades)
    }.keep(emptyList())

    /** The open dish, or null while the book is showing. */
    val pot: StateFlow<PotState?> = combine(
        choice, book, player.observe(), player.observeTriedPairings()
    ) { picks, entries, state, tried ->
        entries.find { it.dish.id == picks.dishId }?.let { entry ->
            PotState(
                entry = entry,
                staple = stapleInPot(entry, picks.staple, tried),
                triedStaples = staples.map { it.id }.filter { pairing(entry.dish.lead.orEmpty(), it) in tried }.toSet(),
                quality = potQuality(entry.dish, entry.lines, (state ?: PlayerState()).cookingLevel),
                practice = state?.practice ?: 0
            )
        }
    }.keep(null)

    // The qualities stay picked, so cooking the good stuff twice doesn't mean picking it twice.
    fun open(dish: Recipe) { choice.value = choice.value.copy(dishId = dish.id, staple = null) }
    fun close() { choice.value = choice.value.copy(dishId = null, staple = null) }
    fun chooseStaple(id: String) { choice.value = choice.value.copy(staple = id) }
    fun chooseGrade(id: String, grade: Grade) {
        choice.value = choice.value.copy(grades = choice.value.grades + (id to grade))
    }

    fun ingredientName(id: String): String = gameData.ingredients.find { it.id == id }?.name ?: id
    fun nameWhileCooking(id: String, known: Set<String>): String = nameWhileCooking(gameData.recipes, id, known)

    private val cookingMutex = Mutex()

    fun startCooking(withCare: Boolean = false) {
        val lead = pot.value?.entry?.dish?.lead ?: return
        val staple = pot.value?.staple ?: return
        val grades = choice.value.grades
        // Closed first, so the second half of a double tap finds nothing to cook.
        if (choice.value.dishId == null) return
        close()
        viewModelScope.launch {
            cookingMutex.withLock { transactions.run { cook(lead, staple, grades, withCare) } }
        }
    }

    // Takes the ingredients, fills the slot and starts the timer as one save.
    private suspend fun cook(lead: String, staple: String, grades: Map<String, Grade>, withCare: Boolean) {
        val slot = listOf(0, 1).firstOrNull { sessions.activeCookingSlot(it) == null } ?: return
        val pantry = inventory.allIngredients()
        val dish = dishFor(gameData.recipes, lead, staple)
        val lines = potLines(potIngredients(lead, mainsOf(gameData.ingredients)), pantry, grades)
        if (!lines.all { it.isEnough }) return
        val state = player.get() ?: return
        val planned = potQuality(dish, lines, state.cookingLevel).grade
        // Asked for care with no practice to spend. Don't quietly cook an ordinary pot.
        if (withCare && state.practice == 0) return
        // Settled now, not when the pot is done, so restarting the app can't roll it again.
        val grade = if (withCare) cookWithCare(planned, player.spendPractice()) else planned
        val care = when {
            !withCare -> Care.NONE
            grade > planned -> Care.WORKED
            else -> Care.MISSED
        }

        inventory.takeLines(lines)
        val request = CookingWorker.buildRequest(dish.id, staple, dish.durationMs, slot, grade, care)
        sessions.startCookingInSlot(
            CookingSession(
                id = slot,
                recipeId = dish.id,
                startedAtMs = System.currentTimeMillis(),
                durationMs = dish.durationMs,
                workRequestId = request.id.toString()
            )
        )
        WorkManager.getInstance(context).enqueueAndWait(request)
    }

    private fun xpProgress(totalXp: Int): XpProgress {
        val level = PlayerRepository.levelForTotalXp(totalXp, PlayerRepository.Track.COOKING)
        val levelStartXp = PlayerRepository.totalXpForLevel(level, PlayerRepository.Track.COOKING)
        val levelEndXp = PlayerRepository.totalXpForLevel(level + 1, PlayerRepository.Track.COOKING)
        return XpProgress(
            level = level,
            earned = totalXp - levelStartXp,
            needed = (levelEndXp - levelStartXp).coerceAtLeast(1)
        )
    }

    private fun <T> Flow<T>.keep(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)
}
