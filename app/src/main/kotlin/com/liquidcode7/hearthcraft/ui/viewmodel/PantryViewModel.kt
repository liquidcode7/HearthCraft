package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Ale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.model.HungryGuest
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InnRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.Serving
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PantrySortMode { QUANTITY, ALPHABETICAL }

/** Reorders [stocks] according to [mode]. */
fun sortIngredientStocks(stocks: List<IngredientStock>, mode: PantrySortMode): List<IngredientStock> = when (mode) {
    PantrySortMode.QUANTITY -> stocks.sortedByDescending { it.quantity }
    PantrySortMode.ALPHABETICAL -> stocks.sortedBy { it.name }
}

@HiltViewModel
class PantryViewModel @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val gameData: GameDataRepository,
    private val guests: InnRepository
) : ViewModel() {

    val inn: Inn = gameData.inns.first()    // Bree-land's. The company can't be anywhere else yet

    val guest: StateFlow<HungryGuest?> = player.observe()
        .map { state -> state?.takeIf { it.guestName.isNotEmpty() }?.let { HungryGuest(it.guestName, it.guestDishId) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val ale: Ale = gameData.ale

    /** When the cask was filled, or null when it's empty. */
    val caskFilledAt: StateFlow<Long?> = player.observe()
        .map { state -> state?.caskFilledAt?.takeIf { it > 0 } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val aleIngredient: String = gameData.ingredients.find { it.id == ale.ingredientId }?.name ?: ale.ingredientId

    val haveForAle: StateFlow<Int> = inventory.observeIngredients()
        .map { items -> items.find { it.ingredientId == ale.ingredientId }?.quantity ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun fillCask() { viewModelScope.launch { guests.fillCask(ale) } }
    fun tapCask() { viewModelScope.launch { guests.tapCask(ale) } }

    fun dishName(id: String): String = gameData.recipes.find { it.id == id }?.name ?: id

    fun serveGuest(food: PreparedFoodDetail) {
        viewModelScope.launch { guests.serveGuest(inn, Serving(food.recipeId, food.grade)) }
    }

    fun serve(food: PreparedFoodDetail, count: Int) {
        viewModelScope.launch { guests.serve(inn, Serving(food.recipeId, food.grade), count) }
    }

    val preparedFood: StateFlow<List<PreparedFoodDetail>> = inventory.observePreparedFood()
        .map { preparedMeals(it, gameData.recipes) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** What the common room can buy. It leaves the meals the company is taking. */
    val forSale: StateFlow<List<PreparedFoodDetail>> = combine(inventory.observePreparedFood(), inventory.observePacked()) { stock, packed ->
        val pantry = preparedMeals(stock, gameData.recipes)
        notHeld(pantry, mealsHeld(packed, pantry))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allIngredients: StateFlow<List<IngredientStock>> = inventory.observeIngredients()
        .map { items ->
            items.filter { it.quantity > 0 }.map { item ->
                val name = gameData.ingredients.find { it.id == item.ingredientId }?.name ?: item.ingredientId
                IngredientStock(item.ingredientId, name, item.quantity)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _sortMode = MutableStateFlow(PantrySortMode.ALPHABETICAL)
    val sortMode: StateFlow<PantrySortMode> = _sortMode.asStateFlow()

    fun setSortMode(mode: PantrySortMode) {
        _sortMode.value = mode
    }

    val displayedIngredients: StateFlow<List<IngredientStock>> = combine(allIngredients, _sortMode) { stocks, sort ->
        sortIngredientStocks(stocks, sort)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
