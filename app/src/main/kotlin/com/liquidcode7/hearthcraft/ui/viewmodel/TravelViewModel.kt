package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.canGoThere
import com.liquidcode7.hearthcraft.data.model.with
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.Inn
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.Journey
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.PACKS
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isOnTheRoad
import com.liquidcode7.hearthcraft.data.model.roadMinutes
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.data.repository.TravelRepository
import com.liquidcode7.hearthcraft.worker.ArrivalWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Where the company is. Past Bree they start at a camp, and [isAtInn] is once an inn is home instead. While there's a [journey], they're still on their way to [land]. */
data class Stay(val land: Land, val journey: Journey? = null, val isAtInn: Boolean = false, val inn: Inn? = null) {
    /** What the Inn page is called here. */
    val innTab: String get() = inn?.tab ?: "Inn"
    val isInBree: Boolean get() = land.id == BREE_LAND && journey == null
}

/** Somewhere they can walk to. */
data class Road(val to: Land, val minutes: Int)

/** Where they can go from here. [isEveryoneHome] has to be true before they set off. */
data class Roads(val roads: List<Road>, val isEveryoneHome: Boolean)

fun stayOf(home: Household, land: Land, now: Long, inn: Inn? = null): Stay =
    Stay(land, home.journey?.takeIf { home.isOnTheRoad(now) }, isAtInn = land.id != BREE_LAND && inn?.isOpen(land, home.done) == true, inn)

@HiltViewModel
class TravelViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameData: GameDataRepository,
    private val travel: TravelRepository,
    private val testMode: TestMode,
    private val sessions: SessionRepository,
    player: PlayerRepository
) : ViewModel() {
    val stay: StateFlow<Stay> = combine(player.observe(), ticking(1000)) { state, now ->
        val home = state?.home ?: Household()
        stayOf(home, gameData.landOf(home), now, gameData.innOf(home))
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Stay(gameData.bree))

    @OptIn(ExperimentalCoroutinesApi::class)
    private val isAnyoneOut: Flow<Boolean> = player.observe().map { it?.chosenBandId.orEmpty() to (it?.home?.trip != null) }.distinctUntilChanged()
        .flatMapLatest { (bandId, isOnTrip) ->
            combine(sessions.observeGathering(), sessions.observeEncounter(bandId)) { outing, fight -> isOnTrip || outing != null || fight != null }
        }

    /** Null until they have their packs, and while they're on the way. */
    val roads: StateFlow<Roads?> = combine(player.observe(), stay, isAnyoneOut) { state, stay, isAnyoneOut ->
        if (state == null || PACKS !in state.home.built || stay.journey != null) null
        else Roads(gameData.lands.filter { it.id != stay.land.id && it.canGoThere(state.home.done) }.map { Road(it, minutesTo(it, stay.land)) }, isEveryoneHome = !isAnyoneOut)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun minutesTo(land: Land, from: Land): Int = roadMinutes(gameData.lands.map { it.with(from.perks) }, from.id, land.id)

    fun setOff(road: Road) {
        viewModelScope.launch {
            val wait = testMode.timer(road.minutes * A_MINUTE_MS)
            if (travel.setOff(road.to, wait)) ArrivalWorker.tellIn(context, wait)
        }
    }
}
