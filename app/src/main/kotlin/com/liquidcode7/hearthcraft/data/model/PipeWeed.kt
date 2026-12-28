package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.engine.Comfort
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

internal const val HOUR_MS = 3_600_000L

/** The rules of pipe-weed, from pipeweed.json. A harvest goes straight into a jar and gets stronger there. */
@Serializable
data class PipeWeed(
    val bedPrices: List<Int>,   // for each bed after the first, which is free
    val hoursToGrow: Int,
    val harvest: Int,           // pipefuls from one bed. They fill one jar
    val jars: Int,
    val leaves: List<Leaf>,
    val ages: List<LeafAge>     // youngest first
)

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

fun PipeWeed.hasEmptyJar(jars: List<LeafJar>): Boolean = jars.size < this.jars

fun PipeWeed.leaf(id: String): Leaf? = leaves.find { it.id == id }

/** A jar someone could smoke from right now. */
data class Pipe(val jarId: Int, val leaf: Leaf, val age: LeafAge, val pipefuls: Int) {
    val name: String get() = "${age.name} ${leaf.name}"
}

/** The jars the cook could smoke from. */
fun PipeWeed.pipesForTheCook(jars: List<LeafJar>, now: Long): List<Pipe> = jars.mapNotNull { jar ->
    leaf(jar.leafId)?.takeIf { it.smokedBy == Smoker.COOK }?.let { Pipe(jar.id, it, ageOf(jar.filledAt, now), jar.pipefuls) }
}

/** How many pipefuls of [leafId] there are, in every jar. */
fun pipefulsOf(leafId: String, jars: List<LeafJar>): Int = jars.filter { it.leafId == leafId }.sumOf { it.pipefuls }
