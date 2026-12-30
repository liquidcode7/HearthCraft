package com.liquidcode7.hearthcraft.ui.screen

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.engine.pointsGained
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.MealFilter
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.byDish
import com.liquidcode7.hearthcraft.ui.viewmodel.isSamePlateAs
import java.util.Locale
import kotlin.math.roundToInt

/** Someone's stats and the meals left for them. Tapping a meal shows what it would do, and its button gives it to them. */
@Composable
internal fun MealPicker(
    member: BandMemberWithState,
    held: PreparedFoodDetail?,
    meals: List<PreparedFoodDetail>,        // what's left for them once the others have theirs
    asFed: (PreparedFoodDetail?) -> MemberInput,
    isFavorite: (AddIn) -> Boolean,
    onPick: (PreparedFoodDetail?) -> Unit   // null puts back what they have
) {
    var looking by remember(member.memberId, held) { mutableStateOf(held) }
    var filter by remember(member.memberId) { mutableStateOf(MealFilter()) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Above the meals, so the numbers are in view while they're tapped.
        val unfed = remember(member) { asFed(null) }
        MealEffect(member, now = unfed, fed = remember(member, looking) { asFed(looking) })
        if (held != null) OutlinedButton(onClick = { onPick(null) }, modifier = Modifier.fillMaxWidth()) { Text("Take back the ${held.name}") }
        MealFilters(meals, filter, onChange = { filter = it })
        byDish(filter.of(meals)).flatten().forEach { meal ->
            val isPicked = looking?.isSamePlateAs(meal) == true
            Tile(isMarked = isPicked, onClick = { looking = if (isPicked) null else meal }) {
                PlateLine(meal, mealWords(meal.plate, unfed, asFed(meal)))
                if (meal.extra?.let(isFavorite) == true) Text("There's something they love in it.", style = MaterialTheme.typography.bodySmall, color = Good)
                // Inside the meal itself, so there's no scrolling back up to find it.
                if (isPicked && held?.isSamePlateAs(meal) != true) Button(onClick = { onPick(meal) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Give to ${firstName(member.name)}") }
            }
        }
        if (meals.isEmpty()) Text("There's none left to give out. Make more in the Kitchen.", style = MaterialTheme.typography.bodyMedium)
    }
}

/** What they can do now, and what they could do after the meal being looked at. */
@Composable
internal fun MealEffect(member: BandMemberWithState, now: MemberInput, fed: MemberInput) {
    val before = EncounterEngine.strengthsOf(now)
    val after = EncounterEngine.strengthsOf(fed)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Change("Health", before.health, after.health, ::whole)
        Change("Damage a second", before.damage, after.damage, ::oneDecimal)
        Change("Hits avoided", before.avoids, after.avoids, ::percent)
        Change("Softens hits by", before.softens, after.softens, ::percent)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            StatChange("Vitality", member.vitality, pointsGained(now.vitality, fed.vitality).roundToInt())
            StatChange("Might", member.might, pointsGained(now.might, fed.might).roundToInt())
            StatChange("Agility", member.agility, pointsGained(now.agility, fed.agility).roundToInt())
            StatChange("Will", member.will, pointsGained(now.will, fed.will).roundToInt())
            StatChange("Fate", member.fate, pointsGained(now.fate, fed.fate).roundToInt())
        }
    }
}

/** A stat as it would be after the meal, with what the meal adds under it in green. */
@Composable
private fun StatChange(name: String, points: Int, gained: Int) {
    val isRaised = gained > 0
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${points + gained}", style = MaterialTheme.typography.titleMedium, color = if (isRaised) Good else Milk)
        Text(name, style = MaterialTheme.typography.labelSmall, color = Sage)
        // Kept even when it's empty, so nothing moves when a meal is tapped.
        Text(if (isRaised) "+$gained" else "", style = MaterialTheme.typography.labelSmall, color = Good)
    }
}

/** One line. If the meal raises it, the new number stands beside the old one in green. */
@Composable
private fun Change(name: String, before: Float, after: Float, show: (Float) -> String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, style = MaterialTheme.typography.bodyMedium, color = Sage, modifier = Modifier.weight(1f))
        val isRaised = show(after) != show(before)
        Text(show(before), style = MaterialTheme.typography.labelLarge, color = if (isRaised) Sage else Milk)
        if (isRaised) Text("→ ${show(after)}", style = MaterialTheme.typography.labelLarge, color = Good)
    }
}

/** "+10 Might": what a meal would do for this person. */
internal fun mealWords(plate: Plate?, now: MemberInput, fed: MemberInput): String = plate?.boosts.orEmpty().joinToString(", ") { stat ->
    val gained = when (stat) {
        "mig" -> pointsGained(now.might, fed.might)
        "agi" -> pointsGained(now.agility, fed.agility)
        "vit" -> pointsGained(now.vitality, fed.vitality)
        else  -> pointsGained(now.will, fed.will)
    }
    "+${gained.roundToInt()} ${STAT_NAMES[stat] ?: stat}"
}

private fun whole(number: Float): String = readable(number)
private fun oneDecimal(number: Float): String = "%.1f".format(Locale.US, number).removeSuffix(".0")
private fun percent(share: Float): String = "${(share * 100).roundToInt()}%"
