package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Draught
import com.liquidcode7.hearthcraft.data.model.stillAt
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.model.HomeBuild
import com.liquidcode7.hearthcraft.data.model.House
import com.liquidcode7.hearthcraft.data.model.MANTELPIECE
import com.liquidcode7.hearthcraft.data.model.OLD_HOUSE
import com.liquidcode7.hearthcraft.data.model.doneSoFar
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.repository.AleRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.HouseRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.TestMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Something that's built and turns things out. [readyAt] is null while it's waiting for something to be put in. */
data class WorkingBuild(val build: HomeBuild, val makesName: String, val takesName: String, val have: Int, val readyAt: Long?, val draught: Draught? = null) {
    /** A still goes by what it brews, because that's what the player is looking for. */
    val title: String get() = draught?.name ?: build.name
}

data class HouseDetail(
    val built: List<HomeBuild>,
    val open: List<HomeBuild>,
    val later: List<HomeBuild>,
    val working: List<WorkingBuild>,
    val keepsakes: List<String>,
    val gold: Int,
    val still: WorkingBuild?        // what they brew draughts with where they are, if they have one
) {
    val isTheirs: Boolean get() = built.any { it.id == OLD_HOUSE }
    fun has(id: String): Boolean = built.any { it.id == id }
}

@HiltViewModel
class HouseViewModel @Inject constructor(
    private val gameData: GameDataRepository,
    private val work: HouseRepository,
    private val brewery: AleRepository,
    private val testMode: TestMode,
    player: PlayerRepository,
    inventory: InventoryRepository
) : ViewModel() {
    private val house: House = gameData.house

    val detail: StateFlow<HouseDetail?> = combine(player.observe(), inventory.observeIngredients()) { state, pantry ->
        if (state == null) return@combine null
        val home = state.home
        val done = doneSoFar(state, gameData.bree)
        val (built, notYet) = house.builds.partition { it.id in home.built }
        fun atWork(build: HomeBuild): WorkingBuild? = build.makes?.let { makes ->
            WorkingBuild(build, nameOf(makes.id), nameOf(makes.takes), pantry.find { it.ingredientId == makes.takes }?.quantity ?: 0, home.readyAt[build.id], draught = gameData.draughts.find { it.id == makes.id })
        }
        HouseDetail(
            built = built,
            open = notYet.filter { it.isOpen(done) },
            later = notYet.filter { !it.isOpen(done) },
            working = built.filterNot { it.isStill }.mapNotNull(::atWork),
            still = stillAt(gameData.landOf(home), house, home)?.let(::atWork),
            keepsakes = if (MANTELPIECE in home.built) house.keepsakes.filterKeys { it in home.wins }.values.toList() else emptyList(),
            gold = state.money
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun nameOf(id: String): String =
        gameData.addIns.find { it.id == id }?.name ?: gameData.ingredients.find { it.id == id }?.name ?: gameData.draughts.find { it.id == id }?.let { "${it.name}s" } ?: id

    private fun waitFor(build: HomeBuild): Long = testMode.timer(build.makes?.ms ?: 0)

    fun build(build: HomeBuild) { viewModelScope.launch { work.build(build, gameData.bree, waitFor(build)) } }
    fun start(build: HomeBuild) { viewModelScope.launch { work.start(build, waitFor(build)) } }

    /** What turned up the last time something was brought in, or null. */
    private val _found = MutableStateFlow<String?>(null)
    val found: StateFlow<String?> = _found.asStateFlow()

    fun collect(build: HomeBuild) {
        viewModelScope.launch {
            if (!work.collect(build, waitFor(build))) return@launch
            _found.value = build.makes?.let { brewery.lookAtHome(gameData.ale, it.id, testMode.today())?.found }
        }
    }
}
