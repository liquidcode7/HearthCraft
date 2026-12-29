package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Guess
import com.liquidcode7.hearthcraft.data.model.OldSupper
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.OldSupperDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.SpiceDetail

/** The supper nobody can remember: what's known about it, what's been tried, and one dish and one spice to try next. */
@Composable
internal fun OldSupperTile(detail: OldSupperDetail, onTry: (PreparedFoodDetail, SpiceDetail) -> Unit) {
    var dishId by rememberSaveable { mutableStateOf("") }
    var spiceId by rememberSaveable { mutableStateOf("") }
    val dish = detail.plates.find { it.recipeId == dishId }
    val spice = detail.spices.find { it.id == spiceId }
    val wasTried = Guess(dishId, spiceId) in detail.guesses
    Tile(isMarked = detail.plates.isNotEmpty() && detail.spices.isNotEmpty()) {
        Text(detail.supper.name, style = MaterialTheme.typography.titleSmall)
        Text(detail.supper.story, style = MaterialTheme.typography.bodyMedium)
        detail.clues.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Brass, modifier = Modifier.padding(top = 6.dp)) }
        Text("You get: ${detail.supper.reward}", style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 6.dp))
        detail.tried.forEach { (what, said) ->
            Text(what, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
            Text(said, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        Choices("The dish", detail.plates.map { it.recipeId to it.name }, dishId, "You have no Lone-lands meals to spare.") { dishId = it }
        Choices("What went in it", detail.spices.map { it.id to "${it.name} ×${it.have}" }, spiceId, "There's nothing for it on your spice shelf.") { spiceId = it }
        Button(
            onClick = { if (dish != null && spice != null) onTry(dish, spice) },
            enabled = dish != null && spice != null && !wasTried, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        ) { Text(if (wasTried) "You've tried that" else "Serve it") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(title: String, choices: List<Pair<String, String>>, picked: String, none: String, onPick: (String) -> Unit) {
    Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
    if (choices.isEmpty()) Text(none, style = MaterialTheme.typography.bodySmall, color = Sage)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { (id, name) -> FilterChip(selected = id == picked, onClick = { onPick(id) }, label = { Text(name) }) }
    }
}

@Composable
internal fun RememberedDialog(supper: OldSupper, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(supper.name) },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(supper.done)
            Text(supper.reward, style = MaterialTheme.typography.titleSmall, color = Brass)
        }
    },
    confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
)
