package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.model.COLD
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.SERVINGS_PER_POT
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.KitchenViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PotGuess
import com.liquidcode7.hearthcraft.ui.viewmodel.PotLine
import com.liquidcode7.hearthcraft.ui.viewmodel.PotState
import com.liquidcode7.hearthcraft.ui.viewmodel.oneBetter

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

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) { ScreenTitle("Kitchen") }
                TextButton(onClick = onViewRecipes) { Text("Recipes") }
                TextButton(onClick = onViewPantry) { Text("Pantry") }
            }
            SkillBar("Cooking", cookingXp.level, cookingXp.earned, cookingXp.needed)
            // The name of a new dish is the reward, so it waits until the pot is done.
            val nameOnFire = { id: String -> viewModel.nameWhileCooking(id, knownDishes) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Fire("Fire 1", session0, nameOnFire, Modifier.weight(1f))
                Fire("Fire 2", session1, nameOnFire, Modifier.weight(1f))
            }

            val current = pot ?: return@Column
            ChoiceChips(
                options = knownDishes,
                label = { it.name },
                isSelected = { (current.guess as? PotGuess.Known)?.dish == it },
                onSelect = viewModel::chooseDish
            )
            PotGuessText(current.guess)
            PotFromAbove(current, viewModel::ingredientName, viewModel::chooseGrade, Modifier.align(Alignment.CenterHorizontally))
            LabeledChips("Lead with") {
                ChoiceChips(
                    options = viewModel.leads,
                    label = { it.name },
                    isSelected = { it.id == current.choice.lead },
                    onSelect = { viewModel.chooseLead(it.id) }
                )
            }
            LabeledChips("Add a staple") {
                ChoiceChips(
                    options = viewModel.staples,
                    label = { it.name },
                    isSelected = { it.id == current.choice.staple },
                    onSelect = { viewModel.chooseStaple(it.id) }
                )
            }
        }
        pot?.let {
            CookBar(
                pot = it,
                hasFreeFire = session0 == null || session1 == null,
                onCook = { viewModel.startCooking() },
                onCookWithCare = { viewModel.startCooking(withCare = true) }
            )
        }
    }
}

@Composable
private fun LabeledChips(label: String, chips: @Composable () -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Sage)
        chips()
    }
}

