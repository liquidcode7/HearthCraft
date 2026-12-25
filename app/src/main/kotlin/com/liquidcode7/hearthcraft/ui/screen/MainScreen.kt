package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.Night
import com.liquidcode7.hearthcraft.ui.theme.Sage

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home",     "Home",     Icons.Filled.Home),
    Tab("gather",   "Gather",   Icons.Filled.Forest),
    Tab("kitchen",  "Kitchen",  Icons.Filled.LocalDining),
    Tab("missions", "Missions", Icons.Filled.Flag),
)

private val tabRoutes = tabs.map { it.route }.toSet()

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    // For as long as a Dark Hour lasts, the green goes out of the whole screen.
    var isDarkHour by remember { mutableStateOf(false) }
    val ground by animateColorAsState(if (isDarkHour) Night else Door, tween(600), label = "Dark Hour")

    Scaffold(
        containerColor = ground,
        bottomBar = {
            if (currentRoute in tabRoutes) {
                NavigationBar(containerColor = ground) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Brass, selectedTextColor = Brass, indicatorColor = Color.Transparent,
                                unselectedIconColor = Sage, unselectedTextColor = Sage
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenJournal = { navController.navigate("journal") }
                )
            }
            composable("journal") {
                JournalScreen(onBack = { navController.popBackStack() })
            }
            composable("gather")   { GatheringScreen() }
            composable("kitchen")  {
                KitchenScreen(
                    onViewRecipes = { navController.navigate("recipe_book") },
                    onViewPantry  = { navController.navigate("pantry") }
                )
            }
            composable("recipe_book") {
                RecipeBookScreen(onBack = { navController.popBackStack() })
            }
            composable("pantry") {
                PantryScreen(onBack = { navController.popBackStack() })
            }
            composable("band")     { BandScreen(onBack = { navController.popBackStack() }, onOpenJournal = { navController.navigate("journal") }) }
            composable("missions") { MissionsScreen(onDarkHour = { isDarkHour = it }) }
            composable("market")   { MarketScreen() }
            composable("hoh") { HouseOfHealingScreen(onBack = { navController.popBackStack() }) }
        }
    }
}
