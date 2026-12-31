package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.theme.Milk
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.model.MINUTE_MS
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.Leaf
import com.liquidcode7.hearthcraft.data.model.LeafAge
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.model.Smoker
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.data.model.hasEmptyJar
import com.liquidcode7.hearthcraft.data.model.leaf
import com.liquidcode7.hearthcraft.data.model.nextAge
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.PipeWeedViewModel

/** What the next pipe-weed bed costs, or null when there isn't one to buy here. */
@Composable
internal fun leafBedPrice(viewModel: PipeWeedViewModel = hiltViewModel()): Int? {
    val beds by viewModel.beds.collectAsState()
    val found by viewModel.found.collectAsState()
    val land by viewModel.land.collectAsState()
    val rules by viewModel.rules.collectAsState()
    return rules.bedPrices.getOrNull(beds.size - 1)?.takeIf { land?.id == BREE_LAND && found.isNotEmpty() }
}

@Composable
internal fun LeafBedCard(price: Int, gold: Int, viewModel: PipeWeedViewModel = hiltViewModel()) =
    UpgradeCard("Another pipe-weed bed", "Grow two leaves at once.", "Buy it", price, gold, verb = "Dig it", onBuild = viewModel::buyBed)

/** Pipe-weed has beds of its own, and jars to age it in, which go where the cook goes. Past Bree the ground has to be mended first. None of it is there until they've found a leaf. */
@Composable
internal fun PipeWeedSection(viewModel: PipeWeedViewModel = hiltViewModel()) {
    val beds by viewModel.beds.collectAsState()
    val jars by viewModel.jars.collectAsState()
    val found by viewModel.found.collectAsState()
    val patch by viewModel.patch.collectAsState()
    val rules by viewModel.rules.collectAsState()
    // A save from before leaves had to be found can still have some growing, or in a jar.
    if (found.isEmpty() && jars.isEmpty() && beds.all { it.leafId == null }) return
    var planting by remember { mutableStateOf<Int?>(null) }

    planting?.let { bedId ->
        LeafDialog(found, onChoose = { viewModel.plant(bedId, it); planting = null }, onDismiss = { planting = null })
    }

    Text("Pipe-weed", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp))
    patch?.takeIf { it.isAsked }?.let { PatchTile(it, onDigIn = viewModel::digIn) }
    beds.forEachIndexed { i, bed ->
        LeafBedEntry(bed, number = i + 1, rules, hasRoom = rules.hasEmptyJar(jars), canPlant = found.isNotEmpty(), onPlant = { planting = bed.id }, onHarvest = { viewModel.harvest(bed.id) })
    }
    Text("Jars", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
    jars.forEach { jar -> JarCard(jar, rules, onEmpty = { viewModel.emptyJar(jar.id) }) }
    val empty = rules.jars - jars.size
    if (empty > 0) Text(if (empty == 1) "1 jar is empty." else "$empty jars are empty.", style = MaterialTheme.typography.bodyMedium, color = Sage)
    if (beds.isEmpty() && patch?.isAsked != true) Text("The beds are in Bree. The jars come along.", style = MaterialTheme.typography.bodySmall, color = Sage)
    if (beds.isNotEmpty()) Text(
        "A bed takes ${lengthOf(rules.minutesToGrow)} and fills ${jarsFilled(rules)} with ${rules.ownHarvest} pipefuls${if (rules.secondJarChance > 0) " each" else ""}. Old Toby gets better in the jar. The others are as good fresh.",
        style = MaterialTheme.typography.bodySmall, color = Sage
    )
}

private fun jarsFilled(rules: PipeWeed): String = when (rules.secondJarChance) {
    0 -> "one jar"
    100 -> "two jars"
    else -> "one jar, or sometimes two,"
}

