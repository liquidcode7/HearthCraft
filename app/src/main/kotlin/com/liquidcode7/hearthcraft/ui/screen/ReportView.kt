package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.TabRow
import androidx.compose.material3.Tab
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.text.style.TextAlign
import com.liquidcode7.hearthcraft.ui.viewmodel.A_MINUTE_MS
import com.liquidcode7.hearthcraft.worker.restAfter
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
import com.liquidcode7.hearthcraft.data.db.detail
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.data.model.FIND_SIZE
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grown
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.engine.watchingMs
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.bearerOf

private const val AN_HOUR_MS = 60 * A_MINUTE_MS

/** How a fight went: who did what, what it cost, and what they brought home. */
@Composable
internal fun ReportView(
    report: CombatReport,
    members: List<BandMemberWithState>,
    type: FightType,
    story: String,              // what the fight itself says about how it ended, if it does
    lines: List<String>,        // the cold, and any Dark Hour
    skills: SkillTrees,
    extras: List<AddIn>,        // everything that can be in a meal
    canBleed: Boolean,          // not the dead
    keeper: String,             // his first name
    isAtCampfire: Boolean,      // between two fights, so nobody rests yet
    fateDamage: Map<String, FateShare>,
    fateHealing: Map<String, FateShare>,
    ingredientName: (String) -> String,
    grimoireName: (String) -> String,
    relics: List<Relic>,        // the ones they won, if any
    gained: (memberId: String, fromLevel: Int, toLevel: Int) -> Grown,
    guide: List<GuideEntry>,    // how fights work, behind the "?"
    aleRounds: Int,             // how many rounds they could share
    roundXp: Int,               // what one adds for each of them
    onShareRound: () -> Unit,
    table: LongTable?,      // null until there is one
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

    var tab by rememberSaveable(report.createdAtMs) { mutableStateOf(0) }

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
                Text("Fought for ${minutesAndSeconds(report.endedAtSec)}", style = MaterialTheme.typography.bodySmall, color = Sage)
            }
            // Tabs only when there's something on the second one.
            val hasPairs = report.detail.inMeals.isNotEmpty()
            if (hasPairs || report.detail.skills.values.any { it.isNotEmpty() }) TabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                listOf("Battle", if (hasPairs) "Skills and meals" else "Skills").forEachIndexed { i, name -> Tab(selected = i == tab, onClick = { tab = i }, unselectedContentColor = Sage, text = { Text(name, style = MaterialTheme.typography.labelLarge) }) }
            }
            if (tab == 1) {
                SkillReport(report.detail, members, skills, extras, canBleed, damage = numbersById(report.dpsJson).values.sum(), healing = numbersById(report.healJson).values.sum())
                return@Column
            }
            Text(story.ifEmpty { buildCombatNarrative(report, wounds.values.sum(), type) }, style = MaterialTheme.typography.bodyMedium)
            lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Risky) }

            Rewards(report, ingredientName, grimoireName, relics, members)
            if (report.xpGranted > 0) XpGained(report.createdAtMs, report.xpGranted, members.filter { it.isAlive }, gained, skills)
            Round(report, aleRounds, roundXp, onShareRound)
            table?.let { SitDown(report, it) }

            val damage = numbersById(report.dpsJson)
            val healing = numbersById(report.healJson)
            Meter("Damage", meterLines(damage) { damage.getValue(it) / seconds }, nameOf, colorOf, fate = fateDamage)
            fateLine(report.fateHits, report.fateBestRun)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Sage) }
            Meter("Healing", meterLines(healing) { healing.getValue(it) / seconds }, nameOf, colorOf, fate = fateHealing)
            manaLine(report.detail, keeper)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Sage) }
            presenceLine(report)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Sage) }

            val after = afterTheFight(report, members, isAtCampfire)
            if (after.isNotEmpty()) Column {
                Text("After the fight", style = MaterialTheme.typography.titleSmall)
                after.forEach { (id, words) ->
                    Row(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text(nameOf(id), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 12.dp))
                        Text(words, modifier = Modifier.weight(1f), textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium, color = if ("rest" in words.lowercase()) Risky else Sage)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onWatchAgain != null) OutlinedButton(onClick = onWatchAgain, modifier = Modifier.weight(1f)) { Text("Watch again") }
            Button(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(if (isAtCampfire) "To the campfire" else "Done") }
        }
    }
}

/** The table they share after a win, at the house or the inn. [hasMeals] is whether there are enough that nobody is taking, and [fancy] is the ones that would go with something rare in them. */
internal data class LongTable(val name: String, val meals: Int, val xp: Int, val hasMeals: Boolean, val fancy: List<PreparedFoodDetail>, val isDone: Boolean, val onShare: () -> Unit)

