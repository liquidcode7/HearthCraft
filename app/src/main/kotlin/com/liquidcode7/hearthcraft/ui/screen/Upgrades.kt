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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.BuildPage
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.HouseViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.WorkingBuild

/** Everything that can be added to this [page], at the bottom of it, and what's there already. [others] are the cards that aren't in the house's own list. */
@Composable
internal fun UpgradesHere(page: BuildPage, viewModel: HouseViewModel = hiltViewModel(), others: @Composable () -> Unit = {}, hasOthers: Boolean = false) {
    val detail by viewModel.detail.collectAsState()
    val justBuilt by viewModel.justBuilt.collectAsState()
    justBuilt?.takeIf { it.page == page }?.let { build ->
        AlertDialog(
            onDismissRequest = viewModel::builtSeen, title = { Text(build.name) }, text = { Text(build.builtWords) },
            confirmButton = { Button(onClick = viewModel::builtSeen) { Text("Done") } }
        )
    }
    val house = detail ?: return
    val here = house.upgrades.filter { it.build.page == page }
    val built = house.built.filter { it.page == page && it.makes == null }
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (here.isNotEmpty() || hasOthers) SectionHeading("What you can add here")
        others()
        here.forEach { upgrade ->
            val soFar = if (upgrade.of > 1 && !upgrade.isOpen && upgrade.soFar > 0) " (${upgrade.soFar} of ${upgrade.of})" else ""
            UpgradeCard(upgrade.build.name, upgrade.build.note, upgrade.build.way, upgrade.build.price, house.gold, locked = if (upgrade.isOpen) null else upgrade.words + soFar, onBuild = { viewModel.build(upgrade.build) })
        }
        if (built.isNotEmpty()) Text("Built: ${built.joinToString(", ") { it.name }}", style = MaterialTheme.typography.bodySmall, color = Sage)
    }
}

/** Something to add: what it does, how it's come by, what it costs, and one button. [locked] is what to do next, for one that isn't open yet. */
@Composable
internal fun UpgradeCard(name: String, note: String, way: String, price: Int, gold: Int, locked: String? = null, verb: String = "Build it", onBuild: () -> Unit) {
    val short = price - gold
    Tile {
        Row {
            Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(if (price == 0) "Free" else "$price gold", style = MaterialTheme.typography.labelLarge, color = Milk)
        }
        Text(note, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
        Text(way, style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 6.dp))
        OtherButton(onClick = onBuild, enabled = locked == null && short <= 0, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(when {
                locked != null -> locked
                short > 0 -> "You need $short more gold"
                price == 0 -> verb
                else -> "$verb: $price gold"
            })
        }
    }
}

/** What's built on this [page] that turns something out, and what turned up in it last time. */
@Composable
internal fun WorkingHere(page: BuildPage, title: String, viewModel: HouseViewModel = hiltViewModel()) {
    val detail by viewModel.detail.collectAsState()
    val found by viewModel.found.collectAsState()
    val working = detail?.working.orEmpty().filter { it.build.page == page }
    if (working.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeading(title)
        working.forEach { Working(it, onStart = { viewModel.start(it.build) }, onCollect = { viewModel.collect(it.build) }) }
        found?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

/** The smokehouse, the orchard, the cellar or a still, and what it's doing. */
@Composable
internal fun Working(work: WorkingBuild, onStart: () -> Unit, onCollect: () -> Unit) {
    val now = rememberNow()
    val makes = work.build.makes ?: return
    val isReady = work.readyAt != null && work.readyAt <= now
    Tile {
        Row {
            Text(work.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (isReady) WaitingDot()
        }
        work.draught?.let { Text(it.text, style = MaterialTheme.typography.bodySmall, color = Sage) }
        when {
            isReady -> OtherButton(onClick = onCollect, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Take ${makes.quantity} ${work.makesName.lowercase()}") }
            work.readyAt != null -> Text("${makes.quantity} ${work.makesName.lowercase()} in ${clock(work.readyAt - now)}", style = MaterialTheme.typography.bodyMedium, color = Sage)
            else -> {
                val (name, only) = work.takes.entries.singleOrNull()?.toPair() ?: (null to null)
                if (only == null) Column(Modifier.padding(top = 8.dp)) { work.takes.forEach { (what, line) -> PotLineRow(line, what) } }
                OtherButton(onClick = onStart, enabled = work.takes.values.all { it.isEnough }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(if (only == null) makes.verb else "${makes.verb} ${only.need} ${name?.lowercase()} (you have ${only.have})")
                }
            }
        }
    }
}
