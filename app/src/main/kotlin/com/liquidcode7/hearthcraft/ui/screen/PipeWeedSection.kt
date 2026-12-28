package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.Leaf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.model.LeafAge
import com.liquidcode7.hearthcraft.data.model.Smoker
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.data.model.hasEmptyJar
import com.liquidcode7.hearthcraft.data.model.leaf
import com.liquidcode7.hearthcraft.data.model.nextAge
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.PipeWeedViewModel

/** Pipe-weed has beds of its own, and jars to age it in. None of it is there until they've found a leaf. */
@Composable
internal fun PipeWeedSection(gold: Int, viewModel: PipeWeedViewModel = hiltViewModel()) {
    val beds by viewModel.beds.collectAsState()
    val jars by viewModel.jars.collectAsState()
    val found by viewModel.found.collectAsState()
    val rules = viewModel.rules
    // A save from before leaves had to be found can still have some growing, or in a jar.
    if (found.isEmpty() && jars.isEmpty() && beds.all { it.leafId == null }) return
    var planting by remember { mutableStateOf<Int?>(null) }

    planting?.let { bedId ->
        LeafDialog(found, onChoose = { viewModel.plant(bedId, it); planting = null }, onDismiss = { planting = null })
    }

    Text("Pipe-weed", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp))
    beds.forEach { bed ->
        LeafBedCard(bed, rules, hasRoom = rules.hasEmptyJar(jars), canPlant = found.isNotEmpty(), onPlant = { planting = bed.id }, onHarvest = { viewModel.harvest(bed.id) })
    }
    rules.bedPrices.getOrNull(beds.size - 1)?.takeIf { found.isNotEmpty() }?.let { price ->
        Button(onClick = viewModel::buyBed, enabled = gold >= price, modifier = Modifier.fillMaxWidth()) { Text("New pipe-weed bed: $price gold") }
    }
    Text("Jars", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
    repeat(rules.jars) { id -> JarCard(jars.find { it.id == id }, rules, onEmpty = { viewModel.emptyJar(id) }) }
    Text(
        "A bed takes ${rules.hoursToGrow} hours and fills one jar with ${rules.harvest} pipefuls. The longer it's in the jar, the stronger it gets.",
        style = MaterialTheme.typography.bodySmall, color = Sage
    )
}

@Composable
private fun LeafBedCard(bed: LeafBed, rules: PipeWeed, hasRoom: Boolean, canPlant: Boolean, onPlant: () -> Unit, onHarvest: () -> Unit) {
    Entry {
        Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val leaf = bed.leafId?.let(rules::leaf)
            if (leaf == null) {
                Text("Bed ${bed.id + 1}: bare earth", style = MaterialTheme.typography.titleSmall)
                Button(onClick = onPlant, enabled = canPlant, modifier = Modifier.fillMaxWidth()) { Text("Plant pipe-weed") }
                return@Column
            }
            val left = (bed.readyAt - rememberNow()).coerceAtLeast(0)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Ring(fraction = 1f - left.toFloat() / (rules.hoursToGrow * HOUR_MS), color = Good, size = 64.dp, stroke = 5.dp) {
                    Text(if (left == 0L) "Ready" else clock(left), style = MaterialTheme.typography.labelMedium)
                }
                Column {
                    Text("Bed ${bed.id + 1}", style = MaterialTheme.typography.labelSmall, color = Sage)
                    Text(leaf.name, style = MaterialTheme.typography.titleMedium)
                }
            }
            if (left > 0L) return@Column
            Button(onClick = onHarvest, enabled = hasRoom, modifier = Modifier.fillMaxWidth()) { Text(if (hasRoom) "Fill a jar" else "No jar is empty") }
        }
    }
}

@Composable
private fun JarCard(jar: LeafJar?, rules: PipeWeed, onEmpty: () -> Unit) {
    val leaf = jar?.let { rules.leaf(it.leafId) }
    var isAsking by remember(jar?.filledAt) { mutableStateOf(false) }
    // It can take three days to fill one again, so one slip of the thumb shouldn't lose it.
    if (isAsking && jar != null) AlertDialog(
        onDismissRequest = { isAsking = false },
        title = { Text("Throw out ${pipefuls(jar.pipefuls)}?") },
        confirmButton = { TextButton(onClick = { isAsking = false; onEmpty() }) { Text("Throw it out") } },
        dismissButton = { TextButton(onClick = { isAsking = false }) { Text("Keep it") } }
    )
    Tile {
        if (jar == null || leaf == null) {
            Text("An empty jar", style = MaterialTheme.typography.bodyMedium, color = Sage)
            return@Tile
        }
        val now = rememberNow()
        val age = rules.ageOf(jar.filledAt, now)
        Text("${age.name} ${leaf.name}", style = MaterialTheme.typography.titleSmall)
        Text("${pipefuls(jar.pipefuls)} left", style = MaterialTheme.typography.bodySmall, color = Sage)
        Text(leafEffect(leaf.smokedBy, age), style = MaterialTheme.typography.labelMedium, color = Brass)
        rules.nextAge(jar.filledAt, now)?.let { next ->
            Text("${next.name} in ${clock(jar.filledAt + next.hours * HOUR_MS - now)}", style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        OutlinedButton(onClick = { isAsking = true }, modifier = Modifier.padding(top = 8.dp)) { Text("Throw it out") }
    }
}

@Composable
private fun LeafDialog(leaves: List<Leaf>, onChoose: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Which leaf?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                leaves.forEach { leaf ->
                    OutlinedButton(onClick = { onChoose(leaf.id) }, modifier = Modifier.fillMaxWidth()) { Text(leaf.name) }
                    Text("${leaf.note} ${leafPurpose(leaf.smokedBy)}", style = MaterialTheme.typography.bodySmall, color = Sage)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

internal fun pipefuls(count: Int): String = if (count == 1) "1 pipeful" else "$count pipefuls"

private fun leafPurpose(smoker: Smoker): String = when (smoker) {
    Smoker.COOK    -> "A pipe while you cook with care gives more XP."
    Smoker.COMPANY -> "A pipe before a fight gives everyone more Fate."
}

internal fun leafEffect(smoker: Smoker, age: LeafAge): String = when (smoker) {
    Smoker.COOK    -> practiceWords(age)
    Smoker.COMPANY -> "+${age.fatePercent}% Fate for everyone"
}

/** What a pipe does for the cook. */
internal fun practiceWords(age: LeafAge): String = "+${age.extraXp} XP when you cook with care"
