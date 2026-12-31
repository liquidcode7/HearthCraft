package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.data.model.TROLLSHAWS
import com.liquidcode7.hearthcraft.data.db.detail
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.ui.viewmodel.TravelViewModel
import com.liquidcode7.hearthcraft.data.model.tableIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.Chance
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.GuideEntry
import com.liquidcode7.hearthcraft.engine.watchingMs
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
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
import com.liquidcode7.hearthcraft.data.db.foundRelics
import com.liquidcode7.hearthcraft.ui.viewmodel.bearerOf
import com.liquidcode7.hearthcraft.ui.viewmodel.ClosedSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.EncounterDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.FightSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.page
import kotlinx.coroutines.delay

// What they call the table they share after a win. Bree's is the long table.
private val TABLE_NAMES = mapOf(LONE_LANDS to "common room table", TROLLSHAWS to "watchmen's table")

private const val NOBODY_FED = "Nobody has a meal. They'll go hungry."

/** The fight under way, or the report from the last one, or the choice of the next. */
@Composable
fun MissionsScreen(
    onDarkHour: (Boolean) -> Unit = {},
    onCook: () -> Unit = {},
    onOpenInn: () -> Unit = {},
    bandViewModel: BandViewModel = hiltViewModel(),
    travel: TravelViewModel = hiltViewModel(),
    choose: @Composable (List<BandMemberWithState>) -> Unit = { ChooseMission(it, bandViewModel, travel, onCook, onOpenInn) },
) {
    val encounters by bandViewModel.encounters.collectAsState()
    val session by bandViewModel.activeEncounterSession.collectAsState()
    val combatReport by bandViewModel.combatReport.collectAsState()
    val ticks by bandViewModel.encounterTicks.collectAsState()
    val members by bandViewModel.members.collectAsState()

    val home by bandViewModel.home.collectAsState()
    val nextFight by bandViewModel.nextFight.collectAsState()
    val page by bandViewModel.page.collectAsState()
    var isDarkHour by remember { mutableStateOf(false) }
    val showDarkHour = { isDark: Boolean -> isDarkHour = isDark; onDarkHour(isDark) }

    // Set while the player watches the last fight again.
    var replayStartedAtMs by rememberSaveable { mutableStateOf<Long?>(null) }
    var replayPausedAtMs by rememberSaveable { mutableStateOf(0L) }

    val underWay = session
    val report = combatReport
    val watchingSince = replayStartedAtMs
    val trip = home.trip
    val next = nextFight
    val reading = page
    val justFound = report?.foundRelics?.firstOrNull { it !in home.unveiled }?.let(bandViewModel::relic)
    when {
        reading != null -> StoryPageView(reading, bandViewModel::readOn, bandViewModel::closePage)
        underWay != null -> {
            val encounter = encounters.find { it.encounterId == underWay.encounterId }
            Surroundings(encounter?.picture.orEmpty(), isDarkHour = isDarkHour) { BattleView(
                missionName = encounter?.name ?: underWay.encounterId,
                stage = encounter?.stage,
                startedAtMs = underWay.startedAtMs,
                durationMs = underWay.durationMs,
                pausedAtMs = underWay.pausedAtMs,
                onPause = bandViewModel::pauseOrGoOn,
                ticks = ticks,
                members = members,
                book = bandViewModel.effects,
                trees = bandViewModel.skills,
                chosen = report?.detail?.skills.orEmpty(),
                inspirationName = bandViewModel::inspirationName,
                chargeLine = encounter?.chargeLine.orEmpty(),
                onDarkHour = showDarkHour
            ) }
        }
        report != null && watchingSince != null -> {
            val encounter = encounters.find { it.encounterId == report.encounterId }
            val lengthMs = watchingMs(ticks?.totalTicks ?: report.endedAtSec)
            LaunchedEffect(watchingSince, replayPausedAtMs) {
                if (replayPausedAtMs > 0) return@LaunchedEffect
                delay(watchingSince + lengthMs - System.currentTimeMillis())
                replayStartedAtMs = null
            }
            Surroundings(encounter?.picture.orEmpty(), isDarkHour = isDarkHour) { BattleView(
                missionName = report.encounterName,
                stage = encounter?.stage,
                startedAtMs = watchingSince,
                durationMs = lengthMs,
                pausedAtMs = replayPausedAtMs,
                onPause = {
                    val now = System.currentTimeMillis()
                    if (replayPausedAtMs > 0) { replayStartedAtMs = watchingSince + now - replayPausedAtMs; replayPausedAtMs = 0 } else replayPausedAtMs = now
                },
                ticks = ticks,
                members = members,
                book = bandViewModel.effects,
                trees = bandViewModel.skills,
                chosen = report?.detail?.skills.orEmpty(),
                inspirationName = bandViewModel::inspirationName,
                chargeLine = encounter?.chargeLine.orEmpty(),
                onDarkHour = showDarkHour,
                onStopWatching = { replayStartedAtMs = null; replayPausedAtMs = 0 }
            ) }
        }
        // A win can bring home two. The key starts the second one from the top.
        report != null && justFound != null -> key(justFound.id) {
            val bearer = bearerOf(justFound, members)
            RelicReveal(justFound, bearer?.let { firstName(it.name) }, onDone = { name -> bandViewModel.unveil(justFound.id, name, bearer?.memberId) })
        }
        report != null -> {
            val aleRounds by bandViewModel.aleRounds.collectAsState()
            val tablePlates by bandViewModel.tablePlates.collectAsState()
            val fought = encounters.find { it.encounterId == report.encounterId }
            val chargeLine = remember(report, fought, ticks?.ticksJson, members) {
                if (report.outcome != "DEFEAT" || fought == null || fought.stage.charge <= 0f) null
                else chargeReport(recordingOf(ticks), fought.stage, members, fought.overrunLine)
            }
            val recording = remember(ticks?.ticksJson) { recordingOf(ticks) }
            val nameOf = { id: String -> members.find { it.memberId == id }?.let { firstName(it.name) } ?: id }
            val isAtCampfire = trip != null
            val isInTheHouse = !isAtCampfire && fought?.landId == BREE_LAND       // where the ale is
            val keeper = members.find { it.role.lowercase() == "keeper" }?.let { firstName(it.name) }.orEmpty()
            Surroundings(fought?.picture.orEmpty()) { ReportView(
                report = report,
                story = if (report.outcome == "VICTORY") fought?.wonLine.orEmpty() else fought?.lostLine.orEmpty(),
                skills = bandViewModel.skills,
                extras = bandViewModel.extras,
                canBleed = fought?.stage?.canBleed != false,
                keeper = keeper,
                isAtCampfire = isAtCampfire,
                members = members,
                type = fought?.stage?.objective ?: FightType.DEFEAT,
                lines = listOfNotNull(
                    chargeLine,
                    *bandViewModel.newsFrom(report, home).toTypedArray(),
                    coldReport(report, fought?.stage?.cold ?: 0) { id -> members.find { it.memberId == id }?.name ?: id },
                    *draughtReport(report.detail, nameOf, bandViewModel::draughtName).toTypedArray(),
                    *poisonReport(report.detail, nameOf).toTypedArray(),
                    *dreadReport(report.detail, nameOf).toTypedArray(),
                    *bloodReport(report.detail).toTypedArray(),
                    *costLines(report, fought?.stage?.objective).toTypedArray(),
                    darkHourLine(report, bandViewModel::inspirationName)
                ),
                fateDamage = fateShares(recording, isHealing = false),
                fateHealing = fateShares(recording, isHealing = true),
                ingredientName = bandViewModel::ingredientName,
                grimoireName = bandViewModel::grimoireName,
                relics = report.foundRelics.mapNotNull(bandViewModel::relic),
                gained = bandViewModel::gained,
                guide = bandViewModel.fightGuide,
                aleRounds = if (isInTheHouse) aleRounds else 0,
                roundXp = bandViewModel.roundXp(report),
                onShareRound = bandViewModel::shareRound,
                table = if (isAtCampfire || fought == null || tableIn(fought.landId) !in home.built) null else LongTable(
                    name = TABLE_NAMES[fought.landId] ?: "long table",
                    meals = bandViewModel.tableMeals, xp = bandViewModel.tableXp(report), hasMeals = tablePlates != null, fancy = tablePlates.orEmpty().filter { it.extra != null },
                    isDone = home.tableSharedFor == report.createdAtMs, onShare = { bandViewModel.shareTable(report, fought.landId) }
                ),
                onWatchAgain = if (ticks != null) ({ replayStartedAtMs = System.currentTimeMillis() }) else null,
                onDismiss = { bandViewModel.dismissCombatReport() }
            ) }
        }
        trip != null && next != null -> CampfireView(trip, next, members, bandViewModel)
        else -> choose(members)
    }
}

