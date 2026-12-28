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
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.ui.viewmodel.PantryViewModel

private const val INN_ROWS = 95   // down to the road in front of the Pony

/** Cooking, what's in store, and the guests who eat what's left. */
@Composable
fun KitchenSection(
    tab: Int, onTab: (Int) -> Unit, isGuestServable: Boolean, isPotDone: Boolean, gold: Int, onFind: (Place, String) -> Unit, 
    pantryViewModel: PantryViewModel = hiltViewModel(), travel: TravelViewModel = hiltViewModel()
) {
    val stay by travel.stay.collectAsState()
    val inn by pantryViewModel.inn.collectAsState()
    val picture = Backdrop(Place.COOK, stay.land.look.cook, INN_ROWS, rememberScrollState())
    TabbedSection(
        section = Section.KITCHEN, tab = tab, onTab = onTab,
        isWaiting = { (it == Place.PONY && isGuestServable) || (it == Place.COOK && isPotDone) },
        nameOf = { if (it == Place.PONY) inn.short else it.label },
        beside = {
            // Guests pay for the camp, so gold shows where they're served and where it's spent. The "?" is about food.
            if (tab == Place.PONY.tab || (tab == Place.COOK.tab && stay.isInBree)) Purse(gold)
            if (tab != Place.PONY.tab) HelpButton("Food", FOOD_GUIDE, Modifier.padding(start = 12.dp))
        },
        backdrop = picture
    ) { place ->
        when (place) {
            Place.PANTRY -> PantryTab(pantryViewModel)
            Place.PONY   -> if (stay.journey != null) BackInBree("There's no inn on this stretch of the Road.") else PonyTab(pantryViewModel, onOpenKitchen = { onTab(Place.COOK.tab) })
            else         -> CookTab(picture, stay, onFind, onOpenPony = { onTab(Place.PONY.tab) })
        }
    }
}
