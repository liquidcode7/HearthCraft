package com.liquidcode7.hearthcraft.data.model

/**
 * The add-in each person really gets: only with a meal, only with a shelf, and only as many as there are.
 * [fed] is who has a meal, in the order they're served.
 */
fun Household.addInsFor(fed: List<String>, all: List<AddIn>): Map<String, AddIn> {
    if (SPICE_SHELF !in built) return emptyMap()
    val picked = fed.mapNotNull { id -> all.find { it.id == packed[id] }?.let { id to it } }
    return picked.groupBy { it.second }.flatMap { (addIn, eaters) -> eaters.take(addIns[addIn.id] ?: 0) }.toMap()
}

/** How many of [addInId] are left for [memberId]. [given] is what really goes in the meals, so a pick for someone who isn't eating doesn't count. */
fun Household.addInsLeftFor(memberId: String, addInId: String, given: Map<String, AddIn>): Int =
    (addIns[addInId] ?: 0) - given.count { it.key != memberId && it.value.id == addInId }

/** They've eaten. What went in the meals is gone, and anyone who got their favorite has shown it. */
fun Household.eaten(meals: Map<String, AddIn>): Household {
    val loved = meals.filter { (id, addIn) -> addIn.isLovedBy(id) }.keys
    return copy(
        addIns = meals.values.fold(addIns) { shelf, addIn -> shelf.plus(addIn.id, -1) },
        packed = packed - meals.keys,
        justFound = loved - favorites,
        foundWith = meals.filterKeys { it in loved - favorites }.mapValues { it.value.id },
        favorites = favorites + loved
    )
}
