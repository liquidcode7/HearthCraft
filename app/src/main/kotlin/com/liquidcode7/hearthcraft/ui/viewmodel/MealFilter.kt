package com.liquidcode7.hearthcraft.ui.viewmodel

/** Which meals the player wants to see. Null means any. */
data class MealFilter(val stat: String? = null, val grade: Int? = null, val landId: String? = null) {
    fun of(meals: List<PreparedFoodDetail>): List<PreparedFoodDetail> = meals.filter {
        (stat == null || stat in it.plate?.boosts.orEmpty()) && (grade == null || grade == it.grade) && (landId == null || landId == it.landId)
    }
}
