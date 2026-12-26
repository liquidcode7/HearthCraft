package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.nextBedPrice
import com.liquidcode7.hearthcraft.data.model.plantable

/** Everything the Garden tab shows. */
fun gardenDetail(garden: Garden, state: PlayerState, beds: List<GardenBed>, ingredients: List<Ingredient>) = GardenDetail(
    beds = beds.map { bed ->
        BedDetail(
            id = bed.id,
            cropId = bed.ingredientId,
            cropName = bed.ingredientId?.let { id -> ingredients.find { it.id == id }?.name ?: id },
            readyAtMs = bed.readyAt
        )
    },
    toGrow = plantable(ingredients, state.cuttings).map { PlantDetail(it.id, it.name) },
    harvest = garden.harvest,
    minutesToGrow = garden.minutesToGrow,
    bedPrice = nextBedPrice(garden, beds.size),
    gold = state.money
)
