package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.HungryGuest
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.relics
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.db.dao.PlayerStateDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow
import kotlin.math.roundToInt

@Singleton
class PlayerRepository @Inject constructor(
    private val dao: PlayerStateDao
) {

    enum class Track { COOKING, GATHERING, HOH }
    fun observe(): Flow<PlayerState?> = dao.observe()

    suspend fun get(): PlayerState? = dao.get()

    suspend fun init(bandId: String, fighterBuild: String, forecast: List<String>) {
        dao.upsert(PlayerState(
            chosenBandId = bandId, fighterBuild = fighterBuild, forecast = forecast.joinToString(",")
        ))
    }

    /** Home again: new weather, and the garden has grown by the stops made. */
    suspend fun startNewDay(forecast: List<String>, stopsWalked: Int) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(forecast = forecast.joinToString(","), stopsWalked = state.stopsWalked + stopsWalked))
    }

    suspend fun seatGuest(guest: HungryGuest) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(guestName = guest.name, guestDishId = guest.dishId))
    }

    /** Empties the chair, but remembers the dish so the next guest wants something else. */
    suspend fun guestLeaves() {
        val state = dao.get() ?: return
        dao.upsert(state.copy(guestName = ""))
    }

    suspend fun addCompost(amount: Int) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(compost = state.compost + amount))
    }

    suspend fun setStopsDug(stops: Int) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(stopsDug = stops))
    }

    suspend fun addCutting(ingredientId: String) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(cuttingIds = (state.cuttings + ingredientId).joinToString(",")))
    }

    /** Brings a relic home. Whoever already carries it keeps it. */
    suspend fun addRelic(relicId: String, bearer: String) {
        val state = dao.get() ?: return
        if (relicId !in state.relics) saveRelics(state, state.relics + (relicId to bearer))
    }

    suspend fun giveRelic(relicId: String, memberId: String) {
        val state = dao.get() ?: return
        if (relicId in state.relics) saveRelics(state, state.relics + (relicId to memberId))
    }

    private suspend fun saveRelics(state: PlayerState, relics: Map<String, String>) =
        dao.upsert(state.copy(relicBearers = relics.entries.joinToString(",") { "${it.key}:${it.value}" }))

    suspend fun addPractice(amount: Int) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(practice = minOf(MAX_PRACTICE, state.practice + amount)))
    }

    /** Uses up all the practice, and returns how much there was. */
    suspend fun spendPractice(): Int {
        val state = dao.get() ?: return 0
        dao.upsert(state.copy(practice = 0))
        return state.practice
    }

    suspend fun addMoney(amount: Int) = dao.addMoney(amount)

    suspend fun addGatheringXp(xp: Int) {
        dao.addGatheringXp(xp)
        val state = dao.get() ?: return
        val newLevel = levelForTotalXp(state.gatheringXp, track = Track.GATHERING)
        if (newLevel != state.gatheringLevel) dao.upsert(state.copy(gatheringLevel = newLevel))
    }

    suspend fun addCookingXp(xp: Int) {
        dao.addCookingXp(xp)
        val state = dao.get() ?: return
        val newLevel = levelForTotalXp(state.cookingXp, track = Track.COOKING)
        if (newLevel != state.cookingLevel) dao.upsert(state.copy(cookingLevel = newLevel))
    }

    suspend fun addHohXp(xp: Int) {
        dao.addHohXp(xp)
        val state = dao.get() ?: return
        val newLevel = levelForTotalXp(state.hohXp, track = Track.HOH)
        if (newLevel != state.hohLevel) dao.setHohLevel(newLevel)
    }

    suspend fun spendMoney(amount: Int): Boolean {
        val rowsAffected = dao.spendMoney(amount)
        return rowsAffected > 0
    }

    fun observeDiscoveredIds(): Flow<Set<String>> = dao.observe().map { state ->
        state?.discoveredRecipeIds
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    suspend fun getDiscoveredRecipeIds(): Set<String> {
        val state = dao.get() ?: return emptySet()
        return state.discoveredRecipeIds.split(",").filter { it.isNotBlank() }.toSet()
    }

    /** Every "lead+staple" the player has cooked. See [pairing]. */
    fun observeTriedPairings(): Flow<Set<String>> = dao.observe().map { state ->
        state?.triedPairings.orEmpty().split(",").filter { it.isNotBlank() }.toSet()
    }

    /** Remembers what a finished pot taught the player. Returns true if they just discovered [dish]. */
    suspend fun learnFromPot(dish: Recipe, staple: String): Boolean {
        val state = dao.get() ?: return false
        val lead = dish.lead ?: return false
        val tried = state.triedPairings.split(",").filter { it.isNotBlank() }.toSet()
        val known = state.discoveredRecipeIds.split(",").filter { it.isNotBlank() }.toSet()
        val isDiscovery = !dish.plain && dish.id !in known
        dao.upsert(state.copy(
            triedPairings = (tried + pairing(lead, staple)).joinToString(","),
            discoveredRecipeIds = (if (isDiscovery) known + dish.id else known).joinToString(",")
        ))
        return isDiscovery
    }

    suspend fun discoverRecipes(recipeIds: Collection<String>) {
        if (recipeIds.isEmpty()) return
        val state = dao.get() ?: return
        val current = state.discoveredRecipeIds
            .split(",").filter { it.isNotBlank() }.toMutableSet()
        if (current.addAll(recipeIds)) {
            dao.upsert(state.copy(discoveredRecipeIds = current.joinToString(",")))
        }
    }

    fun observeDiscoveredIngredientIds(): Flow<Set<String>> = dao.observe().map { state ->
        state?.discoveredIngredientIds
            ?.split(",")?.filter { it.isNotBlank() }?.toSet()
            ?: emptySet()
    }

    suspend fun getDiscoveredIngredientIds(): Set<String> {
        val state = dao.get() ?: return emptySet()
        return state.discoveredIngredientIds.split(",").filter { it.isNotBlank() }.toSet()
    }

    suspend fun discoverIngredients(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val state = dao.get() ?: return
        val current = state.discoveredIngredientIds
            .split(",").filter { it.isNotBlank() }.toMutableSet()
        if (current.addAll(ids)) {
            dao.upsert(state.copy(discoveredIngredientIds = current.joinToString(",")))
        }
    }

    fun observeFoundGrimoireIds(): Flow<Set<String>> = dao.observe().map { state ->
        state?.foundGrimoireIds
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    suspend fun getFoundGrimoireIds(): Set<String> {
        val state = dao.get() ?: return emptySet()
        return state.foundGrimoireIds.split(",").filter { it.isNotBlank() }.toSet()
    }

    suspend fun discoverGrimoire(id: String) {
        val state = dao.get() ?: return
        val current = state.foundGrimoireIds
            .split(",").filter { it.isNotBlank() }.toMutableSet()
        if (current.add(id)) {
            dao.upsert(state.copy(foundGrimoireIds = current.joinToString(",")))
        }
    }

    suspend fun discoverGrimoires(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val state = dao.get() ?: return
        val current = state.foundGrimoireIds
            .split(",").filter { it.isNotBlank() }.toMutableSet()
        if (current.addAll(ids)) {
            dao.upsert(state.copy(foundGrimoireIds = current.joinToString(",")))
        }
    }

    suspend fun markPostForageNudgeSeen() {
        val state = dao.get() ?: return
        if (!state.hasSeenPostForageNudge) {
            dao.upsert(state.copy(hasSeenPostForageNudge = true))
        }
    }

    companion object {

        const val MAX_PRACTICE = 100    // a sure thing

        fun pairing(lead: String, staple: String) = "$lead+$staple"

        // Set with tools/economy.py so that cooking, gathering and the company all reach level 10
        // at about the same time, and Pristine is the reward for the last third of a zone.
        private const val COOK_LEVEL_COST = 150.0

        // Each zone covers this many cook levels.
        private const val LEVELS_PER_ZONE = 10

        // Tier boundaries for Houses of Healing — curveType=tierWall, A=22, P=1.2, wallMultiplier=2.0
        private val HOH_TIER_BOUNDARIES = setOf(5, 10, 16, 23, 31, 41)

        // XP required to advance from `level` to `level+1`.
        fun xpToNext(level: Int, track: Track): Int {
            if (level >= MAX_LEVEL) return Int.MAX_VALUE
            return when (track) {
                Track.COOKING -> {
                    // The curve starts over in each zone, so arriving is quick and the last few
                    // levels are slow. Each zone costs more than the one before.
                    val zone = (level - 1) / LEVELS_PER_ZONE + 1
                    val levelInZone = (level - 1) % LEVELS_PER_ZONE + 1
                    (COOK_LEVEL_COST * zone * levelInZone.toDouble().pow(1.2)).roundToInt()
                }
                Track.GATHERING -> {
                    maxOf(1, (20.0 * level.toDouble().pow(1.35)).roundToInt())
                }
                Track.HOH -> {
                    val base = (22.0 * level.toDouble().pow(1.2)).roundToInt()
                    val wall = if (level > 1 && HOH_TIER_BOUNDARIES.contains(level)) 2.0 else 1.0
                    maxOf(1, (base * wall).roundToInt())
                }
            }
        }

        // Precomputed cumulative XP thresholds: index i = total XP needed to reach level (i+1).
        // Built once at class-load time; avoids O(n²) recomputation on every XP grant.
        private val COOK_THRESHOLDS: IntArray = IntArray(MAX_LEVEL) { i ->
            var total = 0; for (l in 1..i) total += xpToNext(l, Track.COOKING); total
        }
        private val GATHER_THRESHOLDS: IntArray = IntArray(MAX_LEVEL) { i ->
            var total = 0; for (l in 1..i) total += xpToNext(l, Track.GATHERING); total
        }
        private val HOH_THRESHOLDS: IntArray = IntArray(MAX_LEVEL) { i ->
            var total = 0; for (l in 1..i) total += xpToNext(l, Track.HOH); total
        }

        // Total XP needed to reach a given level from level 1.
        fun totalXpForLevel(targetLevel: Int, track: Track): Int {
            val idx = (targetLevel - 1).coerceIn(0, MAX_LEVEL - 1)
            return when (track) {
                Track.COOKING   -> COOK_THRESHOLDS[idx]
                Track.GATHERING -> GATHER_THRESHOLDS[idx]
                Track.HOH       -> HOH_THRESHOLDS[idx]
            }
        }

        // Derive current level from a cumulative XP value.
        fun levelForTotalXp(xp: Int, track: Track): Int {
            val thresholds = when (track) {
                Track.COOKING   -> COOK_THRESHOLDS
                Track.GATHERING -> GATHER_THRESHOLDS
                Track.HOH       -> HOH_THRESHOLDS
            }
            // Binary search for the highest level whose threshold is ≤ xp.
            var lo = 0; var hi = MAX_LEVEL - 1
            while (lo < hi) {
                val mid = (lo + hi + 1) / 2
                if (thresholds[mid] <= xp) lo = mid else hi = mid - 1
            }
            return lo + 1
        }

        // XP awarded per event — mirrors xp_lab.js CONFIG constants
        const val XP_COOK              = 28   // any finished pot
        const val XP_COOK_DISCOVERY    = 56   // on top of that, for working out a new dish: worth two more pots
        const val XP_COOK_WIN          = 22   // provisioned a winning mission
        const val XP_GATHER_STOP       = 10   // each stop in a day out
        const val XP_GATHER_DISCOVERY  = 20   // per newly discovered ingredient in a forage haul

        // XP awarded for Houses of Healing actions
        const val XP_HOH_FIRST       = 40   // first time applying a HoH recipe to a patient
        const val XP_HOH_REPEAT      = 25   // repeat application of a known HoH recipe
        const val XP_HOH_APPLY       = 35   // base XP for any successful HoH treatment
        const val XP_HOH_CLEAR_BONUS = 20   // bonus XP when a wound is fully cleared

        const val MAX_LEVEL = 100

        // Legacy shim — kept so any callsite that hasn't been updated yet still compiles.
        // Delegates to the new formula using the cooking track.
        @Deprecated("Use levelForTotalXp(xp, Track.COOKING) instead")
        fun levelForXp(xp: Int): Int = levelForTotalXp(xp, Track.COOKING)
    }
}
