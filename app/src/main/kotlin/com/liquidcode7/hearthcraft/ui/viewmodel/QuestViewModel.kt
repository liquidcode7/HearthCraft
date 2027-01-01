package com.liquidcode7.hearthcraft.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PipeWeedRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Every quest they've been given, each list under the names of the lands. */
data class QuestLists(val open: Map<String, List<LogQuest>>, val finished: Map<String, List<LogQuest>>)

/** The quest log. It only shows things: quests are finished with the people who asked. */
@HiltViewModel
class QuestViewModel @Inject constructor(
    private val gameData: GameDataRepository,
    player: PlayerRepository,
    inventory: InventoryRepository,
    pipeWeed: PipeWeedRepository
) : ViewModel() {
    private val sources by lazy { QuestSources(gameData.errands, gameData.house, gameData.lands, gameData.inns, gameData.greatHouse, gameData.recipes, gameData.ale, ::nameOf) }

    /** Null until the save has been read. */
    val lists: StateFlow<QuestLists?> = combine(
        player.observe(), inventory.observeIngredients(), inventory.observePreparedFood(), inventory.observePacked(), combine(pipeWeed.observeBeds(), ticking(A_MINUTE_MS), ::Pair)
    ) { state, pantry, stock, packed, (beds, now) ->
        if (state == null) return@combine null
        val meals = preparedMeals(stock, gameData.recipes, gameData.extras)
        val carried = Carried(pantry.associate { it.ingredientId to it.quantity }, notHeld(meals, mealsHeld(packed, meals)))
        val (finished, open) = questLog(sources, state, carried, beds, now).partition { it.isDone }
        val hereId = state.home.landId
        QuestLists(questsByLand(open, gameData.lands, hereId), questsByLand(finished, gameData.lands, hereId))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun landName(id: String): String = gameData.land(id).nameInText

    private fun nameOf(id: String): String =
        gameData.addIns.find { it.id == id }?.name ?: gameData.ingredients.find { it.id == id }?.name ?: gameData.recipes.find { it.id == id }?.name ?: id
}
