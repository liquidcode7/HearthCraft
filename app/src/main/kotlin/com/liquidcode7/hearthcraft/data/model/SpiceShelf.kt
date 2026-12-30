package com.liquidcode7.hearthcraft.data.model

/** How many things from the spice shelf fit in one pot. */
const val EXTRAS_IN_A_POT = 2

/** Whether there's one of each on the shelf. */
fun Household.hasForThePot(picked: List<AddIn>): Boolean =
    picked.isEmpty() || (SPICE_SHELF in built && picked.all { (addIns[it.id] ?: 0) > 0 })

fun Household.takenForThePot(picked: List<AddIn>): Household =
    copy(addIns = picked.fold(addIns) { shelf, addIn -> shelf.plus(addIn.id, -1) })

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
