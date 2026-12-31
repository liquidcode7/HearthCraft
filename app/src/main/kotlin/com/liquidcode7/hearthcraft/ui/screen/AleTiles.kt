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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.Brewed
import com.liquidcode7.hearthcraft.data.model.CHOICES_IN_A_MIX
import com.liquidcode7.hearthcraft.data.model.Cask
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.Keg
import com.liquidcode7.hearthcraft.data.model.Mix
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.data.model.agesOf
import com.liquidcode7.hearthcraft.data.model.choicesRight
import com.liquidcode7.hearthcraft.data.model.doesOnTap
import com.liquidcode7.hearthcraft.data.model.flavorOf
import com.liquidcode7.hearthcraft.data.model.goesIn
import com.liquidcode7.hearthcraft.data.model.hasFoundFamous
import com.liquidcode7.hearthcraft.data.model.isFamous
import com.liquidcode7.hearthcraft.data.model.kindOf
import com.liquidcode7.hearthcraft.data.model.nameOf
import com.liquidcode7.hearthcraft.data.model.usesInWords
import com.liquidcode7.hearthcraft.data.model.usesOf
import com.liquidcode7.hearthcraft.data.model.nextAge
import com.liquidcode7.hearthcraft.data.model.nextBarrelPrice
import com.liquidcode7.hearthcraft.data.repository.Verdict
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.AleDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.AleViewModel

private const val MINUTES_IN_AN_HOUR = 60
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
            Note("${detail.seller} will only sell the winner's ale. You can enter as often as you like, one cask at a time. Half of a flavored cask is left for your tap.")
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
                if (isWanted && age != null) OtherButton(onClick = { viewModel.fillOrder(cask) }, modifier = BUTTON) { Text("Fill the order: ${detail.ale.orderGold(age, detail.ale.isFamous(cask.mix, detail.home))} gold") }
                else OtherButton(onClick = { viewModel.sell(cask) }, modifier = BUTTON) { Text("Sell the cask: $gold gold") }
                OutlinedButton(onClick = { viewModel.keep(cask) }, modifier = BUTTON) { Text(keepWords(detail, cask, now)) }
            }
        }
    }
}

private fun keepWords(detail: AleDetail, cask: Cask, now: Long): String {
    val uses = detail.ale.ageOf(cask, now)?.let { detail.ale.usesInWords(cask.mix, detail.ale.usesOf(cask.mix, it)) }
    return "Keep it: ${detail.ale.roundsInACask} rounds" + if (uses == null) " for the company" else ", and on tap for $uses"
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
        val name = detail.ale.nameOf(cask.mix, detail.home, now)
        Text(if (age == null) "$name, brewing" else name, style = MaterialTheme.typography.titleSmall)
        age?.let { GradeBadge(it.grade.ordinal) }
    }
    if (next == null) Note("It's as good as it will get.")
    else Note("${next.grade.displayName} in ${clock(cask.filledAt + next.hours * HOUR_MS - now)}.")
    if (detail.hasFamous && !detail.ale.hasFoundFamous(detail.home, now)) {
        detail.home.aleBook.find { it.mix == cask.mix && it.landId == detail.home.landId }?.let { Note(jugWords(detail, it, now)) }
    }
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
                Needed(ingredientName, detail.barley, detail.ale.quantity)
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

/** The four choices, what goes in, and what will come of it. */
@Composable
internal fun AlePage(detail: AleDetail, ingredientName: (String) -> String, onClose: () -> Unit, onBrew: (Mix) -> Unit) {
    val ale = detail.ale
    // It opens on something they can make now.
    var flavorId by rememberSaveable { mutableStateOf(ale.flavors.find { (detail.pantry[it.ingredientId] ?: 0) >= it.quantity }?.id.orEmpty()) }
    var maltId by rememberSaveable { mutableStateOf(ale.malts.first().id) }
    var brewId by rememberSaveable { mutableStateOf(ale.brews.first().id) }
    var yeastId by rememberSaveable { mutableStateOf(detail.yeasts.last().id) }
    val mix = Mix(flavorId, if (flavorId.isEmpty()) "" else maltId, brewId, yeastId)
    val now = rememberNow()
    FullPage(onClose, beside = {
        Column {
            Text("Ale", style = MaterialTheme.typography.headlineMedium)
            Text(detail.isFor, style = MaterialTheme.typography.labelMedium, color = Milk)
        }
    }) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Choices("Flavor", ale.flavors.map { it.id to it.name } + ("" to "None"), flavorId, none = "") { flavorId = it }
            Note(ale.doesOnTap(mix)?.let { "$it while it's on tap." } ?: "Plain ale. It does nothing on tap.")
            if (flavorId.isNotEmpty()) {
                Choices("Malt", ale.malts.map { it.id to it.name }, maltId, none = "") { maltId = it }
                Note(ale.malts.first { it.id == maltId }.about)
            }
            Choices("Brew", ale.brews.map { it.id to it.name }, brewId, none = "") { brewId = it }
            Note(ale.brews.first { it.id == brewId }.about)
            Choices("Yeast", detail.yeasts.map { it.id to it.name }, yeastId, none = "") { yeastId = it }
            Note("It makes ${detail.yeasts.first { it.id == yeastId }.best.displayName} ale at its best.")
            detail.yeastHint?.let { Note(it) }

            Spacer(Modifier.height(16.dp))
            Title("What goes in")
            ale.goesIn(mix).forEach { (id, need) -> Needed(ingredientName(id), detail.pantry[id] ?: 0, need) }

            Spacer(Modifier.height(16.dp))
            Title(ale.nameOf(mix, detail.home, now))
            val best = ale.agesOf(mix).last()
            Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradeBadge(best.grade.ordinal)
                Note("after ${lengthOf(best.hours * MINUTES_IN_AN_HOUR)}")
            }
            ale.doesOnTap(mix)?.let { Note("On tap: $it, for ${ale.usesInWords(mix, ale.usesOf(mix, best))}.") }
            if (detail.hasFamous) Note(aboutTheJug(detail, mix, now))
        }
        Button(onClick = { onBrew(mix) }, enabled = detail.hasEmptyBarrel && detail.hasEnoughFor(mix), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(
                when {
                    !detail.hasEmptyBarrel     -> "No barrel is empty"
                    !detail.hasEnoughFor(mix)  -> "Not enough to brew it"
                    else                       -> "Brew a cask"
                }
            )
        }
    }
}