@Composable
private fun LeafBedEntry(bed: LeafBed, number: Int, rules: PipeWeed, hasRoom: Boolean, canPlant: Boolean, onPlant: () -> Unit, onHarvest: () -> Unit) {
    Entry {
        Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val leaf = bed.leafId?.let(rules::leaf)
            if (leaf == null) {
                Text("Bed $number: bare earth", style = MaterialTheme.typography.titleSmall)
                OtherButton(onClick = onPlant, enabled = canPlant, modifier = Modifier.fillMaxWidth()) { Text("Plant pipe-weed") }
                return@Column
            }
            val left = (bed.readyAt - rememberNow()).coerceAtLeast(0)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Ring(fraction = 1f - left.toFloat() / (rules.minutesToGrow * MINUTE_MS), color = Good, size = 64.dp, stroke = 5.dp) {
                    Text(if (left == 0L) "Ready" else clock(left), style = MaterialTheme.typography.labelMedium)
                }
                Column {
                    Text("Bed $number", style = MaterialTheme.typography.labelSmall, color = Sage)
                    Text(leaf.name, style = MaterialTheme.typography.titleMedium)
                }
            }
            if (left > 0L) return@Column
            OtherButton(onClick = onHarvest, enabled = hasRoom, modifier = Modifier.fillMaxWidth()) { Text(if (hasRoom) "Fill a jar" else "No jar is empty") }
        }
    }
}

@Composable
private fun JarCard(jar: LeafJar, rules: PipeWeed, onEmpty: () -> Unit) {
    val leaf = rules.leaf(jar.leafId) ?: return
    var isAsking by remember(jar.filledAt) { mutableStateOf(false) }
    // It can take a day and a half to fill one again, so one slip of the thumb shouldn't lose it.
    if (isAsking) AlertDialog(
        onDismissRequest = { isAsking = false },
        title = { Text("Throw out ${pipefuls(jar.pipefuls)}?") },
        confirmButton = { TextButton(onClick = { isAsking = false; onEmpty() }) { Text("Throw it out") } },
        dismissButton = { TextButton(onClick = { isAsking = false }) { Text("Keep it") } }
    )
    Tile {
        val now = rememberNow()
        val age = rules.ageOf(jar.filledAt, now)
        val isForTheCook = leaf.smokedBy == Smoker.COOK
        Text(if (isForTheCook) "${age.name} ${leaf.name}" else leaf.name, style = MaterialTheme.typography.titleSmall)
        Text("${pipefuls(jar.pipefuls)} left", style = MaterialTheme.typography.bodySmall, color = Sage)
        Text(if (isForTheCook) practiceWords(age) else leaf.text, style = MaterialTheme.typography.labelMedium, color = Milk)
        if (isForTheCook) rules.nextAge(jar.filledAt, now)?.let { next ->
            Text("${next.name} in ${clock(jar.filledAt + next.hours * HOUR_MS - now)}", style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        OutlinedButton(onClick = { isAsking = true }, modifier = Modifier.padding(top = 8.dp)) { Text("Throw it out") }
    }
}

/** The leaves they can plant, by name. Tapping one opens it to say what it does, with a button to plant it. */
@Composable
private fun LeafDialog(leaves: List<Leaf>, onChoose: (String) -> Unit, onDismiss: () -> Unit) {
    var open by rememberSaveable { mutableStateOf<String?>(null) }      // one at a time, so the list stays short
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Which leaf?") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                leaves.forEach { leaf ->
                    LeafRow(leaf, isOpen = leaf.id == open, onTap = { open = if (open == leaf.id) null else leaf.id }, onPlant = { onChoose(leaf.id) })
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LeafRow(leaf: Leaf, isOpen: Boolean, onTap: () -> Unit, onPlant: () -> Unit) {
    Tile(modifier = Modifier.animateContentSize(), isMarked = isOpen, onClick = onTap) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(leaf.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = if (isOpen) "Close" else "Open", tint = Sage)
        }
        if (!isOpen) return@Tile
        Text(leafPurpose(leaf), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        Text(leaf.note, style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 4.dp))
        OtherButton(onClick = onPlant, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("Plant it") }
    }
}

internal fun pipefuls(count: Int): String = if (count == 1) "1 pipeful" else "$count pipefuls"

private fun leafPurpose(leaf: Leaf): String = if (leaf.smokedBy == Smoker.COOK) "A pipe while you cook with care gives more XP." else leaf.text

/** What a pipe does for the cook. */
internal fun practiceWords(age: LeafAge): String = "+${age.extraXp} XP when you cook with care"
