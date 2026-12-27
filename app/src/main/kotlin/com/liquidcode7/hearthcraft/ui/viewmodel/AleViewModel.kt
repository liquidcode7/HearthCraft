package com.liquidcode7.hearthcraft.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.agedIn
import com.liquidcode7.hearthcraft.data.model.aleStep
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InnRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Where the player is with ale. [ale] only has the ages their barrels can reach, and [filledAt] is null while the cask is empty. */
data class AleDetail(val step: AleStep, val ale: Ale, val hasBarrels: Boolean, val filledAt: Long?, val barley: Int, val gold: Int)

/** The cellar in the Kitchen, and the ale side of the Pony. */
@HiltViewModel
class AleViewModel @Inject constructor(
    private val inn: InnRepository,
    player: PlayerRepository,
    inventory: InventoryRepository,
    gameData: GameDataRepository
) : ViewModel() {
    private val rules: Ale = gameData.ale

    val ingredientName: String = gameData.ingredients.find { it.id == rules.ingredientId }?.name ?: rules.ingredientId

    val detail: StateFlow<AleDetail?> = combine(player.observe(), inventory.observeIngredients()) { state, pantry ->
        state?.let {
            AleDetail(
                step = it.aleStep, ale = rules.agedIn(it.hasGoodBarrels), hasBarrels = it.hasGoodBarrels,
                filledAt = it.caskFilledAt.takeIf { at -> at > 0 },
                barley = pantry.find { item -> item.ingredientId == rules.ingredientId }?.quantity ?: 0, gold = it.money
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun takeRecipe() { viewModelScope.launch { inn.takeRecipe() } }
    fun buildCellar() { viewModelScope.launch { inn.buildCellar(rules) } }
    fun buyBarrels() { viewModelScope.launch { inn.buyBarrels(rules) } }
    fun fillCask() { viewModelScope.launch { inn.fillCask(rules) } }
    fun tapCask() { viewModelScope.launch { inn.tapCask(rules) } }
}
