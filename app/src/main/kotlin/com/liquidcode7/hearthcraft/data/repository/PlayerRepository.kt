package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.worker.SERVINGS_BEFORE
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.Brewery
import com.liquidcode7.hearthcraft.data.model.aleCasks
import com.liquidcode7.hearthcraft.data.model.aleStepHere
import com.liquidcode7.hearthcraft.data.model.brewery
import com.liquidcode7.hearthcraft.data.model.with
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.PROPER_KITCHEN
import com.liquidcode7.hearthcraft.data.model.SECOND_HEARTH
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.plus
import com.liquidcode7.hearthcraft.data.model.Travels
import com.liquidcode7.hearthcraft.data.model.asText
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.saved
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

    enum class Track { GATHERING, HOH }
    fun observe(): Flow<PlayerState?> = dao.observe()

    suspend fun get(): PlayerState? = dao.get()

    suspend fun init(bandId: String, fighterBuild: String) {
        dao.upsert(PlayerState(
            chosenBandId = bandId, fighterBuild = fighterBuild, household = Household(isLinedUp = true).saved()
        ))
    }

    suspend fun change(change: (PlayerState) -> PlayerState) {
        dao.upsert(change(dao.get() ?: return))
    }

    /** Everything a day out taught them. Each new [sights] will help in one fight. */
    suspend fun remember(travels: Travels, sights: Int) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(
            // Added to what's saved, in case a win opened a place while they were out.
            explored = (countsFrom(state.explored) + travels.explored).asText(),
            cuttingIds = travels.clippings.joinToString(","),
            newStrength = state.newStrength + sights
        ))
    }

    suspend fun spendStrength() {
        val state = dao.get() ?: return
        if (state.newStrength > 0) dao.upsert(state.copy(newStrength = state.newStrength - 1))
    }

    suspend fun changeHome(change: (Household) -> Household) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(household = change(state.home).saved()))
    }

    /** Learns the dish that goes with each place in [placeIds], if it has one. */
    suspend fun learnFrom(land: Land, placeIds: List<String>) =
        discoverRecipes(land.places.filter { it.id in placeIds && it.teaches.isNotEmpty() }.map { it.teaches })

    /** Puts [placeIds] on the map. */
    suspend fun openPlaces(placeIds: List<String>) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(explored = (countsFrom(state.explored) + placeIds.associateWith { 1 }).asText()))
    }

    /** Pays for something the house doesn't have yet. Does nothing if it's already there or there isn't the gold. */
    suspend fun buildAtHome(id: String, price: Int): Boolean = build(price, { id in it.home.built }) {
        it.copy(
            household = it.home.copy(built = it.home.built + id).saved(),
            hasSecondFire = it.hasSecondFire || id == SECOND_HEARTH,
            hasKitchen = it.hasKitchen || id == PROPER_KITCHEN
        )
    }

    suspend fun buyBarrel(price: Int): Boolean = build(price, { it.aleStepHere != AleStep.SELLS_ALE }) { it.with(it.brewery.copy(barrels = it.brewery.barrels + 1)) }

    private suspend fun build(price: Int, isBuilt: (PlayerState) -> Boolean, built: (PlayerState) -> PlayerState): Boolean {
        val state = dao.get() ?: return false
        if (isBuilt(state) || state.money < price) return false
        dao.upsert(built(state).copy(money = state.money - price))
        return true
    }

    suspend fun addCutting(ingredientId: String) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(cuttingIds = (state.cuttings + ingredientId).joinToString(",")))
    }

    /** Brings a relic home. */
    suspend fun addRelic(relicId: String) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(relicBearers = (state.relics + relicId).joinToString(",")))
    }

    /** Adds the XP from a finished batch. */
    suspend fun learn(dishId: String, xp: Int) {
        val state = dao.get() ?: return
        val byDish = countsFrom(state.practiceLearned)
        if (xp > 0) dao.upsert(state.copy(practiceLearned = (byDish + (dishId to (byDish[dishId] ?: 0) + xp)).asText()))
    }

    /** Remembers [servings] more meals that came out Superb or better, from a dish of [landId]. */
    suspend fun cookedSuperb(landId: String, servings: Int) = changeHome { it.copy(superbMeals = it.superbMeals.plus(landId, servings)) }

    /** Keeps a finished pot in mind until the player has seen how it came out. The meals are already in the pantry. */
    suspend fun potIsDone(recipeId: String, grade: Int, servings: Int, extras: String = "") {
        val state = dao.get() ?: return
        dao.upsert(state.copy(finishedPots = (state.donePots + DonePot(recipeId, grade, servings, extras)).asText()))
    }

    /** The player has seen the first [count]. One that finished while they were looking stays. */
    suspend fun potsSeen(count: Int) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(finishedPots = state.donePots.drop(count).asText()))
    }

    private fun List<DonePot>.asText(): String = joinToString(",") { "${it.recipeId}:${it.grade}:${it.servings}:${it.extras}" }

    /** Changes the ale side of the inn where they are. */
    suspend fun changeBrewery(change: (Brewery) -> Brewery) {
        val state = dao.get() ?: return
        dao.upsert(state.with(change(state.brewery)))
    }

    /** Changes the ale at every inn, wherever they are. Only the test buttons do. */
    suspend fun changeEveryBrewery(change: (Brewery) -> Brewery) {
        val state = dao.get() ?: return
        val bree = change(Brewery(state.aleProgress, state.barrels, state.aleCasks, state.home.aleOrderFrom))
        val home = state.home.copy(aleOrderFrom = bree.orderFrom, breweries = state.home.breweries.mapValues { change(it.value) })
        dao.upsert(state.copy(aleProgress = bree.progress, barrels = bree.barrels, casks = bree.casks.saved(), household = home.saved()))
    }

    suspend fun addRounds(count: Int) {
        val state = dao.get() ?: return
        dao.upsert(state.copy(aleRounds = state.aleRounds + count))
    }

    /** Remembers the day's one look for yeast. Finding one frees them to look for the next. */
    suspend fun lookedForYeast(foundId: String?, today: Long) {
        val state = dao.get() ?: return
        dao.upsert(if (foundId == null) state.copy(yeastLookedOn = today) else state.withYeast(foundId).copy(yeastLookedOn = 0))
    }

    suspend fun giveYeast(id: String) {
        val state = dao.get() ?: return
        dao.upsert(state.withYeast(id))
    }

    private fun PlayerState.withYeast(id: String) = copy(yeastIds = (yeastIds.split(",").filter { it.isNotBlank() } + id).distinct().joinToString(","))

    /** For Test mode: yesterday's look doesn't count today. */
    suspend fun canLookForYeast() {
        val state = dao.get() ?: return
        dao.upsert(state.copy(yeastLookedOn = 0))
    }

    suspend fun addMoney(amount: Int) = dao.addMoney(amount)

    suspend fun addGatheringXp(xp: Int) {
        dao.addGatheringXp(xp)
        val state = dao.get() ?: return
        val newLevel = levelForTotalXp(state.gatheringXp, track = Track.GATHERING)
        if (newLevel != state.gatheringLevel) dao.upsert(state.copy(gatheringLevel = newLevel))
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

        // Tier boundaries for Houses of Healing — curveType=tierWall, A=22, P=1.2, wallMultiplier=2.0
        private val HOH_TIER_BOUNDARIES = setOf(5, 10, 16, 23, 31, 41)

        // XP required to advance from `level` to `level+1`.
        fun xpToNext(level: Int, track: Track): Int {
            if (level >= MAX_LEVEL) return Int.MAX_VALUE
            return when (track) {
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
                Track.GATHERING -> GATHER_THRESHOLDS[idx]
                Track.HOH       -> HOH_THRESHOLDS[idx]
            }
        }

        // Derive current level from a cumulative XP value.
        fun levelForTotalXp(xp: Int, track: Track): Int {
            val thresholds = when (track) {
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
        const val XP_GATHER_STOP       = 10   // each stop in a day out
        const val XP_GATHER_DISCOVERY  = 20   // per newly discovered ingredient in a forage haul

        // XP awarded for Houses of Healing actions
        const val XP_HOH_FIRST       = 40   // first time applying a HoH recipe to a patient
        const val XP_HOH_REPEAT      = 25   // each one after that, and each batch of draughts
        const val XP_HOH_APPLY       = 35   // base XP for any successful HoH treatment
        const val XP_HOH_CLEAR_BONUS = 20   // bonus XP when a wound is fully cleared

        const val MAX_LEVEL = 100
    }
}

/** A pot that's done. [grade] is how well it came out, and [extras] what else went in it. */
data class DonePot(val recipeId: String, val grade: Int, val servings: Int, val extras: String = "")

/** The pots the player hasn't seen yet, oldest first. */
val PlayerState.donePots: List<DonePot> get() = finishedPots.split(",").filter { it.isNotBlank() }
    .map { saved ->
        val parts = saved.split(":")
        // Saved without the servings before 0.37.
        DonePot(parts[0], parts.getOrNull(1)?.toIntOrNull() ?: 0, parts.getOrNull(2)?.toIntOrNull() ?: SERVINGS_BEFORE, parts.getOrNull(3).orEmpty())
    }
