package com.liquidcode7.hearthcraft.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Crop
import com.liquidcode7.hearthcraft.data.model.GARDEN_STOP
import com.liquidcode7.hearthcraft.data.model.HarvestItem
import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.model.FINDS_TO_FINISH
import com.liquidcode7.hearthcraft.data.model.Place
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.betterChance
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.dayLengthMs
import com.liquidcode7.hearthcraft.data.model.isBestWeatherKnown
import com.liquidcode7.hearthcraft.data.model.isComplete
import com.liquidcode7.hearthcraft.data.model.linesLearned
import com.liquidcode7.hearthcraft.data.model.plantable
import com.liquidcode7.hearthcraft.data.model.qualityFound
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
import kotlin.math.roundToInt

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

    // The place picked for each part of the day, or null to skip it.
    private val plan = MutableStateFlow<List<String?>>(land.partsOfDay.map { null })

    val day: StateFlow<List<PartOfDayDetail>> = combine(
        player.observe(), fieldBook.observe(), plan, beds.observeBeds()
    ) { state, pages, chosen, dug ->
        val weathers = state?.forecast.orEmpty().split(",").mapNotNull { id -> land.weathers.find { it.id == id } }
        val chance = betterChance(land, state?.gatheringLevel ?: 1)
        val canDig = canDig(gardenRules, dug.size, plantable(gardenRules, gameData.ingredients, pages, state?.cuttings.orEmpty()))
        val stopsToDig = gardenRules.stopsToDig - (state?.stopsDug ?: 0)
        land.partsOfDay.zip(weathers).mapIndexed { i, (name, weather) ->
            val places = land.places.map { placeDetail(it, pages[it.ingredientId], weather.id, chance) }
            val digsElsewhere = chosen.filterIndexed { other, _ -> other != i }.count { it == GARDEN_STOP }
            val choices = if (canDig && digsElsewhere < stopsToDig) places + digDetail(stopsToDig) else places
            PartOfDayDetail(name, weather.name, weather.note, choices, choices.find { it.placeId == chosen[i] })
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
            .map { stop -> land.places.find { it.id == stop.placeId }?.name ?: "digging in the garden" }
            .joinToString(", then ")

    private fun stopsOf(outing: GatheringSession): List<Stop> = Json.decodeFromString(outing.stopsJson)

    fun collectForage() {
        viewModelScope.launch {
            val outing = sessions.activeGathering()?.takeIf { it.pendingResultJson != null } ?: return@launch
            val stops = stopsOf(outing)
            val dug = stops.count { it.placeId == GARDEN_STOP }
            var newIds = emptySet<String>()
            val items = sessions.collectForage { haul ->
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
            }
            // A day of nothing but digging brings nothing home, and still deserves a word.
            if (items.isEmpty() && dug == 0) return@launch
            val markedItems = items.map { it.copy(isNew = it.ingredientId in newIds) }
            _lastHarvest.value = HarvestReadout(
                items = markedItems,
                baseXp = PlayerRepository.XP_GATHER_STOP * stops.size,
                discoveryBonusXp = PlayerRepository.XP_GATHER_DISCOVERY * newIds.size,
                note = if (dug > 0) digReport(gardenRules, player.get()?.stopsDug ?: 0) else null
            )
        }
    }

    private suspend fun storeHarvest(items: List<HarvestItem>) =
        items.forEach { inventory.addIngredient(it.ingredientId, it.grade, it.quantity) }

    val garden: StateFlow<GardenDetail?> = combine(
        player.observe(), beds.observeBeds(), inventory.observeIngredients(), fieldBook.observe()
    ) { state, dug, pantry, pages ->
        if (state == null) return@combine null
        gardenDetail(gardenRules, state, dug, pantry, plantable(gardenRules, gameData.ingredients, pages, state.cuttings))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun plant(bedId: Int, ingredientId: String, crop: Crop) {
        viewModelScope.launch { beds.plant(gardenRules, bedId, ingredientId, crop) }
    }

    fun harvestBed(bedId: Int, plantAgain: Boolean) {
        viewModelScope.launch {
            val bed = beds.harvest(gardenRules, bedId, plantAgain) ?: return@launch
            val id = bed.ingredientId ?: return@launch
            _lastHarvest.value = HarvestReadout(
                items = listOf(HarvestItem(id, ingredientName(id), gardenRules.harvest, rarity = "", grade = bed.grade)),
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
