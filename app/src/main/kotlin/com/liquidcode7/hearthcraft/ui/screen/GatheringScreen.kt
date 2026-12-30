package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.Craft
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import com.liquidcode7.hearthcraft.ui.viewmodel.TravelViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.Sight
import com.liquidcode7.hearthcraft.engine.BEAUTY_CHANCE
import com.liquidcode7.hearthcraft.ui.viewmodel.GatheringViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.HarvestReadout
import kotlin.math.roundToInt

/** What being struck by beauty does. The mission says it too. */
internal val NEW_STRENGTH = "+${(BEAUTY_CHANCE * 100).roundToInt()}% inspiration chance in their next fight"

private const val GARDEN_ROWS = 78   // down to the turned earth in front of the cabbages

/** [wanted] is an ingredient they came here to find, or null when they're only looking. */
@Composable
fun GatheringScreen(
    tab: Int, onTab: (Int) -> Unit, isWaiting: (Place) -> Boolean, gold: Int, wanted: String?, onSetOut: () -> Unit, onGoTo: (Place) -> Unit,
    viewModel: GatheringViewModel = hiltViewModel(), travel: TravelViewModel = hiltViewModel()
) {
    val garden by viewModel.garden.collectAsState()
    val stay by travel.stay.collectAsState()
    val lastHarvest by viewModel.lastHarvest.collectAsState()
    val gardenPicture = Backdrop(Place.GARDEN, R.drawable.bree_garden, GARDEN_ROWS, rememberScrollState())
    LaunchedEffect(wanted) { viewModel.lookFor(wanted) }

    lastHarvest?.let { harvest ->
        // What happened on the way comes first, then being struck by beauty, each on its own, and then what they carried home.
        var hasPassed by remember(harvest) { mutableStateOf(false) }
        var pagesRead by remember(harvest) { mutableIntStateOf(0) }
        val isLit by viewModel.isBeaconLit.collectAsState()
        val visited = harvest.hidden.getOrNull(pagesRead)
        var hasLooked by remember(harvest) { mutableStateOf(false) }
        val sight = harvest.sights.firstOrNull()
        val passing = harvest.passing
        if (passing != null && !hasPassed) PassingPage(passing, harvest.company, onDone = { hasPassed = true })
        else if (visited != null) key(pagesRead) { HiddenPage(visited.first, visited.second, isLit, onLight = { viewModel.light(visited.first) }, onDone = { pagesRead++ }) }
        else if (sight != null && !hasLooked) SightDialog(sight, onDismiss = { hasLooked = true })
        else HarvestResultDialog(readout = harvest, onDismiss = { viewModel.clearLastHarvest() })
    }
    TabbedSection(
        section = Section.MAP, tab = tab, onTab = onTab,
        isWaiting = isWaiting,
        beside = { if (tab == Place.GARDEN.tab && stay.journey == null) Purse(gold) },   // for buying beds
        under = { CraftBar(if (tab == Place.GARDEN.tab) Craft.GARDENING else Craft.GATHERING) },
        backdrop = gardenPicture.takeIf { stay.isInBree }
    ) { place ->
        when (place) {
            Place.GARDEN -> if (stay.journey != null) BackInBree("There's nowhere to plant anything on the Road. Whatever is ripe will wait for you.") else GardenTab(
                garden = garden,
                backdrop = gardenPicture.takeIf { stay.isInBree },
                onPlant = { bed, plant -> viewModel.plant(bed, plant) },
                onHarvest = { viewModel.harvestBed(it) },
                onBuyBed = { viewModel.buyBed() },
                onGather = { onGoTo(Place.MAP) },
                onTrade = { viewModel.tradeBasket(it) }
            )
            else -> MapTab(viewModel, stay, wanted, onSetOut, onCook = { onGoTo(Place.COOK) }, onOpenInn = { onGoTo(Place.INN) })
        }
    }
}

@Composable
private fun SightDialog(sight: Sight, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SightPicture(sight)
                Text(NEW_STRENGTH, style = MaterialTheme.typography.titleSmall, color = Milk)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Go on") } }
    )
}

@Composable
private fun HarvestResultDialog(readout: HarvestReadout, onDismiss: () -> Unit) {
    val totalXp = readout.baseXp + readout.discoveryBonusXp
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Harvest") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                readout.items.forEach { item ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(
                            item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (item.isNew) {
                            Text(
                                "New",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            "×${item.quantity}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                readout.news.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
                if (readout.gardeningXp > 0) Text("+${readout.gardeningXp} gardening XP", style = MaterialTheme.typography.labelMedium, color = Good, modifier = Modifier.padding(top = 8.dp))
                if (totalXp == 0) return@Column
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Gathering XP", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("+${readout.baseXp}", style = MaterialTheme.typography.labelSmall)
                }
                if (readout.discoveryBonusXp > 0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Discovery bonus", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary)
                        Text("+${readout.discoveryBonusXp}", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.labelSmall)
                        Text("+$totalXp XP", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Take it all") }
        }
    )
}
