package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.campPlaceName
import com.liquidcode7.hearthcraft.data.model.cookingPlaceName
import com.liquidcode7.hearthcraft.ui.viewmodel.Stay
import androidx.compose.material.icons.filled.Cottage
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import com.liquidcode7.hearthcraft.data.model.GuideEntry
import com.liquidcode7.hearthcraft.data.model.PatchNotes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.SportsBar
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidcode7.hearthcraft.BuildConfig
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.HomeStatus
import com.liquidcode7.hearthcraft.ui.viewmodel.HomeViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.Notice
import com.liquidcode7.hearthcraft.ui.viewmodel.HearthOnHome
import com.liquidcode7.hearthcraft.ui.viewmodel.Running
import com.liquidcode7.hearthcraft.ui.viewmodel.bothHearths

private val CAULDRON_SIZE = 156.dp
private val PAIR_SIZE = 148.dp                // two of these fit side by side on a narrow phone
private const val HEARTH_ROWS = 230           // how tall the pictures are, in their own pixels
internal const val CAMP = "The camp"
private const val LONG_NAME = 16             // more letters than this and a name needs smaller lettering in the ring
private val Iron = Color(0xFF17160F)          // the cauldron's own black

/** The hearth and what's on it, then what else is running, then the four places. */
@Composable
fun HomeScreen(viewModel: HomeViewModel, onGoTo: (Place) -> Unit) {
    val running by viewModel.running.collectAsState()
    val status by viewModel.status.collectAsState()
    val stay by viewModel.stay.collectAsState()
    val route by viewModel.route.collectAsState()
    val mist by viewModel.mist.collectAsState()
    val isFast by viewModel.isFast.collectAsState()
    val saves by viewModel.saves.collectAsState()
    val main = running.firstOrNull()
    val isPair = status.hasSecondFire && main?.place != Place.MISSIONS    // a fight takes the big ring for itself
    val title = when (main?.place) {
        null           -> if (status.doneDishes.isEmpty()) (if (stay.journey != null) "On the road" else if (stay.isInBree) "The hearth is quiet" else "The camp is quiet") else "The food is ready"
        Place.MISSIONS -> "The band is away"
        else           -> if (stay.isInBree) "Food is on the hearth" else "Food is on the fire"
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Hearth(stay, main, if (isPair) bothHearths(running, status.doneDishes) else null, isLit = running.any { it.place == Place.COOK }, title, status, onGoTo)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SCREEN_EDGE).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Two to a row, so the names and times always fit.
            val below = if (isPair) running.filter { it.hearth == null } else running.drop(1).sortedBy { it.hearth }
            below.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { AlsoRunning(it, Modifier.weight(1f), onClick = { onGoTo(it.place) }) }
                }
            }
            val journey = stay.journey
            val inn by viewModel.inn.collectAsState()
            if (journey != null) OnTheWay(stay.land, journey) else DayCard(stay.land, route, mist, onOpenMap = { onGoTo(Place.MAP) })
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigButton(Icons.Filled.SportsBar, Place.PONY, status.pony, onGoTo, Modifier.weight(1f), name = if (stay.land.id == BREE_LAND) Place.PONY.label else inn.name)
                BigButton(Icons.Filled.Yard, Place.GARDEN, status.garden, onGoTo, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigButton(Icons.Filled.Inventory2, Place.PANTRY, status.pantry, onGoTo, Modifier.weight(1f))
                BigButton(Icons.Filled.Healing, Place.HEALING, status.healing, onGoTo, Modifier.weight(1f))
            }
            BigButton(Icons.Filled.Cottage, Place.HOUSE, status.house, onGoTo, Modifier, name = if (stay.isInBree) Place.HOUSE.label else CAMP)
            WhatsNew(viewModel.patchNotes)
            TestModeButton(isFast, saves, viewModel::setFast, viewModel::finishWaiting, viewModel::stockUp, viewModel::train, viewModel::rollLevelsAgain, viewModel::openSave, viewModel::clearSave)
        }
    }
}

/** Opens what changed in the last few versions. */
@Composable
private fun WhatsNew(patches: List<PatchNotes>) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { isOpen = true }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Brass)) {
        Text("What's new in version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelLarge, color = Brass)
    }
    val entries = patches.map { patch -> GuideEntry("Version ${patch.version}", patch.changes.joinToString("\n") { "•  $it" }) }
    if (isOpen) GuideDialog("What's new", entries, onClose = { isOpen = false })
}

/** The hearth, with the ring on the belly of its cauldron, or a ring for each hearth when there are two to show in [pair]. On a phone held sideways there's only the ring. */
@Composable
private fun Hearth(stay: Stay, main: Running?, pair: List<HearthOnHome>?, isLit: Boolean, title: String, status: HomeStatus, onGoTo: (Place) -> Unit) {
    val doneDishes = status.doneDishes
    val canCook = stay.journey == null     // a cold fire is no use to someone who's walking
    val look = stay.land.look
    val width = LocalConfiguration.current.screenWidthDp
    val height = backdropRoom(width, HEARTH_ROWS).dp
    val ring = @Composable { modifier: Modifier ->
        if (pair != null) Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEachIndexed { place, hearth ->
                if (canCook || hearth != HearthOnHome()) HearthRing(if (stay.isInBree) cookingPlaceName(place) else campPlaceName(place), hearth, onClick = { onGoTo(Place.COOK) })
            }
        } else Box(modifier) {
            if (main != null) {
                TimerRing(main.name, main.kind, main.startedAtMs, main.durationMs, colorOf(main), size = CAULDRON_SIZE, fill = Iron, pausedAtMs = main.pausedAtMs, onClick = { onGoTo(main.place) })
            } else if (doneDishes.isNotEmpty()) {
                QuietRing(doneDishes.singleOrNull() ?: "${doneDishes.size} dishes", "Ready", onClick = { onGoTo(Place.COOK) })
                WaitingDot(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 14.dp))
            } else if (canCook) QuietRing(if (stay.isInBree) "The hearth is cold" else "The fire is out", "Cook something", onClick = { onGoTo(Place.COOK) })
        }
    }
    if (height == 0.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = SCREEN_EDGE, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TitleAndGold(title, status.gold)
            ring(Modifier)
        }
        return
    }
    Box(modifier = Modifier.fillMaxWidth().height(height)) {
        Image(
            bitmap = ImageBitmap.imageResource(if (isLit) look.fire else look.fireOut), contentDescription = null,
            contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None, modifier = Modifier.fillMaxSize()
        )
        TitleAndGold(title, status.gold, Modifier.padding(horizontal = SCREEN_EDGE, vertical = 12.dp))
        ring(Modifier.align(Alignment.TopCenter).padding(top = height * look.cauldronMiddle - (if (pair == null) CAULDRON_SIZE else PAIR_SIZE) / 2))
    }
}

