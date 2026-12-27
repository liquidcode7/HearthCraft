package com.liquidcode7.hearthcraft.barrows

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Chance
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.ui.screen.Bar
import com.liquidcode7.hearthcraft.ui.screen.Face
import com.liquidcode7.hearthcraft.ui.screen.SCREEN_EDGE
import com.liquidcode7.hearthcraft.ui.screen.Tile
import com.liquidcode7.hearthcraft.ui.screen.colorOf
import com.liquidcode7.hearthcraft.ui.screen.firstName
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.HealthBad
import com.liquidcode7.hearthcraft.ui.theme.HealthGood
import com.liquidcode7.hearthcraft.ui.theme.HealthLow
import com.liquidcode7.hearthcraft.ui.theme.ManaBlue
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlin.math.roundToInt

/** What there is to do before a barrow, in order. The first two need a fire. */
private enum class Step(val title: String) { MEND("Mend"), SMOKE("Smoke"), EAT("Eat"), FIGHT("Fight") }

/** Before the first barrow, and at each fire after that. One thing to decide at a time, with the next barrow always in view. */
@Composable
internal fun CampScreen(
    state: BarrowState, trip: Trip, barrows: List<Encounter>, members: List<BandMemberWithState>, chance: Chance?,
    onChange: (Trip) -> Unit, onGoIn: () -> Unit, onGoHome: () -> Unit
) {
    val isFire = trip.barrow > 0
    val steps = if (isFire) Step.entries else listOf(Step.EAT, Step.FIGHT)
    var at by rememberSaveable { mutableIntStateOf(0) }
    var feedingId by rememberSaveable { mutableStateOf<String?>(null) }

    Column {
        Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (isFire) "At the fire" else "Before you set out", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = onGoHome, enabled = !state.isGoingIn) { Text(if (isFire) "Go home" else "Repack") }
            }
            NextBarrow(trip.barrow, barrows)
            StepTabs(steps, at) { at = it }
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (steps[at]) {
                Step.MEND -> MendStep(trip, members, onChange)
                Step.SMOKE -> SmokeStep(trip, onChange)
                Step.EAT -> EatStep(state, trip, members) { feedingId = it }
                Step.FIGHT -> FightStep(trip, members, onChange)
            }
        }
        Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                chance?.let { "The next barrow looks: ${it.name.lowercase()}" } ?: "Weighing it up…",
                style = MaterialTheme.typography.labelLarge, color = chance?.let(::colorOf) ?: Sage
            )
            val hungry = members.filter { it.memberId in trip.going && trip.mealOf(it.memberId) == null }
            if (hungry.isNotEmpty()) Text("No meal yet: ${hungry.joinToString(", ") { firstName(it.name) }}", style = MaterialTheme.typography.bodySmall, color = Danger)
            val following = steps.getOrNull(at + 1)
            if (following != null) Button(onClick = { at++ }, modifier = Modifier.fillMaxWidth()) { Text("Next: ${following.title.lowercase()}") }
            else Button(onClick = onGoIn, enabled = trip.going.isNotEmpty() && !state.isGoingIn, modifier = Modifier.fillMaxWidth()) { Text(if (isFire) "Go deeper" else "Go in") }
        }
    }

    members.find { it.memberId == feedingId }?.let { member ->
        PackSheet(member, state.setup.grade, trip, onPick = { onChange(trip.give(member.memberId, it)); feedingId = null }, onClose = { feedingId = null })
    }
}

/** Where they are on the way down, and what's waiting. */
@Composable
private fun NextBarrow(barrow: Int, barrows: List<Encounter>) {
    Tile {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
            barrows.indices.forEach { number ->
                Bar(if (number < barrow) 1f else 0f, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }
        val next = barrows[barrow]
        Text("Next: ${next.name.replaceFirstChar(Char::lowercase)}", style = MaterialTheme.typography.titleSmall)
        Text(next.flavorLine, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun StepTabs(steps: List<Step>, at: Int, onOpen: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        steps.forEachIndexed { number, step ->
            Option("${number + 1}. ${step.title}", isPicked = number == at, Modifier.weight(1f)) { onOpen(number) }
        }
    }
}

/** A small box to tap. The chosen one is filled in. */
@Composable
private fun Option(words: String, isPicked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier.clip(shape).background(if (isPicked) colors.primary else colors.surfaceVariant).border(1.dp, colors.outline, shape)
            .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(words, style = MaterialTheme.typography.labelMedium, color = if (isPicked) colors.onPrimary else colors.onSurface, textAlign = TextAlign.Center)
    }
}

@Composable
private fun MendStep(trip: Trip, members: List<BandMemberWithState>, onChange: (Trip) -> Unit) {
    Text("Poultices left: ${trip.poulticesLeft}. Each one heals one person completely.", style = MaterialTheme.typography.bodyMedium)
    members.forEach { member ->
        val id = member.memberId
        val isMended = id in trip.mending
        Tile {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Person(member) { Health(trip.conditionOf(id), trip.conditions.getValue(id).falls) } }
                if (isMended) OutlinedButton(onClick = { onChange(trip.mend(id)) }) { Text("Undo") }
                else if (trip.conditions.getValue(id) != Condition() && trip.poulticesLeft > 0) Button(onClick = { onChange(trip.mend(id)) }) { Text("Poultice") }
            }
        }
    }
    Text("The fire has already helped anyone who didn't fall. It can't heal anyone who did.", style = MaterialTheme.typography.bodySmall, color = Sage)
}

