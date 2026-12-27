package com.liquidcode7.hearthcraft.barrows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.ui.screen.BattleView
import com.liquidcode7.hearthcraft.ui.screen.SCREEN_EDGE
import com.liquidcode7.hearthcraft.ui.theme.Sage
import kotlinx.coroutines.delay

private val LEVELS = 5..10

@Composable
internal fun BarrowScreen(barrows: BarrowViewModel, onDarkHour: (Boolean) -> Unit) {
    val state by barrows.state.collectAsState()
    val trip = state.trip
    val fought = state.fought
    val members = barrows.members(state.setup)
    when {
        trip == null -> SetupScreen(state.setup, barrows.meals, barrows::change, barrows::setOut)
        fought == null -> {
            val chance by barrows.chance.collectAsState()
            // Each fire opens at its first step.
            key(trip.barrow) { CampScreen(state, trip, barrows.barrows, members, chance, barrows::change, barrows::goIn, barrows::goHome) }
        }
        state.isWatching -> {
            LaunchedEffect(fought.startedAtMs) {
                delay(fought.startedAtMs + fought.lengthMs - System.currentTimeMillis())
                barrows.stopWatching()
            }
            val barrow = barrows.barrows[trip.barrow]
            BattleView(
                missionName = barrow.name, stage = barrow.stages.first(), startedAtMs = fought.startedAtMs, durationMs = fought.lengthMs,
                ticks = fought.ticks, members = members, coldIds = emptySet(), inspirationName = barrows::inspirationName, chargeLine = "",
                onDarkHour = onDarkHour, onStopWatching = barrows::stopWatching, stopLabel = "Skip to the end"
            )
        }
        else -> ResultScreen(barrows.barrows[trip.barrow], fought, members, isLast = trip.barrow == barrows.barrows.lastIndex, barrows::watchAgain, barrows::toTheFire, barrows::goHome)
    }
}

/** Buttons that stay put under whatever scrolls. */
@Composable
internal fun Page(buttons: @Composable () -> Unit, content: @Composable () -> Unit) {
    Column {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) { content() }
        Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { buttons() }
    }
}

@Composable
private fun SetupScreen(setup: Setup, meals: List<Meal>, onChange: (Setup) -> Unit, onSetOut: () -> Unit) {
    Page(buttons = { Button(onClick = onSetOut, modifier = Modifier.fillMaxWidth()) { Text("Set out") } }) {
        Text("The Barrow-downs", style = MaterialTheme.typography.headlineMedium)
        Text("Three barrows in a row, with a fire between them. This is a test, so everything is free.", style = MaterialTheme.typography.bodyMedium)
        Choice("Company level", LEVELS.toList(), setup.level, { "$it" }) { onChange(setup.copy(level = it)) }
        Choice("How good the food is", Grade.entries.drop(1), setup.grade, { it.displayName }) { onChange(setup.copy(grade = it)) }
        Choice("Fighter", listOf("ranged", "melee"), setup.fighterBuild, { if (it == "ranged") "Mira, with a bow" else "Melee" }) { onChange(setup.copy(fighterBuild = it)) }

        Text("The pack", style = MaterialTheme.typography.headlineSmall)
        Text("It has to last the whole trip. Take up to $MOST_OF_EACH_MEAL of each meal. One is used up when someone eats it, and the rest come home.", style = MaterialTheme.typography.bodyMedium)
        meals.forEach { meal ->
            Count(meal.name, effectOf(meal, setup.grade), setup.pack[meal] ?: 0, MOST_OF_EACH_MEAL) { onChange(setup.copy(pack = setup.pack + (meal to it))) }
        }
        Count("Poultice", "Heals one person completely, at a fire", setup.poultices, MOST_POULTICES) { onChange(setup.copy(poultices = it)) }
    }
}

@Composable
private fun Count(name: String, effect: String, count: Int, most: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.labelLarge)
            Text(effect, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        OutlinedButton(onClick = { onChange(count - 1) }, enabled = count > 0) { Text("−") }
        Text("$count", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = { onChange(count + 1) }, enabled = count < most) { Text("+") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choice(title: String, options: List<T>, picked: T, label: (T) -> String, onPick: (T) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { FilterChip(selected = it == picked, onClick = { onPick(it) }, label = { Text(label(it), style = MaterialTheme.typography.labelLarge) }) }
        }
    }
}

/** "+10 Might", or what athelas does. */
internal fun effectOf(meal: Meal, grade: Grade): String =
    if (meal.hasAthelas) "Their weapon hurts the dead in full"
    else meal.recipe.boosts.joinToString(", ") { "+${meal.recipe.points[grade.ordinal]} ${STAT_NAMES[it] ?: it}" }
