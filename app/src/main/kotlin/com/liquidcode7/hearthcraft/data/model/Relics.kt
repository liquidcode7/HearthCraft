package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState

/** Every relic the player has won. Older saves also say who carried each one, after a colon, from when that was a choice. */
val PlayerState.relics: Set<String>
    get() = relicBearers.split(",").filter { it.isNotBlank() }.map { it.substringBefore(":") }.toSet()

/** What they carry: the one that's theirs, once it's won. */
fun relicCarriedBy(member: BandMember, all: List<Relic>, won: Set<String>): Relic? =
    all.find { it.id in won && it.canBeCarriedBy(member.role, member.fighterBuild) }
