package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.model.COLD
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.data.model.SERVINGS_PER_POT
import com.liquidcode7.hearthcraft.ui.util.formatMs
import com.liquidcode7.hearthcraft.ui.viewmodel.KitchenViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PotGuess
import com.liquidcode7.hearthcraft.ui.viewmodel.PotLine
import com.liquidcode7.hearthcraft.ui.viewmodel.PotState
import com.liquidcode7.hearthcraft.ui.viewmodel.oneBetter
import kotlinx.coroutines.delay

@Composable
fun KitchenScreen(
    onViewRecipes: () -> Unit,
    onViewPantry: () -> Unit = {},
    viewModel: KitchenViewModel = hiltViewModel()
) {
    val session0 by viewModel.session0.collectAsState()
    val session1 by viewModel.session1.collectAsState()
    val cookingXp by viewModel.cookingXpProgress.collectAsState()
    val knownDishes by viewModel.knownDishes.collectAsState()
    val pot by viewModel.pot.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Kitchen", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(4.dp))
        KitchenXpBar(level = cookingXp.level, earned = cookingXp.earned, needed = cookingXp.needed)
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onViewRecipes, modifier = Modifier.weight(1f)) { Text("Recipe Book") }
            OutlinedButton(onClick = onViewPantry, modifier = Modifier.weight(1f)) { Text("Pantry") }
        }
        Spacer(modifier = Modifier.height(12.dp))
        // The name of a new dish is the reward, so it waits until the pot is done.
        val nameOnFire = { id: String -> viewModel.nameWhileCooking(id, knownDishes) }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CookingSlotCard("Fire 1", session0, nameOnFire, Modifier.weight(1f))
            CookingSlotCard("Fire 2", session1, nameOnFire, Modifier.weight(1f))
        }

        val current = pot ?: return@Column
        KitchenHeading("Dishes you know")
        ChoiceChips(
            options = knownDishes,
            label = { it.name },
            isSelected = { (current.guess as? PotGuess.Known)?.dish == it },
            onSelect = viewModel::chooseDish
        )
        KitchenHeading("Lead with")
        ChoiceChips(
            options = viewModel.leads,
            label = { it.name },
            isSelected = { it.id == current.choice.lead },
            onSelect = { viewModel.chooseLead(it.id) }
        )
        KitchenHeading("Add a staple")
        ChoiceChips(
            options = viewModel.staples,
            label = { it.name },
            isSelected = { it.id == current.choice.staple },
            onSelect = { viewModel.chooseStaple(it.id) }
        )
        Spacer(modifier = Modifier.height(16.dp))
        PotCard(
            pot = current,
            hasFreeFire = session0 == null || session1 == null,
            ingredientName = viewModel::ingredientName,
            onGrade = viewModel::chooseGrade,
            onCook = { viewModel.startCooking() },
            onCookWithCare = { viewModel.startCooking(withCare = true) }
        )
    }
}

@Composable
private fun KitchenHeading(text: String) {
    Spacer(modifier = Modifier.height(16.dp))
    Text(text, style = MaterialTheme.typography.titleSmall)
    Spacer(modifier = Modifier.height(4.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceChips(
    options: List<T>,
    label: (T) -> String,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = isSelected(option),
                onClick = { onSelect(option) },
                label = { Text(label(option)) }
            )
        }
    }
}

@Composable
private fun PotCard(
    pot: PotState,
    hasFreeFire: Boolean,
    ingredientName: (String) -> String,
    onGrade: (String, Grade) -> Unit,
    onCook: () -> Unit,
    onCookWithCare: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            PotGuessText(pot.guess)
            Spacer(modifier = Modifier.height(8.dp))
            pot.lines.forEach { line ->
                PotLineRow(line, ingredientName(line.id), onGrade = { onGrade(line.id, it) })
            }
            Text(
                "${ingredientName(pot.choice.staple)}, always in stock",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (pot.hasEverything) PotQualityRow(pot)
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onCook,
                enabled = pot.hasEverything && hasFreeFire,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    when {
                        !pot.hasEverything -> "Not enough ingredients"
                        !hasFreeFire -> "Both fires are busy"
                        else -> "Cook $SERVINGS_PER_POT servings"
                    }
                )
            }
            CareSection(pot, isEnabled = pot.hasEverything && hasFreeFire, onCookWithCare)
        }
    }
}

