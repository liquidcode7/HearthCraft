package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState

/** Every relic the player has won, and who carries it. Empty when nobody does yet. */
val PlayerState.relics: Map<String, String>
    get() = relicBearers.split(",").filter { it.isNotBlank() }.associate { it.substringBefore(":") to it.substringAfter(":") }

/** The relic waiting at the end of this fight. Null when there isn't one, or it's been won already. */
fun relicToWin(all: List<Relic>, encounterId: String, won: Set<String>): Relic? =
    all.find { it.foundIn == encounterId && it.id !in won }

fun relicCarriedBy(memberId: String, all: List<Relic>, bearers: Map<String, String>): Relic? =
    all.find { bearers[it.id] == memberId }
