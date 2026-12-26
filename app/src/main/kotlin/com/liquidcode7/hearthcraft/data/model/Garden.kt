package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.Serializable

/** The rules of the garden, from garden.json. */
@Serializable
data class Garden(
    val bedPrices: List<Int>,   // for each bed after the first, which is free
    val minutesToGrow: Int,
    val harvest: Int            // how many a bed gives each time
) {
    val growingMs: Long get() = minutesToGrow * 60_000L
}

/** Plants the player has a seed or clipping of. One is enough for good. */
val PlayerState.cuttings: Set<String> get() = cuttingIds.split(",").filter { it.isNotBlank() }.toSet()

/** What the player can grow. */
fun plantable(ingredients: List<Ingredient>, cuttings: Set<String>): List<Ingredient> =
    ingredients.filter { it.cultivatable && it.id in cuttings }

/** What the next bed costs, or null when there's no room for one. */
fun nextBedPrice(garden: Garden, beds: Int): Int? = garden.bedPrices.getOrNull(beds - 1)
