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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.ui.viewmodel.GatheringViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.HarvestReadout
import com.liquidcode7.hearthcraft.ui.util.formatMs
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GatheringScreen(viewModel: GatheringViewModel = hiltViewModel()) {
    val garden by viewModel.garden.collectAsState()
    val forageSession by viewModel.forageSession.collectAsState()
    val lastHarvest by viewModel.lastHarvest.collectAsState()
    val gatheringXp by viewModel.gatheringXpProgress.collectAsState()
    val day by viewModel.day.collectAsState()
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
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 0.dp)) {
            Text("Gathering", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(4.dp))
            XpBar(
                label = "Gathering",
                level = gatheringXp.level,
                earned = gatheringXp.earned,
                needed = gatheringXp.needed
            )
            Spacer(modifier = Modifier.height(8.dp))
            // Status strip — quick glance at what's running
            GatherStatusStrip(bedsReady, forageSession)
        }

        // ── Sub-tab row ───────────────────────────────────────────────────
        TabRow(selectedTabIndex = subTab, modifier = Modifier.padding(horizontal = 16.dp)) {
            Tab(
                selected = subTab == 0,
                onClick = { viewModel.selectGatherSubTab(0) },
                text = { BadgedBox(badge = { if (wildReady) Badge() }) { Text("Go out") } }
            )
            Tab(
                selected = subTab == 1,
                onClick = { viewModel.selectGatherSubTab(1) },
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
                    onPlant = { bed, plant, crop -> viewModel.plant(bed, plant, crop) },
                    onHarvest = { bed, plantAgain -> viewModel.harvestBed(bed, plantAgain) }
                )
                0 -> OutingTab(
                    day = day,
                    outing = forageSession,
                    minutesPerStop = viewModel.minutesPerStop,
                    routeOf = { viewModel.routeOf(it) },
                    showKitchenNudge = showPostForageNudge,
                    onPlan = { part, placeId -> viewModel.planStop(part, placeId) },
                    onSetOut = { viewModel.setOut() },
                    onCollect = { viewModel.collectForage() },
                    onDismissNudge = { viewModel.dismissPostForageNudge() }
                )
                2 -> FieldBookTab(fieldPages)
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
            Column {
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
                                "NEW",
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
                        Spacer(modifier = Modifier.width(6.dp))
                        GradeBadge(grade = item.grade)
                    }
                }
                readout.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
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
            TextButton(onClick = onDismiss) { Text("Take All") }
        }
    )
}

@Composable
private fun XpBar(label: String, level: Int, earned: Int, needed: Int) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(
            "$label lv$level",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(80.dp)
        )
        LinearProgressIndicator(
            progress = { earned.toFloat() / needed.toFloat().coerceAtLeast(1f) },
            modifier = Modifier.weight(1f).height(6.dp)
        )
        Text(
            "  $earned/$needed",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GatherStatusStrip(bedsReady: Int, outing: GatheringSession?) {
    if (bedsReady == 0 && outing == null) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (outing?.pendingResultJson != null) StripReady("Your find")
        if (bedsReady > 0) StripReady("Garden")
        if (outing != null && outing.pendingResultJson == null) {
            StripTimer(label = "Out", startedAtMs = outing.startedAtMs, durationMs = outing.durationMs)
        }
    }
}

@Composable
private fun StripReady(name: String) {
    Text("$name: ready", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun StripTimer(label: String, startedAtMs: Long, durationMs: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMs) { while (true) { now = System.currentTimeMillis(); delay(1000L) } }
    val remaining = maxOf(0L, startedAtMs + durationMs - now)
    Text(
        "$label: ${formatMs(remaining)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
