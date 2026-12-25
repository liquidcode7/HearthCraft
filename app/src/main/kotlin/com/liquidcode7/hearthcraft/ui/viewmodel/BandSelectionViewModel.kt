package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.Transactions
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.model.forecast
import com.liquidcode7.hearthcraft.data.repository.BandRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InnRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
class BandSelectionViewModel @Inject constructor(
    private val gameData: GameDataRepository,
    private val player: PlayerRepository,
    private val band: BandRepository,
    private val inventory: InventoryRepository,
    private val guests: InnRepository,
    private val transactions: Transactions
) : ViewModel() {

    private val _fighterBuild = MutableStateFlow("ranged")
    val fighterBuild: StateFlow<String> = _fighterBuild.asStateFlow()

    private val _navigateToMain = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val navigateToMain: SharedFlow<Unit> = _navigateToMain.asSharedFlow()

    fun selectFighterBuild(build: String) { _fighterBuild.value = build }

    fun confirmSelection() {
        viewModelScope.launch {
            val company = gameData.bands.single().id
            // One save, and only once, so a double tap or a crash can't give two pantries or none.
            transactions.run {
                if (player.get() != null) return@run
                player.init(company, _fighterBuild.value, forecast(gameData.land))
                band.initMembers(company)
                stockTheKitchen(company)
                guests.welcomeGuest(gameData.inns.first(), gameData.recipes)
            }
            _navigateToMain.emit(Unit)
        }
    }

    // Enough for two pots of the one dish the player knows, and taters to plant.
    private suspend fun stockTheKitchen(company: String) {
        val pantry = gameData.starterInventoryFor(company)
        pantry.forEach { (id, qty) -> inventory.addIngredient(id, qty) }
        player.discoverIngredients(pantry.map { it.first })
        player.discoverRecipes(gameData.recipes.filter { it.knownAtStart }.map { it.id })
        inventory.addSeed(STARTER_SEED, STARTER_SEED_QTY)
    }

    private companion object {
        const val STARTER_SEED = "taters_seed"
        const val STARTER_SEED_QTY = 3
    }
}
