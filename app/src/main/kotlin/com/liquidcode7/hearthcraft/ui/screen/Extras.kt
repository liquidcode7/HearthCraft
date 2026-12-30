package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.ui.viewmodel.AtThePlate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.PotExtras
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail

/** What goes in the pot from the spice shelf, and what it does. Not there at all with an empty shelf. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExtrasChoice(extras: PotExtras?, onTap: (String) -> Unit) {
    if (extras == null) return
    Spacer(Modifier.height(8.dp))
    Text("Extras", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        extras.offered.forEach { one ->
            FilterChip(
                selected = one.isPicked, enabled = one.isOpen, onClick = { onTap(one.addIn.id) },
                label = { Text("${one.addIn.name} ×${one.have}", style = MaterialTheme.typography.labelLarge) }
            )
        }
    }
    val does = extras.does
    when {
        does == null -> Text("Add one or two, and the whole batch gets them.", style = MaterialTheme.typography.bodySmall, color = Sage)
        extras.isUntried -> {
            Text("Together: ?", style = MaterialTheme.typography.bodyMedium, color = Milk)
            Text("You haven't cooked these together yet.", style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        does.isMix -> Text("Together: ${does.text.replaceFirstChar(Char::lowercase)}", style = MaterialTheme.typography.bodyMedium, color = Milk)
        else -> Text(does.text, style = MaterialTheme.typography.bodyMedium, color = Milk)
    }
}

/** What else is in a meal, and what it does. */
@Composable
internal fun ExtraLine(extra: AddIn?) {
    if (extra != null) Text("With ${extra.name.lowercase()}. ${extra.text}", style = MaterialTheme.typography.bodySmall, color = Milk)
}

/** Before a meal is given away: something rare is in it, and nobody there will pay for that. */
@Composable
internal fun WasteNote(food: PreparedFoodDetail?) {
    if (food?.extra != null) Text("This one has ${food.extra.name.lowercase()} in it. You get the same for it as for a plain one.", style = MaterialTheme.typography.bodySmall, color = Risky)
}

/** Puts an extra on a meal that's cooked already: which quality, then which extra. [meals] are the plain ones to spare. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AtThePlateDialog(choice: AtThePlate, meals: List<PreparedFoodDetail>, onAdd: (AddIn, PreparedFoodDetail) -> Unit, onDismiss: () -> Unit) {
    var grade by remember { mutableStateOf(meals.firstOrNull()?.grade) }
    var picked by remember { mutableStateOf<AddIn?>(null) }
    val meal = meals.find { it.grade == grade } ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(meal.name) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (meals.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    meals.forEach { FilterChip(selected = it.grade == grade, onClick = { grade = it.grade }, label = { Text("${Grade.fromOrdinal(it.grade).displayName} ×${it.quantity}") }) }
                }
                choice.shelf.forEach { (addIn, have) ->
                    FilterChip(selected = addIn == picked, onClick = { picked = addIn }, label = { Text("${addIn.name} ×$have") })
                }
                Text(picked?.text ?: "Pick one from the spice shelf.", style = MaterialTheme.typography.bodyMedium, color = if (picked == null) Sage else Milk)
            }
        },
        confirmButton = {
            val count = minOf(choice.mealsEach, meal.quantity)
            Button(onClick = { picked?.let { onAdd(it, meal) } }, enabled = picked != null) { Text(if (count == 1) "Add it to 1 meal" else "Add it to $count meals") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
