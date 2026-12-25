package com.liquidcode7.hearthcraft.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.POT_KINDS
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.RecipeIngredient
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

/** What the player has put in the pot so far. */
data class PotChoice(
    val lead: String,
    val staple: String,
    val grades: Map<String, Grade> = emptyMap()
)

/** What the kitchen can say about the pot before it's cooked. */
sealed interface PotGuess {
    data class Known(val dish: Recipe) : PotGuess
    data class Plain(val supper: Recipe, val hint: String?) : PotGuess
    data object Untried : PotGuess
}

data class PotState(
    val choice: PotChoice,
    val guess: PotGuess,
    val lines: List<PotLine>,
    val quality: PotQuality,
    val practice: Int
) {
    val hasEverything: Boolean get() = lines.all { it.isEnough }

    /** Only for a dish the player knows, and only if it could come out better. */
    val canCookWithCare: Boolean
        get() = practice > 0 && guess is PotGuess.Known && quality.grade != Grade.PRISTINE
}

@HiltViewModel
class KitchenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameData: GameDataRepository,
    private val inventory: InventoryRepository,
    private val sessions: SessionRepository,
    private val player: PlayerRepository,
    private val transactions: Transactions
) : ViewModel() {

    val leads: List<Ingredient> = potLeads(gameData.ingredients, gameData.recipes)
    private val mains: List<String> = leads.filter { it.kind in POT_KINDS }.map { it.id }
    val staples: List<Ingredient> = gameData.ingredients.filter { it.kind == STAPLE_KIND }
    private val dishes: List<Recipe> = gameData.recipes.filter { it.lead != null && !it.plain }
    val dishCount: Int = dishes.size

    val session0: StateFlow<CookingSession?> = sessions.observeCookingSlot(0).keep(null)
    val session1: StateFlow<CookingSession?> = sessions.observeCookingSlot(1).keep(null)

    val cookingXpProgress: StateFlow<XpProgress> = player.observe()
        .map { xpProgress(it?.cookingXp ?: 0) }
        .keep(XpProgress(1, 0, 100))

    val knownDishes: StateFlow<List<Recipe>> = player.observeDiscoveredIds()
        .map { known -> dishes.filter { it.id in known } }
        .keep(emptyList())

    private val choice = MutableStateFlow(firstPot())

    val pot: StateFlow<PotState?> = combine(
        choice, inventory.observeIngredients(), player.observe(), player.observeTriedPairings()
    ) { pot, pantry, state, tried ->
        val known = state?.discoveredRecipeIds.orEmpty().split(",").toSet()
        potState(pot, pantry, state ?: PlayerState(), known, tried)
    }.keep(null)

    fun chooseLead(id: String) { choice.value = choice.value.copy(lead = id) }
    fun chooseStaple(id: String) { choice.value = choice.value.copy(staple = id) }
    fun chooseGrade(id: String, grade: Grade) {
        choice.value = choice.value.copy(grades = choice.value.grades + (id to grade))
    }

    /** One tap to make something you already know. */
    fun chooseDish(dish: Recipe) {
        choice.value = choice.value.copy(lead = dish.lead ?: return, staple = dish.staple ?: return)
    }

    fun ingredientName(id: String): String = gameData.ingredients.find { it.id == id }?.name ?: id
    fun nameWhileCooking(id: String, known: List<Recipe>): String =
        nameWhileCooking(gameData.recipes, id, known.map { it.id }.toSet())
    fun ingredientsOf(dish: Recipe): List<RecipeIngredient> = potIngredients(dish.lead.orEmpty(), mains)

    // Opens on the dish everyone knows.
    private fun firstPot(): PotChoice {
        val start = dishes.first { it.knownAtStart }
        return PotChoice(lead = start.lead.orEmpty(), staple = start.staple.orEmpty())
    }

    private fun potState(
        pot: PotChoice, pantry: List<InventoryItem>, state: PlayerState, known: Set<String>, tried: Set<String>
    ): PotState {
        val dish = dishFor(gameData.recipes, pot.lead, pot.staple)
        val lines = potLines(potIngredients(pot.lead, mains), pantry, pot.grades)
        return PotState(
            choice = pot,
            guess = guess(dish, pot, known, tried),
            lines = lines,
            quality = potQuality(dish, lines, state.cookingLevel),
            practice = state.practice
        )
    }

    private fun guess(dish: Recipe, pot: PotChoice, known: Set<String>, tried: Set<String>): PotGuess = when {
        dish.id in known -> PotGuess.Known(dish)
        pairing(pot.lead, pot.staple) !in tried -> PotGuess.Untried
        // Once the real dish is known there's nothing left to hint at.
        else -> PotGuess.Plain(dish, dishes.find { it.lead == pot.lead && it.id !in known }?.hint)
    }

    private val cookingMutex = Mutex()

    fun startCooking(withCare: Boolean = false) {
        val pot = choice.value
        viewModelScope.launch {
            cookingMutex.withLock { transactions.run { cook(pot, withCare) } }
        }
    }

    // Takes the ingredients, fills the slot and starts the timer as one save.
    private suspend fun cook(pot: PotChoice, withCare: Boolean) {
        val slot = listOf(0, 1).firstOrNull { sessions.activeCookingSlot(it) == null } ?: return
        val pantry = inventory.allIngredients()
        val dish = dishFor(gameData.recipes, pot.lead, pot.staple)
        val lines = potLines(potIngredients(pot.lead, mains), pantry, pot.grades)
        if (!lines.all { it.isEnough }) return
        val state = player.get() ?: return
        val planned = potQuality(dish, lines, state.cookingLevel).grade
        // The second half of a double tap has no practice left. Stop it before it cooks a plain pot.
        if (withCare && state.practice == 0) return
        // Settled now, not when the pot is done, so restarting the app can't roll it again.
        val grade = if (withCare) cookWithCare(planned, player.spendPractice()) else planned
        val care = when {
            !withCare -> Care.NONE
            grade > planned -> Care.WORKED
            else -> Care.MISSED
        }

        inventory.takeLines(lines)
        val request = CookingWorker.buildRequest(dish.id, pot.staple, dish.durationMs, slot, grade, care)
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
