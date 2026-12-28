package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.SPICE_SHELF
import com.liquidcode7.hearthcraft.data.model.addInsLeftFor
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Sage

private val UNDER_THE_PLATE = 56.dp     // in line with the meal, past the face

/** One add-in for someone's meal. Not there at all without a shelf, or anything on it for them. */
@Composable
internal fun AddInChoice(name: String, memberId: String, home: Household, all: List<AddIn>, onPick: (String?) -> Unit) {
    if (SPICE_SHELF !in home.built) return
    val offered = all.filter { home.addInsLeftFor(memberId, it.id) > 0 }
    if (offered.isEmpty()) return
    val picked = offered.find { it.id == home.packed[memberId] }
    val favorite = all.find { it.isLovedBy(memberId) }?.takeIf { memberId in home.favorites }
    var isOpen by rememberSaveable(memberId) { mutableStateOf(false) }
    Column(modifier = Modifier.padding(start = UNDER_THE_PLATE)) {
        FilterChip(
            selected = picked != null, onClick = { isOpen = !isOpen },
            label = { Text(picked?.let { "With ${it.name.lowercase()}" } ?: "Add something to it") }
        )
        picked?.let { Text(it.text, style = MaterialTheme.typography.bodySmall, color = Brass) }
        favorite?.let { Text("$name's favorite is ${it.name.lowercase()}.", style = MaterialTheme.typography.bodySmall, color = Sage) }
        if (isOpen) offered.forEach { addIn ->
            Entry(modifier = Modifier.clickable { onPick(if (addIn == picked) null else addIn.id); isOpen = false }) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text("${addIn.name} ×${home.addInsLeftFor(memberId, addIn.id)}", style = MaterialTheme.typography.titleSmall, color = if (addIn == picked) Brass else Color.Unspecified)
                    Text(addIn.text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
