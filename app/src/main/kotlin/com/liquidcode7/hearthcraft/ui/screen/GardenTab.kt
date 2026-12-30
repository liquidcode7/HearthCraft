package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.BuildPage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BedDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.GardenDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PlantDetail

/** The beds where they are. The player chooses what goes in, and the clock does the rest. */
@Composable
fun GardenTab(
    garden: GardenDetail?,
    backdrop: Backdrop?,
    onPlant: (bedId: Int, ingredientId: String) -> Unit,
    onHarvest: (bedId: Int) -> Unit,
    onBuyBed: () -> Unit,
    onGather: () -> Unit
) {
    if (garden == null) return
    var plantingBed by remember { mutableStateOf<BedDetail?>(null) }
    plantingBed?.let { bed ->
        PlantDialog(
            plants = garden.toGrow.filter { it.ingredientId != bed.cropId },
            minutesFor = bed.minutesFor,
            onChoose = { plant -> onPlant(bed.id, plant); plantingBed = null },
            onDismiss = { plantingBed = null }
        )
    }

    ScrollingColumn(backdrop?.scroll ?: rememberScrollState()) {
        backdrop?.let { Spacer(Modifier.height(it.room)) }
        Text("Clippings", style = MaterialTheme.typography.titleSmall)
        SmallNote(garden.toGrow.joinToString(", ") { it.name }.ifEmpty { "None yet." })
        val firstReady = garden.beds.find { it.cropName != null && it.readyAtMs <= rememberNow() }
        garden.beds.forEach { bed ->
            BedCard(bed, isMain = bed == firstReady, canChange = garden.toGrow.any { it.ingredientId != bed.cropId }, onPlant = { plantingBed = bed }, onHarvest = { onHarvest(bed.id) }, onGather = onGather)
        }
        if (garden.note.isNotEmpty()) SmallNote(garden.note)
        SmallNote("A bed takes ${garden.minutesToGrow} minutes and gives ${garden.harvest}. Plant something different from last time and it takes ${garden.minutesAfterAnotherCrop}. Then it's ready to plant again, and one clipping is all you ever need.")
        SmallNote("Each part of a day out has a ${garden.clippingChance}% chance of a clipping at gathering level ${garden.gatheringLevel}. It goes up with your level.")
        PipeWeedSection()
        WorkingHere(BuildPage.GARDEN, "Grows back by itself")
        val price = garden.bedPrice
        val leafPrice = leafBedPrice()
        UpgradesHere(BuildPage.GARDEN, hasOthers = price != null || leafPrice != null, others = {
            if (price != null) UpgradeCard("Another garden bed", "Grow one more thing at once.", "Buy it", price, garden.gold, verb = "Dig it", onBuild = onBuyBed)
            if (leafPrice != null) LeafBedCard(leafPrice, garden.gold)
        })
    }
}

@Composable
private fun SmallNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun BedCard(bed: BedDetail, isMain: Boolean, canChange: Boolean, onPlant: () -> Unit, onHarvest: () -> Unit, onGather: () -> Unit) {
    Entry {
        Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (bed.cropName == null) {
                Text("Bed ${bed.number}: bare earth", style = MaterialTheme.typography.titleSmall)
                bed.lastCropName?.let { SmallNote("Last time: $it. Anything else will grow faster.") }
                if (canChange) OtherButton(onClick = onPlant, modifier = Modifier.fillMaxWidth()) { Text("Plant something") }
                else Missing("Nothing to plant yet. You'll find a clipping now and then on your days out.", "Go out", onGather)
                return@Column
            }
            val left = (bed.readyAtMs - rememberNow()).coerceAtLeast(0)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Ring(fraction = 1f - left.toFloat() / bed.growingMs, color = Good, size = 64.dp, stroke = 5.dp) {
                    Text(if (left == 0L) "Ready" else clock(left), style = MaterialTheme.typography.labelMedium)
                }
                Column {
                    Text("Bed ${bed.number}", style = MaterialTheme.typography.labelSmall, color = Sage)
                    Text(bed.cropName, style = MaterialTheme.typography.titleMedium)
                }
            }
            if (left == 0L && isMain) Button(onClick = onHarvest, modifier = Modifier.fillMaxWidth()) { Text("Harvest") }
            else if (left == 0L) OtherButton(onClick = onHarvest, modifier = Modifier.fillMaxWidth()) { Text("Harvest") }
            if (canChange) OtherButton(onClick = onPlant) { Text("Grow something else") }
        }
    }
}

@Composable
private fun PlantDialog(plants: List<PlantDetail>, minutesFor: Map<String, Int>, onChoose: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What will you grow?") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                plants.forEach { plant ->
                    OutlinedButton(onClick = { onChoose(plant.ingredientId) }, modifier = Modifier.fillMaxWidth()) { Text("${plant.name}, ${minutesFor.getValue(plant.ingredientId)} min") }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
