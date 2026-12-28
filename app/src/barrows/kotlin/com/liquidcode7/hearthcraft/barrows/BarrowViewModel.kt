package com.liquidcode7.hearthcraft.barrows

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.data.model.Chance
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.inspirationName
import com.liquidcode7.hearthcraft.data.model.memberStatsAtLevel
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.Outcome
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.engine.memberInput
import com.liquidcode7.hearthcraft.engine.partyOrder
import com.liquidcode7.hearthcraft.engine.watchingMs
import com.liquidcode7.hearthcraft.engine.winChance
import com.liquidcode7.hearthcraft.ui.screen.withLastLook
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val PLAN_SETTLES_MS = 250L    // so tapping through the meals doesn't work out the chance of each one

/** The words for the whole trip. Each barrow has its own in barrows.json. */
@Serializable
data class Story(val opening: String, val cleared: String, val lost: String)

/** Something to read before going on. */
data class Reading(val title: String, val words: String, val place: Place)

data class Fought(val result: EncounterResult, val ticks: EncounterTicks, val startedAtMs: Long, val lengthMs: Long) {
    val isWon: Boolean get() = result.outcome == Outcome.VICTORY
}

data class BarrowState(
    val setup: Setup = Setup(),
    val trip: Trip? = null,             // null on the first screen
    val fought: Fought? = null,         // the fight in the barrow they're at
    val isWatching: Boolean = false,
    val isGoingIn: Boolean = false,     // the fight is being worked out
    val reading: Reading? = null           // in front of everything else until they go on
)

/** Everything is in memory. This app has no save, and closing it ends the trip. */
@OptIn(ExperimentalCoroutinesApi::class)
class BarrowViewModel(app: Application) : AndroidViewModel(app) {
    private val gameData = GameDataRepository(app)

    val barrows: List<Encounter> = Json.decodeFromString(app.assets.open("data/barrows.json").bufferedReader().use { it.readText() })
    val story: Story = Json.decodeFromString(app.assets.open("data/barrow_story.json").bufferedReader().use { it.readText() })
    val dishes: List<Recipe> = dishesFrom(gameData.recipes)

    private val _state = MutableStateFlow(BarrowState())
    val state: StateFlow<BarrowState> = _state.asStateFlow()