@Composable
private fun SitDown(report: CombatReport, table: LongTable) {
    if (table.isDone) Text("They sat down together at the ${table.name}.", style = MaterialTheme.typography.bodyMedium, color = Sage)
    else if (report.outcome == "VICTORY" && report.xpGranted > 0) Column {
        // No spare plain ones are left, or those would go instead.
        if (table.fancy.isNotEmpty()) Text("You have too few plain meals, so ${table.fancy.size} of these would have extras in ${if (table.fancy.size == 1) "it" else "them"}. That adds nothing here.", style = MaterialTheme.typography.bodySmall, color = Risky)
        OutlinedButton(onClick = table.onShare, enabled = table.hasMeals, modifier = Modifier.fillMaxWidth()) {
        Text(if (table.hasMeals) "Sit down to ${table.meals} spare meals: +${table.xp} XP each" else "The ${table.name} needs ${table.meals} spare meals")
        }
    }
}

/** Ale after a win. There's nothing here without any to share. */
@Composable
private fun Round(report: CombatReport, aleRounds: Int, roundXp: Int, onShare: () -> Unit) {
    if (report.sharedRound) Text("They shared a round of ale.", style = MaterialTheme.typography.bodyMedium, color = Sage)
    else if (report.outcome == "VICTORY" && report.xpGranted > 0 && aleRounds > 0) {
        OutlinedButton(onClick = onShare, modifier = Modifier.fillMaxWidth()) { Text("Share a round: +$roundXp XP each (you have $aleRounds)") }
    }
}

@Composable
private fun Rewards(report: CombatReport, ingredientName: (String) -> String, grimoireName: (String) -> String, relics: List<Relic>, members: List<BandMemberWithState>) {
    if (report.outcome == "DEFEAT") return
    val earned = listOfNotNull(
        "+${readable(report.moneyGranted.toFloat())} gold".takeIf { report.moneyGranted > 0 }
    )
    Column {
        if (earned.isNotEmpty()) Text(earned.joinToString("   "), style = MaterialTheme.typography.titleMedium, color = Brass)
        relics.forEach { relic ->
            Text("They found the ${relic.name}.", style = MaterialTheme.typography.titleMedium, color = Brass)
            Text("${relic.text} ${bearerOf(relic, members)?.let { "${firstName(it.name)} carries it." }.orEmpty()}", style = MaterialTheme.typography.bodyMedium)
        }
        report.detail.spoils.forEach { (id, quantity) -> Text("They brought back $quantity ${ingredientName(id).lowercase()}.", style = MaterialTheme.typography.bodyMedium) }
        if (report.foundId.isNotEmpty()) Text(foundLine(report, ingredientName), style = MaterialTheme.typography.bodyMedium)
        report.grimoireIdsGrantedJson.split(",").filter { it.isNotBlank() }.forEach {
            Text("Grimoire found: ${grimoireName(it)}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * What each person did for the others, their wounds and whether they have to rest, most wounds first.
 * Anyone with nothing to tell is left off.
 */
internal fun afterTheFight(report: CombatReport, members: List<BandMemberWithState>, isAtCampfire: Boolean = false): List<Pair<String, String>> {
    val keeperName = members.find { it.role.lowercase() == "keeper" }?.let { firstName(it.name) } ?: "the Keeper"
    return numbersById(report.woundsJson).toList().sortedByDescending { it.second }.mapNotNull { (id, count) ->
        val wounds = count.toInt()
        val deed = when (members.find { it.memberId == id }?.role?.lowercase()) {
            "warden" -> "shielded $keeperName ${timesWords(report.wardGuardsUsed)}".takeIf { report.wardGuardsUsed > 0 }
            "keeper" -> "${report.rescuesUsed} ${if (report.rescuesUsed == 1) "rescue" else "rescues"}".takeIf { report.rescuesUsed > 0 }
            else -> null
        }
        val words = listOfNotNull(deed, woundsWords(wounds).takeIf { wounds > 0 }, restWords(report.outcome, wounds).takeIf { !isAtCampfire })
        if (words.isEmpty()) null else id to words.joinToString(", ").replaceFirstChar(Char::uppercase)
    }
}

private fun restWords(outcome: String, wounds: Int): String? {
    val restMs = restAfter(outcome, wounds, hohAvailable = false)?.durationMs ?: return null
    return if (restMs >= AN_HOUR_MS) "needs a long rest" else "rests ${restMs / A_MINUTE_MS} minutes"
}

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
            type == FightType.UNTIL_DAWN && report.endedAtSec >= fullDuration -> "The sun came up and caught them where they stood."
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

private fun timesWords(count: Int): String = if (count == 1) "once" else "$count times"
