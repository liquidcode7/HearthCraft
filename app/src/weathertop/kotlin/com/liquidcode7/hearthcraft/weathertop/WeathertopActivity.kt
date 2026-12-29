package com.liquidcode7.hearthcraft.weathertop

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.screen.MissionPanel
import com.liquidcode7.hearthcraft.ui.screen.MissionsScreen
import com.liquidcode7.hearthcraft.ui.theme.HearthCraftTheme
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandSelectionViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import dagger.hilt.android.AndroidEntryPoint

/** The only screen of Weathertop Test. It's the game's own fight screens with the one fight always open. */
@AndroidEntryPoint
class WeathertopActivity : ComponentActivity() {
    private val test: WeathertopViewModel by viewModels()
    private val newGame: BandSelectionViewModel by viewModels()
    private val company: BandViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lightIcons = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightIcons, navigationBarStyle = lightIcons)
        setContent {
            HearthCraftTheme {
                Surface(Modifier.fillMaxSize()) {
                    // Does nothing if there's a game already.
                    LaunchedEffect(Unit) {
                        newGame.startAt(test.start)
                        newGame.confirmSelection()
                        newGame.navigateToMain.collect { test.stockUp() }
                    }
                    val isStarted by test.isStarted.collectAsState()
                    if (isStarted) Weathertop(test, company)
                }
            }
        }
    }
}

@Composable
private fun Weathertop(test: WeathertopViewModel, company: BandViewModel) {
    val isFighting by test.isFighting.collectAsState()
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (isFighting) TestButton("Skip to the end", test::skipToTheEnd)
        Box(Modifier.weight(1f)) { MissionsScreen(bandViewModel = company, choose = { members -> GettingReady(members, test, company) }) }
    }
}

@Composable
private fun GettingReady(members: List<BandMemberWithState>, test: WeathertopViewModel, company: BandViewModel) {
    val fights by company.encounters.collectAsState()
    val selected by company.selectedEncounter.collectAsState()
    val hill = fights.find { it.encounterId == WEATHERTOP } ?: return
    LaunchedEffect(hill) { if (selected == null) company.openFight(hill) else company.selectEncounter(hill) }
    Column {
        TestButton("Give them the best setup", test::bestSetup)
        MissionPanel(hill, members, company, onCook = {})
    }
}

@Composable
private fun TestButton(words: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) { Text(words) }
}
