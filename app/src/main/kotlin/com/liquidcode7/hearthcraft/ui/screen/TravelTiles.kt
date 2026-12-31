package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.RIVENDELL
import com.liquidcode7.hearthcraft.data.model.TROLLSHAWS
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.viewmodel.Stay
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.Journey
import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.Road
import com.liquidcode7.hearthcraft.ui.viewmodel.TravelViewModel

/** How a land looks: its map, the fire they cook on, lit and not, and what's behind the Cook tab. */
internal class LandLook(@param:DrawableRes val map: Int, @param:DrawableRes val fire: Int, @param:DrawableRes val fireOut: Int, @param:DrawableRes val cook: Int, val cauldronMiddle: Float)

private val BREE_LOOK = LandLook(R.drawable.bree_map, R.drawable.home_hearth, R.drawable.home_hearth_out, R.drawable.bree_inn, cauldronMiddle = 0.56f)
private val LONE_LANDS_LOOK = LandLook(R.drawable.lone_lands_map, R.drawable.lone_lands_camp, R.drawable.lone_lands_camp_out, R.drawable.forsaken_inn, cauldronMiddle = 0.74f)

private val TROLLSHAWS_LOOK = LandLook(R.drawable.trollshaws_map, R.drawable.trollshaws_camp, R.drawable.trollshaws_camp, R.drawable.watch_cook, cauldronMiddle = 0.74f)

private val RIVENDELL_LOOK = LandLook(R.drawable.rivendell_map, R.drawable.riv_hearth, R.drawable.riv_hearth_out, R.drawable.riv_cook, cauldronMiddle = 0.64f)
private val WATCH_LOOK = LandLook(R.drawable.trollshaws_map, R.drawable.watch_hearth, R.drawable.watch_hearth_out, R.drawable.watch_cook, cauldronMiddle = 0.60f)
private val INN_LOOK = LandLook(R.drawable.lone_lands_map, R.drawable.inn_hearth, R.drawable.inn_hearth_out, R.drawable.forsaken_inn, cauldronMiddle = 0.63f)

/** The same, but once an inn is home its own fire is the one they cook on. */
internal val Stay.look: LandLook get() = if (!isAtInn || land.id == RIVENDELL) land.look else if (land.id == TROLLSHAWS) WATCH_LOOK else INN_LOOK

internal val Land.look: LandLook get() = when (id) { LONE_LANDS -> LONE_LANDS_LOOK; TROLLSHAWS -> TROLLSHAWS_LOOK; RIVENDELL -> RIVENDELL_LOOK; else -> BREE_LOOK }

/** The company on its way, and how long until it gets there. */
@Composable
internal fun OnTheWay(to: Land, journey: Journey) {
    val left = (journey.arrivesAt - rememberNow()).coerceAtLeast(0)
    Tile {
        Text("On the way to ${to.nameInText}", style = MaterialTheme.typography.titleSmall)
        Text(clock(left), style = MaterialTheme.typography.displaySmall, color = Milk)
        Bar(1f - left.toFloat() / (journey.arrivesAt - journey.leftAt).coerceAtLeast(1), Brass, Modifier.fillMaxWidth())
        Text("You can cook once they arrive.", style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 8.dp))
    }
}

/** In place of something that's only in Bree. */
@Composable
internal fun BackInBree(words: String) = ScrollingColumn { Tile { Text(words, style = MaterialTheme.typography.bodyMedium) } }

/** Where they can go from here. It's a long way, so it asks first. */
@Composable
internal fun RoadChoices(viewModel: TravelViewModel, onLeave: () -> Unit) {
    val roads by viewModel.roads.collectAsState()
    var asking by remember { mutableStateOf<Road?>(null) }
    val ready = roads ?: return
    Column {
        Text("The Road", style = MaterialTheme.typography.headlineMedium)
        if (!ready.isEveryoneHome) Text("You can set off once everyone is back and unpacked.", style = MaterialTheme.typography.bodyMedium, color = Sage)
        ready.roads.forEach { road ->
            OtherButton(onClick = { asking = road }, enabled = ready.isEveryoneHome, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Go to ${road.to.nameInText}: ${roadTime(road.minutes)}")
            }
        }
    }
    asking?.let { road ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text("Set off for ${road.to.nameInText}?") },
            text = {
                Text(
                    "It takes ${roadTime(road.minutes)}, and just as long to come back. You can't gather, fight or cook on the way.\n\n" +
                        "Your food comes with you. What you've built stays here, with the garden and the barrels, and waits for you.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = { Button(onClick = { asking = null; onLeave(); viewModel.setOff(road) }) { Text("Set off") } },
            dismissButton = { TextButton(onClick = { asking = null }) { Text("Stay here") } }
        )
    }
}

private fun roadTime(minutes: Int): String = if (minutes == 60) "1 hour" else if (minutes % 60 == 0) "${minutes / 60} hours" else "${minutes / 60}h ${minutes % 60}m"
