package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.home
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.Cask
import com.liquidcode7.hearthcraft.data.model.Yeast
import com.liquidcode7.hearthcraft.data.model.aleCasks
import com.liquidcode7.hearthcraft.data.model.aleStep
import com.liquidcode7.hearthcraft.data.model.yeastsOf
import com.liquidcode7.hearthcraft.data.repository.AleRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.Verdict
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Where the player is with ale. [yeasts] is what they've found, plainest first, and the last one is what they brew with. */
data class AleDetail(
    val step: AleStep, val ale: Ale, val casks: List<Cask>, val barrels: Int, val yeasts: List<Yeast>,
    val barley: Int, val gold: Int, val rounds: Int, val orderFrom: Long
) {
    val hasRecipe: Boolean get() = step >= AleStep.ENTERED
    val hasEmptyBarrel: Boolean get() = casks.size < barrels
    val yeastHint: String? get() = (ale.yeasts - yeasts.toSet()).firstOrNull()?.hint
}

/** The recipe and barrels in the Kitchen, and the ale side of the Pony. */
@HiltViewModel
class AleViewModel @Inject constructor(
    private val brewery: AleRepository,
    player: PlayerRepository,
    inventory: InventoryRepository,
    gameData: GameDataRepository
) : ViewModel() {
    val rules: Ale = gameData.ale

    val ingredientName: String = gameData.ingredients.find { it.id == rules.ingredientId }?.name ?: rules.ingredientId

    val detail: StateFlow<AleDetail?> = combine(player.observe(), inventory.observeIngredients()) { state, pantry ->
        state?.let {
            AleDetail(
                step = it.aleStep, ale = rules, casks = it.aleCasks, barrels = it.barrels, yeasts = rules.yeastsOf(it),
                barley = pantry.find { item -> item.ingredientId == rules.ingredientId }?.quantity ?: 0, gold = it.money, rounds = it.aleRounds,
                orderFrom = it.home.aleOrderFrom
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _verdict = MutableStateFlow<Verdict?>(null)
    val verdict: StateFlow<Verdict?> = _verdict.asStateFlow()

    fun enter() { viewModelScope.launch { brewery.enter() } }
    fun brew() { viewModelScope.launch { brewery.brew(rules) } }
    fun judge(cask: Cask) { viewModelScope.launch { brewery.judge(rules, cask)?.let { _verdict.value = it } } }
    fun verdictSeen() { _verdict.value = null }
    fun sell(cask: Cask) { viewModelScope.launch { brewery.sell(rules, cask) } }
    fun fillOrder(cask: Cask) { viewModelScope.launch { brewery.fillOrder(rules, cask) } }
    fun keep(cask: Cask) { viewModelScope.launch { brewery.keep(rules, cask) } }
    fun buyBarrel() { viewModelScope.launch { brewery.buyBarrel(rules) } }
}
