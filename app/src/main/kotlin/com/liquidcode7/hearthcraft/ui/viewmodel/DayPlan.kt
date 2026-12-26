package com.liquidcode7.hearthcraft.ui.viewmodel

/** Where to go for one part of the day. [goingFor] is empty when exploring, or when gathering a bit of everything. */
data class StopPlan(val placeId: String, val goingFor: String = "")

/** A part of the day as the player sees it. [plan] is null while it's free. */
data class PartOfDay(val name: String, val plan: StopPlan?, val planName: String, val minutes: Int)

/** The parts to offer first: the ones already given to [stop], or else the first free one. */
fun partsFor(stop: StopPlan, day: List<StopPlan?>): Set<Int> {
    val given = day.indices.filter { day[it] == stop }
    return given.ifEmpty { listOfNotNull(day.indices.find { day[it] == null }) }.toSet()
}

/** Gives [stop] exactly these [parts] of the day. Anything else planned for them makes way. */
fun planFor(stop: StopPlan, parts: Set<Int>, day: List<StopPlan?>): List<StopPlan?> =
    day.mapIndexed { i, now -> if (i in parts) stop else now.takeIf { it != stop } }

/** Taps a part on or off. Past [most], the one picked longest ago is dropped. */
fun togglePart(part: Int, picked: Set<Int>, most: Int): Set<Int> =
    if (part in picked) picked - part else (picked + part).toList().takeLast(most).toSet()
