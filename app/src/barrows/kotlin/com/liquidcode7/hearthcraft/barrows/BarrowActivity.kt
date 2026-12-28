package com.liquidcode7.hearthcraft.barrows

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.liquidcode7.hearthcraft.ui.theme.HearthCraftTheme

/** The only screen of Barrow-downs Test. */
class BarrowActivity : ComponentActivity() {
    private val barrows: BarrowViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lightIcons = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightIcons, navigationBarStyle = lightIcons)
        setContent {
            // Closing the screen would lose the trip, so Back only puts the app away.
            BackHandler { moveTaskToBack(true) }
            val state by barrows.state.collectAsState()
            var isDarkHour by remember { mutableStateOf(false) }
            val screen = @Composable { Box(Modifier.safeDrawingPadding()) { BarrowScreen(barrows, onDarkHour = { isDarkHour = it }) } }
            val trip = state.trip
            // They're in the barrows from the moment they go in until they're home.
            if (trip == null || (trip.barrow == 0 && state.fought == null && state.reading == null)) HearthCraftTheme { Surface(Modifier.fillMaxSize(), content = screen) }
            else BarrowTheme(depth = trip.barrow, place = state.reading?.place ?: placeOf(trip.barrow), isStory = state.reading != null, hasFire = state.fought == null && state.reading == null, isDarkHour = isDarkHour, content = screen)
        }
    }
}
