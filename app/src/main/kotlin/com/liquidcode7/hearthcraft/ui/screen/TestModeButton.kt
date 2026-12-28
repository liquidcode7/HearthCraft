package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.repository.SaveSlot
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage

/** Opens the test switches. It turns orange while the timers are fast, so nobody forgets they left it on. */
@Composable
internal fun TestModeButton(
    isFast: Boolean,
    saves: List<SaveSlot>,
    onSetFast: (Boolean) -> Unit,
    onFinishWaiting: () -> Unit,
    onStockUp: () -> Unit,
    onTrain: () -> Unit,
    onRollAgain: () -> Unit,
    onOpenSave: (Int) -> Unit,
    onClearSave: (Int) -> Unit
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val color = if (isFast) Risky else Sage
    OutlinedButton(onClick = { isOpen = true }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, color)) {
        Text(if (isFast) "Test mode: fast timers are on" else "Test mode", style = MaterialTheme.typography.labelLarge, color = color)
    }
    if (isOpen) AlertDialog(
        onDismissRequest = { isOpen = false },
        title = { Text("Test mode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Fast timers", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = isFast, onCheckedChange = onSetFast)
                }
                Text(
                    "An hour takes a minute, for cooking, days out, fights, rests, the garden, pipe-weed, the house and the Pony's supper. Anything already going speeds up too.",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(onClick = onFinishWaiting, modifier = Modifier.fillMaxWidth()) { Text("Finish the waiting") }
                Text(
                    "Whatever you're waiting for is done: cooking, days out, fights, rests, the garden, the house, the Pony's supper and next guest, pipe-weed and ale.",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(onClick = onStockUp, modifier = Modifier.fillMaxWidth()) { Text("Fill the purse and the pantry") }
                Text("200 gold, ingredients, meals and a few add-ins and draughts.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = onTrain, modifier = Modifier.fillMaxWidth()) { Text("Give the company a level") }
                Button(onClick = onRollAgain, modifier = Modifier.fillMaxWidth()) { Text("Roll everyone's levels again") }
                Text("New luck for every level they've had. It replaces the stats they have now.", style = MaterialTheme.typography.bodySmall)
                Saves(saves, onOpenSave, onClearSave)
            }
        },
        confirmButton = { TextButton(onClick = { isOpen = false }) { Text("Close") } }
    )
}

@Composable
private fun Saves(saves: List<SaveSlot>, onOpen: (Int) -> Unit, onClear: (Int) -> Unit) {
    var clearing by rememberSaveable { mutableStateOf<Int?>(null) }
    Text("Saves", style = MaterialTheme.typography.titleMedium)
    Text("Three separate games. Changing to another one starts the app again.", style = MaterialTheme.typography.bodySmall)
    saves.forEach { save ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Save ${save.number}", style = MaterialTheme.typography.labelLarge)
                Text(
                    if (save.isOpen) "Playing now" else if (save.isStarted) save.note.orEmpty() else "Empty",
                    style = MaterialTheme.typography.bodySmall, color = Sage
                )
            }
            if (save.isStarted) OutlinedButton(onClick = { clearing = save.number }) { Text("Clear") }
            if (!save.isOpen) Button(onClick = { onOpen(save.number) }) { Text(if (save.isStarted) "Play" else "New game") }
        }
    }
    clearing?.let { number ->
        AlertDialog(
            onDismissRequest = { clearing = null },
            title = { Text("Clear save $number?") },
            text = { Text("Everything in it is gone for good.") },
            confirmButton = { TextButton(onClick = { clearing = null; onClear(number) }) { Text("Clear it", color = Risky) } },
            dismissButton = { TextButton(onClick = { clearing = null }) { Text("Keep it") } }
        )
    }
}
