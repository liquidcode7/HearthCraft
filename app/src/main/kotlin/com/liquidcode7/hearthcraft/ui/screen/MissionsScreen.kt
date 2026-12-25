package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.FIND_GRADE
import com.liquidcode7.hearthcraft.data.model.FIND_SIZE
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.engine.watchingMs
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.EncounterDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.InventoryViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.platesLeftFor
import kotlinx.coroutines.delay

@Composable
fun MissionsScreen(
    bandViewModel: BandViewModel = hiltViewModel(),
    inventoryViewModel: InventoryViewModel = hiltViewModel()
) {
    val encounters by bandViewModel.encounters.collectAsState()
    val selectedEncounter by bandViewModel.selectedEncounter.collectAsState()
    val memberFood by bandViewModel.memberFood.collectAsState()
    val memberDraughts by bandViewModel.memberDraughts.collectAsState()
    val preparedFood by inventoryViewModel.preparedFood.collectAsState()
    val draughts by inventoryViewModel.draughts.collectAsState()
    val activeEncounterSession by bandViewModel.activeEncounterSession.collectAsState()
    val combatReport by bandViewModel.combatReport.collectAsState()
    val encounterTicks by bandViewModel.encounterTicks.collectAsState()
    val everyoneGoingIsFed by bandViewModel.everyoneGoingIsFed.collectAsState()
    val members by bandViewModel.members.collectAsState()
    val oddsLabel by bandViewModel.oddsLabel.collectAsState()

    // Set while the player watches the last fight again.
    var replayStartedAtMs by rememberSaveable { mutableStateOf<Long?>(null) }

    // Only show encounters that are actually unlocked — hidden is better than locked/greyed.
    val unlockedEncounters = encounters.filter { it.isUnlocked }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Missions", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(12.dp))

        val coldIds = combatReport?.coldIds.orEmpty().split(",").toSet()

        // ── Active mission timer ───────────────────────────────────────────
        activeEncounterSession?.let { session ->
            val encounter = encounters.find { it.encounterId == session.encounterId }
            BattleCard(
                title        = "Mission in progress",
                missionName  = encounter?.name ?: session.encounterId,
                stage        = encounter?.stage,
                startedAtMs  = session.startedAtMs,
                durationMs   = session.durationMs,
                ticks        = encounterTicks,
                members      = members,
                coldIds      = coldIds
            )
            return@Column
        }

        // ── Watching it again ──────────────────────────────────────────────
        val watched = combatReport
        val watchingSince = replayStartedAtMs
        if (watched != null && watchingSince != null) {
            val lengthMs = watchingMs(watched.endedAtSec)
            LaunchedEffect(watchingSince) {
                delay(watchingSince + lengthMs - System.currentTimeMillis())
                replayStartedAtMs = null
            }
            BattleCard(
                title        = "Watching again",
                missionName  = watched.encounterName,
                stage        = encounters.find { it.encounterId == watched.encounterId }?.stage,
                startedAtMs  = watchingSince,
                durationMs   = lengthMs,
                ticks        = encounterTicks,
                members      = members,
                coldIds      = coldIds
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = { replayStartedAtMs = null }, modifier = Modifier.fillMaxWidth()) {
                Text("Back to the report")
            }
            return@Column
        }

        // ── Post-fight readout ─────────────────────────────────────────────
        if (combatReport != null) {
            val fought = encounters.find { it.encounterId == combatReport!!.encounterId }
            CombatReportCard(
                report = combatReport!!,
                type = fought?.stage?.objective ?: FightType.DEFEAT,
                coldLines = listOfNotNull(
                    coldReport(combatReport!!, fought?.stage?.cold ?: 0) { id -> members.find { it.memberId == id }?.name ?: id },
                    fought?.coldClue?.takeIf { it.isNotEmpty() && !fought.knowsWarmth && combatReport!!.coldIds.isNotEmpty() }
                ),
                ingredientName = bandViewModel::ingredientName,
                grimoireName = bandViewModel::grimoireName,
                onWatchAgain = if (encounterTicks != null) ({ replayStartedAtMs = System.currentTimeMillis() }) else null,
                onDismiss = { bandViewModel.dismissCombatReport() }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // ── Provisioning ────────────────────────────────────────────────────
        Text("Provisioning", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        val coldStage = selectedEncounter?.stage?.takeIf { it.cold > 0 }
        val offersDraughts = coldStage != null && draughts.isNotEmpty()
        if (preparedFood.isEmpty() && !offersDraughts) {
            Text(
                "Nothing cooked. Head to Kitchen first.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            var feeding by remember { mutableStateOf<String?>(null) }
            feeding?.let { memberId ->
                ProvisionPickerDialog(
                    title = "Choose food",
                    options = platesLeftFor(memberId, preparedFood, memberFood),
                    onSelect = { food -> bandViewModel.assignFoodToMember(memberId, food); feeding = null },
                    onDismiss = { feeding = null }
                )
            }
            var warming by remember { mutableStateOf<String?>(null) }
            warming?.let { memberId ->
                ProvisionPickerDialog(
                    title = "Choose a draught",
                    options = platesLeftFor(memberId, draughts, memberDraughts),
                    onSelect = { draught -> bandViewModel.assignDraughtToMember(memberId, draught); warming = null },
                    onDismiss = { warming = null }
                )
            }
            members.filter { it.isFit }.forEach { member ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        Text(member.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            member.role.replaceFirstChar { it.titlecase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ProvisionRow(
                            item = memberFood[member.memberId],
                            missing = "Unfed",
                            onPick = { feeding = member.memberId },
                            onClear = { bandViewModel.assignFoodToMember(member.memberId, null) }
                        )
                        if (offersDraughts) ProvisionRow(
                            item = memberDraughts[member.memberId],
                            missing = "Nothing against the cold",
                            onPick = { warming = member.memberId },
                            onClear = { bandViewModel.assignDraughtToMember(member.memberId, null) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        // ── Encounter selection ────────────────────────────────────────────
        Text("Encounters", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        if (unlockedEncounters.isEmpty()) {
            Text(
                "No encounters available yet. Level up your band.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            unlockedEncounters.forEach { enc ->
                EncounterCard(
                    encounter = enc,
                    isSelected = enc.encounterId == selectedEncounter?.encounterId,
                    provisioned = everyoneGoingIsFed,
                    oddsLabel = if (enc.encounterId == selectedEncounter?.encounterId) oddsLabel else null,
                    onClick = { bandViewModel.selectEncounter(enc) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // ── Band ready panel ───────────────────────────────────────────────
        if (unlockedEncounters.isNotEmpty() && members.any { it.isFit }) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Band Status", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            BandReadyPanel(members = members, memberFood = memberFood)
        }

        // ── Send button ────────────────────────────────────────────────────
        if (selectedEncounter != null) {
            Spacer(modifier = Modifier.height(16.dp))
            if (memberFood.values.none { it != null }) {
                Text(
                    "No provisions assigned — the band goes hungry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            val going = members.filter { it.isFit }
            shortHandedWarning(members)?.let { warning ->
                Text(warning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(6.dp))
            }
            Button(
                onClick = { bandViewModel.sendOnEncounter() },
                enabled = going.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (going.size < members.count { it.isAlive }) "Send them short-handed" else "Send — ${selectedEncounter!!.name}")
            }
        } else if (unlockedEncounters.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Select an encounter above to send.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EncounterCard(
    encounter: EncounterDetail,
    isSelected: Boolean,
    provisioned: Boolean,
    oddsLabel: com.liquidcode7.hearthcraft.engine.OddsLabel?,
    onClick: () -> Unit
) {
    val (difficultyLabel, difficultyColor) = when (encounter.difficulty) {
        "easy"   -> "Routine"     to Color(0xFF4CAF50)
        "medium" -> "Challenging" to Color(0xFFFF9800)
        "hard"   -> "Dangerous"   to MaterialTheme.colorScheme.error
        "boss"   -> "Boss"        to Color(0xFF6A1B9A)
        else     -> encounter.difficulty to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        onClick = onClick,
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    encounter.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Canvas(modifier = Modifier.size(8.dp)) { drawCircle(color = difficultyColor) }
                Spacer(modifier = Modifier.width(4.dp))
                Text(difficultyLabel, style = MaterialTheme.typography.labelSmall, color = difficultyColor)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(goalLine(encounter.stage), style = MaterialTheme.typography.bodyMedium)
            if (encounter.stage.objective != FightType.HOLD) {
                Text(
                    "Enemy health: ${encounter.stage.resolve}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Spacer(modifier = Modifier.height(4.dp))
                val (oddsText, oddsColor) = when (oddsLabel) {
                    com.liquidcode7.hearthcraft.engine.OddsLabel.OUTMATCHED -> "Outmatched" to MaterialTheme.colorScheme.error
                    com.liquidcode7.hearthcraft.engine.OddsLabel.EVEN_FIGHT -> "Even Fight" to MaterialTheme.colorScheme.onSurfaceVariant
                    com.liquidcode7.hearthcraft.engine.OddsLabel.FAVORED    -> "Favored" to MaterialTheme.colorScheme.primary
                    com.liquidcode7.hearthcraft.engine.OddsLabel.CRUSHING   -> "Crushing" to Color(0xFF4CAF50)
                    null -> "Calculating odds…" to MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(oddsText, style = MaterialTheme.typography.labelMedium, color = oddsColor)
            }
            if (!provisioned) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Band unprovisioned — actual difficulty higher",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(encounter.flavorLine, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(4.dp))
            if (encounter.knowsWarmth) coldLine(encounter.stage)?.let { line ->
                Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            encounter.findLine?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
            Text(
                "Reward: ${encounter.rewardMoneyMin * encounter.rewardMultiplier}–${encounter.rewardMoneyMax * encounter.rewardMultiplier} gold",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BandReadyPanel(
    members: List<BandMemberWithState>,
    memberFood: Map<String, PreparedFoodDetail?>
) {
    val goingCount = members.count { it.isFit }
    val fedCount = members.count { it.isFit && memberFood[it.memberId] != null }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (fedCount == goingCount && goingCount > 0)
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                "Band: $fedCount/$goingCount provisioned",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(6.dp))
            members.filter { it.isFit }.forEach { member ->
                val food = memberFood[member.memberId]
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.name, style = MaterialTheme.typography.bodySmall)
                        Text(
                            member.role.replaceFirstChar { it.titlecase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        food?.name ?: "Unfed",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (food != null) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun CombatReportCard(
    report: CombatReport,
    type: FightType,
    coldLines: List<String>,    // who the cold got into, and what might have helped
    ingredientName: (String) -> String,
    grimoireName: (String) -> String,
    onWatchAgain: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val (containerColor, headerText) = when (report.outcome) {
        "VICTORY"  -> MaterialTheme.colorScheme.primaryContainer to "Victory"
        "DEFEAT"   -> MaterialTheme.colorScheme.errorContainer to "Fallen"
        else       -> MaterialTheme.colorScheme.secondaryContainer to "No Result"
    }
    val fightDuration = minutesAndSeconds(report.endedAtSec)

    // Parse DPS and heal maps for the bar chart.
    val dpsMap: Map<String, Float> = remember(report.dpsJson) {
        report.dpsJson.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) parts[0] to (parts[1].toFloatOrNull() ?: 0f) else null
        }.toMap()
    }
    val healMap: Map<String, Float> = remember(report.healJson) {
        report.healJson.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) parts[0] to (parts[1].toFloatOrNull() ?: 0f) else null
        }.toMap()
    }
    val woundsMap: Map<String, Int> = remember(report.woundsJson) {
        report.woundsJson.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
        }.toMap()
    }
    val narrative = buildCombatNarrative(report, woundsMap.values.sum(), type)
    val maxDamage = dpsMap.values.maxOrNull()?.takeIf { it > 0f } ?: 1f

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // ── Header + narrative ────────────────────────────────────────────
            Text("${report.encounterName} — $headerText", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(narrative, style = MaterialTheme.typography.bodySmall)
            coldLines.forEach { line ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Fought: $fightDuration", style = MaterialTheme.typography.labelSmall)
                if (report.rescuesUsed > 0)
                    Text("Rescues: ${report.rescuesUsed}", style = MaterialTheme.typography.labelSmall)
                if (report.wardGuardsUsed > 0)
                    Text("Shields: ${report.wardGuardsUsed}", style = MaterialTheme.typography.labelSmall)
            }

            // ── DPS breakdown ─────────────────────────────────────────────────
            if (dpsMap.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                Spacer(modifier = Modifier.height(10.dp))
                Text("Damage dealt", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                dpsMap.entries.sortedByDescending { it.value }.forEach { (memberId, dmg) ->
                    val fraction = (dmg / maxDamage).coerceIn(0f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            memberId.substringAfterLast("_").replaceFirstChar { it.titlecase() },
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.width(64.dp)
                        )
                        HpBar(fraction = fraction, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(dmg.toInt().toString(), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            presenceLine(report)?.let { line ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(line, style = MaterialTheme.typography.bodySmall)
            }

            // ── Keeper healing uptime ─────────────────────────────────────────
            if (report.keeperHealUptime > 0 && healMap.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                val keeperHeal = healMap.values.sum()
                Text(
                    "Keeper: ${report.keeperHealUptime}% healing / ${100 - report.keeperHealUptime}% DPS  •  ${keeperHeal.toInt()} total healed",
                    style = MaterialTheme.typography.labelSmall
                )
            }

            // ── Wound recap ───────────────────────────────────────────────────
            val woundedMembers = woundsMap.filter { it.value > 0 }
            if (woundedMembers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Wounds", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                woundedMembers.entries.sortedByDescending { it.value }.forEach { (memberId, count) ->
                    val severity = when {
                        count >= 5 -> "Grievous" to MaterialTheme.colorScheme.error
                        count >= 3 -> "Heavy" to Color(0xFFFF9800)
                        else       -> "Light" to Color(0xFF4CAF50)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            memberId.substringAfterLast("_").replaceFirstChar { it.titlecase() },
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${severity.first} ($count×)",
                            style = MaterialTheme.typography.labelSmall,
                            color = severity.second
                        )
                    }
                }
            }

            // ── Rewards ────────────────────────────────────────────────────────
            if (report.outcome != "DEFEAT") {
                val grantedGrimoires: List<String> = remember(report.grimoireIdsGrantedJson) {
                    report.grimoireIdsGrantedJson.split(",").filter { it.isNotBlank() }
                }
                if (report.moneyGranted > 0 || report.foundId.isNotEmpty() || grantedGrimoires.isNotEmpty() || report.xpGranted > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Rewards", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (report.moneyGranted > 0) {
                        Text("+${report.moneyGranted} gold", style = MaterialTheme.typography.bodySmall)
                    }
                    if (report.foundId.isNotEmpty()) {
                        Text(
                            foundLine(report, ingredientName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (report.xpGranted > 0) {
                        Text("+${report.xpGranted} band XP", style = MaterialTheme.typography.bodySmall)
                    }
                    grantedGrimoires.forEach { id ->
                        Text(
                            "Grimoire found: ${grimoireName(id)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (onWatchAgain != null) {
                Button(onClick = onWatchAgain, modifier = Modifier.fillMaxWidth()) { Text("Watch again") }
            }
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Dismiss")
            }
        }
    }
}

/** Who's too hurt to go, and what that means. Null when everyone is going. */
internal fun shortHandedWarning(members: List<BandMemberWithState>): String? {
    val (going, home) = members.filter { it.isAlive }.partition { it.isFit }
    if (home.isEmpty()) return null
    val names = home.map { it.name }
    val who = namesTogether(names) + if (names.size == 1) " is" else " are"
    if (going.isEmpty()) return "$who wounded. Nobody is fit to go until someone recovers."
    val captainLine = if (home.any { it.role.lowercase() == "captain" }) " Without the Captain they will lose heart, and few come through that." else ""
    return "$who wounded and will stay home. The others can go, but it will be much harder.$captainLine"
}

internal fun foundLine(report: CombatReport, ingredientName: (String) -> String): String {
    val name = ingredientName(report.foundId)
    return if (report.foundCutting) "They brought you a $name cutting. You can grow it at home now."
    else "They found $FIND_SIZE ${FIND_GRADE.displayName} $name on the way home."
}

/** What the Captain gave the others, and what losing him cost. Null when he wasn't there. */
internal fun presenceLine(report: CombatReport): String? {
    if (report.presenceDamage <= 0f) return null
    val added = "The Captain's presence added ${report.presenceDamage.toInt()} damage to the others."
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

/** One thing someone is taking, or what they're missing, with buttons to change it. */
@Composable
private fun ProvisionRow(item: PreparedFoodDetail?, missing: String, onPick: () -> Unit, onClear: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (item == null) missing else "${item.name}  ${item.effect}",
            style = MaterialTheme.typography.bodySmall,
            color = if (item == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onPick) { Text(if (item != null) "Change" else "Assign") }
        if (item != null) TextButton(onClick = onClear) { Text("Clear") }
    }
}

@Composable
private fun ProvisionPickerDialog(
    title: String,
    options: List<PreparedFoodDetail>,
    onSelect: (PreparedFoodDetail) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                if (options.isEmpty()) {
                    Text(
                        "There's none left to give out. Make more in the Kitchen.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    options.forEach { food ->
                        TextButton(onClick = { onSelect(food) }, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(food.name)
                                    Text(
                                        food.effect,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                GradeBadge(food.grade)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("×${food.quantity}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
