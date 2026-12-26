package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.Chance
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.GuideEntry
import com.liquidcode7.hearthcraft.engine.watchingMs
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Possible
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.theme.Sure
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.ClosedSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.EncounterDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.FightSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.InventoryViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.platesLeftFor
import kotlinx.coroutines.delay

private const val NOBODY_FED = "Nobody has a meal. They'll go hungry."

/** The fight under way, or the report from the last one, or the choice of the next. */
@Composable
fun MissionsScreen(
    onDarkHour: (Boolean) -> Unit = {},
    onCook: () -> Unit = {},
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
                    darkHourLine(report, bandViewModel::inspirationName)
                ),
                ingredientName = bandViewModel::ingredientName,
                grimoireName = bandViewModel::grimoireName,
                relic = bandViewModel.relic(report.foundRelicId),
                guide = bandViewModel.fightGuide,
                onWatchAgain = if (ticks != null) ({ replayStartedAtMs = System.currentTimeMillis() }) else null,
                onDismiss = { bandViewModel.dismissCombatReport() }
            )
        }
        else -> ChooseMission(members, bandViewModel, inventoryViewModel, onCook)
    }
}

/** Pick a fight on the map. It opens as a panel, where the food is handed out. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChooseMission(
    members: List<BandMemberWithState>,
    bandViewModel: BandViewModel,
    inventoryViewModel: InventoryViewModel,
    onCook: () -> Unit
) {
    val selected by bandViewModel.selectedEncounter.collectAsState()
    val spots by bandViewModel.missionSpots.collectAsState()
    var lockedId by rememberSaveable { mutableStateOf<String?>(null) }      // tapped, but nobody can go there yet

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.padding(start = SCREEN_EDGE, top = 12.dp)) { ScreenTitle("Missions") }
        ScrollingColumn {
            Text("Tap a fight on the map.", style = MaterialTheme.typography.titleSmall)
            BreeMap(spots, onOpen = { spot ->
                if (spot is FightSpot && !spot.isLocked) bandViewModel.selectEncounter(spot.fight) else lockedId = spot.id
            })
        }
    }

    spots.find { it.id == lockedId }?.let { spot ->
        ModalBottomSheet(onDismissRequest = { lockedId = null }, containerColor = DoorRaised) {
            Panel {
                Text(spot.name, style = MaterialTheme.typography.headlineMedium)
                Text(
                    when (spot) {
                        is FightSpot  -> "The company needs to reach level ${spot.fight.recLevel} first."
                        is ClosedSpot -> spot.place.note
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }

    selected?.let { fight ->
        ModalBottomSheet(
            // Closing it keeps the plates already handed out.
            onDismissRequest = { bandViewModel.selectEncounter(null) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = DoorRaised,
            dragHandle = null       // the fight's color goes right to the top instead. It still drags closed.
        ) {
            MissionPanel(fight, members, bandViewModel, inventoryViewModel, onCook = { bandViewModel.selectEncounter(null); onCook() })
        }
    }
}

/** What they're up against, then the four and their plates. The button stays put while the rest scrolls. */
@Composable
private fun MissionPanel(
    fight: EncounterDetail, members: List<BandMemberWithState>, bandViewModel: BandViewModel, inventoryViewModel: InventoryViewModel, onCook: () -> Unit
) {
    val memberFood by bandViewModel.memberFood.collectAsState()
    val pantry by inventoryViewModel.preparedFood.collectAsState()
    val chance by bandViewModel.chance.collectAsState()
    val readiness by bandViewModel.readiness.collectAsState()
    val hasNewStrength by bandViewModel.hasNewStrength.collectAsState()
    var feedingId by rememberSaveable { mutableStateOf<String?>(null) }

    Column {
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            OpenFight(fight, chance, hasNewStrength, bandViewModel.fightGuide)
            Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                members.filter { it.isAlive }.forEach { member ->
                    val id = member.memberId
                    PlateFor(
                        member = member,
                        plate = memberFood[id],
                        choices = if (feedingId == id) platesLeftFor(id, pantry, memberFood) else null,
                        onOpen = { feedingId = if (feedingId == id) null else id },
                        onChoose = { bandViewModel.assignFoodToMember(id, it); feedingId = null }
                    )
                }
            }
        }
        SendBar(
            members, isAnyoneFed = memberFood.values.any { it != null }, chance, readiness,
            onCook = if (pantry.none { it.quantity > 0 }) onCook else null,
            onSend = { bandViewModel.sendOnEncounter() }
        )
    }
}