/** Pick a fight on the map. It opens as a panel, where the food is handed out. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChooseMission(
    members: List<BandMemberWithState>,
    bandViewModel: BandViewModel,
    travel: TravelViewModel,
    onCook: () -> Unit,
    onOpenInn: () -> Unit
) {
    val stay by travel.stay.collectAsState()
    val selected by bandViewModel.selectedEncounter.collectAsState()
    val spots by bandViewModel.missionSpots.collectAsState()
    var lockedId by rememberSaveable { mutableStateOf<String?>(null) }      // tapped, but nobody can go there yet

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.padding(start = SCREEN_EDGE, top = 12.dp)) { ScreenTitle("Missions") }
        ScrollingColumn {
            stay.journey?.let { journey ->
                OnTheWay(stay.land, journey)
                return@ScrollingColumn
            }
            Text(if (spots.any { it is FightSpot }) "Tap a fight on the map." else "It's peaceful here. For a fight, go back down the Road.", style = MaterialTheme.typography.titleSmall)
            LandMap(stay.land, spots, onOpen = { spot ->
                if (spot is FightSpot && !spot.isLocked) bandViewModel.openFight(spot.fight) else if (spot is ClosedSpot && spot.isInn) onOpenInn() else lockedId = spot.id
            })
        }
    }

    spots.find { it.id == lockedId }?.let { spot ->
        ModalBottomSheet(onDismissRequest = { lockedId = null }, containerColor = DoorRaised) {
            Panel {
                Text(spot.name, style = MaterialTheme.typography.headlineMedium)
                Text(
                    when (spot) {
                        is FightSpot  -> if (spot.fight.isHidden) "Nobody knows the way there yet. Someone at the Pony might." else "The company needs to reach level ${spot.fight.recLevel} first."
                        is ClosedSpot -> if (spot.isOpen) spot.place.openNote else spot.place.note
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
            MissionPanel(fight, members, bandViewModel, onCook = { bandViewModel.selectEncounter(null); onCook() })
        }
    }
}

/** What they're up against, then the four and their plates. The button stays put while the rest scrolls. */
@Composable
internal fun MissionPanel(
    fight: EncounterDetail, members: List<BandMemberWithState>, bandViewModel: BandViewModel, onCook: () -> Unit
) {
    val prepared by bandViewModel.prepared.collectAsState()
    val pantry by bandViewModel.pantry.collectAsState()
    val chance by bandViewModel.chance.collectAsState()
    val readiness by bandViewModel.readiness.collectAsState()
    val hasNewStrength by bandViewModel.hasNewStrength.collectAsState()

    Column {
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            OpenFight(fight, chance, hasNewStrength, bandViewModel.fightGuide, onReadAgain = bandViewModel.readAgain(fight))
            Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Provisions(members.filter { it.isAlive }, bandViewModel)
            }
        }
        val going = members.count { it.isFit }
        SendBar(
            readiness, chance, canSend = going > 0,
            buttonText = if (going < members.count { it.isAlive }) "Send them short-handed" else "Send them out",
            warning = shortHandedWarning(members),
            onCook = if (pantry.none { it.quantity > 0 }) onCook else null,
            isAnyoneFed = prepared.meals.isNotEmpty(),
            onSend = bandViewModel::sendOnEncounter
        )
    }
}

