package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.viewmodel.plainestFirst
import com.liquidcode7.hearthcraft.ui.theme.Milk
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.liquidcode7.hearthcraft.ui.viewmodel.SpiceDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PuzzleDetail
import com.liquidcode7.hearthcraft.data.model.Puzzle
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
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.ErrandDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.SlateDetail

private val BUTTON = Modifier.fillMaxWidth().padding(top = 10.dp)

/** Whatever the player can do about an errand now. */
@Composable
internal fun ErrandActions(detail: ErrandDetail, onGive: (PreparedFoodDetail) -> Unit, onLeave: (PreparedFoodDetail, SpiceDetail) -> Unit, onFinish: () -> Unit) = Column {
    val errand = detail.errand
    if (errand.heat.isNotEmpty()) {
        HotSupper(detail, onLeave, onFinish)
        return@Column
    }
    if (errand.meals > 0) {
        if (detail.given.isNotEmpty()) Text("So far: ${detail.given.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = Sage)
        // The plainest of each dish that's good enough. A better one wouldn't get them any more.
        plainestFirst(detail.canGive).distinctBy { it.recipeId }.forEach { food ->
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

/** One thing to try next on something a guest can't work out. */
@Composable
internal fun PuzzleActions(detail: PuzzleDetail, onTry: (SpiceDetail) -> Unit) = Column {
    var id by rememberSaveable { mutableStateOf("") }
    val picked = detail.canTry.find { it.id == id }
    Choices("Smoke a little over", detail.canTry.map { it.id to "${it.name} ×${it.have}" }, id, "Nothing you have would do. Something you gather might.") { id = it }
    OtherButton(onClick = { picked?.let(onTry) }, enabled = picked != null, modifier = BUTTON) { Text("Let them taste it") }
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

/** Tonight's supper: what's being eaten, or which of [dishes] to put on. [goldFor] is what a dish would pay. */
@Composable
internal fun SlatePage(slate: SlateDetail, dishes: List<PreparedFoodDetail>, servingsFor: (PreparedFoodDetail) -> Int, goldFor: (PreparedFoodDetail) -> Int, onPick: (PreparedFoodDetail) -> Unit, onCollect: () -> Unit) = Column {
    val now = rememberNow()
    val supper = slate.on
    when {
        supper == null -> {
            Text("Put a dish on the slate, and the common room eats it while you're away. A change from last time pays half as much again.", style = MaterialTheme.typography.bodyLarge)
            if (slate.lastDish.isNotEmpty()) Text("Last time: ${slate.lastDish}", style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 6.dp))
            if (dishes.isEmpty()) Text("You have no meals to spare.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp))
            dishes.forEach { food ->
                WasteNote(food)
                Row(modifier = Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradeBadge(food.grade)
                    OtherButton(onClick = { onPick(food) }, modifier = Modifier.weight(1f)) { Text("${servingsFor(food)} ${food.name}: ${goldFor(food)} gold") }
                }
            }
        }
        supper.readyAt <= now -> {
            Text("They've finished the ${slate.dishName}.", style = MaterialTheme.typography.bodyLarge)
            OtherButton(onClick = onCollect, modifier = BUTTON) { Text("Take the ${supper.gold} gold") }
        }
        else -> Text("${supper.servings} ${slate.dishName}. They'll be done in ${clock(supper.readyAt - now)}, and it pays ${supper.gold} gold.", style = MaterialTheme.typography.bodyLarge)
    }
}
