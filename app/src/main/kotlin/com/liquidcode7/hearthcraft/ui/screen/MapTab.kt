package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.liquidcode7.hearthcraft.ui.viewmodel.Growing
import com.liquidcode7.hearthcraft.ui.viewmodel.KnownSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.MistySpot
import com.liquidcode7.hearthcraft.ui.viewmodel.PartOfDay
import com.liquidcode7.hearthcraft.ui.viewmodel.SightSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.StopPlan
import com.liquidcode7.hearthcraft.ui.viewmodel.partsFor
import com.liquidcode7.hearthcraft.ui.viewmodel.togglePart

/** The map. Tap somewhere to see what's there, and to go. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapTab(viewModel: GatheringViewModel, wanted: String?, onSetOut: () -> Unit, onCook: () -> Unit) {
    val spots by viewModel.spots.collectAsState()
    val day by viewModel.day.collectAsState()
    val outing by viewModel.forageSession.collectAsState()
    val showKitchenNudge by viewModel.showPostForageNudge.collectAsState()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    ScrollingColumn {
        outing?.let { OutingCard(it, viewModel.routeOf(it), onCollect = viewModel::collectForage) }
        if (showKitchenNudge) KitchenNudge(onCook = { viewModel.dismissPostForageNudge(); onCook() })
        if (outing == null) Text(
            when {
                wanted == null -> "Plan your day: tap somewhere on the map."
                spots.any { it is KnownSpot && it.isWanted } -> "${viewModel.ingredientName(wanted)}: you know a place."
                else -> "${viewModel.ingredientName(wanted)}: it's somewhere in the mist."
            },
            style = MaterialTheme.typography.titleSmall
        )
        if (outing == null) DayBar(day, viewModel.minutesPerStop, onClear = viewModel::clearPart, onSetOut = { viewModel.setOut(); onSetOut() })
        BreeMap(spots, onOpen = { openId = it.id })
    }

    val open = spots.find { it.id == openId } ?: return
    // Why another day can't be planned yet, or null when it can.
    val blocker = outing?.let { if (it.pendingResultJson == null) "You're already out" else "See what you found first" }
    ModalBottomSheet(
        onDismissRequest = { openId = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DoorRaised
    ) {
        fun plan(stop: StopPlan, parts: Set<Int>) {
            openId = null
            viewModel.planStop(stop, parts)
        }
        when (open) {
            is KnownSpot  -> KnownPanel(open, viewModel, day, wanted, blocker = blocker, onPlan = ::plan)
            is MistySpot  -> MistyPanel(open, day, blocker = blocker, onPlan = ::plan)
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

/** Somewhere they know: what's there, what they've learned, and when to go. */
@Composable
private fun KnownPanel(spot: KnownSpot, viewModel: GatheringViewModel, day: List<PartOfDay>, wanted: String?, blocker: String?, onPlan: (StopPlan, Set<Int>) -> Unit) {
    var goingFor by remember(spot.id) { mutableStateOf(wanted?.takeIf { spot.isWanted } ?: spot.targets.first().ingredientId) }
    val growing by viewModel.growing.collectAsState()
    val stop = StopPlan(spot.id, goingFor)
    var parts by remember(stop) { mutableStateOf(partsFor(stop, day.map { it.plan })) }

    Panel(button = { PlanButton(parts, blocker, onPlan = { onPlan(stop, parts) }) }) {
        Text(spot.name, style = MaterialTheme.typography.headlineMedium)
        Text(spot.place.note, style = MaterialTheme.typography.bodyMedium)
        spot.lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Sage) }
        if (spot.hasMoreToLearn) Text("There's more to learn here.", style = MaterialTheme.typography.bodySmall, color = Sage)

        Text("What will you look for?", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            spot.targets.forEach { Pick(it.name, isPicked = it.ingredientId == goingFor) { goingFor = it.ingredientId } }
        }

        Text(
            when (growing(goingFor)) {
                Growing.NEVER          -> "Can't be grown at home."
                Growing.NEEDS_CLIPPING -> "Can be grown at home, once you find a clipping."
                Growing.HAS_CLIPPING   -> "You have a clipping of this."
            },
            style = MaterialTheme.typography.bodySmall, color = Sage
        )

        WhenToGo(stop, day, parts, most = day.size, bestWeather = spot.bestWeather, onPick = { parts = it })
        Text(
            spot.bestWeather?.let { "Best in: ${viewModel.weatherName(it).lowercase()}." } ?: "You don't know its best weather yet.",
            style = MaterialTheme.typography.bodySmall, color = Sage
        )
        if (parts.isNotEmpty()) {
            val haul = viewModel.haul(spot, parts.map { day[it].weatherId })
            Text("Brings home ${haul.wanted} ${viewModel.ingredientName(goingFor).lowercase()}, and ${haul.surprises} surprises.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun MistyPanel(spot: MistySpot, day: List<PartOfDay>, blocker: String?, onPlan: (StopPlan, Set<Int>) -> Unit) {
    val stop = StopPlan(spot.id)
    var parts by remember(stop) { mutableStateOf(partsFor(stop, day.map { it.plan })) }

    Panel(button = { PlanButton(parts, blocker, onPlan = { onPlan(stop, parts) }) }) {
        Text(spot.name, style = MaterialTheme.typography.headlineMedium)
        Text(spot.way.note, style = MaterialTheme.typography.bodyMedium)
        Text(
            if (spot.isPartway && spot.tripsLeft == 1) "The mist is thinner. One more trip should do it." else "Nobody's told you what's out here.",
            style = MaterialTheme.typography.bodyMedium, color = Sage
        )
        WhenToGo(stop, day, parts, most = spot.tripsLeft, bestWeather = null, onPick = { parts = it })
    }
}

/** Which parts of the day to spend here. More than one means staying longer. */
@Composable
private fun WhenToGo(stop: StopPlan, day: List<PartOfDay>, picked: Set<Int>, most: Int, bestWeather: String?, onPick: (Set<Int>) -> Unit) {
    Text(if (most > 1) "When will you go? Pick more than one to stay longer." else "When will you go?", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        day.forEachIndexed { i, part -> Pick(part.name, isPicked = i in picked) { onPick(togglePart(i, picked, most)) } }
        if (most >= day.size) Pick("All day", isPicked = picked.size == day.size) { onPick(day.indices.toSet()) }
    }
    day.forEachIndexed { i, part ->
        val isBest = part.weatherId == bestWeather
        val inTheWay = part.planName.takeIf { part.plan != null && part.plan != stop }
        Text(
            "${part.name}: ${part.weatherName.lowercase()}." + (if (isBest) " At its best." else "") +
                (inTheWay?.let { if (i in picked) " Replaces $it." else " Planned: $it." } ?: ""),
            style = MaterialTheme.typography.bodySmall, color = if (isBest) Brass else Sage
        )
    }
}

@Composable
private fun PlanButton(parts: Set<Int>, blocker: String?, onPlan: () -> Unit) {
    Button(onClick = onPlan, enabled = blocker == null && parts.isNotEmpty(), modifier = Modifier.fillMaxWidth().padding(horizontal = SCREEN_EDGE, vertical = 8.dp)) {
        Text(blocker ?: if (parts.isEmpty()) "Pick a time" else "Add to your day")
    }
}

/** The day so far. Tapping a filled part frees it again. */
@Composable
private fun DayBar(day: List<PartOfDay>, minutesPerStop: Int, onClear: (Int) -> Unit, onSetOut: () -> Unit) {
    Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        day.forEachIndexed { i, part ->
            Tile(modifier = Modifier.weight(1f).fillMaxHeight(), isMarked = part.plan != null, onClick = if (part.plan == null) null else ({ onClear(i) })) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(part.name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    if (part.plan != null) Icon(Icons.Filled.Close, contentDescription = "Clear ${part.name}", tint = Brass, modifier = Modifier.size(16.dp))
                }
                Text(if (part.plan == null) "Free" else part.planName, style = MaterialTheme.typography.labelSmall, color = if (part.plan == null) Sage else Brass)
            }
        }
    }
    val stops = day.count { it.plan != null }
    if (stops > 0) Button(onClick = onSetOut, modifier = Modifier.fillMaxWidth()) { Text("Set out: ${stops * minutesPerStop} minutes") }
}

@Composable
private fun Pick(label: String, isPicked: Boolean, onPick: () -> Unit) {
    FilterChip(selected = isPicked, onClick = onPick, label = { Text(label, style = MaterialTheme.typography.labelLarge) })
}

@Composable
internal fun ScrollingColumn(scroll: ScrollState = rememberScrollState(), content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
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
