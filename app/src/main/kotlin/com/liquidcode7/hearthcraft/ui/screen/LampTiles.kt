package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.LampDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.Morning
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail

private val BUTTON = Modifier.fillMaxWidth().padding(top = 10.dp)

/** The lamp in the window: a meal to leave by it, the wait, and then going to the door. */
@Composable
internal fun LampTile(lamp: LampDetail, onLight: (PreparedFoodDetail) -> Unit, onAnswer: () -> Unit) {
    val left = (lamp.lit?.readyAt ?: 0) - rememberNow()
    Tile(isMarked = lamp.lit != null && left <= 0) {
        Text("The lamp in the window", style = MaterialTheme.typography.titleSmall)
        if (lamp.lit != null) {
            if (left > 0) Text("It's lit, with ${lamp.dishName} beside it. ${clock(left)} until morning.", style = MaterialTheme.typography.bodyMedium)
            else {
                Text("The night's over.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onAnswer, modifier = BUTTON) { Text("Go to the door") }
            }
            return@Tile
        }
        Text(lamp.story, style = MaterialTheme.typography.bodyMedium)
        if (lamp.meals.isEmpty()) Text(if (lamp.hasMeals) "The company is taking every meal you have." else "Nothing cooked yet.", style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 8.dp))
        lamp.meals.forEach { food ->
            WasteNote(food)
            Row(modifier = Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradeBadge(food.grade)
                OtherButton(onClick = { onLight(food) }, modifier = Modifier.weight(1f)) { Text("Leave ${food.name}") }
            }
        }
    }
}

/** Who was at the door, or that nobody was. */
@Composable
internal fun MorningDialog(morning: Morning, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(morning.visitor.ifEmpty { "Nobody" }) },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(morning.words)
            morning.gains.forEach { Text(it, style = MaterialTheme.typography.titleSmall, color = Milk) }
        }
    },
    confirmButton = { Button(onClick = onDismiss) { Text(if (morning.visitor.isEmpty()) "Put the meal away" else "Done") } }
)
