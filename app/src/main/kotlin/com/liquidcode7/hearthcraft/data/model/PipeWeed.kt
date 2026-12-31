package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.engine.Comfort
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

internal const val HOUR_MS = 3_600_000L
internal const val MINUTE_MS = 60_000L

/** The rules of pipe-weed, from pipeweed.json. A harvest goes straight into a jar and gets stronger there. */
@Serializable
data class PipeWeed(
    val bedPrices: List<Int>,   // for each bed after the first, which is free
    val minutesToGrow: Int,
    val harvest: Int,           // pipefuls from one bed. They fill one jar
    val jars: Int,
    val fetching: FetchRules,
    val leaves: List<Leaf>,
    val ages: List<LeafAge>,    // youngest first
    val harvestXp: Int = 0,
    // These two come from the player's skills. See [with].
    @Transient val ownHarvest: Int = harvest,   // pipefuls in a jar from their own beds. Bought ones never change
    @Transient val secondJarChance: Int = 0
)

/** What it takes to have someone walk to Bree and back for full [jars] of it. A jar that isn't ripe in the player's own beds is bought, for [goldToBuy] more. */
@Serializable
data class FetchRules(val gold: Int, val goldToBuy: Int, val hours: Int, val jars: Int)

/** Someone who's gone to Bree for pipe-weed. [leaves] is what's in each jar they're bringing, [own] the ones picked in the player's own beds, and [seedlingsFor] the land with a patch waiting for some. */
@Serializable
data class Fetch(val leaves: List<String>, val backAt: Long, val seedlingsFor: String = "", val own: List<String> = emptyList())

enum class Smoker {
    @SerialName("cook") COOK,
    @SerialName("company") COMPANY
}

@Serializable
data class Leaf(
    val id: String, val name: String, val smokedBy: Smoker, val note: String,
    val comfort: Comfort? = null,   // what it does in a fight. The cook's does nothing there
    val text: String = ""           // the same, for the player
)

/** What a pipeful does for the cook once it has been in the jar for [hours]. The company's leaves are as good fresh. */
@Serializable
data class LeafAge(
    val name: String,
    val hours: Int,
    val extraXp: Int            // on top of what a careful batch gives
)

/** How old a jar is by now. */
fun PipeWeed.ageOf(filledAt: Long, now: Long): LeafAge = ages.last { it.hours == 0 || now >= filledAt + it.hours * HOUR_MS }

/** What it turns into next, or null when it's as good as it gets. */
fun PipeWeed.nextAge(filledAt: Long, now: Long): LeafAge? = ages.getOrNull(ages.indexOf(ageOf(filledAt, now)) + 1)

/** There can be more jars than there's room for, once the points for a longer shelf are taken back. */
fun PipeWeed.emptyJars(jars: List<LeafJar>): Int = (this.jars - jars.size).coerceAtLeast(0)

fun PipeWeed.hasEmptyJar(jars: List<LeafJar>): Boolean = emptyJars(jars) > 0

fun PipeWeed.leaf(id: String): Leaf? = leaves.find { it.id == id }

/** A jar someone could smoke from right now. */
data class Pipe(val jarId: Int, val leaf: Leaf, val age: LeafAge, val pipefuls: Int) {
    val name: String get() = "${age.name} ${leaf.name}"
}

/** The jars the cook could smoke from. */
fun PipeWeed.pipesForTheCook(jars: List<LeafJar>, now: Long): List<Pipe> = jars.mapNotNull { jar ->
    leaf(jar.leafId)?.takeIf { it.smokedBy == Smoker.COOK }?.let { Pipe(jar.id, it, ageOf(jar.filledAt, now), jar.pipefuls) }
}

/** What's asked for after tapping [leafId]: one jar of it, then two, then none. With no room for more, it takes the place of the first one picked. */
fun List<String>.tapped(leafId: String, most: Int): List<String> = when {
    size < most    -> this + leafId
    leafId in this -> filter { it != leafId }
    else           -> drop(1) + leafId
}

/** The ripe beds that fill these jars, one bed to a jar. The rest has to be bought. */
fun ripeBedsFor(leaves: List<String>, beds: List<LeafBed>, now: Long): List<LeafBed> =
    leaves.groupingBy { it }.eachCount().flatMap { (leafId, count) -> beds.filter { it.leafId == leafId && it.readyAt <= now }.take(count) }

/** What sending someone for these costs. */
fun PipeWeed.fetchPrice(leaves: List<String>, beds: List<LeafBed>, now: Long): Int =
    fetching.gold + fetching.goldToBuy * (leaves.size - ripeBedsFor(leaves, beds, now).size)

/** How many pipefuls of [leafId] there are, in every jar. */
fun pipefulsOf(leafId: String, jars: List<LeafJar>): Int = jars.filter { it.leafId == leafId }.sumOf { it.pipefuls }
