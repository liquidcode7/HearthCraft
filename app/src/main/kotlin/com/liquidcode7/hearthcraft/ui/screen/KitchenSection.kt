package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.viewmodel.PantryViewModel

private const val INN_ROWS = 95   // down to the road in front of the Pony

/** Cooking, what's in store, and the guests who eat what's left. */
@Composable
fun KitchenSection(tab: Int, onTab: (Int) -> Unit, isGuestServable: Boolean, isPotDone: Boolean, onFind: (Place, String) -> Unit, pantryViewModel: PantryViewModel = hiltViewModel()) {
    val gold by pantryViewModel.money.collectAsState()
    val inn = Backdrop(Place.COOK, R.drawable.bree_inn, INN_ROWS, rememberScrollState())
    TabbedSection(
        section = Section.KITCHEN, tab = tab, onTab = onTab,
        isWaiting = { (it == Place.PONY && isGuestServable) || (it == Place.COOK && isPotDone) },
        beside = {
            // Gold only comes from the Pony, and the "?" is about food.
            if (tab == Place.PONY.tab) Text("${readable(gold.toFloat())} gold", style = MaterialTheme.typography.titleMedium, color = Brass)
            else HelpButton("Food", FOOD_GUIDE)
        },
        backdrop = inn
    ) { place ->
        when (place) {
            Place.PANTRY -> PantryTab(pantryViewModel)
            Place.PONY   -> PonyTab(pantryViewModel)
            else         -> CookTab(inn, onFind)
        }
    }
}
