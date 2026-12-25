package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.viewmodel.PotLine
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.HohViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.InventoryViewModel
import kotlinx.coroutines.delay

@Composable
fun HouseOfHealingScreen(
    hohViewModel: HohViewModel = hiltViewModel(),
    bandViewModel: BandViewModel = hiltViewModel(),
    inventoryViewModel: InventoryViewModel = hiltViewModel()
) {
    val members by bandViewModel.members.collectAsState()
    val recipes by hohViewModel.visibleHohRecipes.collectAsState()
    val session by hohViewModel.hohCookingSession.collectAsState()
    val xpProgress by hohViewModel.hohXpProgress.collectAsState()
    val lines by hohViewModel.lines.collectAsState()
    val selectedRecipe by hohViewModel.selectedRecipe.collectAsState()
    val preparedItems by inventoryViewModel.preparedHohItems.collectAsState()

    val recovering = members.filter { it.isAlive && it.woundStatus != "healthy" }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Text("House of Healing", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "HoH Level ${xpProgress.level} — ${xpProgress.earned}/${xpProgress.needed} XP",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { xpProgress.earned.toFloat() / xpProgress.needed.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth()
        )

        // ── Wounded / recovering ─────────────────────────────────────────
        Spacer(modifier = Modifier.height(20.dp))
        Text("Recovering", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(8.dp))
        if (recovering.isEmpty()) {
            Text("No one needs treatment.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            recovering.forEach { member ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(member.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(
                                if (member.woundStatus == "grievously_wounded") "Grievous" else "Wounded",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (member.woundStatus == "grievously_wounded") {
                            if (preparedItems.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                preparedItems.forEach { item ->
                                    val treatsAnything = item.treatsWoundTypes.any { it in member.woundTypes }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                "Treats: ${item.treatsWoundTypes.joinToString(", ") { it.replaceFirstChar(Char::uppercase) }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (treatsAnything) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                            )
                                        }
                                        GradeBadge(item.grade)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Button(onClick = { hohViewModel.applyToMember(member.memberId, item) }) {
                                            Text(if (treatsAnything) "Treat" else "Treat anyway")
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(6.dp))
                            val remainingMs = (member.woundedSinceMs + member.woundedDurationMs - now).coerceAtLeast(0L)
                            val remainingMin = (remainingMs / 60_000L).toInt()
                            Text(
                                if (remainingMin > 0) "Resting — back in ${remainingMin}m" else "Resting — back any moment",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // ── Crafting ───────────────────────────────────────────────────────
        Spacer(modifier = Modifier.height(20.dp))
        Text("Preparations", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(8.dp))
        if (session != null) {
            Text(
                "Brewing a preparation…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        } else if (recipes.isEmpty()) {
            Text("No preparations known yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            recipes.forEach { recipe ->
                HohRecipeCard(
                    recipe = recipe,
                    isSelected = recipe.id == selectedRecipe?.id,
                    lines = lines,
                    ingredientName = hohViewModel::ingredientName,
                    onSelect = { hohViewModel.selectRecipe(recipe) },
                    onGradeChosen = hohViewModel::chooseGrade,
                    onCraft = { hohViewModel.startCrafting() }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HohRecipeCard(
    recipe: Recipe,
    isSelected: Boolean,
    lines: List<PotLine>,
    ingredientName: (String) -> String,
    onSelect: () -> Unit,
    onGradeChosen: (String, Grade) -> Unit,
    onCraft: () -> Unit
) {
    Card(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(recipe.name, style = MaterialTheme.typography.bodyMedium)
            Text(
                recipe.treatsWoundTypes.joinToString(", "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isSelected) {
                Spacer(modifier = Modifier.height(8.dp))
                lines.forEach { line ->
                    PotLineRow(line, ingredientName(line.id), onGrade = { onGradeChosen(line.id, it) })
                }
                recipe.staple?.let {
                    Text("${ingredientName(it)}, always in stock", style = MaterialTheme.typography.labelSmall)
                }
                Spacer(modifier = Modifier.height(8.dp))
                val hasEverything = lines.all { it.isEnough }
                Button(onClick = onCraft, enabled = hasEverything, modifier = Modifier.fillMaxWidth()) {
                    Text(if (hasEverything) "Brew" else "Not enough ingredients")
                }
            }
        }
    }
}
