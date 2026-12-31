package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Counts as done once every way out of the land they're in has been explored to its end. The rest are the ids of builds, errands and fights. */
const val EXPLORED_ALL = "explored_all"

/** Everything the company has built, who they've helped, and what's going on at home. Saved as one piece of text. */
@Serializable
data class Household(
    val landId: String = BREE_LAND,                         // where they are, or where they're going
    val journey: Journey? = null,                           // the last time they took the Road
    val built: Set<String> = emptySet(),
    val helped: Set<String> = emptySet(),                   // errands that are finished
    val asked: List<String> = emptyList(),                  // errands that are open, oldest first
    val given: Map<String, List<String>> = emptyMap(),      // the dishes handed over so far, for each open errand
    val visits: Map<String, Int> = emptyMap(),              // how many times each guest has been fed
    val wins: Map<String, Int> = emptyMap(),
    val addIns: Map<String, Int> = emptyMap(),              // what's on the spice shelf
    val leaves: Set<String> = emptySet(),                   // the pipe-weed they've found, and can grow
    val soil: Map<String, Int> = emptyMap(),                // what they have for the pipe-weed patch, by the kind of soil
    val fetching: Fetch? = null,                            // whoever has gone to Bree for more of it
    val mixesKnown: Set<String> = emptySet(),               // the pairs they've cooked, so they know what each one does
    val favorites: Set<String> = emptySet(),                // the people whose favorite has been found
    val justFound: Set<String> = emptySet(),                // the ones found in the last fight
    val foundWith: Map<String, String> = emptyMap(),        // and what was in the meal that gave each of them away
    val superbMeals: Map<String, Int> = emptyMap(),         // how many meals have come out Superb or better, by the land the dish is from
    val readyAt: Map<String, Long> = emptyMap(),            // when the smokehouse, orchard and cellar are done
    val supper: Supper? = null,                             // the Pony's
    val inns: Map<String, InnState> = emptyMap(),           // every inn but the Pony
    val breweries: Map<String, Brewery> = emptyMap(),       // every land's ale but Bree's
    val lastSupper: String = "",                            // the last dish on the slate
    val aleOrderFrom: Long = 0,                             // when the Pony wants its next cask
    val learned: Set<String> = emptySet(),                  // anything else that opens something, like losing to the cold
    val draughts: Int = 0,                                  // only in old saves: warming draughts
    val brewed: Map<String, Int> = emptyMap(),              // draughts ready to take
    val drinks: Map<String, String> = emptyMap(),           // the draught each of them takes next time they leave
    val skills: Map<String, Set<String>> = emptyMap(),      // the skills each of them has chosen, until it's changed
    val pipes: Map<String, String> = emptyMap(),            // the leaf each of them smokes before a fight, until it's changed
    val plainWeapons: Set<String> = emptySet(),             // whoever takes their normal weapon, and leaves their relic at home
    val carrying: Map<String, String> = emptyMap(),         // the relic each of them carries, for whoever has more than one
    val relicNames: Map<String, String> = emptyMap(),       // what the player calls the relics they've named
    val unveiled: Set<String> = emptySet(),                 // the relics they've seen being found
    val growth: Growth? = null,                             // how their luck with levels turns out. Null until the first XP after 0.42
    val trip: Trip? = null,                                 // somewhere with several fights in it, while they're there
    val hiddenVisits: Map<String, Int> = emptyMap(),        // how many times they've been to each hidden place
    val kept: List<String> = emptyList(),                   // the hidden places they've kept something from, oldest first
    val heard: Map<String, Int> = emptyMap(),               // how many of each guest's lines they've been told
    val isLinedUp: Boolean = false,                         // whether [linedUp] has seen this save
    val read: Set<String> = emptySet(),                     // the story pages they've seen
    val tableSharedFor: Long = 0,                           // the win they last sat down after, by when it was fought
    val craftPoints: Map<String, Int> = emptyMap(),         // how many points are in each skill for cooking, gathering and gardening
    val pointsBackOn: Map<Craft, Long> = emptyMap(),        // the last day each tree's points were taken back
    val fightSkillsFound: Map<String, Set<String>> = emptyMap(),    // the skills each of them had seen before they last changed any
    val skillsFound: Set<String> = emptySet(),              // skills for the home they'd found when they took points back, so those don't turn into secrets again
    val gardeningXp: Int = 0,
    val lastCooked: Map<Int, String> = emptyMap(),          // the last dish each fire cooked
    val picked: DayOf<Set<String>>? = null,                 // what they've harvested today
    val baskets: DayOf<Int>? = null,                        // how many baskets the inn has had today
    val tap: Keg? = null,                                   // the ale that's on now. Wherever they are, it's one tap
    val kegs: List<Keg> = emptyList(),                      // the rest of what they've kept
    val aleBook: List<Brewed> = emptyList(),                // every ale they've made since 0.48, oldest first
    val famousAle: Mix? = null,                             // null until their first cask since then
    val gear: List<Gear> = emptyList(),                     // all they've made at the forge, worn or not
    val forging: Forging? = null,                           // what's on the anvil
    val smithingXp: Int = 0
) {
    val done: Set<String> get() = built + helped + wins.keys + learned
}

/** Something that only counts for one [day]. */
@Serializable
data class DayOf<T>(val day: Long, val what: T)

/** What they've harvested from their own beds and trees [today]. */
fun Household.pickedOn(today: Long): Set<String> = picked?.takeIf { it.day == today }?.what.orEmpty()

fun Household.picking(id: String, today: Long): Household = copy(picked = DayOf(today, pickedOn(today) + id))

fun Household.basketsOn(today: Long): Int = baskets?.takeIf { it.day == today }?.what ?: 0

/** From here on, levels roll. Everyone keeps what they had at [levels], from before levels rolled. Once it's set, it never changes. */
fun Household.startRolling(levels: Map<String, Int>, newSeed: () -> Long): Household =
    if (growth != null) this else copy(growth = Growth(newSeed(), rollsAfter = levels.filterValues { it > 1 }))

/** Tonight's supper. The [gold] is settled when it goes on the slate. */
@Serializable
data class Supper(val dishId: String, val servings: Int, val gold: Int, val readyAt: Long)

private val json = Json { ignoreUnknownKeys = true }

/** A second hearth or a kitchen bought before there was a house counts as built. */
val PlayerState.home: Household get() {
    val saved: Household = if (household.isEmpty()) Household() else json.decodeFromString(household)
    val before = setOfNotNull(SECOND_HEARTH.takeIf { hasSecondFire }, PROPER_KITCHEN.takeIf { hasKitchen })
    return saved.withOldDraughts().copy(built = saved.built + before)
}

fun Household.saved(): String = json.encodeToString(this)

/** Everything that can open something else. */
fun doneSoFar(state: PlayerState, land: Land): Set<String> {
    val explored = countsFrom(state.explored)
    val hasSeenItAll = land.directions.none { hasMore(it, explored) }
    val isGroundMended = land.leafGround?.isMended(state.home) == true
    return state.home.done + setOfNotNull(EXPLORED_ALL.takeIf { hasSeenItAll }, land.leafGround?.mended?.takeIf { isGroundMended })
}

fun Map<String, Int>.plus(id: String, count: Int): Map<String, Int> =
    (this + (id to (this[id] ?: 0) + count)).filterValues { it > 0 }
