package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Column
import com.liquidcode7.hearthcraft.ui.viewmodel.TravelViewModel
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.Night
import com.liquidcode7.hearthcraft.ui.viewmodel.HomeViewModel

@Composable
fun MainScreen(homeViewModel: HomeViewModel = hiltViewModel(), travel: TravelViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val openSection = Section.entries.find { it.route == backStack?.destination?.route }
    val status by homeViewModel.status.collectAsState()

    // The tab each section is on. Kept here so Home's buttons can open a section at the right one.
    var mapTab by rememberSaveable { mutableIntStateOf(0) }
    var kitchenTab by rememberSaveable { mutableIntStateOf(0) }
    var companyTab by rememberSaveable { mutableIntStateOf(0) }
    var homeTab by rememberSaveable { mutableIntStateOf(0) }
    // One for each section. Goes up when its button is tapped, which builds it afresh from the top.
    val restarts = Section.entries.map { rememberSaveable { mutableIntStateOf(0) } }

    fun showTab(section: Section, tab: Int) {
        when (section) {
            Section.MAP     -> mapTab = tab
            Section.KITCHEN -> kitchenTab = tab
            Section.COMPANY -> companyTab = tab
            Section.HOME    -> homeTab = tab
            Section.MISSIONS -> Unit
        }
    }

    fun open(section: Section) = navController.navigate(section.route) {
        popUpTo(Section.HOME.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    // The ingredient they're out to find, when a button sent them to the map for it.
    var wanted by rememberSaveable { mutableStateOf<String?>(null) }

    fun goTo(place: Place, lookingFor: String? = null) {
        wanted = lookingFor.takeIf { place == Place.MAP }
        showTab(place.section, place.tab)
        open(place.section)
    }

    var isRoadOpen by rememberSaveable { mutableStateOf(false) }

    // For as long as a Dark Hour lasts, the green goes out of the whole screen.
    var isDarkHour by remember { mutableStateOf(false) }
    val ground by animateColorAsState(if (isDarkHour) Night else Door, tween(600), label = "Dark Hour")

    Scaffold(
        containerColor = ground,
        bottomBar = {
            BottomBar(open = openSection, isWaiting = status::isWaiting, ground = ground, onTap = { tapped ->
                wanted = null
                showTab(tapped, 0)
                restarts[tapped.ordinal].intValue++
                if (tapped != openSection) open(tapped)
            })
        }
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding)) {
            LandStrip(travel, dark = ground.takeIf { isDarkHour }, isOpen = isRoadOpen, onOpen = { isRoadOpen = it })
            NavHost(navController = navController, startDestination = Section.HOME.route) {
                composable(Section.HOME.route) {
                    key(restarts[Section.HOME.ordinal].intValue) { HomeSection(homeTab, onTab = { homeTab = it }, homeViewModel, onGoTo = { goTo(it) }, onOpenRoad = { isRoadOpen = true }) }
                }
                composable(Section.MAP.route) { key(restarts[Section.MAP.ordinal].intValue) { GatheringScreen(mapTab, onTab = { mapTab = it }, isWaiting = status::isWaiting, gold = status.gold, wanted = wanted, onSetOut = { wanted = null }, onGoTo = { goTo(it) }) } }
                composable(Section.KITCHEN.route) {
                    key(restarts[Section.KITCHEN.ordinal].intValue) { KitchenSection(kitchenTab, onTab = { kitchenTab = it }, isWaiting = status::isWaiting, gold = status.gold, onFind = { place, id -> goTo(place, id) }, onOpenInn = { goTo(Place.INN) }) }
                }
                composable(Section.COMPANY.route) {
                    key(restarts[Section.COMPANY.ordinal].intValue) { CompanyScreen(companyTab, onTab = { companyTab = it }, canTreat = status.healing.needsYou) }
                }
                composable(Section.MISSIONS.route) { key(restarts[Section.MISSIONS.ordinal].intValue) { MissionsScreen(onDarkHour = { isDarkHour = it }, onCook = { goTo(Place.COOK) }, onOpenInn = { goTo(Place.INN) }) } }
            }
        }
    }
}
