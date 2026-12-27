package com.liquidcode7.hearthcraft.barrows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Chance
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.ui.screen.Bar
import com.liquidcode7.hearthcraft.ui.screen.Face
import com.liquidcode7.hearthcraft.ui.screen.GradeBadge
import com.liquidcode7.hearthcraft.ui.screen.Tile
import com.liquidcode7.hearthcraft.ui.screen.colorOf
import com.liquidcode7.hearthcraft.ui.screen.firstName
import com.liquidcode7.hearthcraft.ui.screen.goalLine
import com.liquidcode7.hearthcraft.ui.screen.minutesAndSeconds
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.HealthBad
import com.liquidcode7.hearthcraft.ui.theme.HealthGood
import com.liquidcode7.hearthcraft.ui.theme.HealthLow
import com.liquidcode7.hearthcraft.ui.theme.ManaBlue
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlin.math.roundToInt

/** Before the first barrow, and at each fire after that. */
@Composable
internal fun CampScreen(
    state: BarrowState, trip: Trip, next: Encounter, members: List<BandMemberWithState>, meals: List<Meal>, chance: Chance?,
    onChange: (Trip) -> Unit, onGoIn: () -> Unit, onGoHome: () -> Unit
) {
    val isFire = trip.barrow > 0
    var feedingId by rememberSaveable { mutableStateOf<String?>(null) }
    Page(buttons = {
        Text(
            chance?.let { "How it looks: ${it.name.lowercase()}" } ?: "Weighing it up…",
            style = MaterialTheme.typography.labelLarge, color = chance?.let(::colorOf) ?: Sage
        )
        val hungry = trip.going.filter { trip.mealOf(it) == null }
        if (hungry.isNotEmpty()) Text("${hungry.size} of them have no meal.", style = MaterialTheme.typography.bodySmall, color = Danger)
        Button(onClick = onGoIn, enabled = trip.going.isNotEmpty() && !state.isGoingIn, modifier = Modifier.fillMaxWidth()) {
            Text(if (isFire) "Go deeper" else "Go in")
        }
        OutlinedButton(onClick = onGoHome, enabled = !state.isGoingIn, modifier = Modifier.fillMaxWidth()) { Text(if (isFire) "Go home" else "Change what you packed") }
    }) {
        Text(if (isFire) "The fire" else "Before you set out", style = MaterialTheme.typography.headlineMedium)
        Tile {
            val stage = next.stages.first()
            Text("Next: ${next.name.replaceFirstChar(Char::lowercase)}", style = MaterialTheme.typography.titleMedium)
            Text(next.flavorLine, style = MaterialTheme.typography.bodyMedium)
            Text(goalLine(stage), style = MaterialTheme.typography.bodyMedium)
            Text("Level ${next.recLevel}. Up to ${minutesAndSeconds(stage.durationSec)}.", style = MaterialTheme.typography.bodySmall, color = Sage)
            Text("Steel does a third of its damage to the dead. Light and athelas meals do all of it.", style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        if (isFire) {
            Text("Anyone who didn't fall has got a third of their lost health back. The fire can't heal anyone who fell.", style = MaterialTheme.typography.bodySmall, color = Sage)
            Text("Poultices: ${trip.poulticesLeft}   Spare meals: ${trip.sparesLeft.size}", style = MaterialTheme.typography.titleSmall)
        }
        members.forEach { member ->
            val id = member.memberId
            Tile {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Face(member.name, member.role)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${firstName(member.name)}, ${member.role.lowercase()}", style = MaterialTheme.typography.titleSmall)
                        if (isFire) Health(trip.conditionOf(id), trip.conditions.getValue(id).falls, mana = trip.mana.takeIf { member.role.lowercase() == "keeper" })
                    }
                }
                if (isFire && trip.conditions.getValue(id) != Condition()) Mend(id, trip, onChange)
                if (trip.conditionOf(id).isOut) return@Tile
                MealChoice(id, state, trip, if (isFire) trip.sparesLeft.distinct() else meals, isOpen = feedingId == id, onOpen = { feedingId = if (feedingId == id) null else id }) {
                    onChange(trip.give(id, it)); feedingId = null
                }
                Stance(member.role.lowercase(), isOther = id in trip.otherWay) { onChange(trip.changeStance(id)) }
            }
        }
    }
}