/** How it looks, and the button. Without a [warning] or anyone hungry there's nothing else to say. */
@Composable
internal fun SendBar(
    readiness: String?, chance: Chance?, canSend: Boolean, buttonText: String,
    warning: String? = null,
    onCook: (() -> Unit)? = null,       // null while there are meals to hand out
    isAnyoneFed: Boolean = true,
    onSend: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(readiness ?: "Weighing it up…", style = MaterialTheme.typography.labelLarge, color = chance?.let(::colorOf) ?: Milk)
        if (warning != null) Text(warning, style = MaterialTheme.typography.bodySmall, color = Danger)
        if (!isAnyoneFed) {
            if (onCook != null) Missing(NOBODY_FED, "Cook", onCook)
            else if (warning == null) Text(NOBODY_FED, style = MaterialTheme.typography.bodySmall, color = Danger)
        }
        Button(onClick = onSend, enabled = canSend, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(buttonText) }
    }
}

internal fun colorOf(chance: Chance): Color = when (chance) {
    Chance.DANGER   -> Danger
    Chance.RISKY    -> Risky
    Chance.POSSIBLE -> Possible
    Chance.GOOD     -> Good
    Chance.SURE     -> Sure
}

/** The chosen fight, in the color of their chances. */
@Composable
private fun OpenFight(fight: EncounterDetail, chance: Chance?, hasNewStrength: Boolean, guide: List<GuideEntry>, onReadAgain: (() -> Unit)?) {
    val color = chance?.let(::colorOf) ?: DoorLine
    Column(
        modifier = Modifier.fillMaxWidth().background(color.copy(alpha = 0.22f)).padding(horizontal = SCREEN_EDGE, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (fight.approach.isNotEmpty()) Text(fight.region, style = MaterialTheme.typography.labelMedium, color = Sage)
        Text(fight.name, style = MaterialTheme.typography.headlineSmall)
        if (fight.page() == null) Text(fight.story, style = MaterialTheme.typography.bodyMedium)     // the rest have it on a page of its own
        Text(fight.flavorLine, style = MaterialTheme.typography.bodyMedium)
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            fightFacts(fight).forEach { (name, value) ->
                Row {
                    Text(name, style = MaterialTheme.typography.bodyMedium, color = Sage, modifier = Modifier.weight(1f))
                    Text(value, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Text(goalLine(fight.stage), style = MaterialTheme.typography.bodyMedium)
        if (fight.fights > 1) Text("${fight.fights} fights, with a campfire between them. A meal lasts until they eat another.", style = MaterialTheme.typography.bodyMedium)
        if (onReadAgain != null) TextButton(onClick = onReadAgain) { Text("Read it again") }
        if (hasNewStrength) Text("The beauty of Middle-earth is still with them.\n$NEW_STRENGTH", style = MaterialTheme.typography.bodySmall, color = Brass)
        fight.findLine?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        fight.relicLine?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        BattleGuideButton(guide)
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
