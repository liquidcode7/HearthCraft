package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState

/** How long the fight screen says that the enemy is charging. That's two seconds of watching. */
internal const val CHARGE_SHOWN_TICKS = 6

/** Whether to say so at [tick], counted from 0. The fight's first second is tick 0, so a charge lands one before its second. */
internal fun isCharging(tick: Int, stage: Stage): Boolean = (0 until CHARGE_SHOWN_TICKS).any { stage.chargesAt(tick + 1 - it) }

/** A charge can end the fight on the spot. This adds a few still seconds, so the player sees what did it. */
internal fun withChargeSeen(snapshots: List<TickSnapshot>, stage: Stage): List<TickSnapshot> {
    val stillNeeded = (0 until CHARGE_SHOWN_TICKS).count { isCharging(snapshots.lastIndex + 1 + it, stage) }
    if (snapshots.isEmpty() || !isCharging(snapshots.lastIndex, stage)) return snapshots
    return snapshots + List(stillNeeded) { snapshots.last() }
}

/**
 * Said after losing to an enemy that charges: who the charges brought down, and whether that's what lost it.
 * [overrun] is how the rest of the fight went, from encounters.json. Null when it never charged.
 */
internal fun chargeReport(fight: List<TickSnapshot>, stage: Stage, members: List<BandMemberWithState>, overrun: String): String? {
    val charges = fight.zipWithNext().filter { (_, now) -> stage.chargesAt(now.tick) }
    if (overrun.isEmpty() || charges.isEmpty()) return null
    val fellIn = charges.map { (before, now) -> members.filter { (now.wounds[it.memberId] ?: 0) > (before.wounds[it.memberId] ?: 0) } }
    val fell = members.filter { member -> fellIn.any { member in it } }
    val times = if (charges.size == 1) "once" else "${charges.size} times"
    return when {
        fell.isEmpty() -> "They stood through every charge, but $overrun"
        charges.last().second.tick == fight.last { it.tick > 0 }.tick && fellIn.last().isNotEmpty() -> if (charges.size == 1) "The first charge brought down everyone still standing." else "They charged $times, and the last one brought down everyone still standing."
        else -> "They charged $times and brought down ${namesTogether(fell.map { firstName(it.name) })}, and $overrun"
    }
}
