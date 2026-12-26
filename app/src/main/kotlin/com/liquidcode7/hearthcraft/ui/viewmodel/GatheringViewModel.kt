package com.liquidcode7.hearthcraft.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.HarvestItem
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.cuttings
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
    private val transactions: Transactions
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

    private val land = gameData.land
    private val gardenRules = gameData.garden

    // An ingredient the player came looking for, so the map can point to it.
    private val lookingFor = MutableStateFlow<String?>(null)

    fun lookFor(ingredientId: String?) { lookingFor.value = ingredientId }

    val spots: StateFlow<List<MapSpot>> = combine(player.observe(), fieldBook.observe(), lookingFor) { state, pages, wanted ->
        if (state == null) emptyList() else mapSpots(land, countsFrom(state.explored), pages, wanted, ::ingredientName)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // What's planned for each part of the day, or null while it's free.
    private val plan = MutableStateFlow<List<StopPlan?>>(land.partsOfDay.map { null })

    val day: StateFlow<List<PartOfDay>> = combine(player.observe(), plan) { state, planned ->
        val weathers = state?.forecast.orEmpty().split(",").mapNotNull { id -> land.weathers.find { it.id == id } }
        land.partsOfDay.zip(weathers).mapIndexed { i, (name, weather) ->
            PartOfDay(name, weather.id, weather.name, planned[i], planned[i]?.let(::planName).orEmpty())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun planName(stop: StopPlan): String =
        if (stop.goingFor.isEmpty()) placeName(stop.placeId) else "${ingredientName(stop.goingFor)}, ${placeName(stop.placeId)}"

    private fun placeName(id: String): String =
        land.places.find { it.id == id }?.name ?: land.directions.first { it.id == id }.name

    fun planStop(stop: StopPlan, parts: Set<Int>) { plan.value = planFor(stop, parts, plan.value) }

    fun clearPart(part: Int) { plan.value = plan.value.mapIndexed { i, now -> now.takeIf { i != part } } }

    fun weatherName(id: String): String = land.weathers.find { it.id == id }?.name.orEmpty()

    fun haul(spot: KnownSpot, weatherIds: List<String>): HaulDetail = haulFor(land, spot, weatherIds)

    val minutesPerStop: Int = land.minutesPerStop

    fun ingredientName(id: String): String =
        gameData.ingredients.find { it.id == id }?.name ?: id.replace('_', ' ')

    private val _lastHarvest = MutableStateFlow<HarvestReadout?>(null)
    val lastHarvest: StateFlow<HarvestReadout?> = _lastHarvest.asStateFlow()

    /** Sets out on the day that's planned. Parts left free are skipped. */
    fun setOut() {
        viewModelScope.launch {
            val planned = plan.value
            transactions.run {
                val state = player.get() ?: return@run
                if (sessions.activeGathering() != null) return@run
                val stops = planned.zip(state.forecast.split(","))
                    .mapNotNull { (stop, weather) -> stop?.let { Stop(it.placeId, weather, it.goingFor) } }
                if (stops.isEmpty()) return@run
                val duration = dayLengthMs(land, stops.size)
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

    private fun stopsOf(outing: GatheringSession): List<Stop> = Json.decodeFromString(outing.stopsJson)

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
                sights = land.sights.filter { it.id in home.sightIds }
            )
        }
    }

    private suspend fun storeHarvest(items: List<HarvestItem>) =
        items.forEach { inventory.addIngredient(it.ingredientId, it.quantity) }

    val garden: StateFlow<GardenDetail?> = combine(player.observe(), beds.observeBeds()) { state, dug ->
        state?.let { gardenDetail(gardenRules, land, it, dug, gameData.ingredients) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Whether a plant can be grown at home, for the player choosing what to go for. */
    val growing: StateFlow<(String) -> Growing> = player.observe().map { state ->
        { id: String -> growingOf(id, gameData.ingredients, state?.cuttings.orEmpty()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000)) { Growing.NEVER }

    fun plant(bedId: Int, ingredientId: String) {
        viewModelScope.launch { beds.plant(gardenRules, bedId, ingredientId) }
    }

    fun buyBed() {
        viewModelScope.launch { beds.buyBed(gardenRules) }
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
