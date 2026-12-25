package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.EncounterDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.InventoryViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.platesLeftFor
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json

@Composable
fun MissionsScreen(
    bandViewModel: BandViewModel = hiltViewModel(),
    inventoryViewModel: InventoryViewModel = hiltViewModel()
) {
    val encounters by bandViewModel.encounters.collectAsState()
    val selectedEncounter by bandViewModel.selectedEncounter.collectAsState()
    val memberFood by bandViewModel.memberFood.collectAsState()
    val draughtPotency by bandViewModel.draughtPotency.collectAsState()
    val preparedFood by inventoryViewModel.preparedFood.collectAsState()
    val activeEncounterSession by bandViewModel.activeEncounterSession.collectAsState()
    val activeMission by bandViewModel.activeMission.collectAsState()
    val combatReport by bandViewModel.combatReport.collectAsState()
    val encounterTicks by bandViewModel.encounterTicks.collectAsState()
    val allAliveProvisioned by bandViewModel.allAliveProvisioned.collectAsState()
    val allAliveHealthy by bandViewModel.allAliveHealthy.collectAsState()
    val members by bandViewModel.members.collectAsState()
    val oddsLabel by bandViewModel.oddsLabel.collectAsState()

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

        // ── Active mission timer ───────────────────────────────────────────
        if (activeEncounterSession != null || activeMission != null) {
            val name = activeEncounterSession?.let { es ->
                encounters.find { it.encounterId == es.encounterId }?.name ?: es.encounterId
            } ?: activeMission?.let { ms ->
                encounters.find { it.encounterId == ms.missionId }?.name ?: ms.missionId
            } ?: ""
            val objective = activeEncounterSession?.let { es ->
                encounters.find { it.encounterId == es.encounterId }?.objective
            } ?: activeMission?.let { ms ->
                encounters.find { it.encounterId == ms.missionId }?.objective
            } ?: "kill"
            val startedAt = activeEncounterSession?.startedAtMs ?: activeMission!!.startedAtMs
            val duration  = activeEncounterSession?.durationMs  ?: activeMission!!.durationMs
            BattleInProgressCard(
                missionName  = name,
                objective    = objective,
                startedAtMs  = startedAt,
                durationMs   = duration,
                ticks        = encounterTicks,
                combatReport = combatReport,
                members      = members
            )
            return@Column
        }

        // ── Post-fight readout ─────────────────────────────────────────────
        if (combatReport != null) {
            CombatReportCard(
                report = combatReport!!,
                ingredientName = bandViewModel::ingredientName,
                grimoireName = bandViewModel::grimoireName,
                onDismiss = { bandViewModel.dismissCombatReport() }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // ── Provisioning ────────────────────────────────────────────────────
        Text("Provisioning", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        if (preparedFood.isEmpty()) {
            Text(
                "Nothing cooked. Head to Kitchen first.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            var pickingFor by remember { mutableStateOf<String?>(null) }
            pickingFor?.let { memberId ->
                FoodPickerDialog(
                    options = platesLeftFor(memberId, preparedFood, memberFood),
                    onSelect = { food -> bandViewModel.assignFoodToMember(memberId, food); pickingFor = null },
                    onDismiss = { pickingFor = null }
                )
            }
            members.filter { it.isAlive }.forEach { member ->
                val food = memberFood[member.memberId]
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                member.role.replaceFirstChar { it.titlecase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (food != null) {
                                val statLine = buildString {
                                    if (food.primaryStat != null) append("+${food.primaryBoost} ${food.primaryStat.uppercase()}")
                                    if (food.secondaryStat != null) append("  +${food.secondaryBoost} ${food.secondaryStat.uppercase()}")
                                }
                                Text(
                                    if (statLine.isNotEmpty()) "${food.name}  $statLine" else food.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Text("Unfed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        TextButton(onClick = { pickingFor = member.memberId }) {
                            Text(if (food != null) "Change" else "Assign")
                        }
                        if (food != null) {
                            TextButton(onClick = { bandViewModel.assignFoodToMember(member.memberId, null) }) {
                                Text("Clear")
                            }
                        }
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
                    provisioned = allAliveProvisioned,
                    oddsLabel = if (enc.encounterId == selectedEncounter?.encounterId) oddsLabel else null,
                    onClick = { bandViewModel.selectEncounter(enc) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // ── Band ready panel ───────────────────────────────────────────────
        if (unlockedEncounters.isNotEmpty() && members.any { it.isAlive }) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Band Status", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            BandReadyPanel(members = members, memberFood = memberFood)
        }

        // ── Draught selector (only if armored encounter selected) ──────────
        if ((selectedEncounter?.physMitPct ?: 0f) > 0f) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Draught", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0f to "None", 45f to "Entry (45)", 65f to "Mid (65)").forEach { (potency, label) ->
                    FilterChip(
                        selected = draughtPotency == potency,
                        onClick = { bandViewModel.setDraught(potency) },
                        label = { Text(label) }
                    )
                }
            }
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
            if (!allAliveHealthy) {
                Text(
                    "A band member is wounded — wait for recovery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Button(
                onClick = { bandViewModel.sendOnEncounter() },
                enabled = allAliveHealthy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Send — ${selectedEncounter!!.name}")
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
            Text(
                "Boss HP: ${encounter.bossResolve}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HpBar(
                fraction = 1f,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().height(4.dp)
            )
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
            if (encounter.physMitPct > 0f) {
                Text(
                    "Armored foes — bring a potency draught",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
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
    val aliveMembersCount = members.count { it.isAlive }
    val fedCount = members.count { it.isAlive && memberFood[it.memberId] != null }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (fedCount == aliveMembersCount && aliveMembersCount > 0)
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                "Band: $fedCount/$aliveMembersCount provisioned",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(6.dp))
            members.filter { it.isAlive }.forEach { member ->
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
private fun BattleInProgressCard(
    missionName: String,
    objective: String,
    startedAtMs: Long,
    durationMs: Long,
    ticks: EncounterTicks?,
    combatReport: CombatReport?,
    members: List<BandMemberWithState>
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMs) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val remainingMs = maxOf(0L, startedAtMs + durationMs - now)

    // Derive current game tick from elapsed real time.
    val elapsedMs = (now - startedAtMs).coerceAtLeast(0L)
    val currentTick: Int = if (ticks != null && durationMs > 0) {
        val msPerTick = durationMs.toFloat() / ticks.totalTicks.toFloat()
        (elapsedMs / msPerTick).toInt().coerceIn(0, ticks.totalTicks - 1)
    } else 0

    // Parse the tick snapshots once (expensive — memoized by the ticks reference).
    val snapshots: List<TickSnapshot>? = remember(ticks?.ticksJson) {
        ticks?.ticksJson?.let { json ->
            try { Json.decodeFromString<List<TickSnapshot>>(json) } catch (_: Exception) { null }
        }
    }
    val memberMaxHp: Map<String, Float> = remember(ticks?.memberMaxHpJson) {
        ticks?.memberMaxHpJson?.split(",")?.mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) parts[0] to (parts[1].toFloatOrNull() ?: 1f) else null
        }?.toMap() ?: emptyMap()
    }
    val memberPhysFraction: Map<String, Float> = remember(ticks?.memberPhysFractionJson) {
        ticks?.memberPhysFractionJson?.split(",")?.mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) parts[0] to (parts[1].toFloatOrNull() ?: 1f) else null
        }?.toMap() ?: emptyMap()
    }
    val snapshot: TickSnapshot? = snapshots?.getOrNull(currentTick)

    // Wound counts from the pre-computed report.
    val woundsByMember: Map<String, Int> = remember(combatReport?.woundsJson) {
        combatReport?.woundsJson?.split(",")?.mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
        }?.toMap() ?: emptyMap()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Mission in progress", style = MaterialTheme.typography.titleSmall)
            Text(missionName, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(12.dp))

            // Boss resolve bar
            if (ticks != null && snapshot != null) {
                val activeBadges = buildList {
                    if (snapshot.hornActive) add("HORN OF GONDOR" to MaterialTheme.colorScheme.tertiary)
                    if (snapshot.dawnActive) add("RED DAWN" to Color(0xFFFFC107))
                    if (snapshot.blackArrowFlash) add("BLACK ARROW" to Color(0xFF8D6E63))
                    if (snapshot.graceFlash) add("GRACE" to Color(0xFF4CAF50))
                }
                if (activeBadges.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        activeBadges.forEach { (label, color) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color.copy(alpha = 0.25f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = color)
                            }
                        }
                    }
                }

                val bossFraction = (snapshot.bossResolve / ticks.bossMaxResolve).coerceIn(0f, 1f)
                Text("Enemy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(modifier = Modifier.height(2.dp))
                HpBar(fraction = bossFraction, color = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))

                // Per-member HP bars
                Text("Band", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(modifier = Modifier.height(4.dp))
                members.filter { it.isAlive }.forEach { member ->
                    val hp = snapshot.memberHp[member.memberId] ?: 0f
                    val maxHp = memberMaxHp[member.memberId] ?: 1f
                    val hpFraction = (hp / maxHp).coerceIn(0f, 1f)
                    val hpColor = when {
                        hpFraction > 0.5f -> Color(0xFF4CAF50)
                        hpFraction > 0.25f -> Color(0xFFFF9800)
                        else -> MaterialTheme.colorScheme.error
                    }
                    val wounds = woundsByMember[member.memberId] ?: 0
                    val hasShield = (snapshot.memberReserve[member.memberId] ?: 0f) > 0f
                    val hasStreak = member.memberId in snapshot.streakActive
                    val hasHot = member.memberId in snapshot.hotTargets
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                member.name,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.width(64.dp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (hasShield) Modifier.border(BorderStroke(1.dp, Color(0xFF90CAF9)), RoundedCornerShape(4.dp))
                                        else Modifier
                                    )
                            ) {
                                HpBar(fraction = hpFraction, color = hpColor, modifier = Modifier.fillMaxWidth())
                            }
                            if (wounds > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "↓$wounds",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        if (hasStreak || hasHot) {
                            Row(modifier = Modifier.padding(start = 64.dp)) {
                                if (hasStreak) {
                                    Text("STREAK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                                if (hasStreak && hasHot) Spacer(modifier = Modifier.width(6.dp))
                                if (hasHot) {
                                    Text("HOT", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4CAF50))
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                // ── Live Damage & Healing ─────────────────────────────────────
                val maxCumDamage = snapshot.cumDamage.values.maxOrNull()?.takeIf { it > 0f } ?: 1f
                val maxCumHeal = snapshot.cumHeal.values.maxOrNull()?.takeIf { it > 0f } ?: 1f
                val anyDamageOrHeal = snapshot.cumDamage.values.any { it > 0f } || snapshot.cumHeal.values.any { it > 0f }
                if (anyDamageOrHeal) {
                    Text("Live Damage & Healing", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(modifier = Modifier.height(4.dp))
                    members.filter { it.isAlive }.forEach { member ->
                        val dmg = snapshot.cumDamage[member.memberId] ?: 0f
                        val heal = snapshot.cumHeal[member.memberId] ?: 0f
                        if (dmg > 0f) {
                            val dmgFraction = (dmg / maxCumDamage).coerceIn(0f, 1f)
                            val physFrac = memberPhysFraction[member.memberId] ?: 1f
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    member.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.width(64.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                TypedDamageBar(totalFraction = dmgFraction, physFraction = physFrac, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(dmg.toInt().toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        if (heal > 0f) {
                            val healFraction = (heal / maxCumHeal).coerceIn(0f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
                                HpBar(fraction = healFraction, color = Color(0xFF4CAF50), modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("+${heal.toInt()}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4CAF50))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            if (objective != "kill") {
                Text(
                    formatMissionMs(remainingMs),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    "remaining",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun HpBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
    }
}

private val PHYSICAL_DAMAGE_COLOR = Color(0xFFFF9800)
private val MAGICAL_DAMAGE_COLOR = Color(0xFF2196F3)

// A damage bar split into a physical-colored portion and a magical-colored portion,
// proportional to physFraction. totalFraction is the bar's overall fill (normalized
// against the current max cumulative damage among party members); physFraction is the
// static post-mitigation physical/magical ratio for this member (EncounterResult's
// physFractionByMember, decoded from EncounterTicks.memberPhysFractionJson). Pure
// physical members (physFraction = 1) render solid orange, pure magical (physFraction = 0)
// render solid blue, Captain splits visibly between the two.
@Composable
private fun TypedDamageBar(totalFraction: Float, physFraction: Float, modifier: Modifier = Modifier) {
    val clampedTotal = totalFraction.coerceIn(0f, 1f)
    val clampedPhysFrac = physFraction.coerceIn(0f, 1f)
    val physWidth = clampedTotal * clampedPhysFrac
    val magicWidth = clampedTotal * (1f - clampedPhysFrac)
    Box(
        modifier = modifier
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(8.dp)) {
            if (physWidth > 0f) {
                Box(modifier = Modifier.fillMaxWidth(physWidth).fillMaxHeight().background(PHYSICAL_DAMAGE_COLOR))
            }
            if (magicWidth > 0f) {
                Box(modifier = Modifier.fillMaxWidth(magicWidth).fillMaxHeight().background(MAGICAL_DAMAGE_COLOR))
            }
        }
    }
}

private fun formatMissionMs(ms: Long): String {
    val total = ms / 1000
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}

@Composable
private fun CombatReportCard(
    report: CombatReport,
    ingredientName: (String) -> String,
    grimoireName: (String) -> String,
    onDismiss: () -> Unit
) {
    val (containerColor, headerText) = when (report.outcome) {
        "VICTORY"  -> MaterialTheme.colorScheme.primaryContainer to "Victory"
        "DEFEAT"   -> MaterialTheme.colorScheme.errorContainer to "Fallen"
        else       -> MaterialTheme.colorScheme.secondaryContainer to "No Result"
    }
    val minutesFought = report.endedAtSec / 60
    val secondsFought = report.endedAtSec % 60
    val fightDuration = if (minutesFought > 0) "${minutesFought}m ${secondsFought}s" else "${secondsFought}s"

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
    val narrative = buildCombatNarrative(report, woundsMap.values.sum())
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
                val grantedIngredients: Map<String, Int> = remember(report.ingredientsGrantedJson) {
                    report.ingredientsGrantedJson.split(",").mapNotNull { entry ->
                        val parts = entry.split(":")
                        if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
                    }.toMap()
                }
                val grantedGrimoires: List<String> = remember(report.grimoireIdsGrantedJson) {
                    report.grimoireIdsGrantedJson.split(",").filter { it.isNotBlank() }
                }
                if (report.moneyGranted > 0 || grantedIngredients.isNotEmpty() || grantedGrimoires.isNotEmpty() || report.xpGranted > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Rewards", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (report.moneyGranted > 0) {
                        Text("+${report.moneyGranted} gold", style = MaterialTheme.typography.bodySmall)
                    }
                    grantedIngredients.forEach { (id, qty) ->
                        Text("+$qty ${ingredientName(id)}", style = MaterialTheme.typography.bodySmall)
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
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Dismiss")
            }
        }
    }
}

internal fun buildCombatNarrative(report: CombatReport, totalWounds: Int): String {
    val enc = report.encounterName
    val fullDuration = report.durationSec
    val isCloseCall = report.rescuesUsed > 0 || report.wardGuardsUsed > 0 || totalWounds >= 3
    return when (report.outcome) {
        "VICTORY" -> when {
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

@Composable
private fun FoodPickerDialog(
    options: List<PreparedFoodDetail>,
    onSelect: (PreparedFoodDetail) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose food") },
        text = {
            Column {
                if (options.isEmpty()) {
                    Text(
                        "Every plate is already spoken for. Cook more in the Kitchen.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    options.forEach { food ->
                        TextButton(onClick = { onSelect(food) }, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(food.name)
                                    if (food.primaryStat != null) {
                                        val secondaryPart = if (food.secondaryStat != null)
                                            "  +${food.secondaryBoost} ${food.secondaryStat.uppercase()}"
                                        else ""
                                        Text(
                                            "+${food.primaryBoost} ${food.primaryStat.uppercase()}$secondaryPart",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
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