@Composable
private fun Health(now: Condition, falls: Int, mana: Float?) {
    val color = when { now.health > 0.5f -> HealthGood; now.health > 0.25f -> HealthLow; else -> HealthBad }
    val fell = when (falls) { 0 -> ""; 1 -> ", fell once"; else -> ", fell $falls times" }
    Text(
        if (now.isOut) "Out: fell $falls times. Only a poultice can get them up." else "Health ${(now.health * 100).roundToInt()}%$fell",
        style = MaterialTheme.typography.bodySmall, color = if (now.isOut) Danger else if (falls > 0) Risky else Sage
    )
    Bar(if (now.isOut) 0f else now.health, color, Modifier.fillMaxWidth().padding(vertical = 3.dp))
    if (mana != null) {
        Text("Mana ${(mana * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = Sage)
        Bar(mana, ManaBlue, Modifier.fillMaxWidth().padding(vertical = 3.dp))
    }
}

@Composable
private fun Mend(id: String, trip: Trip, onChange: (Trip) -> Unit) {
    val isMended = id in trip.mending
    if (!isMended && trip.poulticesLeft == 0) return
    val modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
    if (isMended) OutlinedButton(onClick = { onChange(trip.mend(id)) }, modifier = modifier) { Text("Take back the poultice") }
    else Button(onClick = { onChange(trip.mend(id)) }, modifier = modifier) { Text("Use a poultice") }
}

@Composable
private fun MealChoice(id: String, state: BarrowState, trip: Trip, choices: List<Meal>, isOpen: Boolean, onOpen: () -> Unit, onPick: (Meal?) -> Unit) {
    val grade = state.setup.grade
    val meal = trip.mealOf(id)
    Row(modifier = Modifier.padding(top = 8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(meal?.name ?: "No meal", style = MaterialTheme.typography.labelLarge, color = if (meal == null) Danger else MaterialTheme.colorScheme.onSurface)
            if (meal != null) Text(effectOf(meal, grade), style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        if (meal != null) GradeBadge(grade.ordinal)
    }
    val canTakeBack = id in trip.giving
    if (choices.isEmpty() && !canTakeBack) return
    OutlinedButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) { Text(if (isOpen) "Close" else if (meal == null) "Choose a meal" else "Change the meal") }
    if (!isOpen) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        choices.forEach { choice ->
            OutlinedButton(onClick = { onPick(choice) }, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(choice.name, style = MaterialTheme.typography.labelLarge)
                    Text(effectOf(choice, grade), style = MaterialTheme.typography.bodySmall, color = Sage)
                }
            }
        }
        if (canTakeBack) OutlinedButton(onClick = { onPick(null) }, modifier = Modifier.fillMaxWidth()) { Text(trip.eaten[id]?.let { "Go back to the ${it.name}" } ?: "Take the meal back") }
    }
}

@Composable
private fun Stance(role: String, isOther: Boolean, onChange: () -> Unit) {
    Text(if (isOther) "Fighting another way: ${otherWay(role)}" else "Fighting their usual way", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
    OutlinedButton(onClick = onChange, modifier = Modifier.fillMaxWidth()) { Text(if (isOther) "Back to their usual way" else "Fight another way: ${otherWay(role)}") }
}

/** Working words. Wes names the stances. */
private fun otherWay(role: String): String = when (role) {
    "captain" -> "takes 30% less damage, hits 40% softer"
    "warden" -> "hits 75% harder, stops shielding Cael"
    "keeper" -> "hits 30% harder, only heals people who are nearly down"
    else -> "hits 20% harder, has half the health"
}
