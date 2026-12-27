package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.data.model.nextAge
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.AleDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.AleViewModel

private val BUTTON = Modifier.fillMaxWidth().padding(top = 10.dp)

/** What the Pony wants with your ale. There's nothing here until they run out of their own. */
@Composable
internal fun PonyAleTile(detail: AleDetail, viewModel: AleViewModel, onOpenKitchen: () -> Unit) {
    when {
        detail.filledAt != null -> CaskForSale(detail, detail.filledAt, viewModel::tapCask)
        detail.step == AleStep.PONY_IS_DRY -> Tile(isMarked = true) {
            Title("The Pony has run dry")
            Note("There isn't a drop of ale left. They ask if you could make some, and they have a plain recipe you can use.")
            Button(onClick = viewModel::takeRecipe, modifier = BUTTON) { Text("Take the recipe") }
        }
        detail.step == AleStep.HAS_RECIPE -> Tile {
            Title("The Pony is waiting for ale")
            Note("You have the recipe. You need a cellar to brew in.")
            OutlinedButton(onClick = onOpenKitchen, modifier = BUTTON) { Text("Go to the kitchen") }
        }
        detail.step == AleStep.HAS_CELLAR -> Tile {
            Title("The Pony is waiting for ale")
            Note("They'll pay ${detail.ale.firstCaskTimes} times the price for your first cask.")
            OutlinedButton(onClick = onOpenKitchen, modifier = BUTTON) { Text("Go to the cellar") }
        }
        detail.step == AleStep.SUPPLIES_PONY -> Tile {
            Title("The Pony buys your ale")
            Note("Your cask is empty.")
            OutlinedButton(onClick = onOpenKitchen, modifier = BUTTON) { Text("Go to the cellar") }
        }
    }
}

@Composable
private fun CaskForSale(detail: AleDetail, filledAt: Long, onSell: () -> Unit) {
    val now = rememberNow()
    val age = detail.ale.ageOf(filledAt, now)
    val times = if (detail.step == AleStep.HAS_CELLAR) detail.ale.firstCaskTimes else 1
    Tile {
        Title(if (age == null) "Your ale isn't ready yet" else "${age.name} ale")
        if (times > 1) Note("They'll pay $times times the price for your first cask.")
        NextAge(detail, filledAt, now, times)
        if (age != null) Button(onClick = onSell, modifier = BUTTON) { Text("Sell the cask: ${age.gold * times} gold") }
    }
}

/** Where ale is made. It's sold at the Pony. */
@Composable
internal fun CellarTile(detail: AleDetail, viewModel: AleViewModel, onOpenPony: () -> Unit) {
    val ale = detail.ale
    val filledAt = detail.filledAt
    Tile {
        if (filledAt == null) {
            Title("The cask is empty")
            Note("The longer it ages, the more it sells for.")
            Button(onClick = viewModel::fillCask, enabled = detail.barley >= ale.quantity, modifier = BUTTON) {
                Text("Brew with ${ale.quantity} ${viewModel.ingredientName.lowercase()} (you have ${detail.barley})")
            }
            return@Tile
        }
        val now = rememberNow()
        val age = ale.ageOf(filledAt, now)
        Title(if (age == null) "Ale, brewing" else "${age.name} ale")
        NextAge(detail, filledAt, now, times = 1)
        if (age != null) OutlinedButton(onClick = onOpenPony, modifier = BUTTON) { Text("Sell it at the Pony") }
    }
}

@Composable
private fun NextAge(detail: AleDetail, filledAt: Long, now: Long, times: Int) {
    val next = detail.ale.nextAge(filledAt, now)
    when {
        next != null       -> Note("${next.name} in ${clock(filledAt + next.hours * HOUR_MS - now)}, and worth ${next.gold * times} gold.")
        !detail.hasBarrels -> Note("It won't get any better in this barrel.")
        else               -> Note("It's as good as it gets.")
    }
}

/** What gold can add to the cellar, one thing at a time. */
@Composable
internal fun CellarUpgrades(detail: AleDetail, viewModel: AleViewModel) {
    if (detail.step == AleStep.HAS_RECIPE) Upgrade("An ale cellar", "Somewhere to brew, with one cask.", detail.ale.cellarPrice, detail.gold, viewModel::buildCellar)
    if (detail.canBuyBarrels) Upgrade("Better barrels", "Ale can age longer, and sell for much more.", detail.ale.barrelsPrice, detail.gold, viewModel::buyBarrels)
}

private val AleDetail.canBuyBarrels: Boolean get() = step == AleStep.SUPPLIES_PONY && !hasBarrels

internal val AleDetail.hasUpgrade: Boolean get() = step == AleStep.HAS_RECIPE || canBuyBarrels

internal val AleDetail.hasCellar: Boolean get() = step >= AleStep.HAS_CELLAR

@Composable
private fun Title(text: String) = Text(text, style = MaterialTheme.typography.titleSmall)

@Composable
private fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = Sage)
