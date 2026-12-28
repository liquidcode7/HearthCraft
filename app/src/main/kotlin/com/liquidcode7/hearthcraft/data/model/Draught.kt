package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

const val WARMING_DRAUGHT = "warming_draught"

/** Something to drink before they leave, from draughts.json. It lasts until they're home. */
@Serializable
data class Draught(
    val id: String,
    val name: String,
    val text: String,
    val warmth: Float = 0f,                     // how much of the cold it keeps out, from 0 to 1
    val potency: Float = 0f,                    // how well their steel gets through armor. 80 is all the way
    val mostDrinkers: Int = Int.MAX_VALUE       // how many of them can have it at once
)

/** Who really gets the draught they picked. Nobody gets one there isn't enough of. */
fun Household.drinksFor(going: List<String>, draughts: List<Draught>): Map<String, String> = draughts.flatMap { draught ->
    going.filter { drinks[it] == draught.id }.take(minOf(brewed[draught.id] ?: 0, draught.mostDrinkers)).map { it to draught.id }
}.toMap()

/** A save from when there was only the warming draught. Someone who had one and is still out keeps it. */
fun Household.withOldDraughts(): Household = copy(
    draughts = 0,
    brewed = brewed.plus(WARMING_DRAUGHT, draughts),
    trip = trip?.let { it.copy(warmed = emptySet(), drunk = it.warmed.associateWith { WARMING_DRAUGHT } + it.drunk) }
)
