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

/** The beds at home. They grow by the time the player spends outdoors, not by the clock. */
@Composable
fun GardenTab(
    garden: GardenDetail?,
    minutesPerStop: Int,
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
            onChoose = { plant -> onPlant(bed.id, plant); plantingBed = null },
            onDismiss = { plantingBed = null }
        )
    }

    ScrollingColumn {
        SmallNote("The garden grows while you're out. A bed gives ${garden.harvest} for every ${garden.stopsToGrow * minutesPerStop} minutes you spend outdoors, for good.")
        garden.beds.forEach { bed ->
            BedCard(bed, minutesPerStop, canChange = garden.toGrow.any { it.ingredientId != bed.cropId }, onPlant = { plantingBed = bed }, onHarvest = { onHarvest(bed.id) }, onGather = onGather)
        }
        garden.bedPrice?.let { price ->
            SmallNote("You have ${garden.gold} gold.")
            Button(onClick = onBuyBed, enabled = garden.gold >= price, modifier = Modifier.fillMaxWidth()) { Text("New bed: $price gold") }
        }
        SmallNote("Go for a plant a few times and you'll bring back a clipping. One is all you need to grow it.")
    }
}

@Composable
private fun SmallNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun BedCard(bed: BedDetail, minutesPerStop: Int, canChange: Boolean, onPlant: () -> Unit, onHarvest: () -> Unit, onGather: () -> Unit) {
    Entry {
        Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Bed ${bed.id + 1}", style = MaterialTheme.typography.titleSmall)
            if (bed.cropName == null) {
                SmallNote("Bare earth.")
                if (canChange) OutlinedButton(onClick = onPlant) { Text("Plant") }
                else Missing("Nothing to plant yet. Go for a plant a few times to get a clipping.", "Gather", onGather)
                return@Column
            }
            Text(bed.cropName, style = MaterialTheme.typography.bodyMedium)
            if (bed.stopsLeft > 0) SmallNote("Ready after ${bed.stopsLeft * minutesPerStop} more minutes outdoors.")
            else Button(onClick = onHarvest, modifier = Modifier.fillMaxWidth()) { Text("Harvest") }
            if (canChange) OutlinedButton(onClick = onPlant) { Text("Grow something else") }
        }
    }
}

@Composable
private fun PlantDialog(plants: List<PlantDetail>, onChoose: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What will you grow?") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                plants.forEach { plant ->
                    OutlinedButton(onClick = { onChoose(plant.ingredientId) }, modifier = Modifier.fillMaxWidth()) { Text(plant.name) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
