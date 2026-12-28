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
import com.liquidcode7.hearthcraft.data.model.Errand
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.ErrandDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.SlateDetail

private val BUTTON = Modifier.fillMaxWidth().padding(top = 10.dp)

/** Someone who needs something, with a button for whatever the player can do about it now. */
@Composable
internal fun ErrandTile(detail: ErrandDetail, onGive: (PreparedFoodDetail) -> Unit, onFinish: () -> Unit) {
    val errand = detail.errand
    Tile(isMarked = detail.isReady || detail.canGive.isNotEmpty()) {
        Text(errand.who, style = MaterialTheme.typography.titleSmall)
        Text(errand.story, style = MaterialTheme.typography.bodyMedium)
        Text("Needs: ${errand.wants}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        Text("You get: ${errand.reward}", style = MaterialTheme.typography.bodySmall, color = Brass)
        if (errand.meals > 0) {
            Bar(detail.given.size.toFloat() / errand.meals, Brass, Modifier.fillMaxWidth().padding(top = 10.dp))
            if (detail.given.isNotEmpty()) Text("So far: ${detail.given.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = Sage)
            detail.canGive.forEach { food ->
                Row(modifier = Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradeBadge(food.grade)
                    Button(onClick = { onGive(food) }, modifier = Modifier.weight(1f)) { Text("Give ${food.name}") }
                }
            }
        }
        // Normally the last meal finishes it. This is for when the app was closed right between the two.
        if (errand.meals > 0 && detail.isReady) Button(onClick = onFinish, modifier = BUTTON) { Text("That's everything") }
        if (errand.quantity > 0) Button(onClick = onFinish, enabled = detail.isReady, modifier = BUTTON) { Text("Give ${errand.wants} (you have ${detail.have})") }
        if (errand.fightId.isNotEmpty() && detail.isReady) Button(onClick = onFinish, modifier = BUTTON) { Text("Bring the good news") }
    }
}

@Composable
internal fun ErrandDoneDialog(errand: Errand, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(errand.who) },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(errand.done)
            Text(errand.reward, style = MaterialTheme.typography.titleSmall, color = Brass)
        }
    },
    confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
)

/** Tonight's supper. Dishes go on it from the list of meals below. */
@Composable
internal fun SlateTile(slate: SlateDetail, onCollect: () -> Unit) {
    val now = rememberNow()
    val supper = slate.on
    val isOver = supper != null && supper.readyAt <= now
    Tile(isMarked = isOver) {
        Text("Tonight's supper", style = MaterialTheme.typography.titleSmall)
        when {
            supper == null -> Text("The slate is clean. Put a dish on it from the meals below. A change from last time pays half as much again.", style = MaterialTheme.typography.bodyMedium)
            isOver -> Button(onClick = onCollect, modifier = BUTTON) { Text("Take the ${supper.gold} gold") }
            else -> Text("${supper.servings} ${slate.dishName}. They'll be done in ${clock(supper.readyAt - now)}, and it pays ${supper.gold} gold.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** What they're saying at the bar. */
@Composable
internal fun NewsTile(news: List<String>) {
    if (news.isEmpty()) return
    Tile {
        Text("Heard at the bar", style = MaterialTheme.typography.titleSmall)
        news.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }
    }
}
