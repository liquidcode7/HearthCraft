package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.nextBedPrice

/** Everything the Garden tab shows. */
fun gardenDetail(garden: Garden, state: PlayerState, beds: List<GardenBed>, plantable: List<Ingredient>) = GardenDetail(
    beds = beds.map { bed ->
        BedDetail(
            id = bed.id,
            cropId = bed.ingredientId,
            cropName = bed.ingredientId?.let { id -> plantable.find { it.id == id }?.name ?: id },
            stopsLeft = (bed.readyAt - state.stopsWalked).coerceAtLeast(0)
        )
    },
    toGrow = plantable.map { PlantDetail(it.id, it.name) },
    harvest = garden.harvest,
    stopsToGrow = garden.stopsToGrow,
    bedPrice = nextBedPrice(garden, beds.size),
    gold = state.money
)