/** What the jug from this mix said, if they've made it before. */
private fun aboutTheJug(detail: AleDetail, mix: Mix, now: Long): String {
    if (detail.ale.hasFoundFamous(detail.home, now)) return "You know the famous ale now."
    val before = detail.home.aleBook.find { it.mix == mix && it.landId == detail.home.landId }
    return if (before == null) "There's a famous ale to work out. After ${lengthOf(detail.ale.jugHours * MINUTES_IN_AN_HOUR)}, a small jug tells you how many of these 4 choices are right for it."
    else "You've made this one. ${jugWords(detail, before, now)}"
}

private fun jugWords(detail: AleDetail, line: Brewed, now: Long): String {
    if (line.jugAt > now) return "The jug is ready in ${clock(line.jugAt - now)}."
    val right = detail.ale.choicesRight(line.mix, detail.home)
    return if (right == CHOICES_IN_A_MIX) "This is the famous one." else "The jug: $right of $CHOICES_IN_A_MIX choices are right for the famous ale."
}

@Composable
private fun Needed(name: String, have: Int, need: Int) =
    Text("$name $have/$need", style = MaterialTheme.typography.bodySmall, color = if (have >= need) Sage else Danger)

/** What's on tap, and what they could change it to. */
@Composable
internal fun TapTile(detail: AleDetail, onTap: (Keg) -> Unit) {
    val now = rememberNow()
    Tile {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val on = detail.home.tap
            if (on == null) Note("Nothing's on tap.") else KegLine(detail, on, now)
            if (detail.home.kegs.isNotEmpty()) Note(if (on == null) "You've kept these." else "Kept for later. If you change the tap, the rest of this one is kept too.")
            detail.home.kegs.forEach { keg ->
                Column {
                    KegLine(detail, keg, now)
                    OutlinedButton(onClick = { onTap(keg) }, modifier = BUTTON) { Text("Put it on tap") }
                }
            }
        }
    }
}

@Composable
private fun KegLine(detail: AleDetail, keg: Keg, now: Long) = Column {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Title(detail.ale.nameOf(keg.mix, detail.home, now))
        GradeBadge(keg.grade.ordinal)
    }
    Note("${detail.ale.doesOnTap(keg.mix)}. Enough for ${detail.ale.usesInWords(keg.mix, keg.left)}.")
}

/** Every ale they've made, newest first, with what it does and what its jug said. */
@Composable
internal fun BrewingBook(detail: AleDetail) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val now = rememberNow()
    val book = detail.home.aleBook
    DropBar("Brewing book", if (book.size == 1) "1 ale" else "${book.size} ales", isOpen, onTap = { isOpen = !isOpen })
    if (!isOpen) return
    Tile {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            book.reversed().forEach { line ->
                Column {
                    val name = detail.ale.nameOf(line.mix, detail.home, now)
                    val kind = detail.ale.kindOf(line.mix)
                    Title(name)
                    if (name != kind) Note(kind)
                    Note("${detail.ale.brews.first { it.id == line.mix.brewId }.name}, with ${detail.ale.yeasts.first { it.id == line.mix.yeastId }.name.lowercase()}")
                    detail.ale.doesOnTap(line.mix)?.let { Note(it) }
                    if (line.landId == detail.ale.famous.landId) Text(jugWords(detail, line, now), style = MaterialTheme.typography.bodySmall, color = Milk)
                }
            }
        }
    }
}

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
