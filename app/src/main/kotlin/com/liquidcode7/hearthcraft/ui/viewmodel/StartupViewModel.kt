package com.liquidcode7.hearthcraft.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.repository.BandRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.db.Transactions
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
            if (state != null) restartLostTimers(state.chosenBandId)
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
