package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.liquidcode7.hearthcraft.data.model.Chance
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.engine.watchingMs
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Possible
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.theme.Sure
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.EncounterDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.InventoryViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.platesLeftFor
import kotlinx.coroutines.delay

/** The fight under way, or the report from the last one, or the choice of the next. */
@Composable
fun MissionsScreen(
    onDarkHour: (Boolean) -> Unit = {},
    bandViewModel: BandViewModel = hiltViewModel(),
    inventoryViewModel: InventoryViewModel = hiltViewModel()
) {
    val encounters by bandViewModel.encounters.collectAsState()
    val session by bandViewModel.activeEncounterSession.collectAsState()
    val combatReport by bandViewModel.combatReport.collectAsState()
    val ticks by bandViewModel.encounterTicks.collectAsState()
    val members by bandViewModel.members.collectAsState()

    // Set while the player watches the last fight again.
    var replayStartedAtMs by rememberSaveable { mutableStateOf<Long?>(null) }

    val coldIds = combatReport?.coldIds.orEmpty().split(",").toSet()
    val underWay = session
    val report = combatReport
    val watchingSince = replayStartedAtMs
    when {
        underWay != null -> {
            val encounter = encounters.find { it.encounterId == underWay.encounterId }
            BattleView(
                missionName = encounter?.name ?: underWay.encounterId,
                stage = encounter?.stage,
                startedAtMs = underWay.startedAtMs,
                durationMs = underWay.durationMs,
                ticks = ticks,
                members = members,
                coldIds = coldIds,
                inspirationName = bandViewModel::inspirationName,
                chargeLine = encounter?.chargeLine.orEmpty(),
                onDarkHour = onDarkHour
            )
        }
        report != null && watchingSince != null -> {
            val encounter = encounters.find { it.encounterId == report.encounterId }
            val lengthMs = watchingMs(ticks?.totalTicks ?: report.endedAtSec)
            LaunchedEffect(watchingSince) {
                delay(watchingSince + lengthMs - System.currentTimeMillis())
                replayStartedAtMs = null
            }
            BattleView(
                missionName = report.encounterName,
                stage = encounter?.stage,
                startedAtMs = watchingSince,
                durationMs = lengthMs,
                ticks = ticks,
                members = members,
                coldIds = coldIds,
                inspirationName = bandViewModel::inspirationName,
                chargeLine = encounter?.chargeLine.orEmpty(),
                onDarkHour = onDarkHour,
                onStopWatching = { replayStartedAtMs = null }
            )
        }
        report != null -> {
            val fought = encounters.find { it.encounterId == report.encounterId }
            val chargeLine = remember(report, fought, ticks?.ticksJson, members) {
                if (report.outcome != "DEFEAT" || fought == null || fought.stage.charge <= 0f) null
                else chargeReport(recordingOf(ticks), fought.stage.chargeAtSec, members, fought.overrunLine)
            }
            ReportView(
                report = report,
                members = members,
                type = fought?.stage?.objective ?: FightType.DEFEAT,
                lines = listOfNotNull(
                    chargeLine,
                    coldReport(report, fought?.stage?.cold ?: 0) { id -> members.find { it.memberId == id }?.name ?: id },
                    fought?.coldClue?.takeIf { it.isNotEmpty() && !fought.knowsWarmth && report.coldIds.isNotEmpty() },
                    darkHourLine(report, bandViewModel::inspirationName)
                ),
                ingredientName = bandViewModel::ingredientName,
                grimoireName = bandViewModel::grimoireName,
                relic = bandViewModel.relic(report.foundRelicId),
                onWatchAgain = if (ticks != null) ({ replayStartedAtMs = System.currentTimeMillis() }) else null,
                onDismiss = { bandViewModel.dismissCombatReport() }
            )
        }
        else -> ChooseMission(encounters.filter { it.isUnlocked }, members, bandViewModel, inventoryViewModel)
    }
}

/** Pick a fight, hand out the food, and send them. */
@Composable
private fun ChooseMission(
    fights: List<EncounterDetail>,      // only the ones that are open
    members: List<BandMemberWithState>,
    bandViewModel: BandViewModel,
    inventoryViewModel: InventoryViewModel
) {
    val selected by bandViewModel.selectedEncounter.collectAsState()
    val memberFood by bandViewModel.memberFood.collectAsState()
    val memberDraughts by bandViewModel.memberDraughts.collectAsState()
    val preparedFood by inventoryViewModel.preparedFood.collectAsState()
    val draughts by inventoryViewModel.draughts.collectAsState()
    val chance by bandViewModel.chance.collectAsState()
    val readiness by bandViewModel.readiness.collectAsState()

    var feeding by remember { mutableStateOf<String?>(null) }
    feeding?.let { id ->
        ProvisionPickerDialog(
            title = "Choose food",
            options = platesLeftFor(id, preparedFood, memberFood),
            isHolding = memberFood[id] != null,
            onSelect = { bandViewModel.assignFoodToMember(id, it); feeding = null },
            onDismiss = { feeding = null }
        )
    }
    var warming by remember { mutableStateOf<String?>(null) }
    warming?.let { id ->
        ProvisionPickerDialog(
            title = "Choose a draught",
            options = platesLeftFor(id, draughts, memberDraughts),
            isHolding = memberDraughts[id] != null,
            onSelect = { bandViewModel.assignDraughtToMember(id, it); warming = null },
            onDismiss = { warming = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box(modifier = Modifier.padding(start = SCREEN_EDGE, top = 12.dp, bottom = 12.dp)) { ScreenTitle("Missions") }
            if (fights.isEmpty()) {
                Text("Nothing to fight yet.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = SCREEN_EDGE))
            }
            fights.forEach { fight ->
                if (fight.encounterId == selected?.encounterId) OpenFight(fight, chance, readiness)
                else FightLine(fight, onClick = { bandViewModel.selectEncounter(fight) })
            }

            Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 16.dp)) {
                // Offered for every fight, never just the cold one: which fight needs a draught is for the player to work out.
                val offersDraughts = selected != null && (draughts.isNotEmpty() || memberDraughts.values.any { it != null })
                members.filter { it.isAlive }.forEach { member ->
                    val id = member.memberId
                    Row(modifier = Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Face(member.name, member.role)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${firstName(member.name)}, ${member.role.lowercase()}", style = MaterialTheme.typography.labelSmall, color = Sage)
                            if (!member.isFit) {
                                Text("Wounded, and staying home", style = MaterialTheme.typography.bodyMedium, color = Risky)
                                return@Column
                            }
                            Provision(memberFood[id], prompt = "Choose a meal", promptColor = Brass, onClick = { feeding = id })
                            if (offersDraughts) Provision(memberDraughts[id], prompt = "Add a draught", promptColor = Sage, onClick = { warming = id })
                        }
                    }
                }
            }
        }
        if (selected != null) SendBar(members, isAnyoneFed = memberFood.values.any { it != null }, onSend = { bandViewModel.sendOnEncounter() })
    }
}

