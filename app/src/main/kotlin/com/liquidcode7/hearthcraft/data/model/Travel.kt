package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.math.abs

const val LONE_LANDS = "lone_lands"
const val TROLLSHAWS = "trollshaws"
const val RIVENDELL = "rivendell"

/** The road between two lands. The household belongs to the land they're going to from the moment they set off. */
@Serializable
data class Journey(val leftAt: Long, val arrivesAt: Long)

private val json = Json { ignoreUnknownKeys = true }

/** Every land, in the order the Road goes. Whatever a land's file leaves out is the same as in the first one. */
fun landsFrom(files: List<String>): List<Land> {
    val read = files.map { json.parseToJsonElement(it).jsonObject }
    return read.map { json.decodeFromJsonElement(Land.serializer(), JsonObject(read.first() + it)) }
}

/** Whether the Road is open that far. */
fun Land.canGoThere(done: Set<String>): Boolean = opensWith.isEmpty() || opensWith in done

/** How long the Road takes from one land to another, in minutes. */
fun roadMinutes(lands: List<Land>, from: String, to: String): Int {
    fun fromStart(id: String) = lands.take(lands.indexOfFirst { it.id == id } + 1).sumOf { it.roadMinutes }
    return abs(fromStart(to) - fromStart(from))
}

/** Nothing has to happen when they get there. The clock says it all, so it can't go wrong while the app is closed. */
fun Household.isOnTheRoad(now: Long): Boolean = journey != null && now < journey.arrivesAt

fun Household.isAt(id: String, now: Long): Boolean = landId == id && !isOnTheRoad(now)

/** A kitchen stays where it was built. */
fun hasKitchenAt(state: PlayerState, now: Long): Boolean =
    state.home.let { it.hasPart { parts -> parts.kitchen } && !it.isOnTheRoad(now) }

/** The places they can cook, wherever they are. Away from Bree that's the camp's fires and the oven they've built there, and there are none while they're walking. */
fun cookingPlacesAt(state: PlayerState, now: Long): List<Int> =
    when {
        state.home.isOnTheRoad(now) -> emptyList()
        state.home.landId == BREE_LAND -> cookingPlaces(state.hasSecondFire, STONE_OVEN in state.home.built)
        else -> cookingPlaces(hasSecondHearth = true, hasOven = state.home.hasPart { it.oven })     // two fires, always
    }
