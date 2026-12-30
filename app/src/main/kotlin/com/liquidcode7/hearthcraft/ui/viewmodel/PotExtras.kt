package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.hasForThePot
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.EXTRAS_IN_A_POT
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.SPICE_SHELF
import com.liquidcode7.hearthcraft.data.model.extraFor

/** Something on the spice shelf. [isOpen] is whether tapping it does anything: it could go in, or it's in and could come out. */
data class ShelfExtra(val addIn: AddIn, val have: Int, val isPicked: Boolean, val isOpen: Boolean)

/** The extras for the open pot. [does] is what the picked ones do, or null with none. [isUntried] is for a pair they've never cooked, so it can't say. */
data class PotExtras(val offered: List<ShelfExtra>, val does: AddIn?, val isUntried: Boolean)

/** Null without a spice shelf, or with nothing on it. [picked] is the ids, [all] every single extra and every pair, and a double batch is 2 [pots]. */
fun extrasFor(home: Household, picked: List<String>, all: List<AddIn>, pots: Int = 1): PotExtras? {
    if (SPICE_SHELF !in home.built) return null
    val onShelf = all.filter { (home.addIns[it.id] ?: 0) > 0 }
    if (onShelf.isEmpty()) return null
    val goingIn = onShelf.filter { it.id in picked && home.hasForThePot(listOf(it), pots) }
    val hasRoom = goingIn.size < EXTRAS_IN_A_POT
    val does = extraFor(goingIn, all)
    return PotExtras(
        offered = onShelf.map { one -> ShelfExtra(one, home.addIns.getValue(one.id), one in goingIn, isOpen = one in goingIn || (hasRoom && home.hasForThePot(listOf(one), pots) && goingIn.none { it.effect == one.effect })) },
        does = does,
        isUntried = does?.isMix == true && does.id !in home.mixesKnown
    )
}
