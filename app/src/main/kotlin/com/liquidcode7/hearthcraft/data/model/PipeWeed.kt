package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.LeafJar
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
data class Leaf(val id: String, val name: String, val smokedBy: Smoker, val note: String)

/** What a pipeful does once it has been in the jar for [hours]. */
@Serializable
data class LeafAge(
    val name: String,
    val hours: Int,
    val extraPractice: Int,     // for the cook: batches of practice on top of the one they cooked
    val fatePercent: Int        // for the company: how much more Fate each of them has in the fight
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

fun PipeWeed.pipesFor(smoker: Smoker, jars: List<LeafJar>, now: Long): List<Pipe> = jars.mapNotNull { jar ->
    leaf(jar.leafId)?.takeIf { it.smokedBy == smoker }?.let { Pipe(jar.id, it, ageOf(jar.filledAt, now), jar.pipefuls) }
}
