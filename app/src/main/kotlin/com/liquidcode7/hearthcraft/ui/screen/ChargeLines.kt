package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState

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

    val warden = fell.find { it.role.lowercase() == "warden" }
    val keeper = fell.find { it.role.lowercase() == "keeper" }
    if (warden != null && keeper != null) {
        return "The first charge brought ${firstName(warden.name)} down, and nobody was left to shield ${firstName(keeper.name)}."
    }
    // Most of them get back up from this, so the charge alone isn't what lost it.
    return "The first charge brought down ${namesTogether(fell.map { firstName(it.name) })}, and $overrun"
}
