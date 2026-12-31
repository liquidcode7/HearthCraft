package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Counts as done once it's happened. */
const val BEACON_LIT = "beacon_lit"

@Serializable
enum class HiddenKind {
    @SerialName("trade") TRADE,     // leave a meal, and something is there in its place next time
    @SerialName("light") LIGHT,     // it can be lit, once
    @SerialName("garden") GARDEN,   // a clipping
    @SerialName("seats") SEATS,     // the first time is always beautiful
    @SerialName("shadows") SHADOWS  // only the last part of the day shows anything
}

/**
 * Somewhere nothing grows and something happens. Only the map table hints at it until it's open.
 * [words] are for the first time there, and [later] for what comes after. Who was there, and why, is never explained.
 */
@Serializable
data class HiddenPlace(
    val id: String, val name: String, val x: Float, val y: Float,
    val kind: HiddenKind,
    val hint: String,
    val words: List<String>,
    val later: List<String> = emptyList(),
    val opensWith: String,
    val asks: String = "",          // what someone at the inn says about it
    val trades: List<Map<String, Int>> = emptyList(),   // the add-ins left in place of each meal
    val honey: Int = 0,             // for someone with nothing left to find a clipping of
    val keepsake: Keepsake? = null,
    val gives: String = ""          // counts as done once it's told them all it knows. Then it comes off the map
)

/** What happened at one. [home] has everything in it but the [clipping] and the [honey], which are kept elsewhere. */
data class HiddenVisit(
    val place: HiddenPlace, val words: List<String>, val home: Household,
    val addIns: Map<String, Int> = emptyMap(), val clipping: String? = null, val honey: Int = 0, val isBeautiful: Boolean = false
)

/** The hidden places on the map. */
fun openHidden(land: Land, state: PlayerState): List<HiddenPlace> {
    val done = doneSoFar(state, land)
    return land.hidden.filter { it.opensWith in done && it.gives !in done }
}

/** Where a day out went that something happens, once each. */
fun hiddenVisited(land: Land, stops: List<Stop>): List<HiddenPlace> =
    land.hidden.filter { place -> stops.any { it.placeId == place.id } }

/** What the map table says about a place they haven't been to, or null when there are none left. */
fun hiddenHint(land: Land, home: Household): String? = land.hidden.find { it.id !in home.hiddenVisits && it.gives !in home.done }?.hint

/** Whether going there takes a meal. The one after the last trade is never taken. */
fun HiddenPlace.wantsMeal(home: Household): Boolean = kind == HiddenKind.TRADE && home.timesAt(this) <= trades.size

fun Household.timesAt(place: HiddenPlace): Int = hiddenVisits[place.id] ?: 0

private fun Household.keeping(place: HiddenPlace, land: Land): Household =
    if (place.keepsake == null || place.id in kept) this else copy(kept = kept + place.id, learned = learned + "kept_${land.id}")

/** Goes there. [isStruck] is whether the day was a beautiful one anyway, and [isLate] whether it was the last part of it. */
fun visit(place: HiddenPlace, land: Land, home: Household, cuttings: Set<String>, growable: Set<String>, isStruck: Boolean, random: Random = Random.Default, isLate: Boolean = false): HiddenVisit {
    val before = home.timesAt(place)
    val been = home.copy(hiddenVisits = home.hiddenVisits.plus(place.id, 1))
    return when (place.kind) {
        HiddenKind.LIGHT -> HiddenVisit(place, if (BEACON_LIT in home.done) place.later else place.words, been)
        HiddenKind.TRADE -> trade(place, land, been, before)
        HiddenKind.GARDEN -> {
            if (before > 0) return HiddenVisit(place, place.words, been)
            val missing = growable - cuttings
            val fromHere = missing.filter { plant -> land.places.any { plant in it.ingredientIds } }
            val clipping = fromHere.ifEmpty { missing }.randomOrNull(random)
            HiddenVisit(place, place.words, been.keeping(place, land), clipping = clipping, honey = if (clipping == null) place.honey else 0)
        }
        HiddenKind.SHADOWS ->
            if (!isLate) HiddenVisit(place, place.words, been)
            else HiddenVisit(place, place.later, been.copy(learned = been.learned + place.gives).keeping(place, land))
        HiddenKind.SEATS -> {
            val isBeautiful = before == 0
            HiddenVisit(place, if (isBeautiful || isStruck) place.words + place.later else place.words, been, isBeautiful = isBeautiful)
        }
    }
}

/** Goes to each of [places] in turn. The last one's home has everything in it. [stops] says when in the day they were at each. */
fun visitAll(places: List<HiddenPlace>, land: Land, home: Household, cuttings: Set<String>, growable: Set<String>, isStruck: Boolean, random: Random, stops: List<Stop> = emptyList()): List<HiddenVisit> =
    places.fold(emptyList()) { visits, place ->
        visits + visit(place, land, visits.lastOrNull()?.home ?: home, cuttings + visits.mapNotNull { it.clipping }, growable, isStruck, random,
            isLate = stops.any { it.placeId == place.id && it.part == land.partsOfDay.lastIndex })
    }

private fun trade(place: HiddenPlace, land: Land, been: Household, before: Int): HiddenVisit {
    if (before == 0) return HiddenVisit(place, place.words, been)
    val left = place.trades.getOrNull(before - 1) ?: return HiddenVisit(place, listOf(place.later.last()), been.keeping(place, land))
    return HiddenVisit(place, listOf(place.later.first()), been.copy(addIns = left.entries.fold(been.addIns) { shelf, (id, count) -> shelf.plus(id, count) }), addIns = left)
}

/** Lights it, or null when it's lit already, isn't one that can be, or they haven't been. */
fun HiddenPlace.lit(land: Land, home: Household): Household? =
    if (kind != HiddenKind.LIGHT || home.timesAt(this) == 0 || BEACON_LIT in home.done) null
    else home.copy(learned = home.learned + BEACON_LIT).keeping(this, land)
