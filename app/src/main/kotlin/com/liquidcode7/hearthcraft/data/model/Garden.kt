package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.Serializable

/** The rules of the garden, from garden.json. */
@Serializable
data class Garden(
    val bedPrices: List<Int>,   // for each bed after the first, which is free
    val minutesToGrow: Int,
    val minutesAfterAnotherCrop: Int,   // when the last harvest from this bed was something else
    val harvest: Int            // how many a bed gives each time
)

/** How long [cropId] takes in a bed. Following a different crop is quicker. A new bed has nothing to follow. */
fun growingMinutes(garden: Garden, cropId: String, lastCropId: String?): Int =
    if (lastCropId != null && lastCropId != cropId) garden.minutesAfterAnotherCrop else garden.minutesToGrow

/** Plants the player has a clipping of. One is enough for good. */
val PlayerState.cuttings: Set<String> get() = cuttingIds.split(",").filter { it.isNotBlank() }.toSet()

/** What the player can grow. */
fun plantable(ingredients: List<Ingredient>, cuttings: Set<String>): List<Ingredient> =
    ingredients.filter { it.cultivatable && it.id in cuttings }

/** Whether there's ground here to buy, or only the bed they started with. */
fun Land.sellsBeds(done: Set<String>): Boolean = bedsNeed.isEmpty() || bedsNeed in done

/** What the next bed costs, or null when there's no room for one. */
fun nextBedPrice(garden: Garden, land: Land, beds: Int): Int? = (land.bedPrices ?: garden.bedPrices).getOrNull(beds - 1)
