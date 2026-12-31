package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.GuestThanks
import com.liquidcode7.hearthcraft.data.model.Perk
import com.liquidcode7.hearthcraft.data.model.thanksFrom
import com.liquidcode7.hearthcraft.data.model.cookingXp
import com.liquidcode7.hearthcraft.data.repository.HouseRepository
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
data class GuestWords(val innId: String, val guest: String, val words: String, val thanks: List<String> = emptyList())

/** What can go on a meal that's cooked already. [mealsEach] is how many one extra does, and [plain] the meals nobody is holding. */
data class AtThePlate(val mealsEach: Int, val shelf: Map<AddIn, Int>, val plain: List<PreparedFoodDetail>)

@HiltViewModel
class PantryViewModel @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val gameData: GameDataRepository,
    private val guests: InnRepository,
    private val house: HouseRepository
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
            val state = player.get() ?: return@launch
            val guest = state.at(here).guest?.name ?: return@launch
            val dish = gameData.recipes.find { it.id == food.serving.recipeId } ?: return@launch
            val thanks = gameData.landOf(state.home).thanksFrom(state.home, gameData.cooking, state.cookingXp, dish)
            if (!guests.serveGuest(here, gameData.errands, food.serving, thanks, gameData.ale)) return@launch
            _lastWords.value = GuestWords(here.id, guest, here.lineFrom(guest, state.home), thanksWords(thanks))
        }
    }

    private fun thanksWords(thanks: GuestThanks): List<String> = listOfNotNull(
        if (thanks.xp > 0) "+${thanks.xp} cooking XP" else null,
        thanks.addInId?.let { id -> "They left something for the spice shelf: ${gameData.addIns.first { it.id == id }.name}." }
    )

    fun serve(food: PreparedFoodDetail, count: Int) {
        viewModelScope.launch { guests.serve(inn.value, food.serving, count) }
    }

    /** Every land's name by its id, in the order they travel through them. */
    val lands: Map<String, String> get() = gameData.lands.associate { it.id to it.name }

    val preparedFood: StateFlow<List<PreparedFoodDetail>> = inventory.observePreparedFood()
        .map { preparedMeals(it, gameData.recipes, gameData.extras) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** What the common room can buy. It leaves the meals the company is taking. */
    val forSale: StateFlow<List<PreparedFoodDetail>> = combine(inventory.observePreparedFood(), inventory.observePacked()) { stock, packed ->
        val pantry = preparedMeals(stock, gameData.recipes, gameData.extras)
        notHeld(pantry, mealsHeld(packed, pantry))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Null without the skill, or with nothing on the shelf. */
    val atThePlate: StateFlow<AtThePlate?> = combine(player.observe(), forSale) { state, meals ->
        val home = state?.home ?: return@combine null
        val mealsEach = gameData.perksOf(home)[Perk.PLATE_MEALS]
        val shelf = gameData.addIns.associateWith { home.addIns[it.id] ?: 0 }.filterValues { it > 0 }
        if (mealsEach == 0 || shelf.isEmpty()) null else AtThePlate(mealsEach, shelf, meals.filter { it.extra == null })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun addAtThePlate(addIn: AddIn, food: PreparedFoodDetail) {
        viewModelScope.launch {
            val choice = atThePlate.value ?: return@launch
            // No more than there are to spare, so nobody's packed meal is taken.
            val spare = choice.plain.find { it.serving == food.serving }?.quantity ?: 0
            house.addAtThePlate(addIn, food.serving, minOf(choice.mealsEach, spare))
        }
    }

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
