package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.SERVINGS_PER_POT
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BookEntry
import com.liquidcode7.hearthcraft.ui.viewmodel.KitchenViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PotLine
import com.liquidcode7.hearthcraft.ui.viewmodel.PotState
import com.liquidcode7.hearthcraft.ui.viewmodel.oneBetter

private const val SHORT_ALPHA = 0.55f   // dim enough to skip past, clear enough to read

/** The book of dishes. Tapping one slides its panel up over the list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitchenScreen(onViewPantry: () -> Unit, viewModel: KitchenViewModel = hiltViewModel()) {
    val session0 by viewModel.session0.collectAsState()
    val session1 by viewModel.session1.collectAsState()
    val pot by viewModel.pot.collectAsState()

    KitchenBookPage(viewModel, session0, session1, onViewPantry)
    pot?.let {
        ModalBottomSheet(
            onDismissRequest = viewModel::close,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = DoorRaised
        ) {
            DishPanel(it, viewModel, hasFreeFire = session0 == null || session1 == null)
        }
    }
}

@Composable
private fun KitchenBookPage(viewModel: KitchenViewModel, session0: CookingSession?, session1: CookingSession?, onViewPantry: () -> Unit) {
    val cookingXp by viewModel.cookingXpProgress.collectAsState()
    val knownIds by viewModel.knownIds.collectAsState()
    val book by viewModel.book.collectAsState()
    val (known, gaps) = book.partition { it.isKnown }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) { ScreenTitle("Kitchen") }
            OutlinedButton(onClick = onViewPantry) { Text("Pantry") }
        }
        SkillBar("Cooking", cookingXp.level, cookingXp.earned, cookingXp.needed)
        Spacer(Modifier.height(12.dp))
        // The name of a new dish is the reward, so it waits until the pot is done.
        val nameOnFire = { id: String -> viewModel.nameWhileCooking(id, knownIds) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Fire("Fire 1", session0, nameOnFire, Modifier.weight(1f))
            Fire("Fire 2", session1, nameOnFire, Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Dishes you know")
        known.forEach { BookRow(it, viewModel::ingredientName, onOpen = { viewModel.open(it.dish) }) }
        if (gaps.isEmpty()) return@Column
        Spacer(Modifier.height(20.dp))
        SectionTitle("Recipes to work out")
        Text(
            "You know what goes in these, but not how to cook them. Work it out and the recipe is yours.",
            style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(bottom = 8.dp)
        )
        gaps.forEach { BookRow(it, viewModel::ingredientName, onOpen = { viewModel.open(it.dish) }) }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 6.dp))
}

/** One dish: its name, what it does, and what you have out of what it needs. Dim when you're short, but it still opens. */
@Composable
private fun BookRow(entry: BookEntry, ingredientName: (String) -> String, onOpen: () -> Unit) {
    val canMake = entry.pots > 0
    Entry(onClick = onOpen) {
        Row(modifier = Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).alpha(if (canMake) 1f else SHORT_ALPHA)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall)
                entry.effect?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = Brass) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    entry.lines.forEach { line ->
                        Text(
                            "${ingredientName(line.id)} ${line.have}/${line.need}",
                            style = MaterialTheme.typography.bodySmall, color = if (line.isEnough) Sage else Danger
                        )
                    }
                }
            }
            if (canMake) Text(
                if (entry.isKnown) "×${entry.pots}" else "?",
                style = MaterialTheme.typography.titleMedium, color = Brass, modifier = Modifier.padding(start = 12.dp)
            )
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Brass)
        }
    }
}

