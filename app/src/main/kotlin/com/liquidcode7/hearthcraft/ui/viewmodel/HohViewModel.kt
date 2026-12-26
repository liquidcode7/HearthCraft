package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Grade
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.HohCookingSession
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.HohRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.data.repository.isHealingKnown
import com.liquidcode7.hearthcraft.worker.HohCookingWorker
import com.liquidcode7.hearthcraft.worker.enqueueAndWait
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

private const val BREW_TIME_MS = 5L * 60_000

// Athelas is athelas, so every remedy comes out the same. This is the quality one had when it was made from ordinary finds.
private val REMEDY_GRADE = Grade.FINE

@HiltViewModel
class HohViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameData: GameDataRepository,
    private val inventory: InventoryRepository,
    private val sessions: SessionRepository,
    private val player: PlayerRepository,
    private val hoh: HohRepository,
    private val transactions: Transactions
) : ViewModel() {

    val hohCookingSession: StateFlow<HohCookingSession?> = sessions.observeHohCookingSession()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val hohXpProgress: StateFlow<XpProgress> = player.observe()
        .map { xpProgress(it?.hohXp ?: 0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), XpProgress(1, 0, 100))

    val visibleHohRecipes: StateFlow<List<Recipe>> = combine(
        player.observe(),
        player.observeFoundGrimoireIds()
    ) { state, foundGrimoires ->
        val bandId = state?.chosenBandId.orEmpty()
        gameData.recipes
            .filter { it.recipeClass == "hoh" && (it.band == bandId || it.band == "all") }
            .filter { isHealingKnown(it, foundGrimoires) }
            .sortedBy { it.hohLevel }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedRecipe = MutableStateFlow<Recipe?>(null)
    val selectedRecipe: StateFlow<Recipe?> = _selectedRecipe.asStateFlow()

    /** What the selected recipe needs, next to what's in the pantry. */
    val lines: StateFlow<List<PotLine>> = combine(_selectedRecipe, inventory.observeIngredients()) { recipe, pantry ->
        potLines(recipe?.ingredients.orEmpty(), pantry)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val craftingMutex = Mutex()

    fun selectRecipe(recipe: Recipe) { _selectedRecipe.value = recipe }
    fun ingredientName(id: String): String = gameData.ingredients.find { it.id == id }?.name ?: id

    fun startCrafting() {
        val recipe = _selectedRecipe.value ?: return
        viewModelScope.launch {
            craftingMutex.withLock {
                if (sessions.activeHohCookingSession() != null) return@withLock
                val lines = potLines(recipe.ingredients, inventory.allIngredients())
                if (!lines.all { it.isEnough }) return@withLock

                val request = HohCookingWorker.buildRequest(recipe.id, BREW_TIME_MS, REMEDY_GRADE.ordinal)

                transactions.run {
                    inventory.takeLines(lines)
                    sessions.startHohCooking(
                        HohCookingSession(
                            recipeId = recipe.id,
                            startedAtMs = System.currentTimeMillis(),
                            durationMs = BREW_TIME_MS,
                            workRequestId = request.id.toString()
                        )
                    )
                    WorkManager.getInstance(context).enqueueAndWait(request)
                }
                _selectedRecipe.value = null
            }
        }
    }

    fun applyToMember(memberId: String, item: PreparedHohItemDetail) {
        viewModelScope.launch {
            hoh.applyPreparedItem(memberId, item.recipeId, item.grade)
        }
    }

    private fun xpProgress(totalXp: Int): XpProgress {
        val level = PlayerRepository.levelForTotalXp(totalXp, PlayerRepository.Track.HOH)
        val levelStartXp = PlayerRepository.totalXpForLevel(level, PlayerRepository.Track.HOH)
        val levelEndXp = PlayerRepository.totalXpForLevel(level + 1, PlayerRepository.Track.HOH)
        return XpProgress(level = level, earned = totalXp - levelStartXp, needed = levelEndXp - levelStartXp)
    }
}
