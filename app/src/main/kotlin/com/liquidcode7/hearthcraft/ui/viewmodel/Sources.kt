package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.knownPlaces

/** Where to get something the player is short of: a line saying so, and a button that opens the map. */
data class Source(val words: String, val button: String)

fun sourceOf(ingredientId: String, land: Land, explored: Map<String, Int>): Source {
    val spot = knownPlaces(land, explored).find { ingredientId in it.ingredientIds }
        ?: return Source("You haven't found any yet.", "Explore")
    return Source(spot.name, "Gather")
}