/** One dish: its clue and the cupboard if it's a mystery, then what goes in, then the button. */
@Composable
private fun DishPanel(pot: PotState, viewModel: KitchenViewModel, hasFreeFire: Boolean) {
    val entry = pot.entry
    Column {
        // Only takes the room it needs, so the button is never pushed off a small phone.
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE)) {
            Text(entry.title, style = MaterialTheme.typography.headlineMedium)
            entry.effect?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = Brass) }
            Text(if (entry.isKnown) entry.dish.description else entry.dish.hint, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            if (!entry.isKnown) {
                SectionTitle("How will you cook it?")
                Text(
                    "One of these turns it into a proper dish. They never run out.",
                    style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(bottom = 4.dp)
                )
                viewModel.staples.forEach { staple ->
                    StapleRow(
                        staple,
                        isPicked = staple.id == pot.staple,
                        failedAs = entry.plainName.takeIf { staple.id in pot.triedStaples },
                        onPick = { viewModel.chooseStaple(staple.id) }
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
            SectionTitle("What goes in")
            entry.lines.forEach { line ->
                PotLineRow(line, viewModel.ingredientName(line.id), onGrade = { viewModel.chooseGrade(line.id, it) })
            }
            if (entry.isKnown) Text(
                "${viewModel.ingredientName(entry.dish.staple.orEmpty())}, which never runs out",
                style = MaterialTheme.typography.bodySmall, color = Sage
            )
        }
        CookBar(
            pot = pot,
            hasFreeFire = hasFreeFire,
            onCook = { viewModel.startCooking() },
            onCookWithCare = { viewModel.startCooking(withCare = true) }
        )
    }
}

/** One way to cook it, named for what the cook does. One that failed says what it made, and can't be picked again. */
@Composable
private fun StapleRow(staple: Ingredient, isPicked: Boolean, failedAs: String?, onPick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    val colors = MaterialTheme.colorScheme
    val nameColor = when {
        isPicked -> colors.onSecondaryContainer
        failedAs != null -> Sage
        else -> colors.onSurface
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape)
            .background(if (isPicked) colors.secondaryContainer else colors.surface)
            .border(1.dp, DoorLine, shape)
            .clickable(enabled = failedAs == null, onClick = onPick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(staple.cooking, style = MaterialTheme.typography.labelLarge, color = nameColor)
            Text(if (failedAs == null) staple.notes else "You tried this. It made a $failedAs.", style = MaterialTheme.typography.bodySmall, color = if (isPicked) nameColor else Sage)
        }
    }
}

/** How it will come out, and the button. It stays put while the rest scrolls. */
@Composable
private fun CookBar(pot: PotState, hasFreeFire: Boolean, onCook: () -> Unit, onCookWithCare: () -> Unit) {
    val isReady = pot.hasEverything && hasFreeFire && pot.staple != null
    Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // The quality of an unknown dish would give away whether the guess is right.
        if (pot.entry.isKnown) PotQualityRow(pot) else Text(
            "A wrong guess still makes something plain to eat, one step lower in quality.",
            style = MaterialTheme.typography.labelSmall, color = Sage
        )
        Button(onClick = onCook, enabled = isReady, modifier = Modifier.fillMaxWidth()) {
            Text(
                when {
                    !pot.hasEverything -> "Not enough ingredients"
                    !hasFreeFire -> "Both fires are busy"
                    pot.staple == null -> "Choose how to cook it"
                    pot.entry.isKnown -> "Cook $SERVINGS_PER_POT servings"
                    else -> "Try it"
                }
            )
        }
        if (!pot.entry.isKnown) return@Column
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
private fun PotQualityRow(pot: PotState) {
    if (!pot.hasEverything) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Will come out ", style = MaterialTheme.typography.bodySmall)
        GradeBadge(pot.quality.grade.ordinal)
        if (pot.quality.isCapped) Text("  Your cooking level holds this back", style = MaterialTheme.typography.labelSmall, color = Sage)
    }
}

/** How much goes in, how much there is, and which quality to use. */
@Composable
internal fun PotLineRow(line: PotLine, name: String, onGrade: (Grade) -> Unit) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${line.need} $name", style = MaterialTheme.typography.bodyMedium)
            val chosen = line.chosen
            if (line.isEnough && line.choices.size <= 1 && chosen != null) GradeBadge(chosen.ordinal)
            Spacer(Modifier.weight(1f))
            Text("you have ${line.have}", style = MaterialTheme.typography.bodySmall, color = if (line.isEnough) Sage else Danger)
        }
        if (line.choices.size > 1) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.choices.forEach { grade ->
                    FilterChip(
                        selected = grade == line.chosen,
                        onClick = { onGrade(grade) },
                        label = { Text(grade.displayName, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        } else if (line.isEnough && line.chosen == null) {
            Text("Mixed. Counts as the worst of them.", style = MaterialTheme.typography.labelSmall, color = Sage)
        }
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
