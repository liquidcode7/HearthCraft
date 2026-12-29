package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.worker.REMEDY_GRADE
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

private const val BREW_TIME_MS = 5L * 60_000

/** Something they know how to make, with what it needs next to what's in the pantry. */
data class Concoction(val recipe: Recipe, val lines: List<PotLine>)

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

    val concoctions: StateFlow<List<Concoction>> = combine(
        player.observe(),
        player.observeFoundGrimoireIds(),
        inventory.observeIngredients()
    ) { state, foundGrimoires, pantry ->
        val bandId = state?.chosenBandId.orEmpty()
        gameData.recipes
            .filter { it.recipeClass == "hoh" && (it.band == bandId || it.band == "all") }
            .filter { isHealingKnown(it, foundGrimoires) }
            .sortedBy { it.hohLevel }
            .map { Concoction(it, potLines(it.ingredients, pantry)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val craftingMutex = Mutex()

    fun ingredientName(id: String): String = gameData.ingredients.find { it.id == id }?.name ?: id

    fun startCrafting(recipe: Recipe) {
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
