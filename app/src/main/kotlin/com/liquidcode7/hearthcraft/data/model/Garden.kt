package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/** The rules of the garden, from garden.json. */
@Serializable
data class Garden(
    val bedPrices: List<Int>,   // for each bed after the first, which is free
    val minutesToGrow: Int,
    val minutesAfterAnotherCrop: Int,   // when the last harvest from this bed was something else
    val harvest: Int,           // how many a bed gives each time
    val harvestXp: Int = 0,
    val anotherCropXp: Int = 0, // more, when it isn't what that bed grew last
    val hedgeHours: Int = 0,    // how long rosehips and mustard take
    val basket: Basket = Basket(0, 0),
    // The rest comes from the player's skills, and is nothing without them. See [with].
    @Transient val hedge: Map<String, Int> = emptyMap(),    // what grows in a hedge, and how many a bed gives
    @Transient val comesAgainChance: Int = 0,
    @Transient val basketsADay: Int = 0
) {
    /** What picking a bed of [cropId] brings in. Rosehips planted before the points were taken back still give one. */
    fun gives(cropId: String): Int = if (cropId in HEDGEROW) hedge[cropId] ?: 1 else harvest
}

/** What the inn gives for a basket of something they grew. */
@Serializable
data class Basket(val takes: Int, val gold: Int)

/** Extras that can grow in a bed, and the skill for each. They go on the spice shelf. */
val HEDGEROW: Map<String, Perk> = mapOf("rosehips" to Perk.ROSEHIPS, "hot_mustard" to Perk.MUSTARD)

fun Garden.canPlant(cropId: String, state: PlayerState): Boolean =
    if (cropId in HEDGEROW) cropId in hedge && SPICE_SHELF in state.home.built else cropId in state.cuttings

/** How long [cropId] takes in a bed. Following a different crop is quicker. A new bed has nothing to follow. */
fun growingMinutes(garden: Garden, cropId: String, lastCropId: String?): Int =
    when {
        cropId in HEDGEROW -> garden.hedgeHours * 60
        lastCropId != null && lastCropId != cropId -> garden.minutesAfterAnotherCrop
        else -> garden.minutesToGrow
    }

/** Plants the player has a clipping of. One is enough for good. */
val PlayerState.cuttings: Set<String> get() = cuttingIds.split(",").filter { it.isNotBlank() }.toSet()

/** What the player can grow. */
fun plantable(ingredients: List<Ingredient>, cuttings: Set<String>): List<Ingredient> =
    ingredients.filter { it.cultivatable && it.id in cuttings }

/** Whether there's ground here to buy, or only the bed they started with. */
fun Land.sellsBeds(done: Set<String>): Boolean = bedsNeed.isEmpty() || bedsNeed in done

/** What the next bed costs, or null when there's no room for one. */
fun nextBedPrice(garden: Garden, land: Land, beds: Int): Int? = (land.bedPrices ?: garden.bedPrices).getOrNull(beds - 1)

/** What a harvest teaches. A bed that's never grown anything has nothing to follow. */
fun Garden.harvestXpFor(cropId: String, lastCropId: String?): Int =
    harvestXp + if (lastCropId != null && lastCropId != cropId) anotherCropXp else 0
