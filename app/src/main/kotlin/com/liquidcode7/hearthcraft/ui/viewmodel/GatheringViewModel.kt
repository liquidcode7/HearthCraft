package com.liquidcode7.hearthcraft.ui.viewmodel

import kotlinx.coroutines.flow.distinctUntilChanged
import com.liquidcode7.hearthcraft.data.model.isOnTheRoad
import com.liquidcode7.hearthcraft.data.model.leaf
import com.liquidcode7.hearthcraft.data.model.withPony
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.MAP_TABLE
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.repository.TestMode
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.HarvestItem
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.stopMinutes
import com.liquidcode7.hearthcraft.data.model.stopsOf
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.cuttingsWanted
import com.liquidcode7.hearthcraft.data.model.dayLengthMs
import com.liquidcode7.hearthcraft.data.repository.FieldBookRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.GardenRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.worker.GatheringWorker
import com.liquidcode7.hearthcraft.worker.enqueueAndWait
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import javax.inject.Inject

@HiltViewModel
class GatheringViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessions: SessionRepository,
    private val player: PlayerRepository,
    private val inventory: InventoryRepository,
    private val beds: GardenRepository,
    private val gameData: GameDataRepository,
    private val fieldBook: FieldBookRepository,
    private val transactions: Transactions,
    private val testMode: TestMode
) : ViewModel() {

    val forageSession: StateFlow<GatheringSession?> = sessions.observeGathering()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // True once: after the first forage completes, until the player taps "Got it"
    val showPostForageNudge: StateFlow<Boolean> = combine(
        player.observe(),
        sessions.observeGathering()
    ) { state, session ->
        val neverNudged = state?.hasSeenPostForageNudge == false
        val forageComplete = session?.pendingResultJson != null
        neverNudged && forageComplete
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun dismissPostForageNudge() {
        viewModelScope.launch { player.markPostForageNudgeSeen() }
    }

    val gatheringXpProgress: StateFlow<XpProgress> = player.observe()
        .map { xpProgress(it?.gatheringXp ?: 0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), XpProgress(1, 0, 100))

    // Badge: forage session has a result waiting
    val wildReady: StateFlow<Boolean> = forageSession
        .map { it?.pendingResultJson != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val land = gameData.bree        // for the rules, which are the same everywhere
    private val gardenRules = gameData.garden

    // An ingredient the player came looking for, so the map can point to it.
    private val lookingFor = MutableStateFlow<String?>(null)

    fun lookFor(ingredientId: String?) { lookingFor.value = ingredientId }

    val spots: StateFlow<List<GatherSpot>> = combine(player.observe(), fieldBook.observe(), lookingFor) { state, pages, wanted ->
        if (state == null) return@combine emptyList()
        val land = gameData.landOf(state.home)
        mapSpots(land, countsFrom(state.explored), pages, wanted, ::ingredientName) + listOfNotNull(innSpot(land, gameData.innIn(land), state.home.done))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // What's planned for each part of the day, or null while it's free.
    private val plan = MutableStateFlow<List<StopPlan?>>(land.partsOfDay.map { null })

    init {
        // A day planned in one land makes no sense in another.
        viewModelScope.launch { player.observe().map { it?.home?.landId }.distinctUntilChanged().collect { plan.value = land.partsOfDay.map { null } } }
    }

    val day: StateFlow<List<PartOfDay>> = combine(plan, fieldBook.observe()) { planned, pages ->
        land.partsOfDay.zip(planned) { name, stop ->
            PartOfDay(name, stop, stop?.let(::planName).orEmpty(), minutes = stop?.let { stopMinutes(land, pages[it.placeId]) } ?: 0)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun planName(stop: StopPlan): String =
        if (stop.goingFor.isEmpty()) placeName(stop.placeId) else "${ingredientName(stop.goingFor)}, ${placeName(stop.placeId)}"

    private fun placeName(id: String): String =
        gameData.lands.first { it.has(id) }.let { land -> land.places.find { it.id == id }?.name ?: land.directions.first { it.id == id }.name }

    fun planStop(stop: StopPlan, parts: Set<Int>) { plan.value = planFor(stop, parts, plan.value) }

    fun clearPart(part: Int) { plan.value = plan.value.mapIndexed { i, now -> now.takeIf { i != part } } }

    fun haul(parts: Int): HaulDetail = haulFor(home.value?.let { land.withPony(gameData.house, it) } ?: land, parts)

    private val home: StateFlow<Household?> = player.observe().map { it?.home }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** What the map table says is still to find at [spot]. Nothing until there is one. */
    val stillToFind: StateFlow<(KnownSpot) -> List<String>> = player.observe().map { state ->
        { spot: KnownSpot -> if (state == null || MAP_TABLE !in state.home.built) emptyList() else stillToFind(spot, state.cuttings, gameData.ingredients, gameData.addIns, gameData.pipeWeed.leaf(spot.place.leafId)?.takeIf { it.id !in state.home.leaves }, gameData.landOf(state.home).cuttingsWanted()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000)) { emptyList() }

    fun ingredientName(id: String): String =
        gameData.ingredients.find { it.id == id }?.name ?: id.replace('_', ' ')

    private val _lastHarvest = MutableStateFlow<HarvestReadout?>(null)
    val lastHarvest: StateFlow<HarvestReadout?> = _lastHarvest.asStateFlow()

    /** Sets out on the day that's planned. Parts left free are skipped. */
    fun setOut() {
        viewModelScope.launch {
            val planned = plan.value
            transactions.run {
                val home = player.get()?.home ?: return@run
                if (sessions.activeGathering() != null || home.isOnTheRoad(System.currentTimeMillis())) return@run
                val here = gameData.landOf(home)
                val pages = fieldBook.pages()
                val stops = planned.filterNotNull().filter { here.has(it.placeId) }.map { Stop(it.placeId, it.goingFor, stopMinutes(land, pages[it.placeId])) }
                if (stops.isEmpty()) return@run
                val duration = testMode.timer(dayLengthMs(stops))
                val request = GatheringWorker.buildRequest(duration)
                sessions.startGathering(
                    GatheringSession(
                        stopsJson = Json.encodeToString(stops),
                        startedAtMs = System.currentTimeMillis(),
                        durationMs = duration,
                        workRequestId = request.id.toString()
                    )
                )
                WorkManager.getInstance(context).enqueueAndWait(request)
            }
            plan.value = land.partsOfDay.map { null }
        }
    }

    /** "The Chetwood, then Streams near Staddle", for the card shown while they're out. */
    fun routeOf(outing: GatheringSession): String =
        stopsOf(outing).map { placeName(it.placeId) }.distinct().joinToString(", then ")

    fun collectForage() {
        viewModelScope.launch {
            val outing = sessions.activeGathering()?.takeIf { it.pendingResultJson != null } ?: return@launch
            val stops = stopsOf(outing)
            var newIds = emptySet<String>()
            val home = sessions.collectForage { haul ->
                val discovered = player.getDiscoveredIngredientIds()
                newIds = haul
                    .filter { it.ingredientId !in discovered }
                    .map { it.ingredientId }
                    .toSet()
                if (newIds.isNotEmpty()) {
                    player.discoverIngredients(newIds)
                    player.addGatheringXp(PlayerRepository.XP_GATHER_DISCOVERY * newIds.size)
                }
                storeHarvest(haul)
            } ?: return@launch
            val markedItems = home.items.map { it.copy(isNew = it.ingredientId in newIds) }
            _lastHarvest.value = HarvestReadout(
                items = markedItems,
                baseXp = PlayerRepository.XP_GATHER_STOP * stops.size,
                discoveryBonusXp = PlayerRepository.XP_GATHER_DISCOVERY * newIds.size,
                news = home.news,
                sights = land.sights.filter { it.id in home.sightIds },
                passing = gameData.lands.flatMap { it.passings }.find { it.id == home.passingId },
                company = player.get()?.let { chosenMembers(gameData.bandMembers, it.chosenBandId.orEmpty(), it.fighterBuild ?: "ranged") }.orEmpty().map { it.name }
            )
        }
    }

    private suspend fun storeHarvest(items: List<HarvestItem>) =
        items.forEach { inventory.addIngredient(it.ingredientId, it.quantity) }

    val garden: StateFlow<GardenDetail?> = combine(player.observe(), beds.observeBeds()) { state, dug ->
        state?.let { gardenDetail(gardenRules, gameData.landOf(it.home), it, dug, gameData.ingredients) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Whether a plant can be grown at home, for the player choosing what to go for. */
    val growing: StateFlow<(String) -> Growing> = player.observe().map { state ->
        { id: String -> growingOf(id, gameData.ingredients, state?.cuttings.orEmpty()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000)) { Growing.NEVER }

    fun plant(bedId: Int, ingredientId: String) {
        viewModelScope.launch { beds.plant(gardenRules, bedId, ingredientId, timer = testMode::timer) }
    }

    fun buyBed() {
        viewModelScope.launch { player.get()?.let { beds.buyBed(gardenRules, gameData.landOf(it.home)) } }
    }

    fun harvestBed(bedId: Int) {
        viewModelScope.launch {
            val id = beds.harvest(gardenRules, bedId) ?: return@launch
            _lastHarvest.value = HarvestReadout(
                items = listOf(HarvestItem(id, ingredientName(id), gardenRules.harvest, rarity = "")),
                baseXp = 0,
                discoveryBonusXp = 0
            )
        }
    }

    fun clearLastHarvest() {
        _lastHarvest.value = null
    }

    private fun xpProgress(totalXp: Int): XpProgress {
        val level = PlayerRepository.levelForTotalXp(totalXp, PlayerRepository.Track.GATHERING)
        val levelStartXp = PlayerRepository.totalXpForLevel(level, PlayerRepository.Track.GATHERING)
        val levelEndXp = PlayerRepository.totalXpForLevel(level + 1, PlayerRepository.Track.GATHERING)
        return XpProgress(
            level = level,
            earned = totalXp - levelStartXp,
            needed = (levelEndXp - levelStartXp).coerceAtLeast(1)
        )
    }
}
