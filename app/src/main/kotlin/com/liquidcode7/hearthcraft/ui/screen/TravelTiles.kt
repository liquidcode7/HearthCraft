package com.liquidcode7.hearthcraft.ui.screen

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
import androidx.compose.ui.Alignment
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

internal val Land.look: LandLook get() = if (id == LONE_LANDS) LONE_LANDS_LOOK else BREE_LOOK

/** The company on its way, and how long until it gets there. */
@Composable
internal fun OnTheWay(to: Land, journey: Journey) {
    val left = (journey.arrivesAt - rememberNow()).coerceAtLeast(0)
    Tile {
        Text("On the way to ${to.nameInText}", style = MaterialTheme.typography.titleSmall)
        Text(clock(left), style = MaterialTheme.typography.displaySmall, color = Brass)
        Bar(1f - left.toFloat() / (journey.arrivesAt - journey.leftAt).coerceAtLeast(1), Brass, Modifier.fillMaxWidth())
        Text("You can cook whenever they stop to rest.", style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 8.dp))
    }
}

/** In place of something that's only in Bree. */
@Composable
internal fun BackInBree(words: String) = ScrollingColumn { Tile { Text(words, style = MaterialTheme.typography.bodyMedium) } }

/** Where they can go from here. It's a long way, so it asks first. */
@Composable
internal fun RoadTile(viewModel: TravelViewModel) {
    val roads by viewModel.roads.collectAsState()
    var asking by remember { mutableStateOf<Road?>(null) }
    val ready = roads ?: return
    Tile(isMarked = true) {
        Text("The Road", style = MaterialTheme.typography.titleSmall)
        if (!ready.isEveryoneHome) Text("You can set off once everyone is back and unpacked.", style = MaterialTheme.typography.bodyMedium, color = Sage)
        ready.roads.forEach { road ->
            Button(onClick = { asking = road }, enabled = ready.isEveryoneHome, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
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
                    "It takes ${roadTime(road.minutes)}, and just as long to come back. You can't gather or fight on the way, but you can cook.\n\n" +
                        "Your food comes with you. The house, the garden and the barrels stay in Bree, and wait for you.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = { Button(onClick = { asking = null; viewModel.setOff(road) }) { Text("Set off") } },
            dismissButton = { TextButton(onClick = { asking = null }) { Text("Stay here") } }
        )
    }
}

private fun roadTime(minutes: Int): String = if (minutes % 60 == 0) "${minutes / 60} hours" else "${minutes / 60}h ${minutes % 60}m"
