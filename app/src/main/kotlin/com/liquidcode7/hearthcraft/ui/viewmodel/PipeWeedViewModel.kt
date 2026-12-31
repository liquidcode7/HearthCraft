package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.Leaf
import com.liquidcode7.hearthcraft.data.model.LeafGround
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.model.Fetch
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.PipeWeedRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The pipe-weed beds and jars in the Garden. */
@HiltViewModel
class PipeWeedViewModel @Inject constructor(private val pipeWeed: PipeWeedRepository, private val testMode: TestMode, private val player: PlayerRepository, private val gameData: GameDataRepository) : ViewModel() {
    val rules: StateFlow<PipeWeed> = player.observe().map { gameData.pipeWeedOf(it?.home ?: Household()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), gameData.pipeWeed)

    private suspend fun rulesNow(): PipeWeed = gameData.pipeWeedOf(player.get()?.home ?: Household())

    /** Where they are. */
    val land: StateFlow<Land?> = player.observe().map { state -> state?.let { gameData.landOf(it.home) } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** The beds in the land they're in. */
    val beds: StateFlow<List<LeafBed>> = combine(pipeWeed.observeBeds(), player.observe()) { beds, state -> beds.filter { it.landId == state?.home?.landId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** The ones in Bree, for whoever walks there. */
    val breeBeds: StateFlow<List<LeafBed>> = pipeWeed.observeBeds().map { beds -> beds.filter { it.landId == BREE_LAND } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** The ground being mended for pipe-weed here, or null when there isn't any. */
    val patch: StateFlow<PatchDetail?> = combine(pipeWeed.observeBeds(), player.observe()) { beds, state -> state?.let { patchDetail(gameData.landOf(it.home), it.home, beds) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val jars: StateFlow<List<LeafJar>> = pipeWeed.observeJars().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** The leaves they've found out in the wild. The others can't be planted. */
    val found: StateFlow<List<Leaf>> = player.observe().map { state -> gameData.pipeWeed.leaves.filter { it.id in state?.home?.leaves.orEmpty() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Whoever has gone to Bree for more, or null when nobody has. */
    val fetching: StateFlow<Fetch?> = player.observe().map { it?.home?.fetching }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val gold: StateFlow<Int> = player.observe().map { it?.money ?: 0 }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun sendForLeaf(leaves: List<String>) { viewModelScope.launch { pipeWeed.sendForLeaf(rulesNow(), leaves, player.get()?.let { gameData.landOf(it.home) }, timer = testMode::timer) } }
    fun takeLeaf() { viewModelScope.launch { pipeWeed.takeLeaf(rulesNow()) } }

    fun askAboutGround() { withGround { ground, _ -> pipeWeed.askAbout(ground) } }
    fun digIn(partId: String) { withGround { ground, landId -> pipeWeed.digIn(ground, partId, landId) } }
    private fun withGround(work: suspend (LeafGround, landId: String) -> Unit) {
        viewModelScope.launch { val land = player.get()?.let { gameData.landOf(it.home) } ?: return@launch
            land.leafGround?.let { work(it, land.id) } }
    }

    fun plant(bedId: Int, leafId: String) { viewModelScope.launch { pipeWeed.plant(rulesNow(), bedId, leafId, timer = testMode::timer) } }
    fun harvest(bedId: Int) { viewModelScope.launch { pipeWeed.harvest(rulesNow(), bedId) } }
    fun buyBed() { viewModelScope.launch { pipeWeed.buyBed(rulesNow()) } }
    fun emptyJar(jarId: Int) { viewModelScope.launch { pipeWeed.emptyJar(jarId) } }
}
