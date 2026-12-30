package com.liquidcode7.hearthcraft.data.model

/** How many things from the spice shelf fit in one pot. */
const val EXTRAS_IN_A_POT = 2

/** Whether there's enough of each on the shelf. A double batch is 2 [pots]. */
fun Household.hasForThePot(picked: List<AddIn>, pots: Int = 1): Boolean =
    picked.isEmpty() || (SPICE_SHELF in built && picked.all { (addIns[it.id] ?: 0) >= pots })

/** The ones in [kept] aren't used up. */
fun Household.takenForThePot(picked: List<AddIn>, pots: Int = 1, kept: List<AddIn> = emptyList()): Household {
    val left = picked.fold(addIns) { shelf, addIn -> shelf.plus(addIn.id, -pots) }
    return copy(addIns = kept.fold(left) { shelf, addIn -> shelf.plus(addIn.id, 1) })
}

/** A pot with [extra] in it is done. If it was a pair, they know what it does now. */
fun Household.cooked(extra: AddIn?): Household =
    if (extra?.isMix != true) this else copy(mixesKnown = mixesKnown + extra.id)

/** They've eaten, and anyone who got their favorite has shown it. */
fun Household.eaten(meals: Map<String, AddIn>): Household {
    val loved = meals.filter { (id, extra) -> extra.isLovedBy(id) }.keys
    return copy(
        justFound = loved - favorites,
        foundWith = meals.filterKeys { it in loved - favorites }.mapValues { it.value.id },
        favorites = favorites + loved
    )
}
