package com.liquidcode7.hearthcraft.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.GrowingSlot
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.HarvestItem
import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.model.FINDS_TO_FINISH
import com.liquidcode7.hearthcraft.data.model.Place
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.betterChance
import com.liquidcode7.hearthcraft.data.model.dayLengthMs
import com.liquidcode7.hearthcraft.data.model.isBestWeatherKnown
import com.liquidcode7.hearthcraft.data.model.isComplete
import com.liquidcode7.hearthcraft.data.model.linesLearned
import com.liquidcode7.hearthcraft.data.model.qualityFound
import com.liquidcode7.hearthcraft.data.repository.FieldBookRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.GrowingRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.worker.FarmWorker
import com.liquidcode7.hearthcraft.worker.GardenWorker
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
import kotlin.math.roundToInt

@HiltViewModel
class GatheringViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessions: SessionRepository,
    private val player: PlayerRepository,
    private val inventory: InventoryRepository,
    private val growing: GrowingRepository,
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

    val farmPlot: StateFlow<GrowingSlot?> = growing.observeFarmPlot()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val gatheringLevel: StateFlow<Int> = player.observe()
        .map { it?.gatheringLevel ?: 1 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1)

    val gatheringXpProgress: StateFlow<XpProgress> = player.observe()
        .map { xpProgress(it?.gatheringXp ?: 0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), XpProgress(1, 0, 100))

    val gardenSlots: StateFlow<List<GrowingSlot?>> = growing.observeGardenSlots()
        .map { planted -> (0..1).map { i -> planted.find { it.id == "garden_$i" } } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), List(2) { null })

    // Sub-tab selection: 0 = Go out, 1 = Garden, 2 = Field book
    private val _gatherSubTab = MutableStateFlow(0)
    val gatherSubTab: StateFlow<Int> = _gatherSubTab.asStateFlow()
    fun selectGatherSubTab(tab: Int) { _gatherSubTab.value = tab }

    // Badge: number of growing slots with a ready result
    val growingReadyCount: StateFlow<Int> = combine(
        farmPlot, gardenSlots
    ) { farm, garden ->
        val farmReady = if (farm?.pendingResultJson != null) 1 else 0
        val gardenReady = garden.count { it?.pendingResultJson != null }
        farmReady + gardenReady
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Badge: forage session has a result waiting
    val wildReady: StateFlow<Boolean> = forageSession
        .map { it?.pendingResultJson != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val seeds: StateFlow<List<SeedDetail>> = inventory.observeSeeds()
        .map { stocks ->
            stocks.filter { it.quantity > 0 }.map { stock ->
                val ingredientId = stock.seedId.removeSuffix("_seed")
                val name = gameData.ingredients.find { it.id == ingredientId }?.name ?: ingredientId
                SeedDetail(stock.seedId, ingredientId, name, stock.quantity)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val land = gameData.land
    private fun weatherName(id: String) = land.weathers.find { it.id == id }?.name.orEmpty()

    // The place picked for each part of the day, or null to skip it.
    private val plan = MutableStateFlow<List<String?>>(land.partsOfDay.map { null })

    val day: StateFlow<List<PartOfDayDetail>> = combine(player.observe(), fieldBook.observe(), plan) { state, pages, chosen ->
        val weathers = state?.forecast.orEmpty().split(",").mapNotNull { id -> land.weathers.find { it.id == id } }
        val chance = betterChance(land, state?.gatheringLevel ?: 1)
        land.partsOfDay.zip(weathers).mapIndexed { i, (name, weather) ->
            val places = land.places.map { placeDetail(it, pages[it.ingredientId], weather.id, chance) }
            PartOfDayDetail(name, weather.name, weather.note, places, places.find { it.placeId == chosen[i] })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun placeDetail(place: Place, page: FieldNote?, weather: String, betterChance: Float): PlaceDetail {
        val knowsWeather = isBestWeatherKnown(page)
        return PlaceDetail(
            placeId = place.id,
            name = place.name,
            note = place.note,
            findName = if (page != null) ingredientName(place.ingredientId) else null,
            quality = if (knowsWeather) qualityFound(place, page, weather) else null,
            bestWeatherName = if (knowsWeather) weatherName(place.bestWeather) else null,
            isAtItsBest = knowsWeather && weather == place.bestWeather,
            betterPercent = (betterChance * 100).roundToInt()
        )
    }

    fun planStop(partOfDay: Int, placeId: String?) {
        plan.value = plan.value.mapIndexed { i, now -> if (i == partOfDay) placeId else now }
    }

    val fieldPages: StateFlow<List<FieldPageDetail>> = fieldBook.observe()
        .map { pages ->
            land.places.mapNotNull { place ->
                val page = pages[place.ingredientId] ?: return@mapNotNull null
                val lines = linesLearned(place, page)
                FieldPageDetail(
                    ingredientName = ingredientName(place.ingredientId),
                    lines = lines,
                    linesLeft = place.lines.size - lines.size,
                    bestFinds = page.bestFinds.coerceAtMost(FINDS_TO_FINISH),
                    isComplete = page.isComplete
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val minutesPerStop: Int = land.minutesPerStop

    fun ingredientName(id: String): String =
        gameData.ingredients.find { it.id == id }?.name ?: id.replace('_', ' ')

    private val _lastHarvest = MutableStateFlow<HarvestReadout?>(null)
    val lastHarvest: StateFlow<HarvestReadout?> = _lastHarvest.asStateFlow()

    fun plantFarm(seedId: String) {
        viewModelScope.launch {
            val state = player.get() ?: return@launch
            val ingredientId = seedId.removeSuffix("_seed")
            val request = FarmWorker.buildRequest("farm_0", ingredientId, state.gatheringLevel, DURATION_FARM_MS)
            plant("farm_0", "farm", seedId, ingredientId, DURATION_FARM_MS, request)
        }
    }

    fun plantGarden(slotIndex: Int, seedId: String) {
        val slotId = "garden_$slotIndex"
        viewModelScope.launch {
            val state = player.get() ?: return@launch
            val ingredientId = seedId.removeSuffix("_seed")
            val request = GardenWorker.buildRequest(slotId, ingredientId, state.gatheringLevel, DURATION_GARDEN_MS)
            plant(slotId, "garden", seedId, ingredientId, DURATION_GARDEN_MS, request)
        }
    }

    // Spends the seed, fills the bed and starts its timer as one save.
    private suspend fun plant(
        slotId: String,
        type: String,
        seedId: String,
        ingredientId: String,
        durationMs: Long,
        request: OneTimeWorkRequest
    ) = transactions.run {
        if (growing.getSlot(slotId) != null || inventory.seedQty(seedId) < 1) return@run
        inventory.removeSeed(seedId, 1)
        growing.plantSlot(slotId, type, ingredientId, System.currentTimeMillis(), durationMs, request.id.toString())
        WorkManager.getInstance(context).enqueueAndWait(request)
    }

    fun setOut() {
        viewModelScope.launch {
            val chosen = plan.value
            transactions.run {
                val state = player.get() ?: return@run
                if (sessions.activeGathering() != null) return@run
                val stops = chosen.zip(state.forecast.split(","))
                    .mapNotNull { (placeId, weather) -> placeId?.let { Stop(it, weather) } }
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
            .mapNotNull { stop -> land.places.find { it.id == stop.placeId }?.name }
            .joinToString(", then ")

    private fun stopsOf(outing: GatheringSession): List<Stop> = Json.decodeFromString(outing.stopsJson)

    fun collectForage() {
        viewModelScope.launch {
            val stops = sessions.activeGathering()?.let { stopsOf(it).size } ?: return@launch
            var newIds = emptySet<String>()
            val items = sessions.collectForage { haul ->
                val discovered = player.getDiscoveredIngredientIds()
                newIds = haul
                    .filter { it.rarity != "bonus" && it.ingredientId !in discovered }
                    .map { it.ingredientId }
                    .toSet()
                if (newIds.isNotEmpty()) {
                    player.discoverIngredients(newIds)
                    player.addGatheringXp(PlayerRepository.XP_GATHER_DISCOVERY * newIds.size)
                }
                storeHarvest(haul)
            }
            if (items.isEmpty()) return@launch
            val markedItems = items.map { it.copy(isNew = it.ingredientId in newIds) }
            _lastHarvest.value = HarvestReadout(
                items = markedItems,
                baseXp = PlayerRepository.XP_GATHER_STOP * stops,
                discoveryBonusXp = PlayerRepository.XP_GATHER_DISCOVERY * newIds.size
            )
        }
    }

    fun collectGrowingSlot(slotId: String) {
        viewModelScope.launch {
            val items = growing.collectAndClearSlot(slotId, ::storeHarvest)
            if (items.isEmpty()) return@launch
            _lastHarvest.value = HarvestReadout(
                items = items,
                baseXp = PlayerRepository.XP_GATHER_HARVEST,
                discoveryBonusXp = 0
            )
        }
    }

    private suspend fun storeHarvest(items: List<HarvestItem>) {
        items.forEach { item ->
            if (item.rarity == "bonus") inventory.addSeed(item.ingredientId, item.quantity)
            else inventory.addIngredient(item.ingredientId, item.grade, item.quantity)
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

    companion object {
        const val DURATION_FARM_MS = 8 * 60 * 1000L
        const val DURATION_GARDEN_MS = 4 * 60 * 1000L
    }
}
