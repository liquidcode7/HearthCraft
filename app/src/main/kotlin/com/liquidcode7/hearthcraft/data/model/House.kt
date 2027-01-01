package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

// The builds the code has to know by name. The rest of what they are is in house.json.
const val OLD_HOUSE = "house"
const val SECOND_HEARTH = "second_hearth"
const val PROPER_KITCHEN = "proper_kitchen"
const val STONE_OVEN = "stone_oven"
const val SPICE_SHELF = "spice_shelf"
const val LONG_TABLE = "long_table"
const val MAP_TABLE = "map_table"
const val MANTELPIECE = "mantelpiece"
const val STILL_ROOM = "still_room"
const val STABLE = "stable"
const val INN_OVEN = "inn_oven"
const val INN_KITCHEN = "inn_kitchen"
const val INN_TABLE = "inn_table"
const val INN_SHELF = "inn_shelf"
const val WATCH_OVEN = "watch_oven"
const val WATCH_KITCHEN = "watch_kitchen"
const val WATCH_TABLE = "watch_table"
const val WATCH_SHELF = "watch_shelf"
const val PACKS = "wagon"      // what it was called when the first saves were made

/** How many dishes can ever cook at once: two hearths, and two in the stone oven. */
const val COOKING_PLACES = 4
private val OVEN_PLACES = listOf(2, 3)

/** What can be built at home, from house.json. */
@Serializable
data class House(
    val tableMeals: Int,                // what sitting down after a win takes
    val tableXpPercent: Int,            // and what it adds to the XP
    val stableHaul: Int,                // how much more each stop brings home with the pony
    val keepsakes: Map<String, Keepsake>,   // what goes on the mantelpiece, by the fight it came from
    val builds: List<HomeBuild>
)

/** Something kept only for looking at. */
@Serializable
data class Keepsake(val name: String, val note: String)

/** The page an upgrade is on: the one it improves. */
@Serializable
enum class BuildPage {
    @SerialName("cook") COOK,
    @SerialName("garden") GARDEN,
    @SerialName("house") HOUSE,
    @SerialName("healing") HEALING
}

/** What someone at the inn says about a job before it's done. [counts] is what's being counted, and [who] is empty when it was nobody's idea but theirs. */
@Serializable
data class BuildQuest(val title: String, val words: List<String>, val counts: String, val who: String = "")

@Serializable
enum class Room(val label: String) { INSIDE("Inside"), OUTSIDE("Outside") }

@Serializable
data class HomeBuild(
    val id: String,
    val name: String,
    val note: String,
    val price: Int,
    val room: Room,
    val needs: List<String> = emptyList(),  // everything that has to be done first
    val page: BuildPage = BuildPage.HEALING,    // where stills are
    val way: String = "",                   // how it's come by: bought, found, or earned from someone
    val hints: Map<String, String> = emptyMap(),    // what to do about each need that's missing, and "job" for the job
    val picture: String = "",
    val x: Int = 0,                         // where it goes in the picture of the house, in the picture's own pixels
    val y: Int = 0,
    val makes: Makes? = null,
    val job: Job? = null,                   // what has to be done before it can be built, besides [needs]
    val quest: BuildQuest? = null,          // the job, when someone at the inn asks for it
    val builtWords: String = "",            // said once, when it's built
    val isLent: Boolean = false             // it's just there as soon as it opens
) {
    /** Draughts are brewed in the Houses of Healing, wherever this was built. */
    val isStill: Boolean get() = makes?.goesTo == Shelf.DRAUGHTS
}

@Serializable
enum class JobKind {
    @SerialName("cook_superb") COOK_SUPERB,     // meals from this land's dishes, Superb or better
    @SerialName("feed_guests") FEED_GUESTS,     // at this land's inn
    @SerialName("cutting") CUTTING              // found on a day out
}

@Serializable
data class Job(val kind: JobKind, val count: Int = 1, val what: String = "")

/** Where something made at home is kept. */
@Serializable
enum class Shelf {
    @SerialName("pantry") PANTRY,
    @SerialName("spice_shelf") SPICE_SHELF,
    @SerialName("draughts") DRAUGHTS
}

/** Something a build turns out at home. With nothing to put in, it starts again by itself. */
@Serializable
data class Makes(
    val id: String, val quantity: Int, val minutes: Int, val goesTo: Shelf = Shelf.PANTRY,
    val takes: Map<String, Int> = emptyMap(),   // how many of each ingredient
    val verb: String = "",      // what the button says: "Smoke", "Brew"
    val teaches: String = "",   // counts as done once a batch is taken, so it can open something
    @Transient val darkCombChance: Int = 0      // for a dark honey too, for someone with the skill
) {
    val startsItself: Boolean get() = takes.isEmpty()
    val ms: Long get() = minutes * 60_000L
}

fun HomeBuild.isTheirs(home: Household): Boolean = id in home.built || (isLent && isOpen(home.done))

/** The draughts they can brew where they are: in the still-room in Bree, or with whatever they've been lent at a camp. */
fun stillsAt(land: Land, house: House, home: Household): List<HomeBuild> =
    (if (land.id == BREE_LAND) house.builds.filter { it.isStill } else land.stills).filter { it.isTheirs(home) }

fun HomeBuild.isOpen(done: Set<String>): Boolean = wasForSale() in done || done.containsAll(needs)

private const val JOB = "job"

/** What to do next about something that can't be built yet. */
fun HomeBuild.lockedWords(done: Set<String>, isJobDone: Boolean): String =
    needs.firstOrNull { it !in done }?.let { if (it == OLD_HOUSE) "Buy the old house first." else hints[it].orEmpty() }
        ?: if (isJobDone) "" else hints[JOB].orEmpty()

/** The places they can cook, by number. The oven's come after the hearths'. */
fun cookingPlaces(hasSecondHearth: Boolean, hasOven: Boolean): List<Int> =
    listOf(0) + (if (hasSecondHearth) listOf(1) else emptyList()) + (if (hasOven) OVEN_PLACES else emptyList())

fun cookingPlaceName(place: Int): String = if (place in OVEN_PLACES) "Stone oven" else "Hearth ${place + 1}"

/** The oven is the inn's, or the one in Bree if a pot was still in it when they left. */
fun campPlaceName(place: Int): String = if (place in OVEN_PLACES) "The oven" else "Fire ${place + 1}"

/** With the pony along, every stop brings home a bit more. */
fun Land.withPony(house: House, home: Household): Land = if (STABLE in home.built) copy(haul = haul + house.stableHaul) else this
