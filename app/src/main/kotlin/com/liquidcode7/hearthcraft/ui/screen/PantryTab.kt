package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.MealFilter
import com.liquidcode7.hearthcraft.ui.viewmodel.PantrySortMode
import com.liquidcode7.hearthcraft.ui.viewmodel.PantryViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail

/** What's cooked, then what there is to cook with. */
@Composable
fun PantryTab(viewModel: PantryViewModel) {
    val ingredients by viewModel.displayedIngredients.collectAsState()
    val plates by viewModel.preparedFood.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()
    var filter by remember { mutableStateOf(MealFilter()) }

    ScrollingColumn {
        Text("Prepared Food", style = MaterialTheme.typography.titleSmall)
        if (plates.isEmpty()) Text("Nothing cooked yet.", style = MaterialTheme.typography.bodySmall, color = Sage)
        MealFilters(plates, filter, onChange = { filter = it })
        filter.of(plates).forEach { Tile { PlateLine(it) } }

        Text("Ingredients", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
        if (ingredients.isEmpty()) {
            Text("No ingredients gathered yet.", style = MaterialTheme.typography.bodySmall, color = Sage)
            return@ScrollingColumn
        }
        SortSelector(
            options = listOf(PantrySortMode.QUANTITY to "Quantity", PantrySortMode.ALPHABETICAL to "Alphabetical"),
            selectedOption = sortMode,
            onSelect = { viewModel.setSortMode(it) },
            modifier = Modifier.fillMaxWidth()
        )
        Tile {
            ingredients.forEachIndexed { i, stock ->
                if (i > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Row {
                    Text(stock.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("×${stock.quantity}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** A cooked dish: what it does, how well it came out, and how many there are. */
@Composable
internal fun PlateLine(food: PreparedFoodDetail, effect: String = food.effect) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(food.name, style = MaterialTheme.typography.titleSmall)
            Text(effect, style = MaterialTheme.typography.labelSmall, color = Sage)
        }
        GradeBadge(food.grade)
        Text("×${food.quantity}", style = MaterialTheme.typography.bodyMedium)
    }
}
