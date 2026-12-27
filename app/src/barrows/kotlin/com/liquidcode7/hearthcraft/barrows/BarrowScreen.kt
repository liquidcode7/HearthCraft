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
            // Each fire opens at the top, with nobody's meals open.
            key(trip.barrow) { CampScreen(state, trip, barrows.barrows[trip.barrow], members, barrows.meals, chance, barrows::change, barrows::goIn, barrows::goHome) }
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
        Text("A test. Three barrows in a row, with a fire between them. Pick anything you like here, then choose meals on the next screen.", style = MaterialTheme.typography.bodyMedium)
        Choice("Company level", LEVELS.toList(), setup.level, { "$it" }) { onChange(setup.copy(level = it)) }
        Choice("How good the food is", Grade.entries.drop(1), setup.grade, { it.displayName }) { onChange(setup.copy(grade = it)) }
        Choice("Fighter", listOf("ranged", "melee"), setup.fighterBuild, { if (it == "ranged") "Mira, with a bow" else "Melee" }) { onChange(setup.copy(fighterBuild = it)) }
        Choice("Cael smokes the new pipe-weed", listOf(true, false), setup.hasPipeWeed, { if (it) "Yes" else "No" }) { onChange(setup.copy(hasPipeWeed = it)) }
        Text("It gives him some mana back in each fight, once he's below half.", style = MaterialTheme.typography.bodySmall, color = Sage)
        Choice("Poultices to pack", (0..MOST_POULTICES).toList(), setup.poultices, { "$it" }) { onChange(setup.copy(poultices = it)) }
        Text("Each one heals one person completely at a fire.", style = MaterialTheme.typography.bodySmall, color = Sage)

        Text("Spare meals to pack: ${setup.spares.size} of $MOST_SPARES", style = MaterialTheme.typography.titleSmall)
        Text("At a fire, a new meal replaces the one they had.", style = MaterialTheme.typography.bodySmall, color = Sage)
        meals.forEach { meal ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(meal.name, style = MaterialTheme.typography.labelLarge)
                    Text(effectOf(meal, setup.grade), style = MaterialTheme.typography.bodySmall, color = Sage)
                }
                OutlinedButton(onClick = { onChange(setup.copy(spares = setup.spares - meal)) }, enabled = meal in setup.spares) { Text("−") }
                Text("${setup.spares.count { it == meal }}", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { onChange(setup.copy(spares = setup.spares + meal)) }, enabled = setup.spares.size < MOST_SPARES) { Text("+") }
            }
        }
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
