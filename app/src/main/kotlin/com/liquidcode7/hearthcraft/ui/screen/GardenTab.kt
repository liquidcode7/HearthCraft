package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.viewmodel.BedDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.GardenDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PlantDetail

/** The beds at home. They grow by the stops the player makes, not by the clock. */
@Composable
fun GardenTab(
    garden: GardenDetail?,
    onPlant: (bedId: Int, ingredientId: String) -> Unit,
    onHarvest: (bedId: Int, plantAgain: Boolean) -> Unit
) {
    if (garden == null) return
    var plantingBed by remember { mutableStateOf<Int?>(null) }
    plantingBed?.let { bed ->
        PlantDialog(
            garden = garden,
            onChoose = { plant -> onPlant(bed, plant); plantingBed = null },
            onDismiss = { plantingBed = null }
        )
    }

    ScrollingColumn {
        SmallNote("The garden grows while you're out. Every bed gives ${garden.harvest}, ready after ${stops(garden.stopsToGrow)}.")
        garden.beds.forEach { bed -> BedCard(bed, onPlant = { plantingBed = bed.id }, onHarvest = { onHarvest(bed.id, it) }) }
        SmallNote(garden.note)
    }
}

@Composable
private fun SmallNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun BedCard(bed: BedDetail, onPlant: () -> Unit, onHarvest: (plantAgain: Boolean) -> Unit) {
    Entry {
        Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Bed ${bed.id + 1}", style = MaterialTheme.typography.titleSmall)
            if (bed.cropName == null) {
                SmallNote("Bare earth.")
                OutlinedButton(onClick = onPlant) { Text("Plant") }
                return@Column
            }
            Text(bed.cropName, style = MaterialTheme.typography.bodyMedium)
            if (bed.stopsLeft > 0) {
                SmallNote("Ready after ${stops(bed.stopsLeft)}.")
                return@Column
            }
            Button(onClick = { onHarvest(true) }, modifier = Modifier.fillMaxWidth()) { Text("Harvest and plant again") }
            OutlinedButton(onClick = { onHarvest(false) }, modifier = Modifier.fillMaxWidth()) { Text("Just harvest") }
        }
    }
}

@Composable
private fun PlantDialog(garden: GardenDetail, onChoose: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What will you plant?") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                garden.toGrow.forEach { plant ->
                    TextButton(onClick = { onChoose(plant.ingredientId) }, enabled = plant.canPlant, modifier = Modifier.fillMaxWidth()) {
                        Text("${plant.name}: ${costOf(plant)}")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun costOf(plant: PlantDetail): String =
    if (plant.plants == 0) "a neighbor spares you one" else "plant ${plant.plants} of your ${plant.owned}"

private fun stops(count: Int): String = if (count == 1) "1 stop" else "$count stops"
