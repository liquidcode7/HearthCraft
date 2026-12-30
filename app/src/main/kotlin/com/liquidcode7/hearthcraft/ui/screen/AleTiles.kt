package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.data.model.orderGold
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.Cask
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.data.model.nextAge
import com.liquidcode7.hearthcraft.data.model.nextBarrelPrice
import com.liquidcode7.hearthcraft.data.repository.Verdict
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.AleDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.AleViewModel

private val BUTTON = Modifier.fillMaxWidth().padding(top = 10.dp)

/** The competition, then the inn buying your ale. There's nothing here until the competition is on. */
@Composable
internal fun PonyAleTile(detail: AleDetail, viewModel: AleViewModel, onOpenKitchen: () -> Unit) {
    when (detail.step) {
        AleStep.NO_COMPETITION -> Unit
        AleStep.COMPETITION -> Tile(isMarked = true) {
            Title("The ale competition")
            val recipe = if (detail.hasBrewed) "You know how to make it already" else "Everyone who enters gets a plain recipe"
            Note("${detail.seller} will only sell the winner's ale. $recipe, and the prize is ${detail.ale.prize} gold.")
            OtherButton(onClick = viewModel::enter, modifier = BUTTON) { Text(if (detail.hasBrewed) "Enter" else "Enter, and take the recipe") }
        }
        AleStep.ENTERED -> Tile {
            Title("The ale competition")
            Note("${detail.seller} will only sell the winner's ale. You can enter as often as you like, one cask at a time.")
            Casks(detail, onOpenKitchen) { cask, _ ->
                val chance = detail.ale.ageOf(cask, rememberNow())?.winChance ?: return@Casks
                OtherButton(onClick = { viewModel.judge(cask) }, modifier = BUTTON) { Text("Enter this cask: $chance% to win") }
            }
        }
        AleStep.SELLS_ALE -> Tile {
            Title("${detail.seller} sells your ale")
            val now = rememberNow()
            val isWanted = now >= detail.orderFrom
            Note(if (isWanted) "It's waiting for a cask, and pays half as much again for this one." else "It wants its next cask in ${clock(detail.orderFrom - now)}.")
            Casks(detail, onOpenKitchen) { cask, gold ->
                val age = detail.ale.ageOf(cask, now)
                if (isWanted && age != null) OtherButton(onClick = { viewModel.fillOrder(cask) }, modifier = BUTTON) { Text("Fill the order: ${detail.ale.orderGold(age)} gold") }
                else OtherButton(onClick = { viewModel.sell(cask) }, modifier = BUTTON) { Text("Sell the cask: $gold gold") }
                OutlinedButton(onClick = { viewModel.keep(cask) }, modifier = BUTTON) { Text("Keep it: ${detail.ale.roundsInACask} rounds for the company") }
            }
        }
    }
}

/** Every cask and how it's coming along. [whenReady] is what can be done with one that's fit to drink. */
@Composable
private fun Casks(detail: AleDetail, onOpenKitchen: () -> Unit, whenReady: @Composable (Cask, gold: Int) -> Unit) {
    val now = rememberNow()
    detail.casks.forEach { cask ->
        Column(modifier = Modifier.padding(top = 14.dp)) {
            CaskLine(detail, cask, now)
            detail.ale.ageOf(cask, now)?.let { whenReady(cask, it.gold) }
        }
    }
    if (detail.casks.isEmpty()) OutlinedButton(onClick = onOpenKitchen, modifier = BUTTON) { Text("Brew some in the kitchen") }
}

/** What's in the barrel now, and what it's turning into. */
@Composable
private fun CaskLine(detail: AleDetail, cask: Cask, now: Long) {
    val age = detail.ale.ageOf(cask, now)
    val next = detail.ale.nextAge(cask, now)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(if (age == null) "Ale, brewing" else "Ale", style = MaterialTheme.typography.titleSmall)
        age?.let { GradeBadge(it.grade.ordinal) }
    }
    if (next == null) Note("It's as good as this yeast can make it.")
    else Note("${next.grade.displayName} in ${clock(cask.filledAt + next.hours * HOUR_MS - now)}.")
}