    /** How the next barrow looks. Null while it's being worked out. */
    val chance: StateFlow<Chance?> = _state
        .map { if (it.trip == null || it.fought != null) null else Triple(barrows[it.trip.barrow], party(it.setup, it.trip), it.trip.rules) }
        .distinctUntilChanged()
        .transformLatest { query ->
            emit(null)
            if (query == null) return@transformLatest
            delay(PLAN_SETTLES_MS)
            emit(gameData.oddsGuide.chance(winChance(query.first.stages.first(), query.second, rules = query.third)))
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun company(setup: Setup) = partyOrder(chosenMembers(gameData.bandMembers, gameData.bands.single().id, setup.fighterBuild))

    fun members(setup: Setup): List<BandMemberWithState> = company(setup).map { member ->
        val stats = memberStatsAtLevel(member, gameData.growthCurves, setup.level)
        BandMemberWithState(
            memberId = member.id, name = member.name, personality = "", foodPreference = "", quirkNote = "", role = member.role,
            isAlive = true, level = setup.level, might = stats.might, agility = stats.agility, vitality = stats.vitality,
            will = stats.will, fate = stats.fate, fighterBuild = member.fighterBuild ?: setup.fighterBuild
        )
    }

    fun inspirationName(id: String): String = inspirationName(gameData.inspirations, id, _state.value.setup.fighterBuild)

    private fun party(setup: Setup, trip: Trip): List<MemberInput> = company(setup).filter { it.id in trip.going }.map { member ->
        val plate = trip.meals[member.id]?.let { Plate(it.boosts, it.points, setup.grade) }
        trip.ready(memberInput(member, gameData.growthCurves, setup.level, plate, enemyCategory = barrows[trip.barrow].enemyCategory))
    }

    /** Whoever the cold is slowing in the barrow they're at. */
    fun coldIds(trip: Trip): Set<String> = if (barrows[trip.barrow].stages.first().cold > 0) trip.going.toSet() - trip.warmed else emptySet()

    fun change(setup: Setup) { _state.value = _state.value.copy(setup = setup) }

    private val opening = Reading("The Barrow-downs", story.opening, Place.DOWNS)
    private fun pageFor(barrow: Encounter) = Reading(barrow.name, barrow.flavorIntro, placeOf(barrows.indexOf(barrow)))
    private var haveRead = emptySet<Reading>()     // so trying again doesn't mean reading it all again

    /** Turns the page. If it was in the way of a fight, they go in. */
    fun readOn() {
        val page = _state.value.reading ?: return
        val isFirstTime = page !in haveRead
        haveRead = haveRead + page
        _state.value = _state.value.copy(reading = null)
        if (isFirstTime && page != opening) goIn()
    }

    /** The page for the barrow they're at, once it's been read. */
    fun readAgain(trip: Trip): Reading? = pageFor(barrows[trip.barrow]).takeIf { it in haveRead }
    fun read(page: Reading) { _state.value = _state.value.copy(reading = page) }

    private var lastTrip: Trip? = null      // so trying again doesn't mean picking everything again

    fun setOut() {
        val setup = _state.value.setup
        val ids = company(setup).map { it.id }
        val last = lastTrip
        _state.value = BarrowState(setup, Trip(
            conditions = ids.associateWith { Condition() },
            meals = last?.meals.orEmpty().filterKeys { it in ids },
            warmed = last?.warmed.orEmpty().filter { it in ids }.toSet(),
            stances = last?.stances.orEmpty().filterKeys { it in ids },
            leaves = last?.leaves.orEmpty().filterKeys { it in ids }
        ), reading = opening.takeIf { it !in haveRead })
    }

    fun change(trip: Trip) {
        if (_state.value.isGoingIn) return
        if (!trip.hasLeft) lastTrip = trip
        _state.value = _state.value.copy(trip = trip)
    }

    fun goIn() {
        val now = _state.value
        val trip = now.trip ?: return
        if (now.isGoingIn || now.fought != null || trip.going.isEmpty()) return
        val page = pageFor(barrows[trip.barrow])
        if (page !in haveRead) {
            read(page)
            return
        }
        _state.value = now.copy(isGoingIn = true)
        viewModelScope.launch {
            val stage = barrows[trip.barrow].stages.first()
            val fought = withContext(Dispatchers.Default) {
                val result = EncounterEngine.resolve(stage, party(now.setup, trip), rules = trip.rules)
                val watched = withLastLook(result.snapshots)
                Fought(result, EncounterTicks(
                    bandId = "", ticksJson = Json.encodeToString(watched), totalTicks = watched.size, bossMaxResolve = stage.resolve.toFloat(),
                    memberMaxHpJson = result.memberMaxHp.entries.joinToString(",") { "${it.key}:${it.value}" }
                ), startedAtMs = 0L, lengthMs = watchingMs(watched.size))
            }
            _state.value = now.copy(fought = fought.copy(startedAtMs = System.currentTimeMillis()), isWatching = true)
        }
    }

    fun stopWatching() { _state.value = _state.value.copy(isWatching = false) }

    fun watchAgain() {
        val fought = _state.value.fought ?: return
        _state.value = _state.value.copy(fought = fought.copy(startedAtMs = System.currentTimeMillis()), isWatching = true)
    }

    fun toTheFire() {
        val now = _state.value
        val fought = now.fought?.takeIf { it.isWon } ?: return
        val trip = now.trip?.takeIf { it.barrow < barrows.lastIndex } ?: return
        _state.value = BarrowState(now.setup, trip.after(fought.result))
    }

    /** Back to the first screen. The setup is kept, and so is what they had. */
    fun goHome() { _state.value = BarrowState(_state.value.setup) }
}