/** A row that slides sideways, so a long list doesn't push the pot off the screen. */
@Composable
private fun <T> ChoiceChips(
    options: List<T>,
    label: (T) -> String,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit
) {
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = isSelected(option),
                onClick = { onSelect(option) },
                label = { Text(label(option), style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

/** Looking down into the pot: the lead in the middle, the rest around it, and the staple at the bottom. */
@Composable
private fun PotFromAbove(pot: PotState, ingredientName: (String) -> String, onGrade: (String, Grade) -> Unit, modifier: Modifier) {
    var choosing by remember { mutableStateOf<String?>(null) }
    pot.lines.find { it.id == choosing }?.let { line ->
        QualityDialog(ingredientName(line.id), line, onChoose = { onGrade(line.id, it); choosing = null }, onDismiss = { choosing = null })
    }
    val around = listOf(Alignment.TopCenter, Alignment.CenterStart, Alignment.CenterEnd)
    Ring(fraction = 0f, color = Brass, size = 288.dp, stroke = 9.dp, modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 22.dp)) {
            val (lead, rest) = pot.lines.partition { it.id == pot.choice.lead }
            lead.forEach { InPot(it, ingredientName(it.id), isLead = true, Modifier.align(Alignment.Center)) { choosing = it.id } }
            rest.zip(around).forEach { (line, spot) ->
                InPot(line, ingredientName(line.id), isLead = false, Modifier.align(spot)) { choosing = line.id }
            }
            Column(modifier = Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(ingredientName(pot.choice.staple), style = MaterialTheme.typography.labelLarge)
                Text("always in stock", style = MaterialTheme.typography.labelSmall, color = Sage)
            }
        }
    }
    if (pot.lines.any { it.choices.size > 1 }) {
        Text("Tap an ingredient to choose its quality.", style = MaterialTheme.typography.labelSmall, color = Sage, modifier = modifier)
    }
}

@Composable
private fun InPot(line: PotLine, name: String, isLead: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.width(90.dp).clip(RoundedCornerShape(8.dp)).clickable(enabled = line.choices.size > 1, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            name, textAlign = TextAlign.Center,
            style = if (isLead) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
            color = if (isLead) Brass else MaterialTheme.colorScheme.onSurface
        )
        Text(
            "${line.need} of ${line.have}", style = MaterialTheme.typography.labelSmall,
            color = if (line.isEnough) Sage else Danger
        )
        if (line.isEnough) line.chosen?.let { GradeBadge(it.ordinal) } ?: Text("Mixed", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun QualityDialog(name: String, line: PotLine, onChoose: (Grade) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(name) },
        text = {
            Column {
                line.choices.forEach { grade ->
                    Entry(onClick = { onChoose(grade) }) {
                        Row(modifier = Modifier.padding(vertical = 12.dp)) {
                            GradeBadge(grade.ordinal)
                            Spacer(Modifier.weight(1f))
                            if (grade == line.chosen) Text("In the pot", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** How it will come out, and the button. It stays put while the rest scrolls. */
@Composable
private fun CookBar(pot: PotState, hasFreeFire: Boolean, onCook: () -> Unit, onCookWithCare: () -> Unit) {
    val isReady = pot.hasEverything && hasFreeFire
    Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PotQualityRow(pot)
        Button(onClick = onCook, enabled = isReady, modifier = Modifier.fillMaxWidth()) {
            Text(
                when {
                    !pot.hasEverything -> "Not enough ingredients"
                    !hasFreeFire -> "Both fires are busy"
                    else -> "Cook $SERVINGS_PER_POT servings"
                }
            )
        }
        if (pot.canCookWithCare && pot.hasEverything) {
            OutlinedButton(onClick = onCookWithCare, enabled = isReady, modifier = Modifier.fillMaxWidth()) {
                Text("Cook with care: ${pot.practice}% chance of ${oneBetter(pot.quality.grade).displayName}")
            }
        }
        Text(
            if (pot.practice == 0) "Practice: none yet. Feed the hungry guest at the inn to build some."
            else "Practice: ${pot.practice}%. Cooking with care uses all of it, whether it works or not.",
            style = MaterialTheme.typography.labelSmall, color = Sage
        )
    }
}

@Composable
private fun PotGuessText(guess: PotGuess) {
    val (title, text) = when (guess) {
        is PotGuess.Known -> guess.dish.name to guess.dish.description
        is PotGuess.Plain -> guess.supper.name to (guess.hint ?: guess.supper.description)
        PotGuess.Untried -> "Something new" to "You haven't tried this yet. At worst it makes something plain."
    }
    val dish = when (guess) {
        is PotGuess.Known -> guess.dish
        is PotGuess.Plain -> guess.supper
        PotGuess.Untried -> null
    }
    Column {
        Row {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).alignByBaseline())
            if (dish != null) Text(dishEffect(dish), style = MaterialTheme.typography.labelMedium, color = Brass, modifier = Modifier.alignByBaseline())
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = Sage)
    }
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
    if (pot.guess == PotGuess.Untried || !pot.hasEverything) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Will come out ", style = MaterialTheme.typography.bodySmall)
        GradeBadge(pot.quality.grade.ordinal)
        if (pot.quality.isCapped) Text("  Your cooking level holds this back", style = MaterialTheme.typography.labelSmall, color = Sage)
    }
}

@Composable
private fun Fire(label: String, session: CookingSession?, recipeName: (String) -> String, modifier: Modifier = Modifier) {
    val now = rememberNow()
    val left = session?.let { (it.startedAtMs + it.durationMs - now).coerceAtLeast(0L) } ?: 0L
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Ring(
            fraction = if (session == null) 0f else 1f - left.toFloat() / session.durationMs.coerceAtLeast(1L),
            color = Brass, size = 56.dp, stroke = 5.dp
        ) { Text(if (session == null) "Free" else clock(left), style = MaterialTheme.typography.labelMedium) }
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Sage)
            if (session != null) Text(recipeName(session.recipeId), style = MaterialTheme.typography.labelMedium, maxLines = 2)
        }
    }
}
