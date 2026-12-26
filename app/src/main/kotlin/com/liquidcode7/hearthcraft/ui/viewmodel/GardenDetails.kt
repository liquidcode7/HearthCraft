package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.GARDEN_STOP
import com.liquidcode7.hearthcraft.data.model.Garden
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
        val owned = pantry.find { it.ingredientId == plant.id }?.quantity ?: 0
        val plants = plantsNeeded(garden, plant.id, owned)
        PlantDetail(plant.id, plant.name, owned, plants, canPlant = owned >= plants)
    }
    val note = when {
        beds.size >= garden.mostBeds -> "There's no room for another bed."
        !canDig(garden, beds.size, plantable) -> "Finish a page in the field book to grow what's there and dig another bed. The company sometimes brings back a cutting too."
        else -> "You can dig another bed. Choose it when you plan your day. Stops still needed: ${garden.stopsToDig - state.stopsDug}."
    }
    val rows = beds.map { bed ->
        BedDetail(
            id = bed.id,
            cropName = bed.ingredientId?.let { id -> plantable.find { it.id == id }?.name ?: id },
            stopsLeft = (bed.readyAt - state.stopsWalked).coerceAtLeast(0)
        )
    }
    return GardenDetail(rows, toGrow, note, garden.harvest, garden.stopsToGrow)
}

fun digDetail(stopsNeeded: Int) = PlaceDetail(
    placeId = GARDEN_STOP,
    name = "Dig a new garden bed",
    note = "Hard work, and nothing to carry home but blisters.",
    findName = null,
    bestWeatherName = null,
    isAtItsBest = false,
    digNote = if (stopsNeeded == 1) "One more stop finishes it." else "Takes $stopsNeeded stops."
)

fun digReport(garden: Garden, stopsDug: Int): String =
    if (stopsDug == 0) "The new garden bed is ready to plant."
    else "The new garden bed is coming along. Stops still needed: ${garden.stopsToDig - stopsDug}."