@Composable
private fun CareSection(pot: PotState, isEnabled: Boolean, onCookWithCare: () -> Unit) {
    if (pot.canCookWithCare && pot.hasEverything) {
        OutlinedButton(onClick = onCookWithCare, enabled = isEnabled, modifier = Modifier.fillMaxWidth()) {
            Text("Cook with care: ${pot.practice}% chance of ${oneBetter(pot.quality.grade).displayName}")
        }
    }
    Text(
        if (pot.practice == 0) "Practice: none yet. Feed the hungry guest at the inn to build some."
        else "Practice: ${pot.practice}%. Cooking with care uses all of it, whether it works or not.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun PotGuessText(guess: PotGuess) {
    val (title, text) = when (guess) {
        is PotGuess.Known -> guess.dish.name to guess.dish.description
        is PotGuess.Plain -> guess.supper.name to (guess.hint ?: guess.supper.description)
        PotGuess.Untried -> "Something new" to "You haven't tried this yet. At worst it makes something plain."
    }
    Text(title, style = MaterialTheme.typography.titleSmall)
    Text(text, style = MaterialTheme.typography.bodySmall)
    val dish = when (guess) {
        is PotGuess.Known -> guess.dish
        is PotGuess.Plain -> guess.supper
        PotGuess.Untried -> return
    }
    Text(
        dishEffect(dish),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

/** "Raises Might". The amount depends on quality, so it's shown on the finished plate. */
internal fun dishEffect(dish: Recipe): String =
    if (dish.hazardEffect == COLD) "Keeps out the cold"
    else if (dish.boosts.isEmpty()) "" else "Raises " + dish.boosts.joinToString(" and ") { STAT_NAMES[it] ?: it }

@Composable
internal fun PotLineRow(line: PotLine, name: String, onGrade: (Grade) -> Unit) {
    Text(
        "$name  ${line.have}/${line.need}",
        style = MaterialTheme.typography.bodySmall,
        color = if (line.isEnough) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
    )
    if (line.choices.size > 1) {
        ChoiceChips(
            options = line.choices,
            label = { it.displayName },
            isSelected = { it == line.chosen },
            onSelect = onGrade
        )
    } else if (line.isEnough) {
        val chosen = line.chosen
        if (chosen != null) GradeBadge(chosen.ordinal)
        else Text("Mixed. Counts as the worst of them.", style = MaterialTheme.typography.labelSmall)
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun PotQualityRow(pot: PotState) {
    // Saying the exact quality of an untried pot would give away whether it's a real dish.
    if (pot.guess == PotGuess.Untried) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Will come out ", style = MaterialTheme.typography.labelMedium)
        GradeBadge(pot.quality.grade.ordinal)
        if (pot.quality.isCapped) {
            Text(
                "  Your cooking level holds this back",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CookingSlotCard(
    label: String,
    session: CookingSession?,
    recipeName: (String) -> String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (session != null) MaterialTheme.colorScheme.secondaryContainer
                             else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (session == null) {
                Text(
                    "Open",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }
            var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(session.startedAtMs) {
                while (true) { now = System.currentTimeMillis(); delay(1000L) }
            }
            Text(recipeName(session.recipeId), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            Text(
                formatMs(maxOf(0L, session.startedAtMs + session.durationMs - now)),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun KitchenXpBar(level: Int, earned: Int, needed: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Cooking lv$level",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(80.dp)
        )
        LinearProgressIndicator(
            progress = { earned.toFloat() / needed.toFloat().coerceAtLeast(1f) },
            modifier = Modifier.weight(1f).height(6.dp)
        )
        Text(
            "  $earned/$needed",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
