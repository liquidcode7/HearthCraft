package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.viewmodel.PartOfDayDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PlaceDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.StopPlan

/** Plan the day: a place for the morning, noon and evening, each with its own weather. */
@Composable
fun OutingTab(
    day: List<PartOfDayDetail>,
    outing: GatheringSession?,
    minutesPerStop: Int,
    routeOf: (GatheringSession) -> String,
    showKitchenNudge: Boolean,
    onPlan: (partOfDay: Int, stop: StopPlan?) -> Unit,
    onSetOut: () -> Unit,
    onCollect: () -> Unit,
    onDismissNudge: () -> Unit
) {
    var choosingFor by remember { mutableStateOf<Int?>(null) }
    choosingFor?.let { part ->
        val partOfDay = day.getOrNull(part) ?: return@let
        PlaceDialog(
            partOfDay = partOfDay,
            onChoose = { onPlan(part, it); choosingFor = null },
            onDismiss = { choosingFor = null }
        )
    }

    ScrollingColumn {
        if (showKitchenNudge) KitchenNudge(onDismissNudge)
        if (outing != null) {
            OutingCard(outing, routeOf(outing), onCollect)
            return@ScrollingColumn
        }
        Text("Plan your day", style = MaterialTheme.typography.titleMedium)
        Text(
            "Each stop takes $minutesPerStop minutes. Skip any you like.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        day.forEachIndexed { part, detail -> PartOfDayCard(detail, onChoose = { choosingFor = part }) }

        val stops = day.count { it.chosenName != null }
        Button(onClick = onSetOut, enabled = stops > 0, modifier = Modifier.fillMaxWidth()) {
            Text(if (stops > 0) "Set out: ${stops * minutesPerStop} minutes" else "Pick somewhere to go")
        }
    }
}

@Composable
internal fun ScrollingColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

@Composable
private fun PartOfDayCard(part: PartOfDayDetail, onChoose: () -> Unit) {
    Entry {
        Row(modifier = Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${part.name}: ${part.weatherName.lowercase()}", style = MaterialTheme.typography.titleSmall)
                Text(
                    part.weatherNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (part.chosenName != null) {
                    Text(part.chosenName, style = MaterialTheme.typography.bodyMedium)
                    Text(part.chosenNote, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            OutlinedButton(onClick = onChoose) { Text(if (part.chosenName == null) "Choose" else "Change") }
        }
    }
}

/** Where to go: something to gather from a place they know, or a way to explore. */
@Composable
private fun PlaceDialog(partOfDay: PartOfDayDetail, onChoose: (StopPlan?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${partOfDay.name}: ${partOfDay.weatherName.lowercase()}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Gather", style = MaterialTheme.typography.titleMedium)
                partOfDay.places.forEach { place -> PlaceChoice(place) { onChoose(StopPlan(place.placeId, it)) } }
                if (partOfDay.directions.isNotEmpty()) Text("Explore", style = MaterialTheme.typography.titleMedium)
                partOfDay.directions.forEach { way ->
                    Column {
                        SmallText(way.note)
                        OutlinedButton(onClick = { onChoose(StopPlan(way.id)) }, modifier = Modifier.fillMaxWidth()) { Text(way.name) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onChoose(null) }) { Text("Go nowhere") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PlaceChoice(place: PlaceDetail, onGoFor: (String) -> Unit) {
    Column {
        Text(place.name, style = MaterialTheme.typography.titleSmall)
        SmallText(place.note)
        Text(
            when {
                place.isAtItsBest -> "At its best now: one more surprise."
                place.bestWeatherName != null -> "Best: ${place.bestWeatherName.lowercase()}."
                else -> "You don't know its weather yet."
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (place.isAtItsBest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            place.targets.forEach { OutlinedButton(onClick = { onGoFor(it.ingredientId) }) { Text(it.name) } }
        }
    }
}

@Composable
private fun SmallText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun OutingCard(outing: GatheringSession, route: String, onCollect: () -> Unit) {
    val now = rememberNow()
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val isBack = outing.pendingResultJson != null
        TimerRing(if (isBack) "Home again" else "Out gathering", "until home", outing.startedAtMs, outing.durationMs, Good)
        Text(route, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (isBack) Button(onClick = onCollect, modifier = Modifier.fillMaxWidth()) { Text("See what you found") }
        else if (now >= outing.startedAtMs + outing.durationMs) Text("Nearly home.", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun KitchenNudge(onDismiss: () -> Unit) {
    Entry {
        Row(modifier = Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "You've found something to cook. Head to the Kitchen and see what you can make.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) { Text("Got it") }
        }
    }
}
