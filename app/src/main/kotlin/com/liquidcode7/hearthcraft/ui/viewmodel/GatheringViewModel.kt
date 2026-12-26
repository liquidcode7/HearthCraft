package com.liquidcode7.hearthcraft.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.HarvestItem
import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.model.Place
import com.liquidcode7.hearthcraft.data.model.Sight
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.dayLengthMs
import com.liquidcode7.hearthcraft.data.model.hasMore
import com.liquidcode7.hearthcraft.data.model.isBestWeatherKnown
import com.liquidcode7.hearthcraft.data.model.knownPlaces
import com.liquidcode7.hearthcraft.data.model.linesLearned
import com.liquidcode7.hearthcraft.data.model.plantable
import com.liquidcode7.hearthcraft.data.model.sightsSeen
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

    // Sub-tab selection: 0 = Go out, 1 = Garden, 2 = Field book
    private val _gatherSubTab = MutableStateFlow(0)
    val gatherSubTab: StateFlow<Int> = _gatherSubTab.asStateFlow()
    fun selectGatherSubTab(tab: Int) { _gatherSubTab.value = tab }

    // Badge: forage session has a result waiting
    val wildReady: StateFlow<Boolean> = forageSession
        .map { it?.pendingResultJson != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val land = gameData.land
    private val gardenRules = gameData.garden
    private fun weatherName(id: String) = land.weathers.find { it.id == id }?.name.orEmpty()

    // What's picked for each part of the day, or null to skip it.
    private val plan = MutableStateFlow<List<StopPlan?>>(land.partsOfDay.map { null })

    val day: StateFlow<List<PartOfDayDetail>> = combine(player.observe(), fieldBook.observe(), plan) { state, pages, chosen ->
        val explored = countsFrom(state?.explored.orEmpty())
        val weathers = state?.forecast.orEmpty().split(",").mapNotNull { id -> land.weathers.find { it.id == id } }
        land.partsOfDay.zip(weathers).mapIndexed { i, (name, weather) ->
            val places = knownPlaces(land, explored).map { placeDetail(it, pages[it.id], weather.id) }
            val directions = land.directions.filter { hasMore(it, explored) }.map { DirectionDetail(it.id, it.name, it.note) }
            val place = places.find { it.placeId == chosen[i]?.placeId }
            PartOfDayDetail(
                name = name,
                weatherName = weather.name,
                weatherNote = weather.note,
                places = places,
                directions = directions,
                chosenName = place?.let { "${ingredientName(chosen[i]!!.goingFor)}, from ${it.name}" }
                    ?: directions.find { it.id == chosen[i]?.placeId }?.name,
                chosenNote = place?.let(::haulLine) ?: "Whatever turns up on the way, and maybe a new place."
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun placeDetail(place: Place, page: FieldNote?, weather: String): PlaceDetail {
        val knowsWeather = isBestWeatherKnown(page)
        return PlaceDetail(
            placeId = place.id,
            name = place.name,
            note = place.note,
            targets = place.ingredientIds.map { TargetDetail(it, ingredientName(it)) },
            bestWeatherName = if (knowsWeather) weatherName(place.bestWeather) else null,
            isAtItsBest = knowsWeather && weather == place.bestWeather
        )
    }

    private fun haulLine(place: PlaceDetail): String {
        val surprises = land.surprises + if (place.isAtItsBest) land.bestWeatherSurprises else 0
        return "Brings home ${land.haul}, and $surprises surprises." + if (place.isAtItsBest) " It's at its best." else ""
    }

    fun planStop(partOfDay: Int, stop: StopPlan?) {
        plan.value = plan.value.mapIndexed { i, now -> if (i == partOfDay) stop else now }
    }

    val fieldPages: StateFlow<List<FieldPageDetail>> = fieldBook.observe()
        .map { pages ->
            land.places.mapNotNull { place ->
                val page = pages[place.id] ?: return@mapNotNull null
                val lines = linesLearned(place, page)
                val finds = place.ingredientIds.joinToString(", ") { ingredientName(it) }
                FieldPageDetail(place.name, finds, lines, linesLeft = place.lines.size - lines.size)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val map: StateFlow<MapDetail?> = player.observe()
        .map { state -> state?.let { mapDetail(land, countsFrom(it.explored)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val sights: StateFlow<List<Sight>> = player.observe()
        .map { state -> sightsSeen(land, countsFrom(state?.explored.orEmpty())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val minutesPerStop: Int = land.minutesPerStop

    fun ingredientName(id: String): String =
        gameData.ingredients.find { it.id == id }?.name ?: id.replace('_', ' ')

    private val _lastHarvest = MutableStateFlow<HarvestReadout?>(null)
    val lastHarvest: StateFlow<HarvestReadout?> = _lastHarvest.asStateFlow()

    fun setOut() {
        viewModelScope.launch {
            val chosen = plan.value
            transactions.run {
                val state = player.get() ?: return@run
                if (sessions.activeGathering() != null) return@run
                val stops = chosen.zip(state.forecast.split(","))
                    .mapNotNull { (picked, weather) -> picked?.let { Stop(it.placeId, weather, it.goingFor) } }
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
        stopsOf(outing)
            .map { stop -> land.places.find { it.id == stop.placeId }?.name ?: land.directions.first { it.id == stop.placeId }.name }
            .joinToString(", then ")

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
        state?.let { gardenDetail(gardenRules, it, dug, plantable(gardenRules, gameData.ingredients, it.cuttings)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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
