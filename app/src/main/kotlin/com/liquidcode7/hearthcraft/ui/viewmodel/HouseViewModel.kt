package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.with
import com.liquidcode7.hearthcraft.data.model.alsoGives
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.lockedWords
import com.liquidcode7.hearthcraft.data.model.hiddenHint
import com.liquidcode7.hearthcraft.data.model.BEACON_LIT
import com.liquidcode7.hearthcraft.data.model.MAP_TABLE
import com.liquidcode7.hearthcraft.data.model.INN_SHELF
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.Keepsake
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Draught
import com.liquidcode7.hearthcraft.data.model.stillsAt
import com.liquidcode7.hearthcraft.data.model.jobSoFar
import com.liquidcode7.hearthcraft.data.model.isJobDone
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

/** Something that isn't built yet. [words] is what to do next when it isn't [isOpen], and [soFar] of [of] is how much of its job is done. */
data class UpgradeDetail(val build: HomeBuild, val isOpen: Boolean, val words: String, val soFar: Int = 0, val of: Int = 0)

/** Bree's house, or the inn out in the Lone-lands. */
data class HouseDetail(
    val built: List<HomeBuild>,
    val upgrades: List<UpgradeDetail>,
    val working: List<WorkingBuild>,
    val keepsakes: List<Keepsake>,
    val inPocket: List<Keepsake>,       // found, with nowhere to put them yet
    val gold: Int,
    val draughts: List<WorkingBuild>,   // the ones they can brew where they are
    val isHome: Boolean,                // whether they have the house yet, or the inn has opened
    val quests: List<UpgradeDetail>,    // the ones someone at the inn asked for
    val hint: String? = null,           // what the map table says about somewhere nobody's told them of
    val isBeaconLit: Boolean = false
) {
    fun has(id: String): Boolean = built.any { it.id == id }
}

/** Everything that could still be built where they are. Before there's a house, only the house: the rest would be a wall of things they can't have. */
fun upgradesIn(builds: List<HomeBuild>, isHome: Boolean, state: PlayerState, land: Land, inn: Inn): List<UpgradeDetail> {
    val done = doneSoFar(state, land)
    return builds.filter { it.id !in state.home.built && (isHome || it.id == OLD_HOUSE) }.map { build ->
        val isJobDone = build.isJobDone(state, land, inn)
        UpgradeDetail(build, build.isOpen(done) && isJobDone, build.lockedWords(done, isJobDone), build.jobSoFar(state, land, inn), build.job?.count ?: 0)
    }
}

@HiltViewModel
class HouseViewModel @Inject constructor(
    private val gameData: GameDataRepository,
    private val work: HouseRepository,
    private val brewery: AleRepository,
    private val testMode: TestMode,
    private val player: PlayerRepository,
    inventory: InventoryRepository
) : ViewModel() {
    private val house: House = gameData.house

    val detail: StateFlow<HouseDetail?> = combine(player.observe(), inventory.observeIngredients()) { state, pantry ->
        if (state == null) return@combine null
        val home = state.home
        val land = gameData.landOf(home)
        val inn = gameData.innIn(land)
        val builds = if (land.id == BREE_LAND) house.builds else land.builds
        val built = builds.filter { it.id in home.built }
        val isHome = if (land.id == BREE_LAND) OLD_HOUSE in home.built else inn.isOpen(land, home.done)
        val upgrades = upgradesIn(builds, isHome, state, land, inn)
        val fromFights = if (land.id == BREE_LAND) house.keepsakes.filterKeys { it in home.wins }.values.toList() else emptyList()
        val fromPlaces = home.kept.mapNotNull { id -> land.hidden.find { it.id == id }?.keepsake }
        val hasShelf = (if (land.id == BREE_LAND) MANTELPIECE else INN_SHELF) in home.built
        fun atWork(plain: HomeBuild): WorkingBuild? = plain.with(land.perks).let { build -> build.makes?.let { makes ->
            WorkingBuild(build, nameOf(makes.id), makes.takes.map { (id, count) -> nameOf(id) to PotLine(id, count, pantry.find { it.ingredientId == id }?.quantity ?: 0) }.toMap(), home.readyAt[build.id], draught = gameData.draughts.find { it.id == makes.id })
        } }
        HouseDetail(
            built = built,
            upgrades = upgrades,
            working = built.filterNot { it.isStill }.mapNotNull(::atWork),
            draughts = stillsAt(land, house, home).mapNotNull(::atWork),
            keepsakes = if (hasShelf) fromFights + fromPlaces else emptyList(),
            inPocket = if (hasShelf) emptyList() else fromPlaces,
            gold = state.money,
            isHome = isHome,
            quests = upgrades.filter { it.build.quest != null && doneSoFar(state, land).containsAll(it.build.needs) },
            hint = if (MAP_TABLE in home.built) hiddenHint(land, home) else null,
            isBeaconLit = BEACON_LIT in home.done
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun nameOf(id: String): String =
        gameData.addIns.find { it.id == id }?.name ?: gameData.ingredients.find { it.id == id }?.name ?: gameData.draughts.find { it.id == id }?.let { "${it.name}s" } ?: id

    private suspend fun withSkills(build: HomeBuild): HomeBuild = build.with(gameData.perksOf(player.get()?.home ?: Household()))

    private fun waitFor(build: HomeBuild): Long = testMode.timer(build.makes?.ms ?: 0)

    fun build(build: HomeBuild) {
        val land = gameData.lands.firstOrNull { build in it.builds } ?: gameData.bree
        viewModelScope.launch { if (work.build(build, land, gameData.innIn(land), waitFor(withSkills(build))) && build.builtWords.isNotEmpty()) _justBuilt.value = build }
    }

    private val _justBuilt = MutableStateFlow<HomeBuild?>(null)
    /** Something just built that there are words for, until the player has read them. */
    val justBuilt: StateFlow<HomeBuild?> = _justBuilt.asStateFlow()
    fun builtSeen() { _justBuilt.value = null }

    fun start(build: HomeBuild) { viewModelScope.launch { work.start(build, waitFor(build)) } }

    /** What turned up the last time something was brought in, or null. */
    private val _found = MutableStateFlow<String?>(null)
    val found: StateFlow<String?> = _found.asStateFlow()

    fun collect(build: HomeBuild) {
        viewModelScope.launch {
            val today = testMode.today()
            val extra = player.get()?.home?.let { build.alsoGives(it) }
            if (!work.collect(build, waitFor(build), alsoGives = extra, today = today)) return@launch
            val yeast = build.makes?.let { brewery.lookAtHome(gameData.ale, it.id, today)?.found }
            _found.value = listOfNotNull(yeast, extra?.let { "There was something for the spice shelf in there too: ${nameOf(it)}." }).joinToString(" ").ifEmpty { null }
        }
    }
}
