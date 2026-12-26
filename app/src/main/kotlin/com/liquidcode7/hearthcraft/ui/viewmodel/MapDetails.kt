package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.hasMore

/** The map: what's been found each way from Bree, and whether there's more. */
fun mapDetail(land: Land, explored: Map<String, Int>): MapDetail {
    val names = (land.places.map { it.id to it.name } + land.sights.map { it.id to it.name }).toMap()
    return MapDetail(
        roundBree = land.startingPlaces.mapNotNull { names[it] },
        sides = land.directions.map { way ->
            MapSide(way.id, way.finds.take(explored[way.id] ?: 0).mapNotNull { names[it] }, hasMore(way, explored))
        }
    )
}
