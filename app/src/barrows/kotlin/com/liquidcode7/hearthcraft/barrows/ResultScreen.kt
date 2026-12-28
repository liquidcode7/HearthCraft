package com.liquidcode7.hearthcraft.barrows

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.watchingMs
import com.liquidcode7.hearthcraft.ui.screen.Meter
import com.liquidcode7.hearthcraft.ui.screen.firstName
import com.liquidcode7.hearthcraft.ui.screen.meterLines
import com.liquidcode7.hearthcraft.ui.screen.minutesAndSeconds
import com.liquidcode7.hearthcraft.ui.screen.readable
import com.liquidcode7.hearthcraft.ui.screen.roleColor
import com.liquidcode7.hearthcraft.ui.screen.woundsWords
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlin.math.abs
import kotlin.math.roundToInt

/** How a barrow went, and where to go from here. */
@Composable
internal fun ResultScreen(
    barrow: Encounter, fought: Fought, trip: Trip, members: List<BandMemberWithState>, isLast: Boolean, story: Story,
    onWatchAgain: () -> Unit, onFire: () -> Unit, onHome: () -> Unit
) {
    val result = fought.result
    val nameOf = { id: String -> firstName(members.find { it.memberId == id }?.name ?: id) }
    val colorOf = { id: String -> roleColor(members.find { it.memberId == id }?.role.orEmpty()) }
    Page(buttons = {
        OutlinedButton(onClick = onWatchAgain, modifier = Modifier.fillMaxWidth()) { Text("Watch again") }
        if (fought.isWon && !isLast) Button(onClick = onFire, modifier = Modifier.fillMaxWidth()) { Text("To the campfire") }
        else Button(onClick = onHome, modifier = Modifier.fillMaxWidth()) { Text("Home") }
    }) {
        val (title, color) = if (!fought.isWon) "Lost" to Danger else if (isLast) "All three barrows cleared" to MaterialTheme.colorScheme.primary else "Won" to MaterialTheme.colorScheme.primary
        Text(title, style = MaterialTheme.typography.displaySmall, color = color)
        Text("${barrow.name}, ${minutesAndSeconds(result.endedAtSec)}", style = MaterialTheme.typography.titleMedium)
        if (!fought.isWon) Text(story.lost, style = MaterialTheme.typography.bodyLarge) else if (isLast) Text(story.cleared, style = MaterialTheme.typography.bodyLarge)
        reportLines(barrow, fought, cael(members), nameOf).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Risky) }

        val seconds = (watchingMs(result.endedAtSec) / 1000f).coerceAtLeast(1f)
        Meter("Damage", meterLines(result.damageByMember) { result.damageByMember.getValue(it) / seconds }, nameOf, colorOf)
        Meter("Healing", meterLines(result.healingByMember) { result.healingByMember.getValue(it) / seconds }, nameOf, colorOf)
        Stances(result, trip, members)
        if (cael(members) in result.memberMaxHp) Text("Cael had ${(result.manaLeft * 100).roundToInt()}% of his mana left.", style = MaterialTheme.typography.bodySmall, color = Sage)
    }
}

/** The stance each of them fought in, and how much damage it added or cost. */
@Composable
private fun Stances(result: EncounterResult, trip: Trip, members: List<BandMemberWithState>) {
    Text("Stances", style = MaterialTheme.typography.titleMedium)
    members.filter { it.memberId in result.memberMaxHp }.forEach { member ->
        val stance = trip.stanceOf(member.memberId)
        val own = result.damageFromStance[member.memberId] ?: 0f
        val openings = if (stance == Stance.OPENINGS) result.damageFromOpenings else 0f
        Column {
            Row {
                Text("${firstName(member.name)}: ${stanceName(member.role.lowercase(), stance).lowercase()}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                if (stance != Stance.USUAL) Text(
                    "${plusOrMinus(own + openings)} damage", style = MaterialTheme.typography.labelLarge,
                    color = if (own + openings < 0f) Risky else MaterialTheme.colorScheme.primary
                )
            }
            if (stance == Stance.OPENINGS) Text(
                "${plusOrMinus(openings)} through the others, ${plusOrMinus(own)} of their own", style = MaterialTheme.typography.bodySmall, color = Sage
            )
        }
    }
}

/** "+4,200" or "−3,000" */
internal fun plusOrMinus(amount: Float): String = (if (amount < 0f) "−" else "+") + readable(abs(amount))

/** What went wrong, for working out what to change. */
internal fun reportLines(barrow: Encounter, fought: Fought, caelId: String, nameOf: (String) -> String): List<String> {
    val result = fought.result
    val stage = barrow.stages.first()
    val isHold = stage.objective == FightType.HOLD    // nothing to kill, so damage is worth nothing
    val falls = result.woundsByMember.filterValues { it > 0 }.map { (id, count) -> "${nameOf(id)}: ${woundsWords(count)} on this trip." }
    val left = when {
        fought.isWon -> null
        isHold -> "There were ${minutesAndSeconds(stage.durationSec - result.endedAtSec)} left to hold."
        else -> "The enemy had ${(result.resolveRemainingFraction * 100).roundToInt()}% of its health left."
    }
    val dry = if (caelId in result.memberMaxHp) result.snapshots.find { it.light <= 0f } else null     // he may have been out
    val outOfMana = dry?.let { "Cael ran out of mana ${minutesAndSeconds(it.tick)} into the fight." }
    val steel = result.damageLostToSteel.takeIf { it >= 1f && !isHold }?.let { "Steel does little to the dead. It cost them ${readable(it)} damage." }
    val lostToCold = listOfNotNull(
        result.damageLostToCold.takeIf { it >= 1f && !isHold }?.let { "${readable(it)} damage" },
        result.healingLostToCold.takeIf { it >= 1f }?.let { "${readable(it)} healing" }
    )
    val cold = if (lostToCold.isEmpty()) null else "The cold cost them ${lostToCold.joinToString(" and ")}."
    return listOfNotNull(left, cold, steel) + falls + listOfNotNull(outOfMana)
}

private fun cael(members: List<BandMemberWithState>): String = members.first { it.role.lowercase() == "keeper" }.memberId
