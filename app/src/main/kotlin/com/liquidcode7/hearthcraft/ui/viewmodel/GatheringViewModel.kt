package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.Perk
import com.liquidcode7.hearthcraft.data.model.Garden
import kotlinx.coroutines.flow.first
import com.liquidcode7.hearthcraft.data.repository.HouseRepository
import com.liquidcode7.hearthcraft.data.db.PackedMeal
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.repository.Serving
import com.liquidcode7.hearthcraft.data.model.BEACON_LIT
import com.liquidcode7.hearthcraft.data.model.HiddenPlace
import com.liquidcode7.hearthcraft.data.model.wantsMeal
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
    private val house: HouseRepository,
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

    private val land = gameData.bree        // for the rules, which are the same everywhere

    // An ingredient the player came looking for, so the map can point to it.
    private val lookingFor = MutableStateFlow<String?>(null)

    fun lookFor(ingredientId: String?) { lookingFor.value = ingredientId }

    val spots: StateFlow<List<GatherSpot>> = combine(player.observe(), fieldBook.observe(), lookingFor, inventory.observePreparedFood(), inventory.observePacked()) { state, pages, wanted, stock, packed ->
        if (state == null) return@combine emptyList()
        val land = gameData.landOf(state.home)
        mapSpots(land, countsFrom(state.explored), pages, wanted, ::ingredientName) + hiddenSpots(land, state, spareMeals(stock, packed)) + listOfNotNull(innSpot(land, gameData.innIn(land), state.home.done))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // What's planned for each part of the day, or null while it's free.
    private val plan = MutableStateFlow<List<StopPlan?>>(land.partsOfDay.map { null })

    init {
        // A day planned in one land makes no sense in another.
        viewModelScope.launch { player.observe().map { it?.home?.landId }.distinctUntilChanged().collect { plan.value = land.partsOfDay.map { null } } }
    }

    val day: StateFlow<List<PartOfDay>> = combine(plan, fieldBook.observe(), player.observe()) { planned, pages, state ->
        val here = state?.let { gameData.landOf(it.home) } ?: land
        land.partsOfDay.zip(planned) { name, stop ->
            PartOfDay(name, stop, stop?.let(::planName).orEmpty(), minutes = stop?.let { stopMinutes(here, pages[it.placeId]) } ?: 0)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun planName(stop: StopPlan): String =
        if (stop.goingFor.isEmpty()) placeName(stop.placeId) else "${ingredientName(stop.goingFor)}, ${placeName(stop.placeId)}"

    private fun placeName(id: String): String =
        gameData.lands.firstNotNullOf { it.nameOf(id) }

    fun planStop(stop: StopPlan, parts: Set<Int>) { plan.value = planFor(stop, parts, plan.value) }

    fun clearPart(part: Int) { plan.value = plan.value.mapIndexed { i, now -> now.takeIf { i != part } } }

    fun haul(parts: Int): HaulDetail = haulFor(home.value?.let { gameData.landOf(it).withPony(gameData.house, it) } ?: land, parts)

    private val home: StateFlow<Household?> = player.observe().map { it?.home }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** How many of the surprises they can pick themselves. */
    val canChoose: StateFlow<Int> = home.map { it?.let(gameData::perksOf)?.get(Perk.CHOSEN) ?: 0 }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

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
                val meals = spareMeals(inventory.observePreparedFood().first(), inventory.observePacked().first())
                val going = planned.withIndex().mapNotNull { (part, plan) -> plan?.let { part to it } }
                    .filter { (_, plan) -> here.has(plan.placeId) && takesWhatItNeeds(here, plan, home, meals) }
                val stops = going.map { (part, it) -> Stop(it.placeId, it.goingFor, stopMinutes(here, pages[it.placeId]), it.chosen.take(here.perks[Perk.CHOSEN]), part) }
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

    private fun spareMeals(stock: List<PreparedFood>, packed: List<PackedMeal>): List<PreparedFoodDetail> =
        preparedMeals(stock, gameData.recipes, gameData.extras).let { notHeld(it, mealsHeld(packed, it)) }

    /** Takes the meal that's left at a place like the waystone. Without one there's no reason to go. */
    private suspend fun takesWhatItNeeds(land: Land, plan: StopPlan, home: Household, meals: List<PreparedFoodDetail>): Boolean {
        val place = land.hidden.find { it.id == plan.placeId } ?: return true
        if (!place.wantsMeal(home)) return true
        val meal = plainestFirst(meals).firstOrNull() ?: return false
        return inventory.takeServings(listOf(meal.serving))
    }

    /** Lights a beacon, and tells what happened. */
    fun light(place: HiddenPlace) {
        viewModelScope.launch { player.get()?.let { house.light(place, gameData.landOf(it.home)) } }
    }

    val isBeaconLit: StateFlow<Boolean> = player.observe().map { it != null && BEACON_LIT in it.home.done }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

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
                hidden = home.hidden.mapNotNull { news -> gameData.lands.flatMap { it.hidden }.find { it.id == news.placeId }?.let { it to news } },
                sights = land.sights.filter { it.id in home.sightIds },
                passing = gameData.lands.flatMap { it.passings }.find { it.id == home.passingId },
                company = player.get()?.let { chosenMembers(gameData.bandMembers, it.chosenBandId.orEmpty(), it.fighterBuild ?: "ranged") }.orEmpty().map { it.name }
            )
        }
    }

    private suspend fun storeHarvest(items: List<HarvestItem>) =
        items.forEach { inventory.addIngredient(it.ingredientId, it.quantity) }

    val garden: StateFlow<GardenDetail?> = combine(player.observe(), beds.observeBeds(), inventory.observeIngredients()) { state, dug, pantry ->
        state?.let { gardenDetail(gameData.gardenOf(it.home), gameData.landOf(it.home), it, dug, gameData.ingredients, gameData.addIns, pantry, testMode.today(),
            isInnOpen = gameData.innOf(it.home).isOpen(gameData.landOf(it.home), it.home.done)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Whether a plant can be grown at home, for the player choosing what to go for. */
    val growing: StateFlow<(String) -> Growing> = player.observe().map { state ->
        { id: String -> growingOf(id, gameData.ingredients, state?.cuttings.orEmpty()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000)) { Growing.NEVER }

    private suspend fun gardenNow(): Garden = gameData.gardenOf(player.get()?.home ?: Household())

    fun tradeBasket(ingredientId: String) {
        viewModelScope.launch { beds.tradeBasket(gardenNow(), ingredientId, testMode.today()) }
    }

    fun plant(bedId: Int, ingredientId: String) {
        viewModelScope.launch { beds.plant(gardenNow(), bedId, ingredientId, timer = testMode::timer) }
    }

    fun buyBed() {
        viewModelScope.launch { player.get()?.let { beds.buyBed(gardenNow(), gameData.landOf(it.home)) } }
    }

    fun harvestBed(bedId: Int) {
        viewModelScope.launch {
            val rules = gardenNow()
            val before = player.get()?.home?.gardeningXp ?: 0
            val id = beds.harvest(rules, bedId, today = testMode.today(), timer = testMode::timer) ?: return@launch
            _lastHarvest.value = HarvestReadout(
                items = listOf(HarvestItem(id, gameData.addIns.find { it.id == id }?.name ?: ingredientName(id), rules.gives(id), rarity = "")),
                baseXp = 0,
                discoveryBonusXp = 0,
                gardeningXp = (player.get()?.home?.gardeningXp ?: 0) - before
            )
        }
    }

    fun clearLastHarvest() {
        _lastHarvest.value = null
    }
}
