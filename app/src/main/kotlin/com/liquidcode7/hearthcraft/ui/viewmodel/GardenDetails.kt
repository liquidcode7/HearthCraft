package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.sellsBeds
import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.clippingChance
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.growingMinutes
import com.liquidcode7.hearthcraft.data.model.nextBedPrice
import com.liquidcode7.hearthcraft.data.model.plantable

/** Everything the Garden tab shows, for the beds in [land]. */
fun gardenDetail(garden: Garden, land: Land, state: PlayerState, allBeds: List<GardenBed>, ingredients: List<Ingredient>): GardenDetail {
    val beds = allBeds.filter { it.landId == land.id }.sortedBy { it.id }
    val sellsBeds = land.sellsBeds(state.home.done)
    val canPlant = plantable(ingredients, state.cuttings)
    return GardenDetail(
        beds = beds.mapIndexed { i, bed ->
            BedDetail(
                id = bed.id,
                number = i + 1,
                cropId = bed.ingredientId,
                cropName = bed.ingredientId?.let { nameOf(it, ingredients) },
                readyAtMs = bed.readyAt,
                growingMs = bed.ingredientId?.let { growingMinutes(garden, it, bed.lastCropId) * 60_000L } ?: 0,
                lastCropName = bed.lastCropId?.let { nameOf(it, ingredients) },
                minutesFor = canPlant.associate { it.id to growingMinutes(garden, it.id, bed.lastCropId) }
            )
        },
        toGrow = canPlant.map { PlantDetail(it.id, it.name) },
        harvest = garden.harvest,
        minutesToGrow = garden.minutesToGrow,
        minutesAfterAnotherCrop = garden.minutesAfterAnotherCrop,
        bedPrice = nextBedPrice(garden, beds.size)?.takeIf { sellsBeds },
        gold = state.money,
        gatheringLevel = state.gatheringLevel,
        clippingChance = clippingChance(land, state.gatheringLevel),
        note = if (sellsBeds) "" else land.bedsNote,
        hasLeafBeds = land.id == BREE_LAND
    )
}

private fun nameOf(id: String, ingredients: List<Ingredient>): String = ingredients.find { it.id == id }?.name ?: id

enum class Growing { NEVER, NEEDS_CLIPPING, HAS_CLIPPING }

fun growingOf(ingredientId: String, ingredients: List<Ingredient>, cuttings: Set<String>): Growing = when {
    ingredients.none { it.id == ingredientId && it.cultivatable } -> Growing.NEVER
    ingredientId in cuttings -> Growing.HAS_CLIPPING
    else -> Growing.NEEDS_CLIPPING
}
