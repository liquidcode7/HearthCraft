package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** Everything waiting to be shown when the player gets home. */
@Serializable
data class Homecoming(
    val items: List<HarvestItem>,
    val news: List<String> = emptyList(),   // places found and clippings taken
    val sightIds: List<String> = emptyList()
)

fun homecoming(land: Land, ingredients: List<Ingredient>, day: DayOut, clippingsBefore: Set<String>): Homecoming {
    fun ingredient(id: String) = ingredients.first { it.id == id }
    val places = land.places.filter { it.id in day.discovered }.map { "You found a new place: ${it.name}." }
    val clippings = (day.travels.clippings - clippingsBefore).map { "You found something to plant: ${ingredient(it).name}." }
    return Homecoming(
        items = day.finds.map { HarvestItem(it.ingredientId, ingredient(it.ingredientId).name, it.quantity, ingredient(it.ingredientId).rarity) },
        news = places + clippings,
        sightIds = land.sights.map { it.id }.filter { it in day.discovered }
    )
}
