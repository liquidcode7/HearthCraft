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
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.ui.screen.Bar
import com.liquidcode7.hearthcraft.ui.screen.Face
import com.liquidcode7.hearthcraft.ui.screen.SCREEN_EDGE
import com.liquidcode7.hearthcraft.ui.screen.Tile
import com.liquidcode7.hearthcraft.ui.screen.colorOf
import com.liquidcode7.hearthcraft.ui.screen.firstName
import com.liquidcode7.hearthcraft.ui.screen.woundsWords
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.HealthBad
import com.liquidcode7.hearthcraft.ui.theme.HealthGood
import com.liquidcode7.hearthcraft.ui.theme.HealthLow
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlin.math.roundToInt

/** What there is to do before a barrow, in order. Draughts are only for home, and resting is only for the campfire. */
private enum class Step(val title: String) { EAT("Meal"), DRINK("Draught"), REST("Rest"), SMOKE("Pipe"), FIGHT("Fight") }

/** Before the first barrow, and at each campfire after that. One thing to decide at a time, with the next barrow always in view. */
@Composable
internal fun CampScreen(
    state: BarrowState, trip: Trip, barrows: List<Encounter>, dishes: List<Recipe>, members: List<BandMemberWithState>, chance: Chance?, onReadAgain: (() -> Unit)?,
    onChange: (Trip) -> Unit, onGoIn: () -> Unit, onGoHome: () -> Unit
) {
    val steps = if (trip.hasLeft) listOf(Step.REST, Step.EAT, Step.SMOKE, Step.FIGHT) else listOf(Step.EAT, Step.DRINK, Step.SMOKE, Step.FIGHT)
    var at by rememberSaveable { mutableIntStateOf(0) }
    var feedingId by rememberSaveable { mutableStateOf<String?>(null) }
    var smokingId by rememberSaveable { mutableStateOf<String?>(null) }

    Column {
        Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (trip.hasLeft) "At the campfire" else "Before you leave", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = onGoHome, enabled = !state.isGoingIn) { Text(if (trip.hasLeft) "Go home" else "Back") }
            }
            NextBarrow(trip.barrow, barrows, onReadAgain)
            StepTabs(steps, at) { at = it }
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (steps[at]) {
                Step.EAT -> EatStep(state, trip, members) { feedingId = it }
                Step.DRINK -> DrinkStep(trip, members, onChange)
                Step.REST -> RestStep(trip, members)
                Step.SMOKE -> SmokeStep(trip, members) { smokingId = it }
                Step.FIGHT -> FightStep(trip, members, onChange)
            }
        }
        Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                chance?.let { "The next fight looks: ${it.name.lowercase()}" } ?: "Weighing it up…",
                style = MaterialTheme.typography.labelLarge, color = chance?.let(::colorOf) ?: Sage
            )
            val hungry = members.filter { it.memberId in trip.going && it.memberId !in trip.meals }
            if (hungry.isNotEmpty()) Text("No meal: ${hungry.joinToString(", ") { firstName(it.name) }}", style = MaterialTheme.typography.bodySmall, color = Danger)
            val following = steps.getOrNull(at + 1)
            if (following != null) Button(onClick = { at++ }, modifier = Modifier.fillMaxWidth()) { Text("Next: ${following.title.lowercase()}") }
            else Button(onClick = onGoIn, enabled = trip.going.isNotEmpty() && !state.isGoingIn, modifier = Modifier.fillMaxWidth()) { Text(if (trip.hasLeft) "Go deeper" else "Go in") }
        }
    }

    members.find { it.memberId == feedingId }?.let { member ->
        val id = member.memberId
        MealSheet(member, state.setup.grade, dishes, trip.meals[id], onPick = { onChange(trip.feed(id, it)); feedingId = null }, onClose = { feedingId = null })
    }
    members.find { it.memberId == smokingId }?.let { member ->
        val id = member.memberId
        LeafSheet(member, trip.leaves[id], onPick = { onChange(trip.smoke(id, it)); smokingId = null }, onClose = { smokingId = null })
    }
}

