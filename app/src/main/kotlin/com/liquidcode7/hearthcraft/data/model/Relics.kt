package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState

/** Every relic the player has won. Older saves also say who carried each one, after a colon, from when that was a choice. */
val PlayerState.relics: Set<String>
    get() = relicBearers.split(",").filter { it.isNotBlank() }.map { it.substringBefore(":") }.toSet()

/** What they carry: the one that's theirs, once it's won, unless they're in [plainWeapons] and take their normal weapon. */
fun relicCarriedBy(member: BandMember, all: List<Relic>, won: Set<String>, plainWeapons: Set<String> = emptySet()): Relic? =
    if (member.id in plainWeapons) null else all.find { it.id in won && it.canBeCarriedBy(member.role, member.fighterBuild) }

const val LONGEST_RELIC_NAME = 24       // fits on one line of a person's tile

/** The relic under the name the player gave it, if they did. */
fun Relic.called(names: Map<String, String>): Relic = copy(name = names[id] ?: name)

/** "the Barrow-blade", or just the name the player gave it. */
fun Relic.inWords(names: Map<String, String>): String = names[id] ?: "the $name"

/** Keeps what the player typed as its name. With nothing typed, it goes back to what it was. */
fun Household.naming(relicId: String, typed: String): Household {
    val name = typed.trim().replace(Regex("\\s+"), " ").take(LONGEST_RELIC_NAME).trim()
    return copy(relicNames = if (name.isEmpty()) relicNames - relicId else relicNames + (relicId to name))
}
