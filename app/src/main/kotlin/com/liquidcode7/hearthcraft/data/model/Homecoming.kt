package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** Everything waiting to be shown when the player gets home. */
@Serializable
data class Homecoming(
    val items: List<HarvestItem>,
    val news: List<String> = emptyList(),   // places, clippings and yeast found
    val sightIds: List<String> = emptyList(),
    val passingId: String = ""      // what happened on the way
)

fun homecoming(land: Land, ingredients: List<Ingredient>, day: DayOut, clippingsBefore: Set<String>, yeast: Yeast? = null, addIns: List<AddIn> = emptyList(), leaves: List<Leaf> = emptyList(), recipes: List<Recipe> = emptyList(), soil: List<SoilPart> = emptyList()): Homecoming {
    fun ingredient(id: String) = ingredients.first { it.id == id }
    val places = land.places.filter { it.id in day.discovered }.map { "You found a new place: ${it.name}." }
    val taught = land.places.filter { it.id in day.discovered }.map { it.teaches }
    val dishes = recipes.filter { it.id in taught }.map { "You can cook something new: ${it.name}." }
    val clippings = (day.travels.clippings - clippingsBefore).map { "You found a clipping: ${ingredient(it).name}." }
    return Homecoming(
        items = day.finds.map { HarvestItem(it.ingredientId, ingredient(it.ingredientId).name, it.quantity, ingredient(it.ingredientId).rarity) },
        news = places + dishes + clippings + listOfNotNull(yeast?.found) + addIns.map { "You found something for the spice shelf: ${it.name}." } +
            leaves.map { "You found pipe-weed growing wild: ${it.name}. Now you can plant it." } +
            soil.map { "You brought something back for the pipe-weed patch: ${it.name.lowercase()}." },
        sightIds = listOfNotNull(day.sightId)
    )
}
