package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Draught
import com.liquidcode7.hearthcraft.data.model.stillsAt
import com.liquidcode7.hearthcraft.data.model.jobSoFar
import com.liquidcode7.hearthcraft.data.model.isJobDone
import com.liquidcode7.hearthcraft.data.model.JobKind
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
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

/** Something that's built and turns things out. [takes] is what goes in, by name, and [readyAt] is null while it's waiting for that. */
data class WorkingBuild(val build: HomeBuild, val makesName: String, val takes: Map<String, PotLine>, val readyAt: Long?, val draught: Draught? = null) {
    /** A still goes by what it brews, because that's what the player is looking for. */
    val title: String get() = draught?.name ?: build.name
}

/** Something that can't be paid for yet. [soFar] of [of] is how much of its job is done, and [canBring] is whether they have what it asks for. */
data class LaterBuild(val build: HomeBuild, val soFar: Int = 0, val of: Int = 0, val canBring: Boolean = false, val bringsName: String = "")

/** Bree's house, or the inn they're fixing up. */
data class HouseDetail(
    val built: List<HomeBuild>,
    val open: List<HomeBuild>,
    val later: List<LaterBuild>,
    val working: List<WorkingBuild>,
    val keepsakes: List<String>,
    val gold: Int,
    val draughts: List<WorkingBuild>,   // the ones they can brew where they are
    val isInnOpen: Boolean = false      // whether there's an inn here to fix up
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
        val land = gameData.landOf(home)
        val inn = gameData.innIn(land)
        val done = doneSoFar(state, land)
        val (built, notYet) = (if (land.id == BREE_LAND) house.builds else land.builds).partition { it.id in home.built }
        val (open, later) = notYet.partition { it.isOpen(done) && it.isJobDone(state, land, inn) }
        fun waiting(build: HomeBuild): LaterBuild {
            val job = build.job ?: return LaterBuild(build)
            val canBring = job.kind == JobKind.BRING && (pantry.find { it.ingredientId == job.what }?.quantity ?: 0) >= job.count
            return LaterBuild(build, build.jobSoFar(state, land, inn), job.count, canBring, nameOf(job.what))
        }
        fun atWork(build: HomeBuild): WorkingBuild? = build.makes?.let { makes ->
            WorkingBuild(build, nameOf(makes.id), makes.takes.map { (id, count) -> nameOf(id) to PotLine(id, count, pantry.find { it.ingredientId == id }?.quantity ?: 0) }.toMap(), home.readyAt[build.id], draught = gameData.draughts.find { it.id == makes.id })
        }
        HouseDetail(
            built = built,
            open = open,
            later = later.map(::waiting),
            isInnOpen = land.builds.any { it.isOpen(done) },
            working = built.filterNot { it.isStill }.mapNotNull(::atWork),
            draughts = stillsAt(land, house, home).mapNotNull(::atWork),
            keepsakes = if (MANTELPIECE in home.built) house.keepsakes.filterKeys { it in home.wins }.values.toList() else emptyList(),
            gold = state.money
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun nameOf(id: String): String =
        gameData.addIns.find { it.id == id }?.name ?: gameData.ingredients.find { it.id == id }?.name ?: gameData.draughts.find { it.id == id }?.let { "${it.name}s" } ?: id

    private fun waitFor(build: HomeBuild): Long = testMode.timer(build.makes?.ms ?: 0)

    fun build(build: HomeBuild) {
        val land = gameData.lands.firstOrNull { build in it.builds } ?: gameData.bree
        viewModelScope.launch { work.build(build, land, gameData.innIn(land), waitFor(build)) }
    }
    fun bring(build: HomeBuild) { viewModelScope.launch { work.bring(build) } }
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