/** One of two hearths. They're the same size, so neither looks like the lesser one. */
@Composable
private fun HearthRing(name: String, hearth: HearthOnHome, onClick: () -> Unit) {
    val batch = hearth.cooking
    Box {
        when {
            batch != null -> TimerRing(batch.name, name, batch.startedAtMs, batch.durationMs, Brass, size = PAIR_SIZE, fill = Iron, onClick = onClick)
            hearth.doneDish != null -> {
                QuietRing(hearth.doneDish, "Ready", PAIR_SIZE, onClick)
                WaitingDot(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 14.dp))
            }
            else -> QuietRing("$name is cold", "Cook", PAIR_SIZE, onClick)
        }
    }
}

@Composable
private fun TitleAndGold(title: String, gold: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { ScreenTitle(title) }
        Purse(gold)
    }
}

/** A timer that isn't one of the big ones. */
@Composable
private fun AlsoRunning(running: Running, modifier: Modifier, onClick: () -> Unit) {
    val now = if (running.pausedAtMs > 0) running.pausedAtMs else rememberNow()
    val left = (running.endsAtMs - now).coerceAtLeast(0L)
    Tile(onClick = onClick, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Ring(fraction = 1f - left.toFloat() / running.durationMs.coerceAtLeast(1L), color = Brass, size = 56.dp, stroke = 5.dp, fill = Iron) {
                FixedTextSize { Text(clock(left), style = MaterialTheme.typography.labelMedium) }
            }
            Column {
                Text(running.kind, style = MaterialTheme.typography.labelSmall, color = Sage)
                Text(running.name, style = MaterialTheme.typography.labelMedium, maxLines = 3)
            }
        }
    }
}

/** A way into one of the places, and what's going on there. */
@Composable
private fun BigButton(icon: ImageVector, place: Place, notice: Notice, onGoTo: (Place) -> Unit, modifier: Modifier, name: String = place.label) {
    Tile(onClick = { onGoTo(place) }, modifier = modifier.heightIn(min = 104.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Icon(icon, contentDescription = null, tint = Brass, modifier = Modifier.size(32.dp))
            Box(Modifier.weight(1f))
            if (notice.needsYou) WaitingDot()
        }
        Text(name, style = MaterialTheme.typography.titleSmall)
        Text(notice.words, style = MaterialTheme.typography.labelSmall, color = if (notice.needsYou) Brass else Sage)
    }
}

private fun colorOf(running: Running): Color = when (running.place) {
    Place.MISSIONS -> Danger
    else           -> Brass
}

/** What's running, large, with its ring filling as the time passes. */
@Composable
internal fun TimerRing(
    name: String, kind: String, startedAtMs: Long, durationMs: Long, color: Color, size: Dp = 224.dp, fill: Color = DoorRaised, pausedAtMs: Long = 0, onClick: (() -> Unit)? = null
) {
    val now = if (pausedAtMs > 0) pausedAtMs else rememberNow()
    val left = (startedAtMs + durationMs - now).coerceAtLeast(0L)
    Ring(
        fraction = 1f - left.toFloat() / durationMs.coerceAtLeast(1L), color = color, size = size, stroke = 9.dp, fill = fill,
        modifier = if (onClick == null) Modifier else Modifier.clip(CircleShape).clickable(onClick = onClick)
    ) {
        InsideRing(size) {
            val nameStyle = MaterialTheme.typography.titleSmall
            Text(
                name, textAlign = TextAlign.Center, maxLines = 3,
                style = if (name.length > LONG_NAME) nameStyle.copy(fontSize = 14.sp, lineHeight = 16.sp) else nameStyle
            )
            Text(clock(left), style = MaterialTheme.typography.displaySmall)
            Text(kind, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
    }
}

/** Words in a ring, which can't grow to fit bigger ones. */
@Composable
private fun InsideRing(size: Dp, content: @Composable ColumnScope.() -> Unit) {
    FixedTextSize {
        Column(modifier = Modifier.width(size - 40.dp), horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

@Composable
private fun QuietRing(title: String, words: String, size: Dp = CAULDRON_SIZE, onClick: () -> Unit) {
    Ring(fraction = 0f, color = Brass, size = size, stroke = 9.dp, fill = Iron, modifier = Modifier.clip(CircleShape).clickable(onClick = onClick)) {
        InsideRing(size) {
            Text(title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            Text(words, style = MaterialTheme.typography.labelLarge, color = Brass)
        }
    }
}

/** 96 seconds as "1:36". */
internal fun clock(ms: Long): String {
    val minutes = ms / 60_000
    return if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "%d:%02d".format(minutes, ms / 1000 % 60)
}
