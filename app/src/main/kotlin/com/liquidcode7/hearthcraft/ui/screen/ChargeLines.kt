package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState

/** How long the fight screen says that the enemy is charging. That's two seconds of watching. */
internal const val CHARGE_SHOWN_TICKS = 6

/** Whether to say so at [tick], counted from 0. The fight's first second is tick 0, so it lands one before [chargeAtSec]. */
internal fun isCharging(tick: Int, chargeAtSec: Int): Boolean =
    chargeAtSec > 0 && tick - (chargeAtSec - 1) in 0 until CHARGE_SHOWN_TICKS

/** A charge can end the fight on the spot. This adds a few still seconds, so the player sees what did it. */
internal fun withChargeSeen(snapshots: List<TickSnapshot>, chargeAtSec: Int): List<TickSnapshot> {
    if (!isCharging(snapshots.lastIndex, chargeAtSec)) return snapshots
    val stillNeeded = chargeAtSec - 1 + CHARGE_SHOWN_TICKS - snapshots.size
    return snapshots + List(stillNeeded) { snapshots.last() }
}

/**
 * Said after losing to an enemy that charges: who the charge brought down, and whether that's what lost it.
 * [overrun] is how the rest of the fight went, from encounters.json. Null when it never charged.
 */
internal fun chargeReport(fight: List<TickSnapshot>, chargeAtSec: Int, members: List<BandMemberWithState>, overrun: String): String? {
    if (overrun.isEmpty() || chargeAtSec <= 0) return null
    val after = fight.find { it.tick == chargeAtSec }?.wounds ?: return null
    val before = fight.find { it.tick == chargeAtSec - 1 }?.wounds.orEmpty()
    val fell = members.filter { (after[it.memberId] ?: 0) > (before[it.memberId] ?: 0) }
    if (fell.isEmpty()) return "They stood through the charge, but $overrun"
    if (fell.size == members.size) return "The first charge brought down the whole company."

    val warden = fell.find { it.role.lowercase() == "warden" }
    val keeper = fell.find { it.role.lowercase() == "keeper" }
    if (warden != null && keeper != null) {
        return "The first charge brought ${firstName(warden.name)} down, and nobody was left to shield ${firstName(keeper.name)}."
    }
    // Most of them get back up from this, so the charge alone isn't what lost it.
    return "The first charge brought down ${namesTogether(fell.map { firstName(it.name) })}, and $overrun"
}
