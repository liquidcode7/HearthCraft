package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.InspirationInfo
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.bearersOf
import com.liquidcode7.hearthcraft.ui.viewmodel.isSamePlateAs
import com.liquidcode7.hearthcraft.ui.viewmodel.platesLeftFor
import java.util.Locale
import kotlin.math.roundToInt

private val STATS_SHOWN: List<Pair<String, (BandMemberWithState) -> Int>> = listOf(
    "Vitality" to { it.vitality }, "Might" to { it.might }, "Agility" to { it.agility }, "Will" to { it.will }, "Fate" to { it.fate }
)

@Composable
fun CompanyScreen(tab: Int, onTab: (Int) -> Unit, canTreat: Boolean, onCook: () -> Unit, bandViewModel: BandViewModel = hiltViewModel()) {
    TabbedSection(
        section = Section.COMPANY, tab = tab, onTab = onTab,
        isWaiting = { it == Place.HEALING && canTreat }
    ) { place ->
        if (place == Place.HEALING) HealingTab(bandViewModel) else PeopleTab(bandViewModel, onCook)
    }
}

/** The four of them, and what each is taking. Tapping one opens everything about them, and the meals to pick from. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeopleTab(viewModel: BandViewModel, onCook: () -> Unit) {
    val members by viewModel.members.collectAsState()
    val hasAliveMembers by viewModel.hasAliveMembers.collectAsState()
    val relics by viewModel.relics.collectAsState()
    val fight by viewModel.activeEncounterSession.collectAsState()
    val memberFood by viewModel.memberFood.collectAsState()
    val pantry by viewModel.pantry.collectAsState()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    ScrollingColumn {
        members.forEach { member -> MemberTile(member, memberFood[member.memberId], isAway = fight != null && member.isFit, onClick = { openId = member.memberId }) }
        if (!hasAliveMembers) {
            Text("The band has fallen.", style = MaterialTheme.typography.titleSmall, color = Danger)
            Text("No members remain. There is no one left to send.", style = MaterialTheme.typography.bodySmall, color = Danger)
        }
    }

    val open = members.find { it.memberId == openId } ?: return
    ModalBottomSheet(
        onDismissRequest = { openId = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DoorRaised
    ) {
        MemberPanel(
            member = open,
            isAway = fight != null && open.isFit,
            held = memberFood[open.memberId],
            meals = platesLeftFor(open.memberId, pantry, memberFood),
            asFed = { viewModel.asFed(open, it) },
            onPick = { viewModel.assignFoodToMember(open.memberId, it); openId = null },
            onCook = { openId = null; onCook() },
            inspirations = viewModel.inspirationsOf(open),
            relics = relics.filter { open in bearersOf(it, members) },
            members = members,
            onGive = viewModel::giveRelic
        )
    }
}

@Composable
private fun MemberTile(member: BandMemberWithState, held: PreparedFoodDetail?, isAway: Boolean, onClick: () -> Unit) {
    val (words, color) = conditionOf(member, isAway)
    Tile(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Face(member.name, member.role, size = 52.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(member.name, style = MaterialTheme.typography.titleSmall)
                Text(roleAndLevel(member), style = MaterialTheme.typography.labelSmall, color = Sage)
            }
            Text(words, style = MaterialTheme.typography.labelMedium, color = color)
        }
        if (!member.isAlive) return@Tile
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            STATS_SHOWN.forEach { (name, stat) -> StatFigure(name, stat(member)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(held?.name ?: "No meal picked", style = MaterialTheme.typography.labelLarge, color = if (held == null) Sage else Brass, modifier = Modifier.weight(1f))
            if (held != null) GradeBadge(held.grade)
        }
    }
}

@Composable
private fun StatFigure(name: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = MaterialTheme.typography.titleMedium)
        Text(name, style = MaterialTheme.typography.labelSmall, color = Sage)
    }
}

/** Everything about one person. Tapping a meal shows what it would do for them, and the button gives it to them. */
@Composable
private fun MemberPanel(
    member: BandMemberWithState,
    isAway: Boolean,
    held: PreparedFoodDetail?,
    meals: List<PreparedFoodDetail>,        // what's left for them once the others have theirs
    asFed: (Plate?) -> MemberInput,
    onPick: (PreparedFoodDetail?) -> Unit,  // null puts back what they have
    onCook: () -> Unit,
    inspirations: List<InspirationInfo>,
    relics: List<Relic>,                    // the ones they could carry
    members: List<BandMemberWithState>,
    onGive: (relicId: String, memberId: String) -> Unit
) {
    val (words, color) = conditionOf(member, isAway)
    var looking by remember(member.memberId, held) { mutableStateOf(held) }

    Column {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(start = SCREEN_EDGE, end = SCREEN_EDGE, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Face(member.name, member.role, size = 60.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(member.name, style = MaterialTheme.typography.headlineSmall)
                    Text(roleAndLevel(member), style = MaterialTheme.typography.bodySmall, color = Sage)
                    Text(words, style = MaterialTheme.typography.labelMedium, color = color)
                }
                HelpButton("Stats", STATS_GUIDE)
            }
            if (!member.isAlive) {
                Text(member.personality, style = MaterialTheme.typography.bodySmall)
                return@Column
            }
            MealEffect(now = remember(member) { asFed(null) }, fed = remember(member, looking) { asFed(looking?.plate) })
            Text("Meal for the next mission", style = MaterialTheme.typography.titleSmall)
            if (meals.isEmpty()) Missing("There's nothing cooked to give out.", "Cook", onCook)
            meals.forEach { meal ->
                val isPicked = looking?.isSamePlateAs(meal) == true
                Tile(isMarked = isPicked, onClick = { looking = if (isPicked) null else meal }) { PlateLine(meal) }
            }
            if (member.personality.isNotEmpty()) Text(member.personality, style = MaterialTheme.typography.bodySmall)
            inspirations.forEach { inspiration ->
                HorizontalDivider()
                Column {
                    Text(inspiration.name, style = MaterialTheme.typography.titleSmall, color = Brass)
                    Text(inspiration.text, style = MaterialTheme.typography.bodySmall)
                }
            }
            relics.forEach { relic ->
                HorizontalDivider()
                RelicEntry(relic, members, onGive = { onGive(relic.id, it) })
            }
        }
        if (member.isAlive) PickButton(firstName(member.name), looking, held, onPick)
    }
}

