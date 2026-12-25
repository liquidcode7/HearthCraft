package com.liquidcode7.hearthcraft.data.model

import kotlin.random.Random

/** The one thing a band might bring home from a win: a few of an ingredient, or a cutting to grow it from. */
data class BattleFind(val ingredientId: String, val isCutting: Boolean)

/** Enough athelas for one poultice, and good enough to be glad of. */
const val FIND_SIZE = 2
val FIND_GRADE = Grade.SUPERB

/** What could turn up after this fight. A cutting of something the player can already grow never does. */
fun possibleFinds(encounter: Encounter, alreadyGrown: Set<String>): List<BattleFind> =
    encounter.finds.map { BattleFind(it, isCutting = false) } +
        encounter.cuttings.filter { it !in alreadyGrown }.map { BattleFind(it, isCutting = true) }

/** Rolled once, when the band is sent, so closing the app can't roll it again. */
fun rollFind(encounter: Encounter, alreadyGrown: Set<String>, random: Random = Random.Default): BattleFind? {
    val possible = possibleFinds(encounter, alreadyGrown)
    if (encounter.findOneIn <= 0 || possible.isEmpty()) return null
    return if (random.nextInt(encounter.findOneIn) == 0) possible.random(random) else null
}
