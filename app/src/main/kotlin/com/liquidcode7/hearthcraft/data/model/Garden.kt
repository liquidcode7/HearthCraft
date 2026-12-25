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
    val harvest: Int,           // how many every crop gives, whatever its quality
    val compostPerPot: Int,     // kitchen scraps
    val crops: List<Crop>       // plainest first
)

/** One quality to grow, what it costs, and how many stops it takes. */
@Serializable
data class Crop(val grade: Grade, val plants: Int, val compost: Int, val stops: Int)

/** The place id of a stop spent digging at home instead of going somewhere. */
const val GARDEN_STOP = "garden"

/** Plants the band brought back a cutting of. */
val PlayerState.cuttings: Set<String> get() = cuttingIds.split(",").filter { it.isNotBlank() }.toSet()

/** What the player can grow: the starting crop, any plant whose field book page is finished, and any cutting they've been brought. */
fun plantable(
    garden: Garden, ingredients: List<Ingredient>, pages: Map<String, FieldNote>, cuttings: Set<String>
): List<Ingredient> = ingredients.filter {
    it.cultivatable && (it.id == garden.startingCrop || it.id in cuttings || pages[it.id]?.isComplete == true)
}

/**
 * How many it takes to plant this crop. The plainest starting crop is free to anyone who has run
 * out, because there's nowhere else to get it, and without it the pot could never be filled again.
 */
fun plantsNeeded(garden: Garden, ingredientId: String, crop: Crop, owned: Int): Int {
    val isLastResort = owned == 0 && ingredientId == garden.startingCrop && crop == garden.crops.first()
    return if (isLastResort) 0 else crop.plants
}
