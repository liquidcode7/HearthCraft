package com.liquidcode7.hearthcraft.ui.viewmodel

/** Where an ingredient sits in the pantry, by the kinds in ingredients.json. */
enum class Shelf(val label: String, private vararg val kinds: String) {
    MEAT("Meat and fish", "meat", "fish"),
    VEGETABLES("Vegetables and mushrooms", "root", "green", "fungus"),
    GRAINS("Grains and nuts", "grain", "nut"),
    FRUIT("Fruit", "fruit"),
    HERBS("Herbs", "herb"),
    BREWS("For remedies and brews", "remedy", "honey", "venom"),
    FORGE("For the forge", "metal", "hide", "gem");

    companion object {
        /** Anything of a new kind goes on the last shelf, so it's never missing from the pantry. */
        fun of(kind: String): Shelf = entries.find { kind in it.kinds } ?: BREWS
    }
}

enum class PantrySortMode { QUANTITY, ALPHABETICAL }

/** Which ingredients the player wants to see, and in what order. Null means any. */
data class IngredientFilter(val shelf: Shelf? = null, val region: String? = null, val sort: PantrySortMode = PantrySortMode.ALPHABETICAL) {
    /** What's on each shelf, without the empty ones. */
    fun of(stocks: List<IngredientStock>): Map<Shelf, List<IngredientStock>> =
        sorted(stocks.filter { (shelf == null || it.shelf == shelf) && (region == null || it.region == region) }).groupBy { it.shelf }.toSortedMap()

    private fun sorted(stocks: List<IngredientStock>): List<IngredientStock> = when (sort) {
        PantrySortMode.QUANTITY -> stocks.sortedWith(compareByDescending<IngredientStock> { it.quantity }.thenBy { it.name })
        PantrySortMode.ALPHABETICAL -> stocks.sortedBy { it.name }
    }
}

/** The same dish at each quality, together. The plain ones, then each with something in it, and the best first. */
fun byDish(meals: List<PreparedFoodDetail>): List<List<PreparedFoodDetail>> =
    meals.groupBy { it.recipeId }.values.map { dish -> dish.sortedWith(compareBy<PreparedFoodDetail> { it.extra?.name.orEmpty() }.thenByDescending { it.grade }) }

/** Meals under the name of the land they're from, one entry for each dish. A land with none of them isn't there. */
fun mealsByLand(meals: List<PreparedFoodDetail>, lands: Map<String, String>): Map<String, List<List<PreparedFoodDetail>>> =
    lands.entries.associate { (landId, name) -> name to byDish(meals.filter { it.landId == landId }) }.filterValues { it.isNotEmpty() }
