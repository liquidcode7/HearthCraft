package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.Serializable

/** The rules of the garden, from garden.json. Crops grow while the player is out, one stop at a time. */
@Serializable
data class Garden(
    val startingCrop: String,   // what the first bed grows, and the one thing no place outside gives
    val mostBeds: Int,
    val stopsToDig: Int,        // for a new bed
    val plants: Int,            // how many go in the ground
    val stopsToGrow: Int,
    val harvest: Int            // and how many come out
)

/** The place id of a stop spent digging at home instead of going somewhere. */
const val GARDEN_STOP = "garden"

/** Plants the band brought back a cutting of. */
val PlayerState.cuttings: Set<String> get() = cuttingIds.split(",").filter { it.isNotBlank() }.toSet()

/** What the player can grow: the starting crop, anything from a place whose field book page is finished, and any cutting they've been brought. */
fun plantable(
    garden: Garden, land: Land, ingredients: List<Ingredient>, pages: Map<String, FieldNote>, cuttings: Set<String>
): List<Ingredient> {
    val learned = land.places.filter { pages[it.id]?.isComplete == true }.flatMap { it.ingredientIds }
    return ingredients.filter { it.cultivatable && (it.id == garden.startingCrop || it.id in cuttings || it.id in learned) }
}

/**
 * How many it takes to plant [ingredientId]. The starting crop is free to anyone who has run out,
 * because there's nowhere else to get it.
 */
fun plantsNeeded(garden: Garden, ingredientId: String, owned: Int): Int =
    if (owned == 0 && ingredientId == garden.startingCrop) 0 else garden.plants
