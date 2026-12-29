package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.FightDetail
import com.liquidcode7.hearthcraft.engine.FIGHT_SPEED

/** Whether they lost whoever they were fighting beside, and who froze and for how long, longest first. Less than a second isn't worth telling. */
internal fun dreadReport(detail: FightDetail, nameOf: (String) -> String): List<String> {
    val frozen = detail.frozenFor.entries.filter { it.value >= FIGHT_SPEED }.sortedByDescending { it.value }.map { (id, seconds) -> "${nameOf(id)} for ${minutesAndSeconds(seconds)}" }
    return listOfNotNull(
        detail.guestFell.takeIf { it.isNotEmpty() }?.let { "$it fell, and the fight was lost with him." },
        if (frozen.isEmpty()) null else "Dread froze ${namesTogether(frozen)}. They couldn't do anything while it held them."
    )
}
