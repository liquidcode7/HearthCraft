package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.model.Sight
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.ClosedSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.GatheringViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.KnownSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.MistySpot
import com.liquidcode7.hearthcraft.ui.viewmodel.SightSpot

/** The map. Tap somewhere to see what's there, and to go. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapTab(viewModel: GatheringViewModel, wanted: String?, onSetOut: () -> Unit, onCook: () -> Unit) {
    val spots by viewModel.spots.collectAsState()
    val outing by viewModel.forageSession.collectAsState()
    val showKitchenNudge by viewModel.showPostForageNudge.collectAsState()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    ScrollingColumn {
        outing?.let { OutingCard(it, viewModel.whereTo(it), onCollect = viewModel::collectForage) }
        if (showKitchenNudge) KitchenNudge(onCook = { viewModel.dismissPostForageNudge(); onCook() })
        if (outing == null) Text(
            when {
                wanted == null -> "Tap somewhere to go."
                spots.any { it is KnownSpot && it.isWanted } -> "${viewModel.ingredientName(wanted)}: you know a place."
                else -> "${viewModel.ingredientName(wanted)}: it's somewhere in the mist."
            },
            style = MaterialTheme.typography.titleSmall
        )
        BreeMap(spots, onOpen = { openId = it.id })
    }

    val open = spots.find { it.id == openId } ?: return
    ModalBottomSheet(
        onDismissRequest = { openId = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DoorRaised
    ) {
        fun go(goingFor: String = "", stay: Int = 1) {
            openId = null
            viewModel.setOut(open.id, goingFor, stay)
            onSetOut()
        }
        when (open) {
            is KnownSpot  -> KnownPanel(open, viewModel, wanted, isOut = outing != null, onGo = ::go)
            is MistySpot  -> MistyPanel(open, viewModel.minutesPerStop, isOut = outing != null, onGo = { go() })
            is SightSpot  -> Panel { SightPicture(open.sight) }
            is ClosedSpot -> Panel {
                Text(open.name, style = MaterialTheme.typography.headlineMedium)
                Text(open.place.note, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Panel(button: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    Column {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { content() }
        button()
    }
}

/** Somewhere they know: what's there, what they've learned, and how long to stay. */
@Composable
private fun KnownPanel(spot: KnownSpot, viewModel: GatheringViewModel, wanted: String?, isOut: Boolean, onGo: (goingFor: String, stay: Int) -> Unit) {
    val weathers by viewModel.weathers.collectAsState()
    var goingFor by rememberSaveable(spot.id) { mutableStateOf(wanted?.takeIf { spot.isWanted } ?: spot.targets.first().ingredientId) }
    var stay by rememberSaveable(spot.id) { mutableIntStateOf(1) }

    Panel(button = { GoButton("Gather here: ${stay * viewModel.minutesPerStop} minutes", isOut, onGo = { onGo(goingFor, stay) }) }) {
        Text(spot.name, style = MaterialTheme.typography.headlineMedium)
        Text(spot.place.note, style = MaterialTheme.typography.bodyMedium)
        spot.lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Sage) }
        if (spot.hasMoreToLearn) Text("There's more to learn here.", style = MaterialTheme.typography.bodySmall, color = Sage)

        Text("What will you look for?", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            spot.targets.forEach { Pick(it.name, isPicked = it.ingredientId == goingFor) { goingFor = it.ingredientId } }
        }

        Text("How long will you stay?", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            viewModel.stays.forEachIndexed { i, name -> Pick(name, isPicked = stay == i + 1) { stay = i + 1 } }
        }
        viewModel.partsOfDay.zip(weathers).take(stay).forEach { (part, weather) ->
            val isBest = weather.id == spot.bestWeather
            Text(
                "$part: ${weather.name.lowercase()}" + if (isBest) ". This place is at its best." else "",
                style = MaterialTheme.typography.bodySmall, color = if (isBest) Brass else Sage
            )
        }
        Text(
            spot.bestWeather?.let { "Best in: ${viewModel.weatherName(it).lowercase()}." } ?: "You don't know its best weather yet.",
            style = MaterialTheme.typography.bodySmall, color = Sage
        )
        val haul = viewModel.haul(spot, stay)
        Text("Brings home ${haul.wanted} ${viewModel.ingredientName(goingFor).lowercase()}, and ${haul.surprises} surprises.", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun MistyPanel(spot: MistySpot, minutes: Int, isOut: Boolean, onGo: () -> Unit) {
    Panel(button = { GoButton("Explore: $minutes minutes", isOut, onGo) }) {
        Text(spot.name, style = MaterialTheme.typography.headlineMedium)
        Text(spot.way.note, style = MaterialTheme.typography.bodyMedium)
        Text(
            if (spot.isPartway && spot.tripsLeft == 1) "The mist is thinner. One more trip should do it." else "Nobody's told you what's out here.",
            style = MaterialTheme.typography.bodyMedium, color = Sage
        )
    }
}

@Composable
private fun GoButton(label: String, isOut: Boolean, onGo: () -> Unit) {
    Button(onClick = onGo, enabled = !isOut, modifier = Modifier.fillMaxWidth().padding(horizontal = SCREEN_EDGE, vertical = 8.dp)) {
        Text(if (isOut) "You're already out" else label)
    }
}

@Composable
private fun Pick(label: String, isPicked: Boolean, onPick: () -> Unit) {
    FilterChip(selected = isPicked, onClick = onPick, label = { Text(label, style = MaterialTheme.typography.labelLarge) })
}

@Composable
internal fun ScrollingColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

/** A beautiful place: its picture, its name, and the line Wes writes for it. */
@Composable
internal fun SightPicture(sight: Sight) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Image(
            bitmap = ImageBitmap.imageResource(pictureOf(sight)), contentDescription = sight.name,
            contentScale = ContentScale.FillWidth, filterQuality = FilterQuality.None, modifier = Modifier.fillMaxWidth()
        )
        Text(sight.name, style = MaterialTheme.typography.titleMedium)
        if (sight.line.isNotEmpty()) Text(sight.line, style = MaterialTheme.typography.bodyMedium)
    }
}

@DrawableRes
private fun pictureOf(sight: Sight): Int = when (sight.picture) {
    "west_view" -> R.drawable.west_view
    else -> error("No picture called ${sight.picture}")
}

@Composable
private fun OutingCard(outing: GatheringSession, place: String, onCollect: () -> Unit) {
    val now = rememberNow()
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val isBack = outing.pendingResultJson != null
        TimerRing(if (isBack) "Home again" else "Out in the wild", "until home", outing.startedAtMs, outing.durationMs, Good, size = 168.dp)
        Text(place, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (isBack) Button(onClick = onCollect, modifier = Modifier.fillMaxWidth()) { Text("See what you found") }
        else if (now >= outing.startedAtMs + outing.durationMs) Text("Nearly home.", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun KitchenNudge(onCook: () -> Unit) = Missing("You've found something to cook.", "Cook", onCook)
