package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.GARDEN_STOP
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.plantsNeeded

/** Digging starts once there's something new to grow, and stops at the most beds there can be. */
fun canDig(garden: Garden, beds: Int, plantable: List<Ingredient>): Boolean =
    beds < garden.mostBeds && plantable.any { it.id != garden.startingCrop }

/** Everything the Garden tab shows. */
fun gardenDetail(
    garden: Garden, state: PlayerState, beds: List<GardenBed>, pantry: List<InventoryItem>, plantable: List<Ingredient>
): GardenDetail {
    val toGrow = plantable.map { plant ->
        val owned = pantry.filter { it.ingredientId == plant.id }.sumOf { it.quantity }
        val crops = garden.crops.map { crop ->
            val plants = plantsNeeded(garden, plant.id, crop, owned)
            CropDetail(crop, plants, canAfford = owned >= plants && state.compost >= crop.compost)
        }
        PlantDetail(plant.id, plant.name, owned, crops)
    }
    val note = when {
        beds.size >= garden.mostBeds -> "There's no room for another bed."
        !canDig(garden, beds.size, plantable) -> "Finish a page in the field book to grow that plant and dig another bed. The company sometimes brings back a cutting too."
        else -> "You can dig another bed. Choose it when you plan your day. Stops still needed: ${garden.stopsToDig - state.stopsDug}."
    }
    return GardenDetail(beds.map { bedDetail(garden, state, it, plantable) }, state.compost, toGrow, note)
}

private fun bedDetail(garden: Garden, state: PlayerState, bed: GardenBed, plantable: List<Ingredient>): BedDetail {
    val compostNeeded = garden.crops.find { it.grade.ordinal == bed.grade }?.compost ?: 0
    return BedDetail(
        id = bed.id,
        cropName = bed.ingredientId?.let { id -> plantable.find { it.id == id }?.name ?: id },
        grade = Grade.fromOrdinal(bed.grade),
        stopsLeft = (bed.readyAt - state.stopsWalked).coerceAtLeast(0),
        canPlantAgain = state.compost >= compostNeeded
    )
}

fun digDetail(stopsNeeded: Int) = PlaceDetail(
    placeId = GARDEN_STOP,
    name = "Dig a new garden bed",
    note = "Hard work, and nothing to carry home but blisters.",
    findName = null,
    quality = null,
    bestWeatherName = null,
    isAtItsBest = false,
    betterPercent = 0,
    digNote = if (stopsNeeded == 1) "One more stop finishes it." else "Takes $stopsNeeded stops."
)

fun digReport(garden: Garden, stopsDug: Int): String =
    if (stopsDug == 0) "The new garden bed is ready to plant."
    else "The new garden bed is coming along. Stops still needed: ${garden.stopsToDig - stopsDug}."
