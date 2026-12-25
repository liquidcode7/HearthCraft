package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.model.FINDS_TO_FINISH
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.ui.util.formatMs
import com.liquidcode7.hearthcraft.ui.viewmodel.FieldPageDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PartOfDayDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PlaceDetail
import kotlinx.coroutines.delay

/** Plan the day: a place for the morning, noon and evening, each with its own weather. */
@Composable
fun OutingTab(
    day: List<PartOfDayDetail>,
    outing: GatheringSession?,
    minutesPerStop: Int,
    routeOf: (GatheringSession) -> String,
    showKitchenNudge: Boolean,
    onPlan: (partOfDay: Int, placeId: String?) -> Unit,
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

        val stops = day.count { it.chosen != null }
        Button(onClick = onSetOut, enabled = stops > 0, modifier = Modifier.fillMaxWidth()) {
            Text(if (stops > 0) "Set out: ${stops * minutesPerStop} minutes" else "Pick somewhere to go")
        }
    }
}

@Composable
fun FieldBookTab(pages: List<FieldPageDetail>) {
    ScrollingColumn {
        if (pages.isEmpty()) {
            Text(
                "Cael has lent you the back half of a very old journal. It's blank. Go somewhere, and write down what you find.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        pages.forEach { FieldPageCard(it) }
    }
}

@Composable
internal fun ScrollingColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

@Composable
private fun PartOfDayCard(part: PartOfDayDetail, onChoose: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${part.name}: ${part.weatherName.lowercase()}", style = MaterialTheme.typography.titleSmall)
                Text(
                    part.weatherNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (part.chosen != null) {
                    Text(part.chosen.name, style = MaterialTheme.typography.bodyMedium)
                    ExpectedFind(part.chosen)
                }
            }
            OutlinedButton(onClick = onChoose) { Text(if (part.chosen == null) "Choose" else "Change") }
        }
    }
}

@Composable
private fun PlaceDialog(partOfDay: PartOfDayDetail, onChoose: (String?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${partOfDay.name}: ${partOfDay.weatherName.lowercase()}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                partOfDay.places.forEach { place ->
                    TextButton(onClick = { onChoose(place.placeId) }, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(place.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                place.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ExpectedFind(place)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onChoose(null) }) { Text("Go nowhere") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ExpectedFind(place: PlaceDetail) {
    Text(
        whatToExpect(place),
        style = MaterialTheme.typography.labelMedium,
        color = if (place.isAtItsBest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun OutingCard(outing: GatheringSession, route: String, onCollect: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(outing.startedAtMs) { while (true) { now = System.currentTimeMillis(); delay(1000L) } }
    val remaining = outing.startedAtMs + outing.durationMs - now

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(route, style = MaterialTheme.typography.titleSmall)
            when {
                outing.pendingResultJson != null ->
                    Button(onClick = onCollect, modifier = Modifier.fillMaxWidth()) { Text("See what you found") }
                remaining <= 0L -> Text("Nearly home.", style = MaterialTheme.typography.bodyMedium)
                else -> Text("Home in ${formatMs(remaining)}", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

private fun whatToExpect(place: PlaceDetail): String {
    if (place.digNote != null) return place.digNote
    if (place.findName == null) return "You haven't been here yet."
    if (place.quality == null) return "${place.findName}. You don't know its weather yet."
    val weather = if (place.isAtItsBest) "At its best." else "Best: ${place.bestWeatherName?.lowercase()}."
    val canBeBetter = place.betterPercent > 0 && place.quality != Grade.PRISTINE
    val chance = if (canBeBetter) " ${place.betterPercent}% chance of better." else ""
    return "${place.quality.displayName} ${place.findName}. $weather$chance"
}

@Composable
private fun FieldPageCard(page: FieldPageDetail) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(page.ingredientName, style = MaterialTheme.typography.titleMedium)
            page.lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (page.linesLeft > 0) {
                Text(
                    "There's more to learn here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                if (page.isComplete) "Page finished. You know it as well as anyone living."
                else "Found at its best: ${page.bestFinds} of $FINDS_TO_FINISH",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun KitchenNudge(onDismiss: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "You've found something to cook. Head to the Kitchen and see what you can make.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) { Text("Got it") }
        }
    }
}
