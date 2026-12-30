package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.theme.Milk
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.liquidcode7.hearthcraft.ui.viewmodel.UpgradeDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.SpiceDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PuzzleDetail
import com.liquidcode7.hearthcraft.data.model.Puzzle
import com.liquidcode7.hearthcraft.data.model.BuildPage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Errand
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.ErrandDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.SlateDetail

private val BUTTON = Modifier.fillMaxWidth().padding(top = 10.dp)

/** Someone who needs something, with a button for whatever the player can do about it now. */
@Composable
internal fun ErrandTile(detail: ErrandDetail, onGive: (PreparedFoodDetail) -> Unit, onLeave: (PreparedFoodDetail, SpiceDetail) -> Unit, onFinish: () -> Unit) {
    val errand = detail.errand
    Tile(isMarked = detail.isReady || detail.canGive.isNotEmpty()) {
        Text(errand.who, style = MaterialTheme.typography.titleSmall)
        Text(errand.story, style = MaterialTheme.typography.bodyMedium)
        Text("Needs: ${errand.wants}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        if (detail.reward.isNotEmpty()) Text("You get: ${detail.reward}", style = MaterialTheme.typography.bodySmall, color = Milk)
        if (errand.heat.isNotEmpty()) {
            HotSupper(detail, onLeave, onFinish)
            return@Tile
        }
        if (errand.meals > 0) {
            Bar(detail.given.size.toFloat() / errand.meals, Brass, Modifier.fillMaxWidth().padding(top = 10.dp))
            if (detail.given.isNotEmpty()) Text("So far: ${detail.given.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = Sage)
            detail.canGive.forEach { food ->
                WasteNote(food)
                Row(modifier = Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradeBadge(food.grade)
                    OtherButton(onClick = { onGive(food) }, modifier = Modifier.weight(1f)) { Text("Give ${food.name}") }
                }
            }
        }
        // Normally the last meal finishes it. This is for when the app was closed right between the two.
        if (errand.meals > 0 && detail.isReady) OtherButton(onClick = onFinish, modifier = BUTTON) { Text("That's everything") }
        if (errand.quantity > 0) OtherButton(onClick = onFinish, enabled = detail.isReady, modifier = BUTTON) { Text("Give ${errand.wants} (you have ${detail.have})") }
        if (errand.fightId.isNotEmpty() && detail.isReady) OtherButton(onClick = onFinish, modifier = BUTTON) { Text("Bring the good news") }
    }
}

/** One meal, and something hot to go in it. Once it's out on the sill, there's only waiting. */
@Composable
private fun HotSupper(detail: ErrandDetail, onLeave: (PreparedFoodDetail, SpiceDetail) -> Unit, onFinish: () -> Unit) {
    if (detail.isReady) {
        Text(detail.errand.waiting, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        OtherButton(onClick = onFinish, modifier = BUTTON) { Text(detail.errand.finishButton) }
        return
    }
    var dishId by rememberSaveable { mutableStateOf("") }
    var heatId by rememberSaveable { mutableStateOf("") }
    val dish = detail.canLeave.find { it.recipeId == dishId }
    val heat = detail.heat.find { it.id == heatId }
    Choices("The meal", detail.canLeave.map { it.recipeId to it.name }, dishId, "You have no meals to spare.") { dishId = it }
    Choices("What goes in it", detail.heat.map { it.id to "${it.name} ×${it.have}" }, heatId, "You have nothing hot enough.") { heatId = it }
    WasteNote(dish)
    OtherButton(onClick = { if (dish != null && heat != null) onLeave(dish, heat) }, enabled = dish != null && heat != null, modifier = BUTTON) { Text("Leave it on the sill") }
}

/** Something a guest can't work out: what's been tried, and one thing to try next. */
@Composable
internal fun PuzzleTile(detail: PuzzleDetail, onTry: (SpiceDetail) -> Unit) {
    var id by rememberSaveable { mutableStateOf("") }
    val picked = detail.canTry.find { it.id == id }
    Tile {
        Text(detail.puzzle.who, style = MaterialTheme.typography.titleSmall)
        Text(detail.puzzle.name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(vertical = 4.dp))
        Text(detail.puzzle.story, style = MaterialTheme.typography.bodyMedium)
        Text("You get: ${detail.puzzle.reward}", style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 6.dp))
        detail.tried.forEach { (what, said) ->
            Text(what, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
            Text(said, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        Choices("Smoke a little over", detail.canTry.map { it.id to "${it.name} ×${it.have}" }, id, "Nothing you have would do. Something you gather might.") { id = it }
        OtherButton(onClick = { picked?.let(onTry) }, enabled = picked != null, modifier = BUTTON) { Text("Let them taste it") }
    }
}

@Composable
internal fun SolvedDialog(puzzle: Puzzle, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(puzzle.name) },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(puzzle.tries.getValue(puzzle.answer))
            Text(puzzle.reward, style = MaterialTheme.typography.titleSmall)
        }
    },
    confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
)

/** Something the innkeeper wants before a room is opened up. When it's done, the way to where it gets built. */
@Composable
internal fun BuildQuestTile(upgrade: UpgradeDetail, onGoTo: (Place) -> Unit) {
    val quest = upgrade.build.quest ?: return
    val place = if (upgrade.build.page == BuildPage.COOK) Place.COOK else Place.HOUSE
    Tile {
        Text(quest.title, style = MaterialTheme.typography.titleSmall)
        quest.words.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Bar(upgrade.soFar.toFloat() / upgrade.of.coerceAtLeast(1), Sage, Modifier.fillMaxWidth().padding(top = 10.dp))
        Text("${quest.counts}: ${upgrade.soFar} of ${upgrade.of}", style = MaterialTheme.typography.bodySmall, color = Sage)
        if (upgrade.isOpen) OtherButton(onClick = { onGoTo(place) }, modifier = BUTTON) { Text("Build it on the ${place.label} page") }
    }
}

@Composable
internal fun ErrandDoneDialog(errand: Errand, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(errand.who) },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(errand.done)
            if (errand.reward.isNotEmpty()) Text(errand.reward, style = MaterialTheme.typography.titleSmall, color = Milk)
        }
    },
    confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
)

/** Tonight's supper. Dishes go on it from the list of meals below. */
@Composable
internal fun SlateTile(slate: SlateDetail, onCollect: () -> Unit) {
    val now = rememberNow()
    val supper = slate.on
    val isOver = supper != null && supper.readyAt <= now
    Tile(isMarked = isOver) {
        Text("Tonight's supper", style = MaterialTheme.typography.titleSmall)
        when {
            supper == null -> Text("The slate is clean. Put a dish on it from the meals below. A change from last time pays half as much again.", style = MaterialTheme.typography.bodyMedium)
            isOver -> OtherButton(onClick = onCollect, modifier = BUTTON) { Text("Take the ${supper.gold} gold") }
            else -> Text("${supper.servings} ${slate.dishName}. They'll be done in ${clock(supper.readyAt - now)}, and it pays ${supper.gold} gold.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** What they're saying at the bar. */
@Composable
internal fun NewsTile(news: List<String>, canShowCoin: Boolean, onShowCoin: () -> Unit) {
    if (news.isEmpty() && !canShowCoin) return
    Tile {
        Text("Heard at the bar", style = MaterialTheme.typography.titleSmall)
        news.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }
        if (canShowCoin) OtherButton(onClick = onShowCoin, modifier = BUTTON) { Text("Show the old coin") }
    }
}
