package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.model.Fetch
import com.liquidcode7.hearthcraft.data.model.Leaf
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.model.emptyJars
import com.liquidcode7.hearthcraft.data.model.fetchPrice
import com.liquidcode7.hearthcraft.data.model.leaf
import com.liquidcode7.hearthcraft.data.model.tapped
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.PipeWeedViewModel

/** Pays a hobbit to walk to Bree for pipe-weed, so the company doesn't have to. It isn't there until they've found a leaf. */
@Composable
internal fun FetchTile(viewModel: PipeWeedViewModel = hiltViewModel()) {
    val found by viewModel.found.collectAsState()
    val jars by viewModel.jars.collectAsState()
    val gold by viewModel.gold.collectAsState()
    val fetching by viewModel.fetching.collectAsState()
    val beds by viewModel.breeBeds.collectAsState()
    val rules = viewModel.rules
    if (found.isEmpty()) return
    val empty = rules.emptyJars(jars)
    val gone = fetching
    Tile(isMarked = gone != null && gone.backAt <= rememberNow()) {
        Text("Pipe-weed from Bree", style = MaterialTheme.typography.titleSmall)
        if (gone == null) Asking(rules, found, beds, gold, empty, onSend = viewModel::sendForLeaf)
        else Waiting(rules, gone, empty, onTake = viewModel::takeLeaf)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Asking(rules: PipeWeed, found: List<Leaf>, beds: List<LeafBed>, gold: Int, empty: Int, onSend: (List<String>) -> Unit) {
    val asked = rules.fetching
    var picked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    Text(
        "A hobbit here will walk to Bree and back for you. It takes ${asked.hours} hours, and they bring ${asked.jars} full jars. They pick what's ripe in your beds there. Anything else they buy, for ${asked.goldToBuy} gold more a jar.",
        style = MaterialTheme.typography.bodyMedium
    )
    val now = rememberNow()
    val ripe = beds.filter { it.leafId != null && it.readyAt <= now }
    Text(
        if (ripe.isEmpty()) "Nothing is ripe in your beds." else "Ripe in your beds: ${ripe.mapNotNull { bed -> bed.leafId?.let(rules::leaf)?.name }.joinToString(" and ")}",
        style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 6.dp)
    )
    val price = rules.fetchPrice(picked, beds, now)
    Text("Pick two, or the same one twice", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        found.forEach { leaf ->
            val count = picked.count { it == leaf.id }
            FilterChip(selected = count > 0, onClick = { picked = picked.tapped(leaf.id, asked.jars) }, label = { Text(if (count > 1) "${leaf.name} ×$count" else leaf.name) })
        }
    }
    val hasRoom = empty >= asked.jars
    Button(
        onClick = { onSend(picked) },
        enabled = hasRoom && gold >= price && picked.size == asked.jars,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
    ) { Text(if (hasRoom) "Send them: $price gold" else "You need ${asked.jars} empty jars") }
}

@Composable
private fun Waiting(rules: PipeWeed, gone: Fetch, empty: Int, onTake: () -> Unit) {
    val left = gone.backAt - rememberNow()
    if (gone.seedlingsFor.isNotEmpty()) Text(if (left > 0) "They'll bring seedlings for the patch too." else "They have the seedlings for the patch.", style = MaterialTheme.typography.bodyMedium)
    Text(gone.leaves.mapNotNull { rules.leaf(it)?.name }.joinToString(" and "), style = MaterialTheme.typography.bodyMedium)
    if (left > 0) Text("Back in ${clock(left)}", style = MaterialTheme.typography.bodyMedium)
    else Button(onClick = onTake, enabled = empty > 0 || gone.seedlingsFor.isNotEmpty(), modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(when {
            gone.seedlingsFor.isNotEmpty() -> if (empty > 0) "Take the seedlings and fill your jars" else "Take the seedlings"
            empty > 0 -> "Fill your jars"
            else -> "No jar is empty"
        })
    }
}
