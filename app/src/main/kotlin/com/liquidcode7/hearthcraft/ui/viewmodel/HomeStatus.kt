package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.agedIn
import com.liquidcode7.hearthcraft.data.model.aleStep
import com.liquidcode7.hearthcraft.data.model.nextAge
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.BandMemberState
import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.ui.screen.Place
import com.liquidcode7.hearthcraft.ui.screen.Section

// What Home's buttons say, and where the dots go.
// A dot means there's something to do there right now. One that's always lit would soon be ignored.

/** What's going on somewhere, in a few words. */
data class Notice(val words: String = "", val needsYou: Boolean = false)

data class HomeStatus(
    val pony: Notice = Notice(),
    val garden: Notice = Notice(),
    val pantry: Notice = Notice(),
    val healing: Notice = Notice(),
    val isHaulWaiting: Boolean = false,     // home from a day out, and not unpacked
    val isReportWaiting: Boolean = false,   // a fight is over, and the report hasn't been closed
    val doneDishes: List<String> = emptyList(),   // what came off the fire and hasn't been seen yet
    val hasSecondFire: Boolean = false,
    val gold: Int = 0
) {
    /** Whether the bar shows a dot on [section]. */
    fun isWaiting(section: Section): Boolean = when (section) {
        Section.MAP   -> isHaulWaiting || garden.needsYou
        Section.KITCHEN  -> pony.needsYou || doneDishes.isNotEmpty()
        Section.HOME     -> false
        Section.COMPANY  -> healing.needsYou
        Section.MISSIONS -> isReportWaiting
    }
}

/** Something with a timer: a pot, a remedy or a fight. A day out has its own card. */
data class Running(val kind: String, val name: String, val startedAtMs: Long, val durationMs: Long, val place: Place, val hearth: Int? = null) {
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
    if (wants == null) Notice("Nobody waiting")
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

/** The Pony running dry, or a cask that won't get any better, is worth a dot, unless a guest already has one. */
fun withAle(pony: Notice, state: PlayerState?, ale: Ale, now: Long): Notice {
    if (state == null || pony.needsYou) return pony
    return when {
        state.caskFilledAt > 0 && ale.agedIn(state.hasGoodBarrels).nextAge(state.caskFilledAt, now) == null -> Notice("The ale is ready", needsYou = true)
        state.aleStep == AleStep.PONY_IS_DRY -> Notice("They've run dry", needsYou = true)
        else -> pony
    }
}

fun pantryNotice(plates: List<PreparedFoodDetail>): Notice = when (val meals = plates.sumOf { it.quantity }) {
    0    -> Notice("No meals")
    1    -> Notice("1 meal")
    else -> Notice("$meals meals")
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
