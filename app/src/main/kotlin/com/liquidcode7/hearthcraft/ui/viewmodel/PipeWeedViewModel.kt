package com.liquidcode7.hearthcraft.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.PipeWeedRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The pipe-weed beds and jars in the Garden. */
@HiltViewModel
class PipeWeedViewModel @Inject constructor(private val pipeWeed: PipeWeedRepository, gameData: GameDataRepository) : ViewModel() {
    val rules: PipeWeed = gameData.pipeWeed

    val beds: StateFlow<List<LeafBed>> = pipeWeed.observeBeds().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val jars: StateFlow<List<LeafJar>> = pipeWeed.observeJars().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun plant(bedId: Int, leafId: String) { viewModelScope.launch { pipeWeed.plant(rules, bedId, leafId) } }
    fun harvest(bedId: Int) { viewModelScope.launch { pipeWeed.harvest(rules, bedId) } }
    fun buyBed() { viewModelScope.launch { pipeWeed.buyBed(rules) } }
    fun emptyJar(jarId: Int) { viewModelScope.launch { pipeWeed.emptyJar(jarId) } }
}
