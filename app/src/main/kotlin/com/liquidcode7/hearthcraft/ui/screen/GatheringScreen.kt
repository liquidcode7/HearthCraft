package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.GatheringViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.HarvestReadout

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GatheringScreen(viewModel: GatheringViewModel = hiltViewModel()) {
    val garden by viewModel.garden.collectAsState()
    val forageSession by viewModel.forageSession.collectAsState()
    val lastHarvest by viewModel.lastHarvest.collectAsState()
    val gatheringXp by viewModel.gatheringXpProgress.collectAsState()
    val day by viewModel.day.collectAsState()
    val map by viewModel.map.collectAsState()
    val sights by viewModel.sights.collectAsState()
    val fieldPages by viewModel.fieldPages.collectAsState()
    val showPostForageNudge by viewModel.showPostForageNudge.collectAsState()
    val subTab by viewModel.gatherSubTab.collectAsState()
    val wildReady by viewModel.wildReady.collectAsState()

    val bedsReady = garden?.beds.orEmpty().count { it.cropName != null && it.stopsLeft == 0 }

    val pagerState = rememberPagerState(pageCount = { 3 })
    LaunchedEffect(subTab) { if (pagerState.currentPage != subTab) pagerState.animateScrollToPage(subTab) }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .collect { settled -> if (settled != subTab) viewModel.selectGatherSubTab(settled) }
    }

    if (lastHarvest != null) {
        HarvestResultDialog(readout = lastHarvest!!, onDismiss = { viewModel.clearLastHarvest() })
    }
    Column(modifier = Modifier.fillMaxSize()) {
        // ── Fixed header (does not scroll) ────────────────────────────────
        Column(modifier = Modifier.padding(start = SCREEN_EDGE, end = SCREEN_EDGE, top = 12.dp)) {
            ScreenTitle("Gathering")
            Spacer(modifier = Modifier.height(8.dp))
            SkillBar("Gathering", gatheringXp.level, gatheringXp.earned, gatheringXp.needed)
        }

        // ── Sub-tab row ───────────────────────────────────────────────────
        TabRow(selectedTabIndex = subTab, modifier = Modifier.padding(horizontal = SCREEN_EDGE)) {
            Tab(
                selected = subTab == 0,
                onClick = { viewModel.selectGatherSubTab(0) },
                unselectedContentColor = Sage,
                text = { BadgedBox(badge = { if (wildReady) Badge() }) { Text("Go out") } }
            )
            Tab(
                selected = subTab == 1,
                onClick = { viewModel.selectGatherSubTab(1) },
                unselectedContentColor = Sage,
                text = {
                    // Beside the word, because a badge with a number covers its last letter.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Garden")
                        if (bedsReady > 0) Badge(modifier = Modifier.padding(start = 4.dp)) { Text(bedsReady.toString()) }
                    }
                }
            )
            Tab(
                selected = subTab == 2,
                onClick = { viewModel.selectGatherSubTab(2) },
                unselectedContentColor = Sage,
                text = { Text("Field book") }
            )
        }
        HorizontalDivider()

        // ── Paged content ─────────────────────────────────────────────────
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                1 -> GardenTab(
                    garden = garden,
                    onPlant = { bed, plant -> viewModel.plant(bed, plant) },
                    onHarvest = { viewModel.harvestBed(it) },
                    onBuyBed = { viewModel.buyBed() }
                )
                0 -> OutingTab(
                    day = day,
                    outing = forageSession,
                    minutesPerStop = viewModel.minutesPerStop,
                    routeOf = { viewModel.routeOf(it) },
                    showKitchenNudge = showPostForageNudge,
                    onPlan = { part, stop -> viewModel.planStop(part, stop) },
                    onSetOut = { viewModel.setOut() },
                    onCollect = { viewModel.collectForage() },
                    onDismissNudge = { viewModel.dismissPostForageNudge() }
                )
                2 -> FieldBookTab(map, sights, fieldPages)
            }
        }
    }
}

@Composable
private fun HarvestResultDialog(readout: HarvestReadout, onDismiss: () -> Unit) {
    val totalXp = readout.baseXp + readout.discoveryBonusXp
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Harvest") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                readout.sights.forEach { SightPicture(it) }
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
