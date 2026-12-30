package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.ui.viewmodel.AtThePlate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.IngredientFilter
import com.liquidcode7.hearthcraft.ui.viewmodel.IngredientStock
import com.liquidcode7.hearthcraft.ui.viewmodel.MealFilter
import com.liquidcode7.hearthcraft.ui.viewmodel.PantrySortMode
import com.liquidcode7.hearthcraft.ui.viewmodel.PantryViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.Shelf
import com.liquidcode7.hearthcraft.ui.viewmodel.byDish

/** What's cooked, and what there is to cook with, one at a time. */
@Composable
fun PantryTab(viewModel: PantryViewModel) {
    val ingredients by viewModel.ingredients.collectAsState()
    val plates by viewModel.preparedFood.collectAsState()
    val ingredientFilter by viewModel.ingredientFilter.collectAsState()
    val atThePlate by viewModel.atThePlate.collectAsState()
    var mealFilter by remember { mutableStateOf(MealFilter()) }
    var isOnIngredients by rememberSaveable { mutableStateOf(false) }

    ScrollingColumn {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !isOnIngredients, onClick = { isOnIngredients = false }, label = { Text("Meals, ${plates.sumOf { it.quantity }}") })
            FilterChip(selected = isOnIngredients, onClick = { isOnIngredients = true }, label = { Text("Ingredients, ${ingredients.sumOf { it.quantity }}") })
        }
        if (isOnIngredients) Ingredients(ingredients, ingredientFilter, viewModel::show) else Meals(plates, viewModel.lands, mealFilter, onFilter = { mealFilter = it }, atThePlate, viewModel::addAtThePlate)
    }
}

@Composable
private fun Meals(plates: List<PreparedFoodDetail>, lands: Map<String, String>, filter: MealFilter, onFilter: (MealFilter) -> Unit, atThePlate: AtThePlate?, onAdd: (AddIn, PreparedFoodDetail) -> Unit) {
    if (plates.isEmpty()) Text("Nothing cooked yet.", style = MaterialTheme.typography.bodySmall, color = Sage)
    MealFilters(plates, filter, onFilter, lands)
    val shown = filter.of(plates)
    lands.forEach { (landId, name) ->
        val dishes = byDish(shown.filter { it.landId == landId })
        if (dishes.isNotEmpty()) Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
        dishes.forEach { DishTile(it, atThePlate, onAdd) }
    }
}

/** One dish, and how many there are at each quality. Ones with something in them are listed apart. */
@Composable
private fun DishTile(dish: List<PreparedFoodDetail>, atThePlate: AtThePlate?, onAdd: (AddIn, PreparedFoodDetail) -> Unit) {
    val spare = atThePlate?.plain.orEmpty().filter { it.recipeId == dish.first().recipeId }
    var isAdding by remember { mutableStateOf(false) }
    if (isAdding && atThePlate != null) AtThePlateDialog(atThePlate, spare, onAdd = { addIn, meal -> isAdding = false; onAdd(addIn, meal) }, onDismiss = { isAdding = false })
    Tile {
        Text(dish.first().name, style = MaterialTheme.typography.titleSmall)
        Text(dish.first().effect, style = MaterialTheme.typography.labelSmall, color = Sage)
        dish.groupBy { it.extra }.forEach { (extra, plates) ->
            Column(modifier = Modifier.padding(top = 8.dp)) {
                ExtraLine(extra)
                Qualities(plates)
            }
        }
        if (spare.isNotEmpty()) OtherButton(onClick = { isAdding = true }, modifier = Modifier.padding(top = 8.dp)) { Text("Add an extra") }
    }
}

@Composable
private fun Qualities(plates: List<PreparedFoodDetail>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
        plates.forEach { food ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GradeBadge(food.grade)
                Text("×${food.quantity}", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Ingredients(stocks: List<IngredientStock>, filter: IngredientFilter, onFilter: (IngredientFilter) -> Unit) {
    if (stocks.isEmpty()) {
        Text("No ingredients gathered yet.", style = MaterialTheme.typography.bodySmall, color = Sage)
        return
    }
    IngredientFilters(stocks, filter, onFilter)
    val shelves = filter.of(stocks)
    if (shelves.isEmpty()) Text("Nothing like that.", style = MaterialTheme.typography.bodyMedium, color = Sage)
    shelves.forEach { (shelf, onIt) ->
        Text(shelf.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
        Tile {
            onIt.forEachIndexed { i, stock ->
                if (i > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Row {
                    Text(stock.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("×${stock.quantity}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Buttons for one shelf, one land, and the order. Only what's in the pantry is offered, and a row with nothing to choose between isn't there. */
@Composable
private fun IngredientFilters(stocks: List<IngredientStock>, filter: IngredientFilter, onFilter: (IngredientFilter) -> Unit) {
    val shelves = Shelf.entries.filter { shelf -> shelf == filter.shelf || stocks.any { it.shelf == shelf } }
    val lands = (stocks.map { it.region } + filter.region.orEmpty()).filter { it.isNotEmpty() }.distinct().sorted()
    Column {
        if (shelves.size > 1) SortSelector(listOf(null to "Everything") + shelves.map { it to it.label }, filter.shelf, { onFilter(filter.copy(shelf = it)) })
        if (lands.size > 1) SortSelector(listOf(null to "All lands") + lands.map { it to it }, filter.region, { onFilter(filter.copy(region = it)) })
        SortSelector(listOf(PantrySortMode.ALPHABETICAL to "A to Z", PantrySortMode.QUANTITY to "Most first"), filter.sort, { onFilter(filter.copy(sort = it)) })
    }
}

/** A cooked dish: what it does, how well it came out, and how many there are. */
@Composable
internal fun PlateLine(food: PreparedFoodDetail, effect: String = food.effect) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(food.name, style = MaterialTheme.typography.titleSmall)
            Text(effect, style = MaterialTheme.typography.labelSmall, color = Sage)
            ExtraLine(food.extra)
        }
        GradeBadge(food.grade)
        Text("×${food.quantity}", style = MaterialTheme.typography.bodyMedium)
    }
}
