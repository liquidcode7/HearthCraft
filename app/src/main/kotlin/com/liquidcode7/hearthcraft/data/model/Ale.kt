package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** The rules of the one cask, from ale.json. The longer it's left, the more the Pony pays. */
@Serializable
data class Ale(val ingredientId: String, val quantity: Int, val ages: List<AleAge>)

@Serializable
data class AleAge(val name: String, val hours: Int, val gold: Int)

/** How old the cask is by now, or null while it isn't fit to drink. */
fun Ale.ageOf(filledAt: Long, now: Long): AleAge? = ages.lastOrNull { now >= filledAt + it.hours * HOUR_MS }

/** What it turns into next, or null when it's worth all it ever will be. */
fun Ale.nextAge(filledAt: Long, now: Long): AleAge? = ages.firstOrNull { now < filledAt + it.hours * HOUR_MS }
