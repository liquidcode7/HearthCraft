package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.viewmodel.PantryViewModel

/** Cooking, what's in store, and the guests who eat what's left. */
@Composable
fun KitchenSection(tab: Int, onTab: (Int) -> Unit, isGuestServable: Boolean, onFind: (Place, String) -> Unit, pantryViewModel: PantryViewModel = hiltViewModel()) {
    val gold by pantryViewModel.money.collectAsState()
    TabbedSection(
        section = Section.KITCHEN, tab = tab, onTab = onTab,
        isWaiting = { it == Place.PONY && isGuestServable },
        beside = {
            // Gold only comes from the Pony, and the "?" is about food.
            if (tab == Place.PONY.tab) Text("${readable(gold.toFloat())} gold", style = MaterialTheme.typography.titleMedium, color = Brass)
            else HelpButton("Food", FOOD_GUIDE)
        }
    ) { place ->
        when (place) {
            Place.PANTRY -> PantryTab(pantryViewModel)
            Place.PONY   -> PonyTab(pantryViewModel)
            else         -> CookTab(onFind)
        }
    }
}
