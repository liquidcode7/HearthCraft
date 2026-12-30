package com.liquidcode7.hearthcraft.weathertop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.PipeWeedDao
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.SPICE_SHELF
import com.liquidcode7.hearthcraft.data.model.Trip
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.repository.BandRepository
import com.liquidcode7.hearthcraft.data.repository.FightPause
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.Serving
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.data.repository.TestStarts
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

internal const val WEATHERTOP = "greycloaks_weathertop"
private const val START = "weathertop"
private const val PLENTY = 8        // two whole trips for all four of them

/** Keeps the company ready to go up again: fit, fed the same as last time, and never short of anything. */
@HiltViewModel
class WeathertopViewModel @Inject constructor(
    private val testStarts: TestStarts,
    private val testMode: TestMode,
    private val pause: FightPause,
    private val gameData: GameDataRepository,
    private val player: PlayerRepository,
    private val band: BandRepository,
    private val inventory: InventoryRepository,
    private val pipeWeed: PipeWeedDao,
    sessions: SessionRepository,
    private val transactions: Transactions
) : ViewModel() {
    val start = testStarts.all.first { it.id == START }

    private val bandId: Flow<String> = player.observe().map { it?.chosenBandId.orEmpty() }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val isFighting: StateFlow<Boolean> = bandId.flatMapLatest { if (it.isEmpty()) flowOf(false) else sessions.observeEncounter(it).map { fight -> fight != null } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val isStarted: StateFlow<Boolean> = bandId.map { it.isNotEmpty() }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch {
            bandId.first { it.isNotEmpty() }
            transactions.run { giveRelics(); restock() }        // a save from an earlier version may be short of something
        }
        viewModelScope.launch {
            var lastTrip: Trip? = null      // as they set out on it, so before any meal at the campfire
            combine(player.observe(), isFighting, band.observeMemberStates()) { state, fighting, members -> Triple(state?.home, fighting, members.any { it.woundStatus != "healthy" }) }
                .collect { (home, fighting, isAnyoneHurt) ->
                    val trip = home?.trip
                    if (trip?.next == WEATHERTOP) lastTrip = trip
                    if (home == null || trip != null || fighting) return@collect
                    val was = lastTrip
                    if (was == null && !isAnyoneHurt) return@collect
                    lastTrip = null
                    getReadyAgain(was)
                }
        }
    }

    /** What the barrow gives. Saves from the first version of this app were missing one. */
    private suspend fun giveRelics() { for (relic in gameData.relics.filter { it.carriedBy != "fighter_melee" }) player.addRelic(relic.id) }

    private suspend fun getReadyAgain(was: Trip?) = transactions.run {
        band.observeMemberStates().first().forEach { band.healWound(it.memberId) }
        restock()
        was?.meals?.forEach { (id, meal) ->
            if (meal.addInId.isNotEmpty()) inventory.addPreparedFood(meal.dishId, meal.grade, meal.addInId)    // restocking only makes plain ones
            inventory.pack(id, Serving(meal.dishId, meal.grade, meal.addInId))
        }
        if (was != null) player.changeHome { it.copy(drinks = was.drunk) }
    }

    /** Tops everything up, with every dish, extra, draught and leaf in the game. */
    private suspend fun restock() {
        val stock = inventory.observePreparedFood().first().filter { it.extras.isEmpty() }.associate { (it.recipeId to it.grade) to it.quantity }
        val dishes = gameData.recipes.filter { it.recipeClass == FOOD_CLASS }
        player.discoverRecipes(dishes.map { it.id })
        for (dish in dishes) for (grade in listOf(Grade.FINE, Grade.SUPERB, Grade.PRISTINE))
            repeat(PLENTY - (stock[dish.id to grade.ordinal] ?: 0)) { inventory.addPreparedFood(dish.id, grade.ordinal) }
        player.changeHome { home -> home.copy(
            built = home.built + SPICE_SHELF,
            learned = home.learned + start.learned,     // a save from an earlier version hasn't met the Rider
            addIns = home.addIns + gameData.addIns.associate { it.id to maxOf(PLENTY, home.addIns[it.id] ?: 0) },
            brewed = home.brewed + gameData.draughts.associate { it.id to maxOf(PLENTY, home.brewed[it.id] ?: 0) }
        ) }
        // A full jar of each, filled long enough ago to have aged.
        gameData.pipeWeed.leaves.forEachIndexed { jar, leaf -> pipeWeed.saveJar(LeafJar(jar, leaf.id, PLENTY, filledAt = 0)) }
    }

    /** Fills the shelves the first time the app opens. */
    fun stockUp() { viewModelScope.launch { transactions.run { restock() } } }

    /** The strongest skills, meals and draught the simulator found for the first fight. */
    fun bestSetup() { viewModelScope.launch { testStarts.equip(start, bandId.first()) } }

    fun skipToTheEnd() {
        viewModelScope.launch {
            pause.goOn(bandId.first(), System.currentTimeMillis())      // a paused fight has nothing to skip
            testMode.finishWaiting()
        }
    }
}
