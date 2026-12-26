package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.knownPlaces
import com.liquidcode7.hearthcraft.ui.screen.Place

/** Where to get something the player is short of: a line saying so, and a button that goes there. */
data class Source(val words: String, val button: String, val place: Place)

fun sourceOf(ingredientId: String, land: Land, explored: Map<String, Int>): Source {
    if (land.places.none { ingredientId in it.ingredientIds }) return Source("It grows in your garden.", "Garden", Place.GARDEN)
    val spot = knownPlaces(land, explored).find { ingredientId in it.ingredientIds }
        ?: return Source("You haven't found any yet.", "Explore", Place.MAP)
    return Source(spot.name, "Gather", Place.MAP)
}
