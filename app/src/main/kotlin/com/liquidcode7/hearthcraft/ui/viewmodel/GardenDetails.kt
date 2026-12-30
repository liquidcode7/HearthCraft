package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.HEDGEROW
import com.liquidcode7.hearthcraft.data.model.canPlant
import com.liquidcode7.hearthcraft.data.model.basketsOn
import com.liquidcode7.hearthcraft.data.db.InventoryItem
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
fun gardenDetail(garden: Garden, land: Land, state: PlayerState, allBeds: List<GardenBed>, ingredients: List<Ingredient>,
    addIns: List<AddIn> = emptyList(), pantry: List<InventoryItem> = emptyList(), today: Long = 0, isInnOpen: Boolean = true): GardenDetail {
    val beds = allBeds.filter { it.landId == land.id }.sortedBy { it.id }
    val sellsBeds = land.sellsBeds(state.home.done)
    val names = (ingredients.map { PlantDetail(it.id, it.name) } + addIns.map { PlantDetail(it.id, it.name) }).associateBy { it.ingredientId }
    fun nameOf(id: String): String = names[id]?.name ?: id
    val plants = plantable(ingredients, state.cuttings).map { PlantDetail(it.id, it.name) }
    val canPlant = plants + HEDGEROW.keys.filter { garden.canPlant(it, state) }.mapNotNull(names::get)
    val counts = pantry.associate { it.ingredientId to it.quantity }
    return GardenDetail(
        beds = beds.mapIndexed { i, bed ->
            BedDetail(
                id = bed.id,
                number = i + 1,
                cropId = bed.ingredientId,
                cropName = bed.ingredientId?.let(::nameOf),
                readyAtMs = bed.readyAt,
                growingMs = bed.ingredientId?.let { growingMinutes(garden, it, bed.lastCropId) * 60_000L } ?: 0,
                lastCropName = bed.lastCropId?.let(::nameOf),
                minutesFor = canPlant.associate { it.ingredientId to growingMinutes(garden, it.ingredientId, bed.lastCropId) }
            )
        },
        toGrow = canPlant,
        harvest = garden.harvest,
        minutesToGrow = garden.minutesToGrow,
        minutesAfterAnotherCrop = garden.minutesAfterAnotherCrop,
        bedPrice = nextBedPrice(garden, land, beds.size)?.takeIf { sellsBeds },
        gold = state.money,
        gatheringLevel = state.gatheringLevel,
        clippingChance = clippingChance(land, state.gatheringLevel),
        note = if (sellsBeds) "" else land.bedsNote,
        clippings = plants,
        baskets = if (garden.basketsADay == 0 || !isInnOpen) null else BasketDetail(
            left = (garden.basketsADay - state.home.basketsOn(today)).coerceAtLeast(0), takes = garden.basket.takes, gold = garden.basket.gold,
            toTrade = plants.associateWith { counts[it.ingredientId] ?: 0 }.filterValues { it >= garden.basket.takes }
        )
    )
}

enum class Growing { NEVER, NEEDS_CLIPPING, HAS_CLIPPING }

fun growingOf(ingredientId: String, ingredients: List<Ingredient>, cuttings: Set<String>): Growing = when {
    ingredients.none { it.id == ingredientId && it.cultivatable } -> Growing.NEVER
    ingredientId in cuttings -> Growing.HAS_CLIPPING
    else -> Growing.NEEDS_CLIPPING
}
