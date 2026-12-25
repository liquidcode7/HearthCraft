package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.model.FINDS_TO_FINISH
import com.liquidcode7.hearthcraft.ui.util.formatMs
import com.liquidcode7.hearthcraft.ui.viewmodel.FieldPageDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PlaceDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.WeatherDetail
import kotlinx.coroutines.delay

/** The weather, and where to go in it. */
@Composable
fun OutingTab(
    weather: WeatherDetail?,
    places: List<PlaceDetail>,
    outing: GatheringSession?,
    outingMinutes: Int,
    placeName: (String) -> String,
    showKitchenNudge: Boolean,
    onGo: (String) -> Unit,
    onCollect: () -> Unit,
    onDismissNudge: () -> Unit
) {
    ScrollingColumn {
        if (weather != null) WeatherCard(weather)
        if (outing != null) OutingCard(outing, placeName(outing.placeId), onCollect)
        if (showKitchenNudge) KitchenNudge(onDismissNudge)
        Text(
            "Pick a place. A trip takes $outingMinutes minutes and always brings something home. The weather changes when you get back.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        places.forEach { PlaceCard(it, canGo = outing == null, onGo = { onGo(it.placeId) }) }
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
private fun ScrollingColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

@Composable
private fun WeatherCard(weather: WeatherDetail) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Today: ${weather.now}", style = MaterialTheme.typography.titleMedium)
            Text(weather.note, style = MaterialTheme.typography.bodySmall)
            Text("Next: ${weather.next}", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun OutingCard(outing: GatheringSession, placeName: String, onCollect: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(outing.startedAtMs) { while (true) { now = System.currentTimeMillis(); delay(1000L) } }
    val remaining = outing.startedAtMs + outing.durationMs - now

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(placeName, style = MaterialTheme.typography.titleSmall)
            when {
                outing.pendingResultJson != null ->
                    Button(onClick = onCollect, modifier = Modifier.fillMaxWidth()) { Text("See what you found") }
                remaining <= 0L -> Text("Nearly home.", style = MaterialTheme.typography.bodyMedium)
                else -> Text("Home in ${formatMs(remaining)}", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

@Composable
private fun PlaceCard(place: PlaceDetail, canGo: Boolean, onGo: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(place.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    place.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    whatToExpect(place),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (place.isAtItsBest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
            OutlinedButton(onClick = onGo, enabled = canGo) { Text("Go") }
        }
    }
}

private fun whatToExpect(place: PlaceDetail): String = when {
    place.findName == null -> "You haven't been here yet."
    place.quality == null -> "${place.findName}. You don't know its weather yet."
    place.isAtItsBest -> "${place.quality.displayName} ${place.findName}. At its best today."
    else -> "${place.quality.displayName} ${place.findName} today. Best: ${place.bestWeatherName?.lowercase()}."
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
