package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.repository.GardenRepository
import com.liquidcode7.hearthcraft.data.model.home
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.repository.BandRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.repository.HouseRepository
import com.liquidcode7.hearthcraft.data.repository.LostTimers
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StartupViewModel @Inject constructor(
    private val player: PlayerRepository,
    private val band: BandRepository,
    private val gameData: GameDataRepository,
    private val lostTimers: LostTimers,
    private val garden: GardenRepository,
    private val house: HouseRepository,
    private val transactions: Transactions
) : ViewModel() {

    private val _startDestination = MutableStateFlow<String?>(null)
    val startDestination: StateFlow<String?> = _startDestination.asStateFlow()

    init {
        viewModelScope.launch {
            val state = player.get()
            _startDestination.value = if (state == null || state.chosenBandId.isEmpty()) {
                "band_selection"
            } else {
                "main"
            }
            if (state != null) {
                restartLostTimers(state.chosenBandId)
                garden.digFirstBed(state.home.landId)     // for anyone who walked there before there were beds
            }
            house.lineUp(gameData.errands, gameData.inns.first().visitsToTrust)
            house.returnClearingDraughts()
            transactions.run { band.payWhatIsOwed() }
        }
    }

    private suspend fun restartLostTimers(bandId: String) {
        val now = System.currentTimeMillis()
        lostTimers.restartCooking(gameData.cooking, now)
        lostTimers.restartDayOut(now)
        lostTimers.restartFight(bandId, now)
        lostTimers.restartPoultice(now)
        lostTimers.restartRests(band.observeMemberStates().first(), now)
    }
}
