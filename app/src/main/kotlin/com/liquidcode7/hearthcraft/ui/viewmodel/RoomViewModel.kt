package com.liquidcode7.hearthcraft.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.model.HouseRoom
import com.liquidcode7.hearthcraft.data.model.RoomQuest
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isNewTo
import com.liquidcode7.hearthcraft.data.model.looksNow
import com.liquidcode7.hearthcraft.data.model.mealsFrom
import com.liquidcode7.hearthcraft.data.model.pictureNow
import com.liquidcode7.hearthcraft.data.model.questsNow
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.RoomRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What someone wants, and how close the player is. [things] go by name, and [meals] is what they'd be given, empty until there's enough. */
data class RoomQuestDetail(val quest: RoomQuest, val things: List<PotLine>, val meals: List<PreparedFoodDetail>) {
    val isReady: Boolean get() = meals.size == quest.meals && things.all { it.isEnough }
}

data class RoomDetail(val room: HouseRoom, val picture: String, val looks: List<String>, val isNew: Boolean, val quests: List<RoomQuestDetail>)

@HiltViewModel
class RoomViewModel @Inject constructor(
    private val gameData: GameDataRepository,
    private val work: RoomRepository,
    player: PlayerRepository,
    inventory: InventoryRepository
) : ViewModel() {
    val rooms: StateFlow<List<RoomDetail>> = combine(
        player.observe(), inventory.observeIngredients(), inventory.observePreparedFood(), inventory.observePacked()
    ) { state, pantry, stock, packed ->
        val home = state?.home ?: return@combine emptyList()
        val meals = preparedMeals(stock, gameData.recipes, gameData.extras)
        val spare = notHeld(meals, mealsHeld(packed, meals))
        gameData.greatHouse.rooms.map { room ->
            RoomDetail(room, room.pictureNow(home.done), room.looksNow(home.done), room.isNewTo(home), room.questsNow(home.done).map { quest ->
                val given = quest.mealsFrom(spare.associate { it.serving to it.quantity }, gameData.recipes).orEmpty()
                RoomQuestDetail(
                    quest,
                    things = quest.takes.map { (id, count) -> PotLine(nameOf(id), count, pantry.find { it.ingredientId == id }?.quantity ?: 0) },
                    meals = given.mapNotNull { plate -> spare.find { it.serving == plate } }
                )
            })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun nameOf(id: String): String = gameData.ingredients.find { it.id == id }?.name ?: id

    private val _thanks = MutableStateFlow<RoomQuest?>(null)
    /** Someone just helped, until the player has read what they said. */
    val thanks: StateFlow<RoomQuest?> = _thanks.asStateFlow()
    fun thanksSeen() { _thanks.value = null }

    fun visit(room: HouseRoom) { viewModelScope.launch { work.visit(room) } }

    fun give(detail: RoomQuestDetail) {
        viewModelScope.launch { if (work.give(detail.quest, detail.meals.map { it.serving }, gameData.recipes)) _thanks.value = detail.quest }
    }
}
