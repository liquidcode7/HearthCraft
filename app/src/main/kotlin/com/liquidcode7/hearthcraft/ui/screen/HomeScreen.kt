package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.SportsBar
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.BuildConfig
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.HomeViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.Notice
import com.liquidcode7.hearthcraft.ui.viewmodel.Running

private val HEARTH_SIZE = 186.dp    // leaves room for a seat in each corner on a narrow phone
private const val AWAY_ALPHA = 0.45f
private const val HEARTH_ROWS = 100   // how much of the picture shows between the title and the company

/** A picture of the hearth, the company around the table, then what else is running, then the four places. */
@Composable
fun HomeScreen(viewModel: HomeViewModel, onGoTo: (Place) -> Unit, bandViewModel: BandViewModel = hiltViewModel()) {
    val running by viewModel.running.collectAsState()
    val status by viewModel.status.collectAsState()
    val route by viewModel.route.collectAsState()
    val mist by viewModel.mist.collectAsState()
    val members by bandViewModel.members.collectAsState()
    val main = running.firstOrNull()
    val room = backdropRoom(LocalConfiguration.current.screenWidthDp, HEARTH_ROWS).dp

    Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (room > 0.dp) Image(
            bitmap = ImageBitmap.imageResource(R.drawable.home_hearth), contentDescription = null,
            contentScale = ContentScale.FillWidth, filterQuality = FilterQuality.None, modifier = Modifier.fillMaxWidth()
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ScreenTitle(
                when (main?.place) {
                    null           -> "The hearth is quiet"
                    Place.MISSIONS -> "The band is away"
                    else           -> "Something is on the fire"
                }
            )
            Spacer(Modifier.height(room))
            AroundTheHearth(members, main, status.hasSecondFire, isFighting = main?.place == Place.MISSIONS, onGoTo)
            // Two to a row, so the names and times always fit.
            running.drop(1).chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { AlsoRunning(it, Modifier.weight(1f), onClick = { onGoTo(it.place) }) }
                }
            }
            DayCard(route, viewModel.bree, mist, onOpenMap = { onGoTo(Place.MAP) })
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigButton(Icons.Filled.SportsBar, Place.PONY, status.pony, onGoTo, Modifier.weight(1f))
                BigButton(Icons.Filled.Yard, Place.GARDEN, status.garden, onGoTo, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigButton(Icons.Filled.Inventory2, Place.PANTRY, status.pantry, onGoTo, Modifier.weight(1f))
                BigButton(Icons.Filled.Healing, Place.HEALING, status.healing, onGoTo, Modifier.weight(1f))
            }
            Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = Sage)
        }
    }
}

/** The ring in the middle, with two of the company on each side of it. */
@Composable
private fun AroundTheHearth(members: List<BandMemberWithState>, main: Running?, hasSecondFire: Boolean, isFighting: Boolean, onGoTo: (Place) -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(236.dp).border(1.dp, DoorLine, CircleShape))      // the edge of the table
        if (main != null) {
            TimerRing(main.name, main.kind, main.startedAtMs, main.durationMs, colorOf(main), size = HEARTH_SIZE, onClick = { onGoTo(main.place) })
        } else QuietRing(if (hasSecondFire) "Both fires are out" else "The fire is out", onClick = { onGoTo(Place.COOK) })

        val corners = listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd)
        members.zip(corners).forEach { (member, corner) ->
            Seat(member, isAway = isFighting && member.isFit, onClick = { onGoTo(Place.PEOPLE) }, modifier = Modifier.align(corner))
        }
    }
}

/** Someone's place at the table. Empty while they're out fighting, and dim while they're hurt. */
@Composable
private fun Seat(member: BandMemberWithState, isAway: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val (words, color) = conditionOf(member, isAway)
    Column(modifier = modifier.width(92.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        if (isAway) Box(Modifier.size(60.dp).border(2.dp, roleColor(member.role), CircleShape))
        else Box(Modifier.alpha(if (member.isFit) 1f else AWAY_ALPHA)) { Face(member.name, member.role, size = 60.dp) }
        Text(firstName(member.name), style = MaterialTheme.typography.labelLarge, maxLines = 1)
        Text(words, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

/** A timer that isn't the one in the ring. */
@Composable
private fun AlsoRunning(running: Running, modifier: Modifier, onClick: () -> Unit) {
    val now = rememberNow()
    SmallButton(running.kind, clock((running.endsAtMs - now).coerceAtLeast(0L)), modifier, onClick)
}

@Composable
private fun SmallButton(name: String, words: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.heightIn(min = 48.dp),
        border = BorderStroke(1.dp, DoorLine), contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        Text(name, style = MaterialTheme.typography.labelMedium, color = Milk, maxLines = 1, modifier = Modifier.weight(1f))
        Text(words, style = MaterialTheme.typography.labelLarge, color = Brass)
    }
}

/** A way into one of the places, and what's going on there. */
@Composable
private fun BigButton(icon: ImageVector, place: Place, notice: Notice, onGoTo: (Place) -> Unit, modifier: Modifier) {
    Tile(onClick = { onGoTo(place) }, modifier = modifier.heightIn(min = 104.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Icon(icon, contentDescription = null, tint = Brass, modifier = Modifier.size(32.dp))
            Box(Modifier.weight(1f))
            if (notice.needsYou) WaitingDot()
        }
        Text(place.label, style = MaterialTheme.typography.titleSmall)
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
    name: String, kind: String, startedAtMs: Long, durationMs: Long, color: Color, size: Dp = 224.dp, onClick: (() -> Unit)? = null
) {
    val now = rememberNow()
    val left = (startedAtMs + durationMs - now).coerceAtLeast(0L)
    Ring(
        fraction = 1f - left.toFloat() / durationMs.coerceAtLeast(1L), color = color, size = size, stroke = 9.dp,
        modifier = if (onClick == null) Modifier else Modifier.clip(CircleShape).clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.width(size - 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(name, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 3)
            Text(clock(left), style = MaterialTheme.typography.displaySmall)
            Text(kind, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
    }
}

@Composable
private fun QuietRing(title: String, onClick: () -> Unit) {
    Ring(fraction = 0f, color = Brass, size = HEARTH_SIZE, stroke = 9.dp, modifier = Modifier.clip(CircleShape).clickable(onClick = onClick)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text("Cook something", style = MaterialTheme.typography.labelLarge, color = Brass)
        }
    }
}

/** 96 seconds as "1:36". */
internal fun clock(ms: Long): String = "%d:%02d".format(ms / 60_000, ms / 1000 % 60)
