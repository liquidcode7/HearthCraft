package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.liquidcode7.hearthcraft.ui.viewmodel.HomeViewModel

/** What needs them today, the people at the inn, and the house. */
@Composable
fun HomeSection(tab: Int, onTab: (Int) -> Unit, viewModel: HomeViewModel, onGoTo: (Place) -> Unit) {
    val status by viewModel.status.collectAsState()
    val stay by viewModel.stay.collectAsState()
    TabbedSection(section = Section.HOME, tab = tab, onTab = onTab, isWaiting = status::isWaiting, beside = { Purse(status.gold) }) { place ->
        when (place) {
            Place.INN   -> if (stay.journey != null) BackInBree("There's no inn on this stretch of the Road.") else PonyTab(onGoTo)
            Place.HOUSE -> HouseTab(stay)
            else        -> TodayTab(viewModel, onGoTo)
        }
    }
}