/** Stays in view while the panel scrolls. There's nothing to press until they've chosen something new. */
@Composable
private fun PickButton(name: String, looking: PreparedFoodDetail?, held: PreparedFoodDetail?, onPick: (PreparedFoodDetail?) -> Unit) {
    val isHeld = looking != null && held?.isSamePlateAs(looking) == true
    val modifier = Modifier.fillMaxWidth().padding(horizontal = SCREEN_EDGE, vertical = 8.dp)
    when {
        looking != null && !isHeld -> Button(onClick = { onPick(looking) }, modifier = modifier) { Text("Give $name the ${looking.name}") }
        held != null               -> OutlinedButton(onClick = { onPick(null) }, modifier = modifier) { Text("Take back the ${held.name}") }
    }
}

/** What they can do now, and what they could do after the meal being looked at. */
@Composable
private fun MealEffect(now: MemberInput, fed: MemberInput) {
    val before = EncounterEngine.strengthsOf(now)
    val after = EncounterEngine.strengthsOf(fed)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Change("Health", before.health, after.health, ::whole)
        Change("Damage a second", before.damage, after.damage, ::oneDecimal)
        Change("Hits avoided", before.avoids, after.avoids, ::percent)
        Change("Softens hits by", before.softens, after.softens, ::percent)
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Change("Vitality", now.vitality, fed.vitality, ::oneDecimal)
        Change("Might", now.might, fed.might, ::oneDecimal)
        Change("Agility", now.agility, fed.agility, ::oneDecimal)
        Change("Will", now.will, fed.will, ::oneDecimal)
        Change("Fate", now.fate, fed.fate, ::oneDecimal)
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

private fun whole(number: Float): String = readable(number)
private fun oneDecimal(number: Float): String = "%.1f".format(Locale.US, number).removeSuffix(".0")
private fun percent(share: Float): String = "${(share * 100).roundToInt()}%"

/** A relic, and who carries it. */
@Composable
private fun RelicEntry(relic: Relic, members: List<BandMemberWithState>, onGive: (memberId: String) -> Unit) {
    Column {
        Text(relic.name, style = MaterialTheme.typography.titleSmall, color = Brass)
        Text(relic.text, style = MaterialTheme.typography.bodySmall)
        val bearers = bearersOf(relic, members)
        if (bearers.size == 1) {
            Text("${firstName(bearers.first().name)} carries it.", style = MaterialTheme.typography.labelMedium, color = Sage)
            return@Column
        }
        Text("Who carries it", style = MaterialTheme.typography.labelMedium, color = Sage, modifier = Modifier.padding(top = 8.dp))
        SortSelector(
            options = bearers.map { it.memberId to firstName(it.name) },
            selectedOption = members.find { it.relicId == relic.id }?.memberId.orEmpty(),
            onSelect = onGive
        )
    }
}

private fun roleAndLevel(member: BandMemberWithState): String =
    "${member.role.replaceFirstChar { it.titlecase() }}, level ${member.level}"