/** Ale in the list of recipes, looking like any dish. */
@Composable
internal fun AleRow(detail: AleDetail, ingredientName: String, onOpen: () -> Unit) {
    val casks = detail.barley / detail.ale.quantity
    Entry(onClick = onOpen) {
        Row(modifier = Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).alpha(if (casks > 0) 1f else SHORT_ALPHA)) {
                Title("Ale")
                Text(detail.isFor, style = MaterialTheme.typography.labelMedium, color = Milk)
                Note("You have ${rounds(detail.rounds)}")
                Barley(detail, ingredientName)
            }
            if (casks > 0) Column(modifier = Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$casks", style = MaterialTheme.typography.titleMedium, color = Milk)
                Text(if (casks == 1) "cask" else "casks", style = MaterialTheme.typography.labelSmall, color = Sage)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Brass)
        }
    }
}

private val AleDetail.isFor: String get() = "For $sellerInText, or to share after a win"

@Composable
private fun Barley(detail: AleDetail, ingredientName: String) = Text(
    "$ingredientName ${detail.barley}/${detail.ale.quantity}", style = MaterialTheme.typography.bodySmall,
    color = if (detail.barley >= detail.ale.quantity) Sage else Danger
)

/** The recipe: what goes in, the yeast they have, and how good it can get. */
@Composable
internal fun AlePanel(detail: AleDetail, ingredientName: String, onBrew: () -> Unit) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 8.dp)) {
        Text("Ale", style = MaterialTheme.typography.headlineMedium)
        Text(detail.isFor, style = MaterialTheme.typography.labelMedium, color = Milk)
        Text("The yeast sets how good it can get. Time in the barrel gets it there.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        Title("What goes in")
        Barley(detail, ingredientName)
        Spacer(Modifier.height(16.dp))
        Title("Your yeast")
        detail.yeasts.forEach { yeast ->
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(yeast.name, style = MaterialTheme.typography.bodyMedium)
                    Note("Takes ${days(detail.ale.ages.first { it.grade == yeast.best }.hours)}")
                }
                GradeBadge(yeast.best.ordinal)
            }
        }
        detail.yeastHint?.let { Note(it) }
        Button(onClick = onBrew, enabled = detail.hasEmptyBarrel && detail.barley >= detail.ale.quantity, modifier = BUTTON) {
            Text(
                when {
                    !detail.hasEmptyBarrel                 -> "No barrel is empty"
                    detail.barley < detail.ale.quantity    -> "Not enough barley"
                    else                                   -> "Brew a cask with ${detail.yeasts.last().name.lowercase()}"
                }
            )
        }
    }
}

private fun days(hours: Int): String = if (hours == 24) "1 day" else "${hours / 24} days"

internal fun rounds(count: Int): String = if (count == 1) "1 round" else "$count rounds"

/** The barrels, under the recipes. */
@Composable
internal fun BarrelsTile(detail: AleDetail, onOpenPony: () -> Unit) {
    val now = rememberNow()
    Tile {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            detail.casks.forEach { Column { CaskLine(detail, it, now) } }
            val empty = detail.barrels - detail.casks.size
            if (empty > 0) Note(if (empty == 1) "1 barrel is empty." else "$empty barrels are empty.")
        }
        if (detail.casks.any { detail.ale.ageOf(it, now) != null }) {
            OutlinedButton(onClick = onOpenPony, modifier = BUTTON) { Text("Take it to ${detail.sellerInText}") }
        }
    }
}

@Composable
internal fun BarrelUpgrade(detail: AleDetail, onBuy: () -> Unit) {
    if (!detail.canBuyBarrel) return
    val price = detail.ale.nextBarrelPrice(detail.barrels) ?: return
    UpgradeCard("Another barrel", "${detail.barrels + 1} casks aging at once.", "Buy it", price, detail.gold, verb = "Buy it", onBuild = onBuy)
}

internal val AleDetail.canBuyBarrel: Boolean get() = step == AleStep.SELLS_ALE && ale.nextBarrelPrice(barrels) != null

@Composable
internal fun VerdictDialog(verdict: Verdict, seller: String, prize: Int, roundsLeft: Int, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (verdict.hasWon) "Your ale won!" else "Your ale didn't win") },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GradeBadge(verdict.age.grade.ordinal)
            Text(
                if (verdict.hasWon) "The prize is $prize gold, and $seller sells your ale from now on."
                else "It had a ${verdict.age.winChance}% chance. Better yeast and more time in the barrel make better ale."
            )
            Text("There are ${rounds(roundsLeft)} left in the cask to share after a win.", style = MaterialTheme.typography.bodySmall, color = Sage)
        }
    },
    confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
)

@Composable
private fun Title(text: String) = Text(text, style = MaterialTheme.typography.titleSmall)

@Composable
private fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = Sage)
