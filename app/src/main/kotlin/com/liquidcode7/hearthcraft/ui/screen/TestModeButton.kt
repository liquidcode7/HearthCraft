package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage

/** Opens the test switches. It turns orange while the timers are fast, so nobody forgets they left it on. */
@Composable
internal fun TestModeButton(isFast: Boolean, onSetFast: (Boolean) -> Unit, onFinishWaiting: () -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val color = if (isFast) Risky else Sage
    OutlinedButton(onClick = { isOpen = true }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, color)) {
        Text(if (isFast) "Test mode: fast timers are on" else "Test mode", style = MaterialTheme.typography.labelLarge, color = color)
    }
    if (isOpen) AlertDialog(
        onDismissRequest = { isOpen = false },
        title = { Text("Test mode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Fast timers", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = isFast, onCheckedChange = onSetFast)
                }
                Text(
                    "An hour takes a minute. It counts for cooking, days out, fights and rests that start while it's on. Anything already going keeps its own time.",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(onClick = onFinishWaiting, modifier = Modifier.fillMaxWidth()) { Text("Finish the waiting") }
                Text(
                    "Everything growing is ripe, pipe-weed and ale are as old as they get, and everyone resting is up again.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = { TextButton(onClick = { isOpen = false }) { Text("Close") } }
    )
}
