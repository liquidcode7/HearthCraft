package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.isOnTheRoad
import com.liquidcode7.hearthcraft.data.model.stillsAt
import com.liquidcode7.hearthcraft.data.model.campPlaceName
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.at
import com.liquidcode7.hearthcraft.data.model.stopsOf
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.isAt
import com.liquidcode7.hearthcraft.data.model.cookingPlaceName
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.Household
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import com.liquidcode7.hearthcraft.data.repository.SaveSlots
import com.liquidcode7.hearthcraft.data.repository.SaveSlot
import kotlinx.coroutines.launch
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.data.model.PatchNotes
import com.liquidcode7.hearthcraft.data.model.hasEmptyJar
import com.liquidcode7.hearthcraft.data.repository.PipeWeedRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.repository.BandRepository
import com.liquidcode7.hearthcraft.data.repository.CombatRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.GardenRepository
import com.liquidcode7.hearthcraft.data.repository.HohRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.data.repository.donePots
import com.liquidcode7.hearthcraft.ui.screen.Place
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

private const val PATCHES_SHOWN = 3

/** What's going on around them. [atTheInn] adds what the people there want. */
private class Around(val house: Notice, val ready: List<Need>, val atTheInn: (Notice) -> Notice)

/** What's running and what's waiting, for Home and for the dots on the bottom bar. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    player: PlayerRepository,
    sessions: SessionRepository,
    garden: GardenRepository,
    pipeWeed: PipeWeedRepository,
    band: BandRepository,
    inventory: InventoryRepository,
    combat: CombatRepository,
    healing: HohRepository,
    private val gameData: GameDataRepository,
    private val testMode: TestMode,
    private val saveSlots: SaveSlots
) : ViewModel() {

    /** What changed in the last few versions, newest first. */
    val patchNotes: List<PatchNotes> = gameData.changelog.take(PATCHES_SHOWN)

    val isFast: StateFlow<Boolean> = testMode.isFast
    fun setFast(isOn: Boolean) { viewModelScope.launch { testMode.setFast(isOn) } }
    private val _saves = MutableStateFlow(saveSlots.all())
    val saves: StateFlow<List<SaveSlot>> = _saves.asStateFlow()

    fun openSave(save: Int) { viewModelScope.launch { saveSlots.open(save) } }
    fun clearSave(save: Int) {
        saveSlots.clear(save)
        _saves.value = saveSlots.all()
    }
    fun stockUp() { viewModelScope.launch { testMode.stockUp() } }
    fun train() { viewModelScope.launch { testMode.train() } }
    fun rollLevelsAgain() { viewModelScope.launch { testMode.rollLevelsAgain() } }
    fun finishWaiting() { viewModelScope.launch { testMode.finishWaiting() } }

    private val bandId: Flow<String> = player.observe().map { it?.chosenBandId.orEmpty() }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val fight: Flow<EncounterSession?> = bandId.flatMapLatest { if (it.isEmpty()) flowOf(null) else sessions.observeEncounter(it) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val report: Flow<CombatReport?> = bandId.flatMapLatest { if (it.isEmpty()) flowOf(null) else combat.observe(it) }

    /** Everything with a timer but the day out, the most important first. */
    val running: StateFlow<List<Running>> = combine(
        fight, sessions.observeCooking(), sessions.observeHohCookingSession()
    ) { fight, cooking, remedy ->
        inOrder(cooking.map(::onHearth) + listOfNotNull(
            fight?.let { Running(if (it.isPaused) "Paused" else "Fighting", fightName(it.encounterId), it.startedAtMs, it.durationMs, Place.MISSIONS, pausedAtMs = it.pausedAtMs) },
            remedy?.let { Running("Healing", dishName(it.recipeId), it.startedAtMs, it.durationMs, Place.HEALING) }
        ))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stay: StateFlow<Stay> = combine(player.observe(), ticking(1000)) { state, now ->
        val home = state?.home ?: Household()
        stayOf(home, gameData.landOf(home), now, gameData.innOf(home))
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Stay(gameData.bree))

    /** The one in the land they're in, or walking to. */
    val inn: StateFlow<Inn> = player.observe().map { gameData.innOf(it?.home ?: Household()) }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), gameData.inns.first())

    /** The day out, or null while the player is home. */
    val route: StateFlow<DayRoute?> = combine(sessions.observeGathering(), stay) { outing, stay ->
        // For a moment after the app opens, it doesn't know which land they're in.
        outing?.takeIf { day -> stopsOf(day).all { stay.land.has(it.placeId) } }?.let { dayRoute(stay.land, it) }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val mist: StateFlow<List<MistySpot>> = player.observe()
        .map { mistySpots(gameData.landOf(it?.home ?: Household()), countsFrom(it?.explored.orEmpty()), isLost = false) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Only the hearths have their own rings on Home. What's in the oven goes underneath.
    private fun onHearth(batch: CookingSession) =
        Running(if (batch.id <= 1) cookingPlaceName(batch.id) else campPlaceName(batch.id), dishName(batch.recipeId), batch.startedAtMs, batch.durationMs, Place.COOK, batch.id.takeIf { it <= 1 })
    private fun dishName(id: String): String = gameData.recipes.find { it.id == id }?.name ?: id
    private fun fightName(id: String): String = gameData.encounters.find { it.id == id }?.name ?: id

    // The beds grow by the clock, so this looks again every second.
    private val gardenNow: Flow<Notice> = combine(
        player.observe(), garden.observeBeds(), pipeWeed.observeBeds(), pipeWeed.observeJars(), ticking(1000)
    ) { state, beds, leafBeds, jars, now ->
        val landId = state?.home?.landId ?: BREE_LAND
        val leaves = leafBedsToWatch(leafBeds.filter { it.landId == landId }, gameData.pipeWeedOf(state?.home ?: Household()).hasEmptyJar(jars), now)
        gardenNotice(beds.filter { it.landId == landId } + leaves, now)
    }.distinctUntilChanged()

    private val withAle: Flow<(Notice) -> Notice> = combine(player.observe(), ticking(A_MINUTE_MS)) { state, now ->
        { pony -> withAle(pony, state, gameData.ale, now) }
    }

    private val places: Flow<HomeStatus> = combine(
        player.observe(), gardenNow, inventory.observePreparedFood(), band.observeMemberStates(), healing.observeTreated()
    ) { state, gardenNotice, stock, members, treated ->
        if (state == null) return@combine HomeStatus()
        val plates = preparedMeals(stock, gameData.recipes, gameData.extras)
        val company = chosenMembers(gameData.bandMembers, state.chosenBandId, state.fighterBuild).map { it.id }.toSet()
        val treatable = stock.filter { it.quantity > 0 }
            .flatMap { row -> gameData.recipes.find { it.id == row.recipeId }?.treatsWoundTypes.orEmpty() }
            .toSet()
        HomeStatus(
            pony = ponyNotice(state.at(gameData.innOf(state.home)).guest?.dishId, plates),
            garden = gardenNotice,
            healing = healingNotice(members.filter { it.memberId in company }, treatable, treated),
            doneDishes = state.donePots.map { dishName(it.recipeId) },
            hasSecondFire = state.hasSecondFire,
            isAtCampfire = state.home.trip != null,
            gold = state.money
        )
    }

    /** What the house and the people at the inn say, and what's ready there. */
    private val household: Flow<Around> = combine(player.observe(), ticking(1000)) { state, now ->
        val home = state?.home ?: Household()
        if (home.isAt(BREE_LAND, now)) Around(houseNotice(home, gameData.house, state?.money ?: 0), readyAtHome(gameData.house.builds, home, now)) { withErrands(it, home, now) }
        else Around(Notice(), if (home.isOnTheRoad(now)) emptyList() else readyAtHome(gameData.landOf(home).builds, home, now)) { guest ->
            state?.let { innNotice(guest, it, gameData.innOf(home), gameData.landOf(home), now) } ?: guest
        }
    }

    private val brewing: Flow<(Notice) -> Notice> = combine(player.observe(), ticking(1000)) { state, now ->
        val home = state?.home ?: Household()
        val stills = stillsAt(gameData.landOf(home), gameData.house, home);
        { healing -> withDraughts(healing, stills, home, now) }
    }

    private val outAndBack = combine(sessions.observeGathering(), fight, report, ::Triple)

    val status: StateFlow<HomeStatus> = combine(combine(places, brewing) { places, withDraughts -> places.copy(healing = withDraughts(places.healing)) }, outAndBack, withAle, household, stay) { places, (outing, fight, report), withAle, around, stay ->
        places.copy(
            house = around.house,
            ready = around.ready,
            pony = around.atTheInn(withAle(places.pony)),
            garden = if (stay.journey == null) places.garden else Notice("On the Road"),
            hasSecondFire = places.hasSecondFire || !stay.isInBree,
            isHaulWaiting = outing?.pendingResultJson != null,
            // The report is saved when they set out, so it only counts once the fight is over.
            isReportWaiting = report != null && fight == null,
            isAtCampfire = places.isAtCampfire && fight == null
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeStatus())
}
