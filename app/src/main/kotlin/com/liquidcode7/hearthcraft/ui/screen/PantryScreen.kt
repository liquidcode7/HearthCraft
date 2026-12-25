package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.HungryGuest
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.ui.viewmodel.PantrySortMode
import com.liquidcode7.hearthcraft.ui.viewmodel.PantryViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantryScreen(onBack: () -> Unit = {}, viewModel: PantryViewModel = hiltViewModel()) {
    val displayedIngredients by viewModel.displayedIngredients.collectAsState()
    val preparedFood by viewModel.preparedFood.collectAsState()
    val draughts by viewModel.draughts.collectAsState()
    val money by viewModel.money.collectAsState()
    val guest by viewModel.guest.collectAsState()
    val filters by viewModel.filters.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),    // the main screen already leaves room for the status bar
                title = { Text("Pantry") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(innerPadding)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Gold: $money",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))
        GuestCard(viewModel.inn, guest, dishName = guest?.let { viewModel.dishName(it.dishId) }.orEmpty())

        Spacer(modifier = Modifier.height(20.dp))
        Text("Ingredients", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(8.dp))

        Text("Filter by grade", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        FilterChipRow(
            options = Grade.entries.map { it.ordinal to it.displayName },
            selected = filters.gradeFilter,
            onToggle = { g -> viewModel.setFilters(filters.copy(gradeFilter = toggledSet(filters.gradeFilter, g))) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))

        Text("Filter by stat", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        FilterChipRow(
            options = listOf("mig" to "Might", "agi" to "Agility", "vit" to "Vitality", "wil" to "Will"),
            selected = filters.statFilter,
            onToggle = { s -> viewModel.setFilters(filters.copy(statFilter = toggledSet(filters.statFilter, s))) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))

        Text("Sort", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        SortSelector(
            options = listOf(PantrySortMode.QUANTITY to "Quantity", PantrySortMode.ALPHABETICAL to "Alphabetical"),
            selectedOption = sortMode,
            onSelect = { viewModel.setSortMode(it) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (displayedIngredients.isEmpty()) {
            Text(
                if (filters.gradeFilter.isEmpty() && filters.statFilter.isEmpty()) "No ingredients gathered yet."
                else "No ingredients match the current filters.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    displayedIngredients.forEachIndexed { i, stock ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stock.name,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            GradeBadge(stock.grade)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("×${stock.quantity}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (i < displayedIngredients.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("Prepared Food", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(8.dp))

        if (preparedFood.isEmpty()) {
            Text(
                "Nothing cooked yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                viewModel.inn.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            preparedFood.forEach { food ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(food.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                food.effect,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        GradeBadge(food.grade)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("×${food.quantity}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (food.recipeId == guest?.dishId) {
                        val gold = viewModel.inn.gold[food.grade] * viewModel.inn.guestGoldTimes
                        Button(
                            onClick = { viewModel.serveGuest(food) },
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) { Text("Serve the hungry guest: $gold gold, ${viewModel.inn.guestCookXp} XP") }
                    }
                    ServeRow(viewModel.inn, food, onServe = { viewModel.serve(food, it) })
                }
            }
        }

        if (draughts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            Text("Draughts", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            draughts.forEach { DraughtCard(it) }
        }
    }
    }
}

@Composable
private fun DraughtCard(draught: PreparedFoodDetail) {
    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(draught.name, style = MaterialTheme.typography.bodyMedium)
                Text(
                    draught.effect,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GradeBadge(draught.grade)
            Spacer(modifier = Modifier.width(8.dp))
            Text("×${draught.quantity}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun GuestCard(inn: Inn, guest: HungryGuest?, dishName: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(inn.name, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(4.dp))
            if (guest == null) {
                Text(
                    "Nobody's waiting. Someone new will be in when you're back from a day out.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Text("${guest.name} is hungry for $dishName.", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Pays ${inn.guestGoldTimes} times the usual gold, ${inn.guestCookXp} cooking XP and ${inn.guestPractice}% practice. No hurry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ServeRow(inn: Inn, food: PreparedFoodDetail, onServe: (count: Int) -> Unit) {
    val gold = inn.gold[food.grade]
    Column {
        TextButton(onClick = { onServe(1) }) { Text("Serve one: $gold gold, ${inn.cookXp} XP") }
        if (food.quantity > 1) {
            TextButton(onClick = { onServe(food.quantity) }) {
                Text("Serve all: ${gold * food.quantity} gold, ${inn.cookXp * food.quantity} XP")
            }
        }
    }
}
