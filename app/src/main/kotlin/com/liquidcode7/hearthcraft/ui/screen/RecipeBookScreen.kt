package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.ui.viewmodel.KitchenViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeBookScreen(
    onBack: () -> Unit,
    viewModel: KitchenViewModel = hiltViewModel()
) {
    val knownDishes by viewModel.knownDishes.collectAsState()
    val left = viewModel.dishCount - knownDishes.size

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),    // the main screen already leaves room for the status bar
                title = { Text("Recipe Book") },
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
            knownDishes.forEach { dish ->
                RecipeEntry(dish, viewModel)
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(
                if (left > 0) "$left more to work out. Try a different lead or staple in the kitchen."
                else "You know every dish in Bree-land.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecipeEntry(dish: Recipe, viewModel: KitchenViewModel) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(dish.name, style = MaterialTheme.typography.titleSmall)
            Text(dish.description, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                dishEffect(dish),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            viewModel.ingredientsOf(dish).forEach { ingredient ->
                Text(
                    "• ${viewModel.ingredientName(ingredient.id)} ×${ingredient.qty}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text("• ${viewModel.ingredientName(dish.staple.orEmpty())}", style = MaterialTheme.typography.bodySmall)
        }
    }
}
