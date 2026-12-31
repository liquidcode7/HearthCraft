package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.LitLamp
import com.liquidcode7.hearthcraft.data.model.BuildPage
import com.liquidcode7.hearthcraft.data.model.HomeBuild
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.doorOf
import com.liquidcode7.hearthcraft.data.model.at
import com.liquidcode7.hearthcraft.data.model.isOnTheRoad
import com.liquidcode7.hearthcraft.data.model.OLD_HOUSE
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.House
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.aleStepHere
import com.liquidcode7.hearthcraft.data.model.brewery
import com.liquidcode7.hearthcraft.data.model.nextAge
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.BandMemberState
import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.ui.screen.Place
import com.liquidcode7.hearthcraft.ui.screen.Section

// What Home's buttons say, and where the dots go.
// A dot means there's something to do there right now. One that's always lit would soon be ignored.

private const val NOBODY_WAITING = "Nobody waiting"

/** What's going on somewhere, in a few words. */
data class Notice(val words: String = "", val needsYou: Boolean = false)

/** Something to do now, and where. */
data class Need(val words: String, val place: Place)

data class HomeStatus(
    val house: Notice = Notice(),
    val pony: Notice = Notice(),
    val garden: Notice = Notice(),
    val healing: Notice = Notice(),
    val isHaulWaiting: Boolean = false,     // home from a day out, and not unpacked
    val isReportWaiting: Boolean = false,   // a fight is over, and the report hasn't been closed
    val isAtCampfire: Boolean = false,      // between two fights, waiting to be told what to do
    val ready: List<Need> = emptyList(),    // what's been made at home and hasn't been taken
    val doneDishes: List<String> = emptyList(),   // what came off the fire and hasn't been seen yet
    val hasSecondFire: Boolean = false,
    val gold: Int = 0
) {
    /** Everything that needs them, for Today. */
    val needs: List<Need> get() = listOfNotNull(
        Need("The fight is over", Place.MISSIONS).takeIf { isReportWaiting },
        Need("The company is at the campfire", Place.MISSIONS).takeIf { isAtCampfire },
        Need("You're home from your day out", Place.MAP).takeIf { isHaulWaiting },
        doneDishes.singleOrNull()?.let { Need("$it: ready", Place.COOK) },
        Need("${doneDishes.size} dishes are ready", Place.COOK).takeIf { doneDishes.size > 1 },
        Need(pony.words, Place.INN).takeIf { pony.needsYou },
        Need(garden.words, Place.GARDEN).takeIf { garden.needsYou },
        Need(healing.words, Place.HEALING).takeIf { healing.needsYou },
        Need(house.words, Place.HOUSE).takeIf { house.needsYou }
    ) + ready

    fun isWaiting(place: Place): Boolean = needs.any { it.place == place }

    /** Whether the bar shows a dot on [section]. */
    fun isWaiting(section: Section): Boolean = needs.any { it.place.section == section }
}

/** Something with a timer: a pot, a remedy or a fight. A day out has its own card. */
data class Running(val kind: String, val name: String, val startedAtMs: Long, val durationMs: Long, val place: Place, val hearth: Int? = null, val pausedAtMs: Long = 0) {
    val endsAtMs: Long get() = startedAtMs + durationMs
}

/** A fight first, then whatever finishes soonest. The first one gets the big ring. */
fun inOrder(running: List<Running>): List<Running> =
    running.sortedWith(compareBy({ it.place != Place.MISSIONS }, { it.endsAtMs }))

/** One hearth on Home: what's cooking on it, or what came off it, or neither when it's cold. */
data class HearthOnHome(val cooking: Running? = null, val doneDish: String? = null)

/** Both hearths, each always in its own place. A finished dish shows on whichever is free. */
fun bothHearths(running: List<Running>, doneDishes: List<String>): List<HearthOnHome> {
    val cooking = listOf(0, 1).map { hearth -> running.find { it.hearth == hearth } }
    val waiting = doneDishes.iterator()
    return cooking.map { HearthOnHome(it, if (it == null && waiting.hasNext()) waiting.next() else null) }
}

/** [wants] is the dish the guest is hungry for, or null when nobody's in. */
fun ponyNotice(wants: String?, plates: List<PreparedFoodDetail>): Notice =
    if (wants == null) Notice(NOBODY_WAITING)
    else Notice("Guest waiting", needsYou = plates.any { it.recipeId == wants && it.quantity > 0 })

fun gardenNotice(beds: List<GardenBed>, now: Long): Notice {
    val (ready, growing) = beds.filter { it.ingredientId != null }.partition { it.readyAt <= now }
    return when {
        ready.size == 1      -> Notice("1 bed ready", needsYou = true)
        ready.isNotEmpty()   -> Notice("${ready.size} beds ready", needsYou = true)
        growing.isNotEmpty() -> Notice("Ready in ${timeUntil(growing.minOf { it.readyAt }, now)}")
        else                 -> Notice("Nothing planted")
    }
}