@Composable
private fun SendBar(members: List<BandMemberWithState>, isAnyoneFed: Boolean, onSend: () -> Unit) {
    val going = members.count { it.isFit }
    Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val warning = shortHandedWarning(members) ?: if (isAnyoneFed) null else "Nobody has a meal. They'll go hungry."
        if (warning != null) Text(warning, style = MaterialTheme.typography.bodySmall, color = Danger)
        Button(onClick = onSend, enabled = going > 0, modifier = Modifier.fillMaxWidth()) {
            Text(if (going < members.count { it.isAlive }) "Send them short-handed" else "Send them out")
        }
    }
}

private fun colorOf(chance: Chance): Color = when (chance) {
    Chance.DANGER   -> Danger
    Chance.RISKY    -> Risky
    Chance.POSSIBLE -> Possible
    Chance.GOOD     -> Good
    Chance.SURE     -> Sure
}

@Composable
private fun FightLine(fight: EncounterDetail, onClick: () -> Unit) {
    Entry(modifier = Modifier.padding(horizontal = SCREEN_EDGE), onClick = onClick) {
        Row(modifier = Modifier.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(fight.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("Level ${fight.recLevel}", style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** The chosen fight, opened up and in the color of their chances. */
@Composable
private fun OpenFight(fight: EncounterDetail, chance: Chance?, readiness: String?) {
    val color = chance?.let(::colorOf) ?: DoorLine
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(color.copy(alpha = 0.22f))) {
        Box(Modifier.width(6.dp).fillMaxHeight().background(color))
        Column(
            modifier = Modifier.padding(start = SCREEN_EDGE - 6.dp, end = SCREEN_EDGE, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(fight.name, style = MaterialTheme.typography.titleMedium)
            Text(goalLine(fight.stage), style = MaterialTheme.typography.bodyMedium)
            Text(readiness ?: "Weighing it up…", style = MaterialTheme.typography.labelLarge, color = if (chance == null) Milk else color)
            Text(fight.flavorLine, style = MaterialTheme.typography.bodySmall, color = Sage)
            Text(statsLine(fight), style = MaterialTheme.typography.bodySmall)
            fight.findLine?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            fight.relicLine?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private fun statsLine(fight: EncounterDetail): String = listOfNotNull(
    "Level ${fight.recLevel}",
    "${readable(fight.stage.resolve.toFloat())} health".takeIf { fight.stage.objective != FightType.HOLD },
    "${fight.rewardMoneyMin * fight.rewardMultiplier} to ${fight.rewardMoneyMax * fight.rewardMultiplier} gold"
).joinToString(", ")

/** A button for one thing someone is taking. It says what to do until something is chosen, then shows it. */
@Composable
private fun Provision(item: PreparedFoodDetail?, prompt: String, promptColor: Color, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (item == null) promptColor else DoorLine),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (item == null) {
            Text(prompt, color = promptColor)
            return@OutlinedButton
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.labelLarge, color = Milk)
            Text(item.effect, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        GradeBadge(item.grade)
    }
}

@Composable
private fun ProvisionPickerDialog(
    title: String,
    options: List<PreparedFoodDetail>,
    isHolding: Boolean,
    onSelect: (PreparedFoodDetail?) -> Unit,     // null puts back what they have
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (options.isEmpty()) {
                    Text("There's none left to give out. Make more in the Kitchen.", style = MaterialTheme.typography.bodyMedium)
                }
                options.forEach { food ->
                    Entry(onClick = { onSelect(food) }) {
                        Row(modifier = Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(food.name, style = MaterialTheme.typography.labelLarge, color = Milk)
                                Text(food.effect, style = MaterialTheme.typography.bodySmall)
                            }
                            GradeBadge(food.grade)
                            Spacer(Modifier.width(8.dp))
                            Text("×${food.quantity}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = { if (isHolding) TextButton(onClick = { onSelect(null) }) { Text("Take it back") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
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
