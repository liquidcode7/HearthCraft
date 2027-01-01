package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.liquidcode7.hearthcraft.data.model.RIVENDELL
import com.liquidcode7.hearthcraft.ui.viewmodel.HomeViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.Stay

/** The Inn page is called something else where there is no inn. */
internal fun nameIn(place: Place, stay: Stay): String = if (place == Place.INN) stay.innTab else place.label

/** What needs them today, the people at the inn, the house, and the quest log. */
@Composable
fun HomeSection(tab: Int, onTab: (Int) -> Unit, viewModel: HomeViewModel, onGoTo: (Place) -> Unit, onOpenRoad: () -> Unit) {
    val status by viewModel.status.collectAsState()
    val stay by viewModel.stay.collectAsState()
    TabbedSection(section = Section.HOME, tab = tab, onTab = onTab, isWaiting = status::isWaiting, beside = { Purse(status.gold) }, nameOf = { nameIn(it, stay) }) { place ->
        when (place) {
            Place.INN   -> if (stay.journey != null) BackInBree("There's no inn on this stretch of the Road.") else PonyTab(onGoTo)
            Place.HOUSE -> if (stay.land.id == RIVENDELL && stay.journey == null) GreatHouseTab(onGoTo) else HouseTab(stay)
            Place.QUESTS -> QuestsTab(stay, onGoTo, onOpenRoad)
            else        -> TodayTab(viewModel, onGoTo)
        }
    }
}
