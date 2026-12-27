package com.liquidcode7.hearthcraft.barrows

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.data.model.Chance
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.inspirationName
import com.liquidcode7.hearthcraft.data.model.memberStatsAtLevel
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.Outcome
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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** A tenth of all the Keeper's mana. That's the best the new pipe-weed gives, once it's aged. */
private const val PIPE_WEED_MANA = 0.1f
private const val PLAN_SETTLES_MS = 250L    // so tapping through the meals doesn't work out the chance of each one

data class Fought(val result: EncounterResult, val ticks: EncounterTicks, val startedAtMs: Long, val lengthMs: Long) {
    val isWon: Boolean get() = result.outcome == Outcome.VICTORY
}

data class BarrowState(
    val setup: Setup = Setup(),
    val trip: Trip? = null,             // null while choosing what to bring
    val fought: Fought? = null,         // the fight in the barrow they're at
    val isWatching: Boolean = false,
    val isGoingIn: Boolean = false      // the fight is being worked out
)

/** Everything is in memory. This app has no save, and closing it ends the trip. */
@OptIn(ExperimentalCoroutinesApi::class)
class BarrowViewModel(app: Application) : AndroidViewModel(app) {
    private val gameData = GameDataRepository(app)

    val barrows: List<Encounter> = Json.decodeFromString(app.assets.open("data/barrows.json").bufferedReader().use { it.readText() })
    val meals: List<Meal> = mealsFrom(gameData.recipes)

    private val _state = MutableStateFlow(BarrowState())
    val state: StateFlow<BarrowState> = _state.asStateFlow()

    /** How the next barrow looks. Null while it's being worked out. */
    val chance: StateFlow<Chance?> = _state
        .map { if (it.trip == null || it.fought != null) null else barrows[it.trip.barrow] to party(it.setup, it.trip) }
        .distinctUntilChanged()
        .transformLatest { query ->
            emit(null)
            if (query == null) return@transformLatest
            delay(PLAN_SETTLES_MS)
            emit(gameData.oddsGuide.chance(winChance(query.first.stages.first(), query.second)))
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
        val isKeeper = member.role.lowercase() == "keeper"
        memberInput(
            member, gameData.growthCurves, setup.level, trip.mealOf(member.id)?.plate(setup.grade), enemyCategory = barrows[trip.barrow].enemyCategory
        ).copy(
            otherStance = member.id in trip.otherWay,
            startHealth = trip.conditionOf(member.id).health,
            startMana = if (isKeeper) trip.mana else 1f,
            manaBack = if (isKeeper && setup.hasPipeWeed) PIPE_WEED_MANA else 0f
        )
    }

    fun change(setup: Setup) { _state.value = _state.value.copy(setup = setup) }

    private var lastMeals = emptyMap<String, Meal>()        // so trying again doesn't mean picking them all again
    private var lastStances = emptySet<String>()

    fun setOut() {
        val setup = _state.value.setup
        val ids = company(setup).map { it.id }
        _state.value = BarrowState(setup, Trip(
            conditions = ids.associateWith { Condition() }, giving = lastMeals.filterKeys { it in ids }, otherWay = lastStances,
            poultices = setup.poultices, spares = setup.spares
        ))
    }

    fun change(trip: Trip) {
        if (_state.value.isGoingIn) return
        if (trip.barrow == 0) { lastMeals = trip.giving; lastStances = trip.otherWay }
        _state.value = _state.value.copy(trip = trip)
    }

    fun goIn() {
        val now = _state.value
        val trip = now.trip ?: return
        if (now.isGoingIn || now.fought != null || trip.going.isEmpty()) return
        _state.value = now.copy(isGoingIn = true)
        viewModelScope.launch {
            val stage = barrows[trip.barrow].stages.first()
            val fought = withContext(Dispatchers.Default) {
                val result = EncounterEngine.resolve(stage, party(now.setup, trip))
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

    /** Back to choosing what to bring. The setup is kept. */
    fun goHome() { _state.value = BarrowState(_state.value.setup) }
}
