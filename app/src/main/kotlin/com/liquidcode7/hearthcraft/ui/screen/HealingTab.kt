package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import com.liquidcode7.hearthcraft.ui.viewmodel.TravelViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.HouseViewModel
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
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.HohViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.InventoryViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PotLine
import kotlinx.coroutines.delay

private const val CONCOCTIONS = "Athelas concoctions"
private const val DRAUGHTS = "Malady draughts"

@Composable
fun HealingTab(
    bandViewModel: BandViewModel,
    hohViewModel: HohViewModel = hiltViewModel(),
    inventoryViewModel: InventoryViewModel = hiltViewModel(),
    houseViewModel: HouseViewModel = hiltViewModel(),
    travel: TravelViewModel = hiltViewModel()
) {
    val members by bandViewModel.members.collectAsState()
    val recipes by hohViewModel.visibleHohRecipes.collectAsState()
    val session by hohViewModel.hohCookingSession.collectAsState()
    val xpProgress by hohViewModel.hohXpProgress.collectAsState()
    val lines by hohViewModel.lines.collectAsState()
    val selectedRecipe by hohViewModel.selectedRecipe.collectAsState()
    val preparedItems by inventoryViewModel.preparedHohItems.collectAsState()

    val house by houseViewModel.detail.collectAsState()
    val stay by travel.stay.collectAsState()

    var open by rememberSaveable { mutableStateOf(listOf(CONCOCTIONS, DRAUGHTS)) }
    fun tap(section: String) { open = if (section in open) open - section else open + section }

    val recovering = members.filter { it.isAlive && it.woundStatus != "healthy" }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp)
    ) {
        SkillBar("Healing", xpProgress.level, xpProgress.earned, xpProgress.needed)

        // ── Wounded / recovering ─────────────────────────────────────────
        Spacer(modifier = Modifier.height(20.dp))
        Text("Recovering", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(8.dp))
        if (recovering.isEmpty()) {
            Text("No one needs treatment.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            recovering.forEach { member ->
                Tile {
                    Column {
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

        Spacer(modifier = Modifier.height(20.dp))
        DropBar(CONCOCTIONS, "", isOpen = CONCOCTIONS in open, onTap = { tap(CONCOCTIONS) })
        Spacer(modifier = Modifier.height(8.dp))
        if (CONCOCTIONS in open) {
            val brewing = session
            if (brewing != null) {
                BrewTimer(brewing.startedAtMs + brewing.durationMs)
            } else if (recipes.isEmpty()) {
                Quiet("You don't know how to make any yet.")
            } else {
                recipes.forEach { recipe ->
                    HohRecipeCard(
                        recipe = recipe,
                        isSelected = recipe.id == selectedRecipe?.id,
                        lines = lines,
                        ingredientName = hohViewModel::ingredientName,
                        onSelect = { hohViewModel.selectRecipe(recipe) },
                        onCraft = { hohViewModel.startCrafting() }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        DropBar(DRAUGHTS, "", isOpen = DRAUGHTS in open, onTap = { tap(DRAUGHTS) })
        Spacer(modifier = Modifier.height(8.dp))
        if (DRAUGHTS in open) {
            val draughts = house?.draughts.orEmpty()
            when {
                stay.journey != null -> Quiet("You can't brew on the Road.")
                draughts.isEmpty()   -> Quiet("You don't have anything to brew with yet.")
                else                 -> draughts.forEach { work ->
                    Working(work, onStart = { houseViewModel.start(work.build) }, onCollect = { houseViewModel.collect(work.build) })
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun Quiet(words: String) = Text(words, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun BrewTimer(endsAtMs: Long) {
    val now = rememberNow()
    Tile {
        Row {
            Text("Brewing a preparation…", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(clock((endsAtMs - now).coerceAtLeast(0L)), style = MaterialTheme.typography.labelLarge, color = Brass)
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
    onCraft: () -> Unit
) {
    Tile(onClick = onSelect) {
        Column {
            Text(recipe.name, style = MaterialTheme.typography.bodyMedium)
            Text(
                recipe.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isSelected) {
                Spacer(modifier = Modifier.height(8.dp))
                lines.forEach { line ->
                    PotLineRow(line, ingredientName(line.id))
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
