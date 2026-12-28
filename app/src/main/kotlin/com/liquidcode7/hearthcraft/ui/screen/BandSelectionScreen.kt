package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.TestStart
import com.liquidcode7.hearthcraft.ui.viewmodel.BandSelectionViewModel

// page 0 = opening lore, page 1 = choosing the Fighter
@Composable
fun BandSelectionScreen(
    onBandSelected: () -> Unit,
    viewModel: BandSelectionViewModel = hiltViewModel()
) {
    val fighterBuild by viewModel.fighterBuild.collectAsState()
    val start by viewModel.start.collectAsState()
    var page by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.navigateToMain.collect { onBandSelected() }
    }

    when (page) {
        0 -> OpeningPage(onContinue = { page = 1 })
        1 -> WelcomePage(
            fighterBuild = fighterBuild,
            onFighterBuildSelected = { viewModel.selectFighterBuild(it) },
            starts = viewModel.starts,
            start = start,
            onStartAt = viewModel::startAt,
            onEnter = { viewModel.confirmSelection() }
        )
    }
}

@Composable
private fun OpeningPage(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            "HearthCraft",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            "The Third Age is running thin. In Eriador — the Bree-land, the Weather Hills, " +
            "the long roads between Rivendell and the Shire — small companies move where armies " +
            "cannot. They carry what they find, fight what they must, and hold on.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Something gathers in the east. Nothing has shown its face yet. But those who " +
            "have lived long enough know the difference between ordinary quiet and the kind " +
            "that settles before a storm.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "One company lodges at the Prancing Pony in Bree. They have their reasons for " +
            "staying, and a cost to keep — in blades, in patience, in food.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "That last part falls to you. Without your fire, these fighters are ordinary. " +
            "With it, they are something the dark has learned to dread.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(48.dp))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
            Text("Continue")
        }
    }
}

@Composable
private fun WelcomePage(
    fighterBuild: String,
    onFighterBuildSelected: (String) -> Unit,
    starts: List<TestStart>,
    start: TestStart?,
    onStartAt: (TestStart?) -> Unit,
    onEnter: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Text("The company", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "The first watch begins.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(32.dp))
        Entry {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    "\"The borderlands do not forgive the unprepared. Keep us fed. We'll do the rest.\"",
                    style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "— Aldric",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("How does your Fighter fight?", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(8.dp))
        Row {
            FilterChip(
                selected = fighterBuild == "ranged",
                onClick = { onFighterBuildSelected("ranged") },
                label = { Text("Ranged") }
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilterChip(
                selected = fighterBuild == "melee",
                onClick = { onFighterBuildSelected("melee") },
                label = { Text("Melee") }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("For testing: where to start", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(8.dp))
        FilterChip(selected = start == null, onClick = { onStartAt(null) }, label = { Text("The beginning") })
        starts.forEach { place ->
            FilterChip(selected = start == place, onClick = { onStartAt(place) }, label = { Text(place.name) })
        }
        start?.let { Text("${it.note} Their levels are rolled fresh each time.", style = MaterialTheme.typography.bodySmall) }
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = onEnter, modifier = Modifier.fillMaxWidth()) {
            Text("Enter")
        }
    }
}
