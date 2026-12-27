package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.nextAge
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.HungryGuest
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.PantryViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail

/** The hungry guest, then the common room, which buys anything. */
@Composable
fun PonyTab(viewModel: PantryViewModel) {
    val plates by viewModel.preparedFood.collectAsState()
    val forSale by viewModel.forSale.collectAsState()
    val guest by viewModel.guest.collectAsState()
    val inn = viewModel.inn

    ScrollingColumn {
        GuestTile(
            inn, guest,
            dishName = guest?.let { viewModel.dishName(it.dishId) }.orEmpty(),
            plates = plates.filter { it.recipeId == guest?.dishId },
            onServe = viewModel::serveGuest
        )
        CaskTile(viewModel)
        Text(inn.note, style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 8.dp))
        if (plates.isEmpty()) Text("Nothing cooked yet.", style = MaterialTheme.typography.bodyMedium)
        else if (forSale.isEmpty()) Text("The company is taking every meal you have.", style = MaterialTheme.typography.bodyMedium)
        forSale.forEach { food -> PlateForSale(inn, food, onServe = { viewModel.serve(food, it) }) }
    }
}

/** Who's hungry, with a button for each quality of their dish you could give them. */
@Composable
private fun GuestTile(inn: Inn, guest: HungryGuest?, dishName: String, plates: List<PreparedFoodDetail>, onServe: (PreparedFoodDetail) -> Unit) {
    Tile(isMarked = plates.isNotEmpty()) {
        if (guest == null) {
            Text("Nobody's waiting. Someone new will be in when you're back from a day out.", style = MaterialTheme.typography.bodyMedium)
            return@Tile
        }
        Text("${guest.name} is hungry for $dishName.", style = MaterialTheme.typography.titleSmall)
        Text("Pays ${inn.guestGoldTimes} times the usual gold. No hurry.", style = MaterialTheme.typography.bodySmall, color = Sage)
        plates.forEach { food ->
            Row(modifier = Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradeBadge(food.grade)
                Button(onClick = { onServe(food) }, modifier = Modifier.weight(1f)) {
                    Text("Serve the hungry guest: ${inn.gold[food.grade] * inn.guestGoldTimes} gold")
                }
            }
        }
    }
}

/** The one cask. It's worth more the longer it's left. */
@Composable
private fun CaskTile(viewModel: PantryViewModel) {
    val filledAt by viewModel.caskFilledAt.collectAsState()
    val have by viewModel.haveForAle.collectAsState()
    val ale = viewModel.ale
    Tile {
        Text("The ale cask", style = MaterialTheme.typography.titleSmall)
        val since = filledAt
        if (since == null) {
            val best = ale.ages.last()
            Text("The longer it ages, the more it sells for: up to ${best.gold} gold after ${best.hours / 24} days.", style = MaterialTheme.typography.bodySmall, color = Sage)
            Button(onClick = viewModel::fillCask, enabled = have >= ale.quantity, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Text("Brew with ${ale.quantity} ${viewModel.aleIngredient.lowercase()} (you have $have)")
            }
            return@Tile
        }
        val now = rememberNow()
        val age = ale.ageOf(since, now)
        val next = ale.nextAge(since, now)
        Text(if (age == null) "Not fit to drink yet." else "${age.name} ale", style = MaterialTheme.typography.bodyMedium)
        if (next != null) Text("${next.name} in ${clock(since + next.hours * HOUR_MS - now)}, and worth ${next.gold} gold.", style = MaterialTheme.typography.bodySmall, color = Sage)
        if (age != null) Button(onClick = viewModel::tapCask, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("Sell the cask: ${age.gold} gold") }
    }
}

@Composable
private fun PlateForSale(inn: Inn, food: PreparedFoodDetail, onServe: (count: Int) -> Unit) {
    val gold = inn.gold[food.grade]
    Tile {
        PlateLine(food)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ServeButton("Serve one", gold, Modifier.weight(1f)) { onServe(1) }
            if (food.quantity > 1) {
                ServeButton("Serve all ${food.quantity}", gold * food.quantity, Modifier.weight(1f)) { onServe(food.quantity) }
            }
        }
    }
}

@Composable
private fun ServeButton(label: String, gold: Int, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Brass), contentPadding = PaddingValues(6.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Brass)
            Text("$gold gold", style = MaterialTheme.typography.bodySmall, color = Sage)
        }
    }
}
