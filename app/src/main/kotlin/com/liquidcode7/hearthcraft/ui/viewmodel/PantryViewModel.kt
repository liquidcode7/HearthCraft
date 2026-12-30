package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.lineFrom
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.at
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

/** [words] is empty once they've said everything they had to say. */
data class GuestWords(val innId: String, val guest: String, val words: String)

@HiltViewModel
class PantryViewModel @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val gameData: GameDataRepository,
    private val guests: InnRepository
) : ViewModel() {

    /** The one in the land they're in. */
    val inn: StateFlow<Inn> = player.observe().map { gameData.innOf(it?.home ?: Household()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), gameData.inns.first())

    val guest: StateFlow<HungryGuest?> = player.observe()
        .map { state -> state?.at(gameData.innOf(state.home))?.guest }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _lastWords = MutableStateFlow<GuestWords?>(null)
    /** What the last guest they fed had to say. */
    val lastWords: StateFlow<GuestWords?> = _lastWords.asStateFlow()

    fun dishName(id: String): String = gameData.recipes.find { it.id == id }?.name ?: id

    fun serveGuest(food: PreparedFoodDetail) {
        val here = inn.value
        viewModelScope.launch {
            val home = player.get()?.home ?: return@launch
            val guest = player.get()?.at(here)?.guest?.name ?: return@launch
            if (guests.serveGuest(here, gameData.errands, Serving(food.recipeId, food.grade))) _lastWords.value = GuestWords(here.id, guest, here.lineFrom(guest, home))
        }
    }

    fun serve(food: PreparedFoodDetail, count: Int) {
        viewModelScope.launch { guests.serve(inn.value, Serving(food.recipeId, food.grade), count) }
    }

    /** Every land's name by its id, in the order they travel through them. */
    val lands: Map<String, String> get() = gameData.lands.associate { it.id to it.name }

    val preparedFood: StateFlow<List<PreparedFoodDetail>> = inventory.observePreparedFood()
        .map { preparedMeals(it, gameData.recipes) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** What the common room can buy. It leaves the meals the company is taking. */
    val forSale: StateFlow<List<PreparedFoodDetail>> = combine(inventory.observePreparedFood(), inventory.observePacked()) { stock, packed ->
        val pantry = preparedMeals(stock, gameData.recipes)
        notHeld(pantry, mealsHeld(packed, pantry))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ingredients: StateFlow<List<IngredientStock>> = inventory.observeIngredients()
        .map { items ->
            items.filter { it.quantity > 0 }.map { item ->
                val known = gameData.ingredients.find { it.id == item.ingredientId }
                IngredientStock(item.ingredientId, known?.name ?: item.ingredientId, item.quantity, Shelf.of(known?.kind.orEmpty()), known?.region.orEmpty())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _ingredientFilter = MutableStateFlow(IngredientFilter())
    val ingredientFilter: StateFlow<IngredientFilter> = _ingredientFilter.asStateFlow()

    fun show(filter: IngredientFilter) {
        _ingredientFilter.value = filter
    }
}
