package com.liquidcode7.hearthcraft.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.cookPot
import com.liquidcode7.hearthcraft.data.model.cookTimeMs
import com.liquidcode7.hearthcraft.data.model.skill
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.data.repository.potsCooked
import com.liquidcode7.hearthcraft.worker.CookingWorker
import com.liquidcode7.hearthcraft.worker.enqueueAndWait
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/** Which dish is open, and how the player means to cook it. */
data class PotChoice(
    val dishId: String? = null,   // null means the book is showing
    val withCare: Boolean = false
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

    val rules: Cooking = gameData.cooking

    val session0: StateFlow<CookingSession?> = sessions.observeCookingSlot(0).keep(null)
    val session1: StateFlow<CookingSession?> = sessions.observeCookingSlot(1).keep(null)

    private val choice = MutableStateFlow(PotChoice())

    val book: StateFlow<List<BookEntry>> = combine(
        inventory.observeIngredients(), player.observeDiscoveredIds(), player.observe()
    ) { pantry, known, state ->
        kitchenBook(gameData.recipes, known, pantry, state?.potsCooked.orEmpty(), rules)
    }.keep(emptyList())

    /** The open dish, or null while the book is showing. */
    val pot: StateFlow<PotState?> = combine(choice, book) { picked, entries ->
        entries.find { it.dish.id == picked.dishId }?.let { potState(it, picked.withCare, rules) }
    }.keep(null)

    // Quick or careful stays picked, so cooking the same way again is one tap.
    fun open(dish: Recipe) { choice.value = choice.value.copy(dishId = dish.id) }
    fun close() { choice.value = choice.value.copy(dishId = null) }
    fun chooseCare(withCare: Boolean) { choice.value = choice.value.copy(withCare = withCare) }

    fun ingredientName(id: String): String = gameData.ingredients.find { it.id == id }?.name ?: id
    fun dishName(id: String): String = gameData.recipes.find { it.id == id }?.name ?: id

    private val cookingMutex = Mutex()

    fun startCooking() {
        val picked = choice.value
        // Closed first, so the second half of a double tap finds nothing to cook.
        val dish = gameData.recipes.find { it.id == picked.dishId } ?: return
        close()
        viewModelScope.launch {
            cookingMutex.withLock { transactions.run { cook(dish, picked.withCare) } }
        }
    }

    // Takes the ingredients, fills the slot and starts the timer as one save.
    private suspend fun cook(dish: Recipe, withCare: Boolean) {
        val slot = listOf(0, 1).firstOrNull { sessions.activeCookingSlot(it) == null } ?: return
        val lines = potLines(dish.ingredients, inventory.allIngredients())
        if (!lines.all { it.isEnough }) return
        val timesCooked = player.get()?.potsCooked?.get(dish.id) ?: 0
        // Settled now, not when the pot is done, so restarting the app can't roll it again.
        val grade = cookPot(rules, skill(rules, timesCooked, withCare))
        val durationMs = cookTimeMs(rules, withCare)

        inventory.takeLines(lines)
        val request = CookingWorker.buildRequest(dish.id, durationMs, slot, grade)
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
