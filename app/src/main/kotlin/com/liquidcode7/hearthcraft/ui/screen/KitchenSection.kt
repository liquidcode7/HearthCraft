package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.liquidcode7.hearthcraft.ui.viewmodel.TravelViewModel
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PantryViewModel

private const val INN_ROWS = 95   // down to the road in front of the Pony

/** Cooking, and what's in store. */
@Composable
fun KitchenSection(
    tab: Int, onTab: (Int) -> Unit, isWaiting: (Place) -> Boolean, gold: Int, onFind: (Place, String) -> Unit, onOpenInn: () -> Unit,
    pantryViewModel: PantryViewModel = hiltViewModel(), travel: TravelViewModel = hiltViewModel()
) {
    val stay by travel.stay.collectAsState()
    val picture = Backdrop(Place.COOK, stay.land.look.cook, INN_ROWS, rememberScrollState())
    TabbedSection(
        section = Section.KITCHEN, tab = tab, onTab = onTab,
        isWaiting = isWaiting,
        beside = {
            if (tab == Place.COOK.tab) Purse(gold)      // for what can be added there
            HelpButton("Food", FOOD_GUIDE, Modifier.padding(start = 12.dp))
        },
        backdrop = picture
    ) { place ->
        when (place) {
            Place.PANTRY -> PantryTab(pantryViewModel)
            else         -> CookTab(picture, stay, onFind, onOpenInn)
        }
    }
}
