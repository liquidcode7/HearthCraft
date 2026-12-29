package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.Leaf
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The pipe-weed beds and jars in the Garden. */
@HiltViewModel
class PipeWeedViewModel @Inject constructor(private val pipeWeed: PipeWeedRepository, private val testMode: TestMode, player: PlayerRepository, gameData: GameDataRepository) : ViewModel() {
    val rules: PipeWeed = gameData.pipeWeed

    val beds: StateFlow<List<LeafBed>> = pipeWeed.observeBeds().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val jars: StateFlow<List<LeafJar>> = pipeWeed.observeJars().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** The leaves they've found out in the wild. The others can't be planted. */
    val found: StateFlow<List<Leaf>> = player.observe().map { state -> rules.leaves.filter { it.id in state?.home?.leaves.orEmpty() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Whoever has gone to Bree for more, or null when nobody has. */
    val fetching: StateFlow<Fetch?> = player.observe().map { it?.home?.fetching }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val gold: StateFlow<Int> = player.observe().map { it?.money ?: 0 }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun sendForLeaf(leaves: List<String>) { viewModelScope.launch { pipeWeed.sendForLeaf(rules, leaves, timer = testMode::timer) } }
    fun takeLeaf() { viewModelScope.launch { pipeWeed.takeLeaf(rules) } }

    fun plant(bedId: Int, leafId: String) { viewModelScope.launch { pipeWeed.plant(rules, bedId, leafId, timer = testMode::timer) } }
    fun harvest(bedId: Int) { viewModelScope.launch { pipeWeed.harvest(rules, bedId) } }
    fun buyBed() { viewModelScope.launch { pipeWeed.buyBed(rules) } }
    fun emptyJar(jarId: Int) { viewModelScope.launch { pipeWeed.emptyJar(jarId) } }
}
