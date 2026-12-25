package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import com.liquidcode7.hearthcraft.data.model.Crop
import com.liquidcode7.hearthcraft.ui.viewmodel.BedDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.CropDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.GardenDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PlantDetail

/** The beds at home. They grow by the stops the player makes, not by the clock. */
@Composable
fun GardenTab(
    garden: GardenDetail?,
    onPlant: (bedId: Int, ingredientId: String, crop: Crop) -> Unit,
    onHarvest: (bedId: Int, plantAgain: Boolean) -> Unit
) {
    if (garden == null) return
    var plantingBed by remember { mutableStateOf<Int?>(null) }
    plantingBed?.let { bed ->
        PlantDialog(
            garden = garden,
            onChoose = { plant, crop -> onPlant(bed, plant, crop); plantingBed = null },
            onDismiss = { plantingBed = null }
        )
    }

    ScrollingColumn {
        Text("Compost: ${garden.compost}", style = MaterialTheme.typography.titleMedium)
        SmallNote("Every pot you cook leaves some. The garden grows while you're out.")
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
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Bed ${bed.id + 1}", style = MaterialTheme.typography.titleSmall)
            if (bed.cropName == null) {
                SmallNote("Bare earth.")
                OutlinedButton(onClick = onPlant) { Text("Plant") }
                return@Column
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(bed.cropName, style = MaterialTheme.typography.bodyMedium)
                GradeBadge(bed.grade.ordinal)
            }
            if (bed.stopsLeft > 0) {
                SmallNote("Ready after ${stops(bed.stopsLeft)}.")
                return@Column
            }
            Button(onClick = { onHarvest(true) }, enabled = bed.canPlantAgain, modifier = Modifier.fillMaxWidth()) {
                Text(if (bed.canPlantAgain) "Harvest and plant again" else "Not enough compost to plant again")
            }
            OutlinedButton(onClick = { onHarvest(false) }, modifier = Modifier.fillMaxWidth()) { Text("Just harvest") }
        }
    }
}

@Composable
private fun PlantDialog(garden: GardenDetail, onChoose: (String, Crop) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What will you plant?") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                SmallNote("Compost: ${garden.compost}. You get the quality you choose, and your worst plants go in first.")
                garden.toGrow.forEach { PlantChoices(it, onChoose) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PlantChoices(plant: PlantDetail, onChoose: (String, Crop) -> Unit) {
    Text(
        "${plant.name}: you have ${plant.owned}",
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 12.dp)
    )
    plant.crops.forEach { choice ->
        TextButton(
            onClick = { onChoose(plant.ingredientId, choice.crop) },
            enabled = choice.canAfford,
            modifier = Modifier.fillMaxWidth()
        ) { Text(costOf(choice)) }
    }
}

private fun costOf(choice: CropDetail): String {
    val plants = if (choice.plants == 0) "a neighbor spares you one" else "plant ${choice.plants}"
    val compost = if (choice.crop.compost > 0) ", ${choice.crop.compost} compost" else ""
    return "${choice.crop.grade.displayName}: $plants$compost, ${stops(choice.crop.stops)}"
}

private fun stops(count: Int): String = if (count == 1) "1 stop" else "$count stops"
