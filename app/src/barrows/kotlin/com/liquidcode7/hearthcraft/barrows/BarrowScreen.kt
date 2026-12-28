package com.liquidcode7.hearthcraft.barrows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.ui.screen.BattleView
import com.liquidcode7.hearthcraft.ui.screen.SCREEN_EDGE
import kotlinx.coroutines.delay

private val LEVELS = 5..10
private val STORY_TOP = 24.dp       // the words sit high, so the picture shows below them

@Composable
internal fun BarrowScreen(barrows: BarrowViewModel, onDarkHour: (Boolean) -> Unit) {
    val state by barrows.state.collectAsState()
    val trip = state.trip
    val fought = state.fought
    val members = barrows.members(state.setup)
    val reading = state.reading
    when {
        reading != null -> StoryPage(reading, barrows::readOn)
        trip == null -> SetupScreen(state.setup, barrows::change, barrows::setOut)
        fought == null -> {
            val chance by barrows.chance.collectAsState()
            // Each fire opens at its first step.
            key(trip.barrow) { CampScreen(state, trip, barrows.barrows, barrows.dishes, members, chance, barrows.readAgain(trip)?.let { page -> { barrows.read(page) } }, barrows::change, barrows::goIn, barrows::goHome) }
        }
        state.isWatching -> {
            LaunchedEffect(fought.startedAtMs) {
                delay(fought.startedAtMs + fought.lengthMs - System.currentTimeMillis())
                barrows.stopWatching()
            }
            val barrow = barrows.barrows[trip.barrow]
            BattleView(
                missionName = barrow.name, stage = barrow.stages.first(), startedAtMs = fought.startedAtMs, durationMs = fought.lengthMs,
                ticks = fought.ticks, members = members, coldIds = barrows.coldIds(trip), inspirationName = barrows::inspirationName, chargeLine = "",
                onDarkHour = onDarkHour, onStopWatching = barrows::stopWatching, stopLabel = "Skip to the end"
            )
        }
        else -> ResultScreen(barrows.barrows[trip.barrow], fought, trip, members, isLast = trip.barrow == barrows.barrows.lastIndex, barrows.story, barrows::watchAgain, barrows::toTheFire, barrows::goHome)
    }
}

/** A few words on their own, before going on. */
@Composable
private fun StoryPage(page: Reading, onReadOn: () -> Unit) {
    Page(buttons = { Button(onClick = onReadOn, modifier = Modifier.fillMaxWidth()) { Text("Go on") } }) {
        Text(page.title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = STORY_TOP))
        Text(page.words, style = MaterialTheme.typography.titleLarge)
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
private fun SetupScreen(setup: Setup, onChange: (Setup) -> Unit, onSetOut: () -> Unit) {
    Page(buttons = { Button(onClick = onSetOut, modifier = Modifier.fillMaxWidth()) { Text("Set out") } }) {
        Text("The Barrow-downs", style = MaterialTheme.typography.headlineMedium)
        Text("Three fights in one barrow, with a campfire between them. This is a test, so everything is free.", style = MaterialTheme.typography.bodyMedium)
        Choice("Company level", LEVELS.toList(), setup.level, { "$it" }) { onChange(setup.copy(level = it)) }
        Choice("How good the food is", Grade.entries.drop(1), setup.grade, { it.displayName }) { onChange(setup.copy(grade = it)) }
        Choice("Fighter", listOf("ranged", "melee"), setup.fighterBuild, { if (it == "ranged") "Mira, with a bow" else "Melee" }) { onChange(setup.copy(fighterBuild = it)) }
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

/** "+10 Might" */
internal fun effectOf(dish: Recipe, grade: Grade): String = dish.boosts.joinToString(", ") { "+${dish.points[grade.ordinal]} ${STAT_NAMES[it] ?: it}" }
