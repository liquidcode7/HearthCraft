package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.knownPlaces

/** Where to get something the player is short of: a line saying so, and a button that opens the map. No button when it isn't on this map. */
data class Source(val words: String, val button: String)

fun sourceOf(ingredientId: String, land: Land, explored: Map<String, Int>, lands: List<Land> = listOf(land)): Source {
    val growsHere = land.places.any { ingredientId in it.ingredientIds }
    val elsewhere = lands.find { other -> other.places.any { ingredientId in it.ingredientIds } }
    if (!growsHere && elsewhere != null) return Source("Only in ${elsewhere.nameInText}.", button = "")
    val spot = knownPlaces(land, explored).find { ingredientId in it.ingredientIds }
        ?: return Source("You haven't found any yet.", "Explore")
    return Source(spot.name, "Gather")
}
