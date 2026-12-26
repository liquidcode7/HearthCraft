package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.Serializable

/** The rules of the garden, from garden.json. Crops grow while the player is out, one stop at a time. */
@Serializable
data class Garden(
    val startingCrop: String,   // what the first bed grows, and the one thing no place outside gives
    val bedPrices: List<Int>,   // for each bed after the first, which is free
    val stopsToGrow: Int,
    val harvest: Int            // how many a bed gives each time
)

/** Plants the player has a clipping of. One is enough for good. */
val PlayerState.cuttings: Set<String> get() = cuttingIds.split(",").filter { it.isNotBlank() }.toSet()

/** What the player can grow: the starting crop, and anything they have a clipping of. */
fun plantable(garden: Garden, ingredients: List<Ingredient>, cuttings: Set<String>): List<Ingredient> =
    ingredients.filter { it.cultivatable && (it.id == garden.startingCrop || it.id in cuttings) }

/** What the next bed costs, or null when there's no room for one. */
fun nextBedPrice(garden: Garden, beds: Int): Int? = garden.bedPrices.getOrNull(beds - 1)