@Composable
private fun SmokeStep(trip: Trip, onChange: (Trip) -> Unit) {
    Text("One pipe at each fire. It lasts for the next barrow.", style = MaterialTheme.typography.bodyMedium)
    Text("Cael's mana: ${percent(trip.mana)}", style = MaterialTheme.typography.labelLarge)
    Bar(trip.mana, ManaBlue, Modifier.fillMaxWidth(), height = 10.dp)
    Leaf.entries.forEach { leaf ->
        val isPicked = trip.leaf == leaf
        val (name, effect) = when (leaf) {
            Leaf.MANA -> "Mana leaf" to "Cael's mana goes from ${percent(trip.manaBeforePipe)} to ${percent(trip.manaWith(Leaf.MANA))}"
            Leaf.HEALING -> "Healing leaf" to "All healing is 20% stronger, for the same mana"
            Leaf.INSPIRATION -> "Inspiration leaf" to "Inspirations are twice as likely, for everyone"
        }
        Tile(isMarked = isPicked, onClick = { onChange(trip.smoke(leaf)) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleSmall)
                    Text(effect, style = MaterialTheme.typography.bodyMedium, color = Sage)
                }
                if (isPicked) Text("In the pipe", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** A slot for each person. Tapping one opens the pack. */
@Composable
private fun EatStep(state: BarrowState, trip: Trip, members: List<BandMemberWithState>, onOpen: (String) -> Unit) {
    Text(
        if (trip.barrow > 0) "They keep the meal they've had unless you give them a new one." else "Tap someone to feed them. The meal lasts until they eat another.",
        style = MaterialTheme.typography.bodyMedium
    )
    members.forEach { member ->
        val id = member.memberId
        val meal = trip.mealOf(id)
        val isOut = trip.conditionOf(id).isOut
        Tile(isMarked = id in trip.giving, onClick = if (isOut) null else ({ onOpen(id) })) {
            Person(member) {
                when {
                    isOut -> Text(OUT, style = MaterialTheme.typography.bodySmall, color = Danger)
                    meal == null -> Text("Choose a meal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    else -> {
                        Text(meal.name + if (trip.barrow > 0 && id in trip.giving) ", new" else "", style = MaterialTheme.typography.labelLarge)
                        Text(effectOf(meal, state.setup.grade), style = MaterialTheme.typography.bodySmall, color = Sage)
                    }
                }
            }
        }
    }
    val left = trip.packLeft.filterValues { it > 0 }
    Text(
        if (left.isEmpty()) "The pack has no meals left." else "Left in the pack: " + left.entries.joinToString(", ") { "${it.value} ${it.key.name}" },
        style = MaterialTheme.typography.bodySmall, color = Sage
    )
    Text("Steel does a third of its damage to the dead. Light and athelas meals do all of it.", style = MaterialTheme.typography.bodySmall, color = Sage)
}

@Composable
private fun FightStep(trip: Trip, members: List<BandMemberWithState>, onChange: (Trip) -> Unit) {
    Text("How each of them fights in the next barrow.", style = MaterialTheme.typography.bodyMedium)
    members.forEach { member ->
        val id = member.memberId
        val isOther = id in trip.otherWay
        val role = member.role.lowercase()
        Tile {
            Person(member) {
                if (trip.conditionOf(id).isOut) Text(OUT, style = MaterialTheme.typography.bodySmall, color = Danger)
                else Text("${otherName(role)}: ${otherWay(role)}", style = MaterialTheme.typography.bodySmall, color = Sage)
            }
            if (!trip.conditionOf(id).isOut) Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Option("Usual", isPicked = !isOther, Modifier.weight(1f)) { if (isOther) onChange(trip.changeStance(id)) }
                Option(otherName(role), isPicked = isOther, Modifier.weight(1f)) { if (!isOther) onChange(trip.changeStance(id)) }
            }
        }
    }
}

private const val OUT = "Out. Only a poultice can get them up."

@Composable
private fun Person(member: BandMemberWithState, content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Face(member.name, member.role)
        Column(modifier = Modifier.weight(1f)) {
            Text("${firstName(member.name)}, ${member.role.lowercase()}", style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@Composable
private fun Health(now: Condition, falls: Int) {
    val color = when { now.health > 0.5f -> HealthGood; now.health > 0.25f -> HealthLow; else -> HealthBad }
    val fell = when (falls) { 0 -> ""; 1 -> ", fell once"; else -> ", fell $falls times" }
    Text(
        if (now.isOut) "Fell $falls times. $OUT" else "Health ${percent(now.health)}$fell",
        style = MaterialTheme.typography.bodySmall, color = if (now.isOut) Danger else if (falls > 0) Risky else Sage
    )
    Bar(if (now.isOut) 0f else now.health, color, Modifier.fillMaxWidth().padding(vertical = 3.dp))
}

private fun percent(share: Float): String = "${(share * 100).roundToInt()}%"

// Working names and words. Wes names the stances.
private fun otherName(role: String): String = when (role) {
    "captain" -> "Guarded"
    "warden" -> "All out"
    "keeper" -> "Fight first"
    else -> "Reckless"
}

private fun otherWay(role: String): String = when (role) {
    "captain" -> "takes 30% less damage, and hits 40% softer."
    "warden" -> "hits 75% harder, and stops shielding Cael."
    "keeper" -> "hits 30% harder, and only heals people who are nearly down."
    else -> "hits 20% harder, with half the health."
}
