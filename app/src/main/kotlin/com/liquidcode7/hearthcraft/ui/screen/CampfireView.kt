package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Trip
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.HealthBad
import com.liquidcode7.hearthcraft.ui.theme.HealthGood
import com.liquidcode7.hearthcraft.ui.theme.HealthLow
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.EncounterDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.page

/** Between two fights: how each of them is, what they take into the next one, and the way home. */
@Composable
internal fun CampfireView(trip: Trip, next: EncounterDetail, members: List<BandMemberWithState>, bandViewModel: BandViewModel) {
    val chance by bandViewModel.chance.collectAsState()
    val readiness by bandViewModel.readiness.collectAsState()
    val prepared by bandViewModel.prepared.collectAsState()
    var isLeaving by rememberSaveable { mutableStateOf(false) }

    if (isLeaving) AlertDialog(
        onDismissRequest = { isLeaving = false },
        title = { Text("Go home?") },
        text = { Text("They keep what they've won so far. Next time they start again from the first fight.") },
        confirmButton = { TextButton(onClick = { isLeaving = false; bandViewModel.goHome() }) { Text("Go home") } },
        dismissButton = { TextButton(onClick = { isLeaving = false }) { Text("Stay") } }
    )

    Surroundings(next.picture, hasFire = true) {
        Column {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("At the campfire", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { isLeaving = true }) { Text("Go home") }
                }
                NextFight(next, bandViewModel.readAgain(next))
                Text("The fire gave back half the health they'd lost, and all of the Keeper's mana. They keep the meal they've had until they eat another.", style = MaterialTheme.typography.bodySmall, color = Sage)
                Provisions(members.filter { it.memberId in trip.conditions }, bandViewModel) { member ->
                    val id = member.memberId
                    (prepared.conditions[id] ?: trip.conditions[id])?.let { HealthNow(it, isUnrested = id in prepared.unrested) }
                }
            }
            SendBar(readiness, chance, canSend = trip.going.any { id -> members.any { it.memberId == id && it.isFit } }, buttonText = "Go on", onSend = bandViewModel::sendOnEncounter)
        }
    }
}

/** What's waiting. Tapping it opens its page again, once that's been read. */
@Composable
private fun NextFight(next: EncounterDetail, onReadAgain: (() -> Unit)?) {
    Tile(onClick = onReadAgain) {
        Text("Next: ${next.name.replaceFirstChar(Char::lowercase)}", style = MaterialTheme.typography.titleSmall)
        if (next.page() == null) Text(next.story, style = MaterialTheme.typography.bodySmall)      // the rest have it on a page of its own
        Text(next.flavorLine, style = MaterialTheme.typography.bodySmall)
        Text(goalLine(next.stage), style = MaterialTheme.typography.bodySmall)
        if (next.fights > 1) Text("There's another campfire after this one.", style = MaterialTheme.typography.bodySmall, color = Sage)
        if (onReadAgain != null) Text("Read it again", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun HealthNow(now: Condition, isUnrested: Boolean) {
    val color = when { now.health > 0.5f -> HealthGood; now.health > 0.25f -> HealthLow; else -> HealthBad }
    val wounds = if (now.wounds == 0) "" else ", ${woundsWords(now.wounds)}"
    Text(
        if (now.isOut) "${woundsWords(now.wounds)}. Out until they've been home." else "Health ${percentOf(now.health)}$wounds",
        style = MaterialTheme.typography.bodySmall, color = if (now.isOut) Danger else if (now.wounds > 0) Risky else Sage
    )
    if (isUnrested) Text("Changing skills took their time at the fire, so they get no rest here.", style = MaterialTheme.typography.bodySmall, color = Risky)
    Bar(if (now.isOut) 0f else now.health, color, Modifier.fillMaxWidth().padding(vertical = 3.dp))
}
