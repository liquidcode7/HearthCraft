package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import com.liquidcode7.hearthcraft.data.model.GuideEntry
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.model.FIND_SIZE
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.MemberStats
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.engine.watchingMs
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.bearersOf

/** How a fight went: who did what, what it cost, and what they brought home. */
@Composable
internal fun ReportView(
    report: CombatReport,
    members: List<BandMemberWithState>,
    type: FightType,
    lines: List<String>,        // the cold, and any Dark Hour
    fateDamage: Map<String, FateShare>,
    fateHealing: Map<String, FateShare>,
    ingredientName: (String) -> String,
    grimoireName: (String) -> String,
    relic: Relic?,              // what they won, if anything
    statsGained: (memberId: String, fromLevel: Int, toLevel: Int) -> MemberStats,
    guide: List<GuideEntry>,    // how fights work, behind the "?"
    onWatchAgain: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val nameOf = { id: String -> firstName(members.find { it.memberId == id }?.name ?: id) }
    val colorOf = { id: String -> roleColor(members.find { it.memberId == id }?.role.orEmpty()) }
    val wounds = numbersById(report.woundsJson).filterValues { it > 0 }.mapValues { it.value.toInt() }
    val seconds = (watchingMs(report.endedAtSec) / 1000f).coerceAtLeast(1f)
    val (result, resultColor) = when (report.outcome) {
        "VICTORY" -> "Victory" to Brass
        "DEFEAT"  -> "Fallen" to Danger
        else      -> "No result" to Sage
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Row {
                    Text(result, style = MaterialTheme.typography.displaySmall, color = resultColor, modifier = Modifier.weight(1f))
                    BattleGuideButton(guide)
                }
                Text(report.encounterName, style = MaterialTheme.typography.titleMedium)
                Text(foughtLine(report), style = MaterialTheme.typography.bodySmall, color = Sage)
            }
            Text(buildCombatNarrative(report, wounds.values.sum(), type), style = MaterialTheme.typography.bodyMedium)
            lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Risky) }

            Rewards(report, ingredientName, grimoireName, relic, members)
            if (report.xpGranted > 0) XpGained(report.createdAtMs, report.xpGranted, members.filter { it.isAlive }, statsGained)

            val damage = numbersById(report.dpsJson)
            val healing = numbersById(report.healJson)
            Meter("Damage", meterLines(damage) { damage.getValue(it) / seconds }, nameOf, colorOf, fate = fateDamage)
            fateLine(report.fateHits, report.fateBestRun)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Sage) }
            Meter("Healing", meterLines(healing) { healing.getValue(it) / seconds }, nameOf, colorOf, fate = fateHealing)
            presenceLine(report)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Sage) }

            if (wounds.isNotEmpty()) Column {
                Text("Wounds", style = MaterialTheme.typography.titleSmall)
                wounds.entries.sortedByDescending { it.value }.forEach { (id, count) ->
                    val (howBad, color) = when {
                        count >= 5 -> "Grievous" to Danger
                        count >= 3 -> "Heavy" to Risky
                        else       -> "Light" to Milk
                    }
                    Row(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text(nameOf(id), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("$howBad, down $count time${if (count == 1) "" else "s"}", style = MaterialTheme.typography.bodyMedium, color = color)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onWatchAgain != null) OutlinedButton(onClick = onWatchAgain, modifier = Modifier.weight(1f)) { Text("Watch again") }
            Button(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Done") }
        }
    }
}

@Composable
private fun Rewards(report: CombatReport, ingredientName: (String) -> String, grimoireName: (String) -> String, relic: Relic?, members: List<BandMemberWithState>) {
    if (report.outcome == "DEFEAT") return
    val earned = listOfNotNull(
        "+${readable(report.moneyGranted.toFloat())} gold".takeIf { report.moneyGranted > 0 }
    )
    Column {
        if (earned.isNotEmpty()) Text(earned.joinToString("   "), style = MaterialTheme.typography.titleMedium, color = Brass)
        if (relic != null) {
            Text("They found the ${relic.name}.", style = MaterialTheme.typography.titleMedium, color = Brass)
            Text("${relic.text} ${bearerNote(bearersOf(relic, members))}", style = MaterialTheme.typography.bodyMedium)
        }
        if (report.foundId.isNotEmpty()) Text(foundLine(report, ingredientName), style = MaterialTheme.typography.bodyMedium)
        report.grimoireIdsGrantedJson.split(",").filter { it.isNotBlank() }.forEach {
            Text("Grimoire found: ${grimoireName(it)}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun bearerNote(bearers: List<BandMemberWithState>): String =
    bearers.singleOrNull()?.let { "${firstName(it.name)} carries it." } ?: "Choose who carries it on the company's page."

private fun foughtLine(report: CombatReport): String = listOfNotNull(
    "Fought for ${minutesAndSeconds(report.endedAtSec)}",
    "${report.rescuesUsed} rescued".takeIf { report.rescuesUsed > 0 },
    "${report.wardGuardsUsed} shields".takeIf { report.wardGuardsUsed > 0 }
).joinToString(", ")

internal fun foundLine(report: CombatReport, ingredientName: (String) -> String): String {
    val name = ingredientName(report.foundId)
    return if (report.foundCutting) "They brought you a $name cutting. You can grow it at home now."
    else "They found $FIND_SIZE $name on the way home."
}

/** What the Captain gave the others, and what losing him cost. Null when he wasn't there. */
internal fun presenceLine(report: CombatReport): String? {
    if (report.presenceDamage <= 0f) return null
    val added = "The Captain's presence added ${readable(report.presenceDamage)} damage to the others."
    if (report.captainDownSec == 0) return added
    return "$added He was down for ${minutesAndSeconds(report.captainDownSec)}, and they lost heart."
}

internal fun buildCombatNarrative(report: CombatReport, totalWounds: Int, type: FightType = FightType.DEFEAT): String {
    val enc = report.encounterName
    val fullDuration = report.durationSec
    val isCloseCall = report.rescuesUsed > 0 || report.wardGuardsUsed > 0 || totalWounds >= 3
    return when (report.outcome) {
        "VICTORY" -> when {
            type == FightType.HOLD && isCloseCall -> "They held, but only just. When it was over, someone was still standing."
            type == FightType.HOLD -> "They held. When it was over, the band was still standing."
            type == FightType.FEND_OFF && isCloseCall -> "A close call. The band was nearly broken when the enemy lost heart and fled."
            type == FightType.FEND_OFF -> "Hurt too badly to go on, the enemy lost heart and fled."
            isCloseCall -> "A close call — the band nearly broke before the enemy did. Victory, but a near thing."
            report.endedAtSec < fullDuration / 2 -> "The fight was swift — victory, and hardly tested."
            else -> "A hard-fought victory. The band held until the enemy could hold no longer."
        }
        "DEFEAT" -> {
            val timeNote = if (report.endedAtSec < fullDuration / 4)
                "The band fell quickly, overwhelmed before they found their footing."
            else "Wound by wound, the band was worn down until none remained standing. The band fell."
            val rescueNote = if (report.rescuesUsed > 0)
                " The Keeper fought to the last, pulling ${report.rescuesUsed} from the edge — but it was not enough."
            else ""
            "$timeNote$rescueNote"
        }
        else -> {
            "The band fought the full engagement but could not break through. The $enc endures — ${
                if (report.resolveRemainingFraction > 0.5f) "barely scratched"
                else if (report.resolveRemainingFraction > 0.2f) "bloodied but standing"
                else "on the edge of breaking, but still unbroken"
            }. The band retreated in order."
        }
    }
}
