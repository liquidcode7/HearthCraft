package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.MealFilter
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail

/** Buttons for one stat or one quality. Only what's among [meals] is offered, and a row with nothing to choose between isn't there. */
@Composable
internal fun MealFilters(meals: List<PreparedFoodDetail>, filter: MealFilter, onChange: (MealFilter) -> Unit) {
    val stats = STAT_NAMES.filterKeys { stat -> meals.any { stat in it.plate?.boosts.orEmpty() } }
    val grades = meals.map { it.grade }.distinct().sorted()
    Column {
        if (stats.size > 1 || filter.stat != null) SortSelector(
            listOf(null to "All stats") + stats.map { (stat, name) -> stat to name }, filter.stat, { onChange(filter.copy(stat = it)) }
        )
        if (grades.size > 1 || filter.grade != null) SortSelector(
            listOf(null to "All qualities") + grades.map { it to Grade.fromOrdinal(it).displayName }, filter.grade, { onChange(filter.copy(grade = it)) }
        )
        if (meals.isNotEmpty() && filter.of(meals).isEmpty()) Text("No meals like that.", style = MaterialTheme.typography.bodyMedium, color = Sage)
    }
}
