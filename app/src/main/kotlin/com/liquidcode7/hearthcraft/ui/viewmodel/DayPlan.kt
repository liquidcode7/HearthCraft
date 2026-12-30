package com.liquidcode7.hearthcraft.ui.viewmodel

/** Where to go for one part of the day. [goingFor] is empty when exploring, or when gathering a bit of everything. [chosen] is any surprises they pick themselves. */
data class StopPlan(val placeId: String, val goingFor: String = "", val chosen: List<String> = emptyList()) {
    /** The same trip, whatever surprises they pick on it. */
    fun isLike(other: StopPlan?): Boolean = placeId == other?.placeId && goingFor == other.goingFor
}

/** A part of the day as the player sees it. [plan] is null while it's free. */
data class PartOfDay(val name: String, val plan: StopPlan?, val planName: String, val minutes: Int)

/** The parts to offer first: the ones already given to [stop], or else the first free one. */
fun partsFor(stop: StopPlan, day: List<StopPlan?>): Set<Int> {
    val given = day.indices.filter { stop.isLike(day[it]) }
    return given.ifEmpty { listOfNotNull(day.indices.find { day[it] == null }) }.toSet()
}

/** Gives [stop] exactly these [parts] of the day. Anything else planned for them makes way. */
fun planFor(stop: StopPlan, parts: Set<Int>, day: List<StopPlan?>): List<StopPlan?> =
    day.mapIndexed { i, now -> if (i in parts) stop else now.takeIf { !stop.isLike(it) } }

/** Taps a part on or off. Past [most], the one picked longest ago is dropped. */
fun togglePart(part: Int, picked: Set<Int>, most: Int): Set<Int> =
    if (part in picked) picked - part else (picked + part).toList().takeLast(most).toSet()
