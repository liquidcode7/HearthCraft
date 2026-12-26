package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState

/** Every relic the player has won, and who carries it. Empty when nobody does yet. */
val PlayerState.relics: Map<String, String>
    get() = relicBearers.split(",").filter { it.isNotBlank() }.associate { it.substringBefore(":") to it.substringAfter(":") }

/** What they carry. A relic they can't use doesn't count, whatever the save says. */
fun relicCarriedBy(member: BandMember, all: List<Relic>, bearers: Map<String, String>): Relic? =
    all.find { bearers[it.id] == member.id && it.canBeCarriedBy(member.role, member.fighterBuild) }

/** Whoever carries it from the moment it's won: the only one who can, or nobody when the player has a choice. */
fun firstBearer(relic: Relic, company: List<BandMember>): String =
    company.filter { relic.canBeCarriedBy(it.role, it.fighterBuild) }.singleOrNull()?.id.orEmpty()
