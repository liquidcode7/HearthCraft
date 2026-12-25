package com.liquidcode7.hearthcraft

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.liquidcode7.hearthcraft.ui.screen.BandSelectionScreen
import com.liquidcode7.hearthcraft.ui.screen.MainScreen
import com.liquidcode7.hearthcraft.ui.theme.HearthCraftTheme
import com.liquidcode7.hearthcraft.ui.viewmodel.StartupViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val startupViewModel: StartupViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lightIcons = SystemBarStyle.dark(Color.TRANSPARENT)     // light icons, because the app is always dark
        enableEdgeToEdge(statusBarStyle = lightIcons, navigationBarStyle = lightIcons)
        setContent {
            HearthCraftTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val startDestination by startupViewModel.startDestination.collectAsState()
                    if (startDestination != null) {
                        val navController = rememberNavController()
                        NavHost(
                            navController = navController,
                            startDestination = startDestination!!,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable("band_selection") {
                                BandSelectionScreen(
                                    onBandSelected = {
                                        navController.navigate("main") {
                                            popUpTo("band_selection") { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable("main") {
                                MainScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}