/** Where they are on the way down, and what's waiting. Tapping it opens the barrow's words again, once they've been read. */
@Composable
private fun NextBarrow(barrow: Int, barrows: List<Encounter>, onReadAgain: (() -> Unit)?) {
    Tile(onClick = onReadAgain) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
            barrows.indices.forEach { number ->
                Bar(if (number < barrow) 1f else 0f, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }
        val next = barrows[barrow]
        Text("Next: ${next.name.replaceFirstChar(Char::lowercase)}", style = MaterialTheme.typography.titleSmall)
        Text(next.flavorLine, style = MaterialTheme.typography.bodySmall)
        if (onReadAgain != null) Text("Read it again", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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

/** A slot for each person. Tapping one opens the dishes. */
@Composable
private fun EatStep(state: BarrowState, trip: Trip, members: List<BandMemberWithState>, onOpen: (String) -> Unit) {
    Text(
        if (trip.hasLeft) "They keep the meal they've had. Tap someone to give them a new one in its place." else "A meal makes them stronger. It lasts until they eat another. Tap someone to feed them.",
        style = MaterialTheme.typography.bodyMedium
    )
    members.filter { it.memberId in trip.going }.forEach { member ->
        val meal = trip.meals[member.memberId]
        Tile(isMarked = meal != null, onClick = { onOpen(member.memberId) }) {
            Person(member) {
                if (meal == null) Text("Choose a meal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                else {
                    Text(meal.name, style = MaterialTheme.typography.labelLarge)
                    Text(effectOf(meal, state.setup.grade), style = MaterialTheme.typography.bodySmall, color = Sage)
                }
            }
        }
    }
}

@Composable
private fun DrinkStep(trip: Trip, members: List<BandMemberWithState>, onChange: (Trip) -> Unit) {
    Text("A draught protects them from what's out there, until they're home. There's one so far. Warming draught: the cold can't slow them.", style = MaterialTheme.typography.bodyMedium)
    members.forEach { member ->
        val id = member.memberId
        val isWarm = id in trip.warmed
        Tile {
            Person(member) {}
            Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Option("Nothing", isPicked = !isWarm, Modifier.weight(1f)) { onChange(trip.warm(id, false)) }
                Option("Warming draught", isPicked = isWarm, Modifier.weight(1f)) { onChange(trip.warm(id, true)) }
            }
        }
    }
}

@Composable
private fun RestStep(trip: Trip, members: List<BandMemberWithState>) {
    Text("The campfire gave back half the health they'd lost, and all of Cael's mana.", style = MaterialTheme.typography.bodyMedium)
    members.forEach { member -> Tile { Person(member) { Health(trip.conditions.getValue(member.memberId)) } } }
    Text("Each wound makes them hit and heal 5% weaker until they've rested at home. At five they're out.", style = MaterialTheme.typography.bodySmall, color = Sage)
}

/** A slot for each person. Tapping one opens the leaves. Nobody has to smoke. */
@Composable
private fun SmokeStep(trip: Trip, members: List<BandMemberWithState>, onOpen: (String) -> Unit) {
    Text("A pipe is a small comfort before a fight. They smoke the same leaf again until you change it.", style = MaterialTheme.typography.bodyMedium)
    members.filter { it.memberId in trip.going }.forEach { member ->
        val leaf = trip.leaves[member.memberId]
        Tile(isMarked = leaf != null, onClick = { onOpen(member.memberId) }) {
            Person(member) {
                if (leaf == null) Text("Not smoking", style = MaterialTheme.typography.labelLarge, color = Sage)
                else {
                    Text(nameOf(leaf), style = MaterialTheme.typography.labelLarge)
                    Text(effectOf(leaf), style = MaterialTheme.typography.bodySmall, color = Sage)
                }
            }
        }
    }
}

@Composable
private fun FightStep(trip: Trip, members: List<BandMemberWithState>, onChange: (Trip) -> Unit) {
    Text("How each of them fights this one.", style = MaterialTheme.typography.bodyMedium)
    members.forEach { member ->
        val id = member.memberId
        val role = member.role.lowercase()
        val isOut = trip.conditions.getValue(id).isOut
        Tile {
            Person(member) {
                Text(
                    if (isOut) OUT else wordsFor(role, trip.stanceOf(id)),
                    style = MaterialTheme.typography.bodySmall, color = if (isOut) Danger else Sage
                )
            }
            if (!isOut) Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stancesOf(role).forEach { stance ->
                    Option(stanceName(role, stance), isPicked = stance == trip.stanceOf(id), Modifier.weight(1f)) { onChange(trip.fight(id, stance)) }
                }
            }
        }
    }
}

private const val OUT = "Out until they've been home."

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
private fun Health(now: Condition) {
    val color = when { now.health > 0.5f -> HealthGood; now.health > 0.25f -> HealthLow; else -> HealthBad }
    val wounds = if (now.wounds == 0) "" else ", ${woundsWords(now.wounds)}"
    Text(
        if (now.isOut) "${woundsWords(now.wounds)}. $OUT" else "Health ${percent(now.health)}$wounds",
        style = MaterialTheme.typography.bodySmall, color = if (now.isOut) Danger else if (now.wounds > 0) Risky else Sage
    )
    Bar(if (now.isOut) 0f else now.health, color, Modifier.fillMaxWidth().padding(vertical = 3.dp))
}

private fun percent(share: Float): String = "${(share * 100).roundToInt()}%"

// Working names and words. Wes names the stances.
private fun stancesOf(role: String): List<Stance> = if (role == "fighter") Stance.entries else listOf(Stance.USUAL, Stance.OTHER)

internal fun stanceName(role: String, stance: Stance): String = when {
    stance == Stance.USUAL -> "Usual"
    stance == Stance.OPENINGS -> "Openings"
    role == "captain" -> "Guarded"
    role == "warden" -> "All out"
    role == "keeper" -> "Fight first"
    else -> "Reckless"
}

private fun wordsFor(role: String, stance: Stance): String = when {
    stance == Stance.USUAL -> "The way they always fight."
    stance == Stance.OPENINGS -> "Hits half as hard, and makes openings so everyone else hits 30% harder."
    role == "captain" -> "Takes 30% less damage, and hits 40% softer."
    role == "warden" -> "Hits 75% harder, and stops shielding Cael."
    role == "keeper" -> "Hits 30% harder, and only heals people who are nearly down. His lightning comes half again as often."
    else -> "Hits 20% harder, with half the health."
}