private fun timeUntil(then: Long, now: Long): String {
    val minutes = minutesUntil(then, now)
    return if (minutes >= 120) "${minutes / 60} hours" else "$minutes min"
}

// Rounded up, so it never says 0 while there's still time to go.
private fun minutesUntil(then: Long, now: Long): Long = (then - now + 59_999) / 60_000

/** Pipe-weed beds, as beds the garden's notice understands. A ripe one only counts when there's a jar for it. */
fun leafBedsToWatch(beds: List<LeafBed>, hasEmptyJar: Boolean, now: Long): List<GardenBed> =
    beds.filter { it.leafId != null && (hasEmptyJar || it.readyAt > now) }.map { GardenBed(it.id, it.leafId, it.readyAt) }

/** The competition, or a cask that won't get any better, is worth a dot, unless a guest already has one. */
fun withAle(pony: Notice, state: PlayerState?, ale: Ale, now: Long): Notice {
    if (state == null || pony.needsYou) return pony
    return when {
        state.aleStepHere == AleStep.COMPETITION -> Notice("Ale competition", needsYou = true)
        state.aleStepHere >= AleStep.ENTERED && state.brewery.casks.any { ale.nextAge(it, now) == null } -> Notice("The ale is ready", needsYou = true)
        else -> pony
    }
}

/** A supper that's over is worth a dot. Open errands get a mention when nobody's waiting. */
fun withErrands(pony: Notice, home: Household, now: Long): Notice = when {
    pony.needsYou -> pony
    home.supper != null && home.supper.readyAt <= now -> Notice("Supper is over", needsYou = true)
    home.asked.isNotEmpty() && pony.words == NOBODY_WAITING -> Notice(if (home.asked.size == 1) "1 errand" else "${home.asked.size} errands")
    else -> pony
}

/** The watch-house. Somebody at the door, or a meal to take back, is worth a dot. */
private fun lampNotice(lamp: LitLamp?, isOpen: Boolean, now: Long): Notice = when {
    !isOpen            -> Notice("There's a troll in the way")
    lamp == null       -> Notice("The lamp is out")
    lamp.readyAt > now -> Notice("The lamp is lit")
    else               -> Notice("Morning", needsYou = true)
}

/** An inn away from Bree. While it's shut, only something to take at the door is worth a dot. */
fun innNotice(guest: Notice, state: PlayerState, inn: Inn, land: Land, now: Long): Notice {
    val done = state.home.done
    val supper = state.at(inn).supper
    return when {
        state.home.isOnTheRoad(now) -> Notice("On the Road")
        inn.lamp != null -> lampNotice(state.at(inn).lamp, isOpen = inn.isOpen(land, done), now)
        !inn.isOpen(land, done) -> Notice("The door is barred", needsYou = inn.doorOf(land)?.let { it.gives.isNotEmpty() && it.gives !in done } == true)
        guest.needsYou -> guest
        supper != null && supper.readyAt <= now -> Notice("Supper is over", needsYou = true)
        state.home.fetching?.let { it.backAt <= now } == true -> Notice("Pipe-weed is here", needsYou = true)
        else -> guest
    }
}

/** Having the gold for the house itself is worth a dot. */
fun houseNotice(home: Household, house: House, gold: Int): Notice {
    if (OLD_HOUSE in home.built) return Notice()
    val canBuy = gold >= house.builds.first { it.id == OLD_HOUSE }.price
    return if (canBuy) Notice("You can buy the old house", needsYou = true) else Notice("Standing empty")
}

/** What's been made at home and is waiting to be taken. */
fun readyAtHome(builds: List<HomeBuild>, home: Household, now: Long): List<Need> =
    builds.filterNot { it.isStill }.filter { build -> home.readyAt[build.id]?.let { it <= now } == true }
        .map { Need("${it.name}: ready", if (it.page == BuildPage.COOK) Place.COOK else Place.GARDEN) }

/** The Houses of Healing are where draughts are brewed too. Someone who can be treated comes first. */
fun withDraughts(healing: Notice, stills: List<HomeBuild>, home: Household, now: Long): Notice {
    val isReady = !home.isOnTheRoad(now) && stills.any { still -> home.readyAt[still.id]?.let { it <= now } == true }
    return if (isReady && !healing.needsYou) Notice("Draughts ready", needsYou = true) else healing
}

/**
 * [treatable] is every kind of wound the remedies in the pantry can treat.
 * [treated] is what's been treated already, by member. A second kind of wound still wants its own remedy.
 */
fun healingNotice(members: List<BandMemberState>, treatable: Set<String>, treated: Map<String, Set<String>> = emptyMap()): Notice {
    val hurt = members.filter { it.isAlive && it.woundStatus != "healthy" }
    if (hurt.isEmpty()) return Notice("All well")
    val canHelp = hurt.any { member ->
        val untreated = member.woundTypes.split(",") - treated[member.memberId].orEmpty()
        member.woundStatus == "grievously_wounded" && untreated.any { it in treatable }
    }
    return Notice("${hurt.size} recovering", needsYou = canHelp)
}
