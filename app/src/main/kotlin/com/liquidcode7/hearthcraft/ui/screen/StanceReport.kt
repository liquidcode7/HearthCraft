package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.FightDetail
import com.liquidcode7.hearthcraft.data.db.detail
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.StanceInfo
import com.liquidcode7.hearthcraft.data.model.of
import com.liquidcode7.hearthcraft.engine.Stance
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlin.math.abs
import kotlin.math.roundToInt

/** The stance each of them fought in, and how much damage it added or cost. Not there when nobody changed theirs. */
@Composable
internal fun StanceReport(detail: FightDetail, members: List<BandMemberWithState>, stances: List<StanceInfo>) {
    if (detail.stances.values.all { it == Stance.USUAL }) return
    Column {
        Text("Stances", style = MaterialTheme.typography.titleSmall)
        members.filter { it.memberId in detail.stances }.forEach { member ->
            val stance = detail.stances.getValue(member.memberId)
            val own = detail.damageFromStance[member.memberId] ?: 0f
            val openings = if (stance == Stance.OPENINGS) detail.damageFromOpenings else 0f
            Row {
                val name = stances.of(member.role).find { it.stance == stance }?.name.orEmpty()
                Text("${firstName(member.name)}: ${name.lowercase()}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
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

/** What the cold and the dead cost them, and how near they came. [type] is null for a fight that's gone from the game. */
internal fun costLines(report: CombatReport, type: FightType?): List<String> {
    val detail = report.detail
    val isHold = type == FightType.HOLD         // nothing to kill, so damage is worth nothing
    val left = when {
        report.outcome != "DEFEAT" || type == null -> null
        isHold -> "There were ${minutesAndSeconds(report.durationSec - report.endedAtSec)} left to hold."
        else -> "The enemy had ${percentOf(report.resolveRemainingFraction)} of its health left."
    }
    val lost = listOfNotNull(
        detail.damageLostToCold.takeIf { it >= 1f && !isHold }?.let { "${readable(it)} damage" },
        detail.healingLostToCold.takeIf { it >= 1f }?.let { "${readable(it)} healing" }
    )
    val cold = if (lost.isEmpty()) null else "The cold cost them ${lost.joinToString(" and ")}."
    val steel = detail.damageLostToSteel.takeIf { it >= 1f && !isHold }?.let { "Steel does little to the dead. It cost them ${readable(it)} damage." }
    return listOfNotNull(left, cold, steel)
}

/** Null when the Keeper wasn't there. */
internal fun manaLine(detail: FightDetail, keeper: String): String? = detail.manaLeft?.let { "$keeper had ${percentOf(it)} of his mana left." }

internal fun percentOf(share: Float): String = "${(share * 100).roundToInt()}%"