/** Someone and what they're eating. Tapping it opens the plates to choose from right underneath. */
@Composable
private fun PlateFor(
    member: BandMemberWithState,
    plate: PreparedFoodDetail?,
    choices: List<PreparedFoodDetail>?,     // null while it's closed
    onOpen: () -> Unit,
    onChoose: (PreparedFoodDetail?) -> Unit // null puts back what they have
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Face(member.name, member.role)
        Column(modifier = Modifier.weight(1f)) {
            Text("${firstName(member.name)}, ${member.role.lowercase()}", style = MaterialTheme.typography.labelSmall, color = Sage)
            if (!member.isFit) {
                Text("Wounded, and staying home", style = MaterialTheme.typography.bodyMedium, color = Risky)
                return@Column
            }
            Provision(plate, prompt = "Choose a meal", promptColor = Brass, onClick = onOpen)
            if (choices != null) PlateChoices(choices, isHolding = plate != null, onChoose = onChoose)
        }
    }
}

@Composable
private fun PlateChoices(choices: List<PreparedFoodDetail>, isHolding: Boolean, onChoose: (PreparedFoodDetail?) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp)).background(Door).padding(horizontal = 12.dp)
    ) {
        if (choices.isEmpty()) {
            Text("There's none left to give out. Make more in the Kitchen.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 12.dp))
        }
        choices.forEachIndexed { i, food ->
            if (i > 0) HorizontalDivider()
            Box(modifier = Modifier.clickable { onChoose(food) }.padding(vertical = 10.dp)) { PlateLine(food) }
        }
        if (isHolding) TextButton(onClick = { onChoose(null) }) { Text("Take it back") }
    }
}

@Composable
private fun SendBar(
    members: List<BandMemberWithState>, isAnyoneFed: Boolean, chance: Chance?, readiness: String?,
    onCook: (() -> Unit)?,      // null while there are meals to hand out
    onSend: () -> Unit
) {
    val going = members.count { it.isFit }
    Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(readiness ?: "Weighing it up…", style = MaterialTheme.typography.labelLarge, color = chance?.let(::colorOf) ?: Milk)
        val warning = shortHandedWarning(members)
        if (warning != null) Text(warning, style = MaterialTheme.typography.bodySmall, color = Danger)
        if (!isAnyoneFed) {
            if (onCook != null) Missing(NOBODY_FED, "Cook", onCook)
            else if (warning == null) Text(NOBODY_FED, style = MaterialTheme.typography.bodySmall, color = Danger)
        }
        Button(onClick = onSend, enabled = going > 0, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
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

/** The chosen fight, in the color of their chances. */
@Composable
private fun OpenFight(fight: EncounterDetail, chance: Chance?, hasNewStrength: Boolean, guide: List<GuideEntry>) {
    val color = chance?.let(::colorOf) ?: DoorLine
    Column(
        modifier = Modifier.fillMaxWidth().background(color.copy(alpha = 0.22f)).padding(horizontal = SCREEN_EDGE, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(fight.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            HelpButton("Fights", guide)
        }
        Text(fight.flavorLine, style = MaterialTheme.typography.bodyMedium)
        Text(goalLine(fight.stage), style = MaterialTheme.typography.bodySmall, color = Sage)
        if (hasNewStrength) Text("They saw somewhere beautiful, and it gave them new strength.", style = MaterialTheme.typography.bodySmall, color = Brass)
        Text(statsLine(fight), style = MaterialTheme.typography.bodySmall)
        fight.findLine?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        fight.relicLine?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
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
