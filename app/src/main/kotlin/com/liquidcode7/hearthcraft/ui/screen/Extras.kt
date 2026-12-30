package com.liquidcode7.hearthcraft.ui.screen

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
