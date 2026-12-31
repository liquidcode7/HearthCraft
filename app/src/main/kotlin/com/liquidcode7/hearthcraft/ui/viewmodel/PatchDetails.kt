package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.LeafGround
import com.liquidcode7.hearthcraft.data.model.isAsked
import com.liquidcode7.hearthcraft.data.model.isOffered
import com.liquidcode7.hearthcraft.data.model.isDugIn
import com.liquidcode7.hearthcraft.data.model.isEnough
import com.liquidcode7.hearthcraft.data.model.isMended
import com.liquidcode7.hearthcraft.data.model.soFar

/** The ground pipe-weed could grow in. [looks] is how it is now, a line for everything done to it. */
data class PatchDetail(val ground: LeafGround, val isAsked: Boolean, val isOffered: Boolean, val isMended: Boolean, val looks: List<String>, val soil: List<SoilDetail>)

/** Something it still needs. [soFar] is empty when one is all it takes. */
data class SoilDetail(val id: String, val name: String, val from: String, val soFar: String, val canDigIn: Boolean)

/** Null when there's nothing to mend here: before they've found a leaf, in Bree, and once there's a bed. */
fun patchDetail(land: Land, home: Household, beds: List<LeafBed>): PatchDetail? {
    val ground = land.leafGround ?: return null
    if (home.leaves.isEmpty() || beds.any { it.landId == land.id }) return null
    val (done, left) = ground.soil.partition { it.isDugIn(home) }
    return PatchDetail(
        ground, ground.isAsked(home), ground.isOffered(home), ground.isMended(home),
        looks = done.map { it.after }.ifEmpty { listOf(ground.bare) },
        soil = left.map { SoilDetail(it.id, it.name, it.from, if (it.count > 1) "${it.soFar(home)} of ${it.count}" else "", it.isEnough(home)) }
    )
}
