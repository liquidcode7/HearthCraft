package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.liquidcode7.hearthcraft.data.model.InspirationInfo
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.bearersOf

private const val ABOUT = "About"
private const val SKILLS = "Skills"
private val MEMBER_TABS = listOf(ABOUT, SKILLS)

private val STATS_SHOWN: List<Pair<String, (BandMemberWithState) -> Int>> = listOf(
    "Vitality" to { it.vitality }, "Might" to { it.might }, "Agility" to { it.agility }, "Will" to { it.will }, "Fate" to { it.fate }
)

@Composable
fun CompanyScreen(tab: Int, onTab: (Int) -> Unit, canTreat: Boolean, bandViewModel: BandViewModel = hiltViewModel()) {
    TabbedSection(
        section = Section.COMPANY, tab = tab, onTab = onTab,
        isWaiting = { it == Place.HEALING && canTreat }
    ) { place ->
        if (place == Place.HEALING) HealingTab(bandViewModel) else PeopleTab(bandViewModel)
    }
}

/** The four of them, and what each carries. Tapping one opens everything about them. Meals are handed out on Missions. */
@Composable
private fun PeopleTab(viewModel: BandViewModel) {
    val members by viewModel.members.collectAsState()
    val hasAliveMembers by viewModel.hasAliveMembers.collectAsState()
    val relics by viewModel.relics.collectAsState()
    val fight by viewModel.activeEncounterSession.collectAsState()
    val home by viewModel.home.collectAsState()
    val isOut = fight != null || home.trip != null
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    ScrollingColumn {
        members.forEach { member ->
            MemberTile(member, relics.find { it.id == member.relicId }, isAway = isOut && member.isFit, unspent = openTree(member, home, viewModel.skills, viewModel::tapSkill)?.unspent ?: 0, onClick = { openId = member.memberId })
        }
        if (!hasAliveMembers) {
            Text("The band has fallen.", style = MaterialTheme.typography.titleSmall, color = Danger)
            Text("No members remain. There is no one left to send.", style = MaterialTheme.typography.bodySmall, color = Danger)
        }
    }

    val open = members.find { it.memberId == openId } ?: return
    MemberPage(
        member = open,
        isAway = isOut && open.isFit,
        unfed = remember(open) { viewModel.asFed(open, null) },
        inspirations = viewModel.inspirationsOf(open),
        relics = relics.filter { open in bearersOf(it, members) },
        members = members,
        tree = openTree(open, home, viewModel.skills, viewModel::tapSkill),
        onGive = viewModel::giveRelic,
        onClose = { openId = null }
    )
}

@Composable
private fun MemberTile(member: BandMemberWithState, relic: Relic?, isAway: Boolean, unspent: Int, onClick: () -> Unit) {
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
        Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            STATS_SHOWN.forEach { (name, stat) -> StatFigure(name, stat(member)) }
        }
        if (relic != null) Text("Carries the ${relic.name}", style = MaterialTheme.typography.labelLarge, color = Brass, modifier = Modifier.padding(top = 10.dp))
        if (unspent > 0) Text("$unspent skill ${if (unspent == 1) "point" else "points"} to spend", style = MaterialTheme.typography.labelLarge, color = Good, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun StatFigure(name: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = MaterialTheme.typography.titleMedium)
        Text(name, style = MaterialTheme.typography.labelSmall, color = Sage)
    }
}

/** Everything about one person: what they can do, what they carry, who they are, and their skills. */
@Composable
private fun MemberPage(
    member: BandMemberWithState,
    isAway: Boolean,
    unfed: MemberInput,
    inspirations: List<InspirationInfo>,
    relics: List<Relic>,                    // the ones they could carry
    members: List<BandMemberWithState>,
    tree: OpenTree?,
    onGive: (relicId: String, memberId: String) -> Unit,
    onClose: () -> Unit
) {
    val (words, color) = conditionOf(member, isAway)
    var tab by rememberSaveable(member.memberId) { mutableStateOf(ABOUT) }

    FullPage(onClose, beside = {
        Face(member.name, member.role, size = 48.dp)
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(member.name, style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(roleAndLevel(member), style = MaterialTheme.typography.bodySmall, color = Sage)
                Text(words, style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
        if (tab == ABOUT) HelpButton("Stats", STATS_GUIDE)
    }) {
        if (!member.isAlive) {
            Text(member.personality, style = MaterialTheme.typography.bodySmall)
            return@FullPage
        }
        if (tree != null) FixedTextSize {
            TabRow(selectedTabIndex = MEMBER_TABS.indexOf(tab), containerColor = Color.Transparent) {
                MEMBER_TABS.forEach { title ->
                    Tab(selected = title == tab, onClick = { tab = title }, selectedContentColor = Milk, unselectedContentColor = Sage) {
                        Text(title, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
            }
        }
        if (tree != null && tab == SKILLS) SkillTreeView(tree, Modifier.weight(1f).padding(vertical = 12.dp))
        else AboutMember(member, unfed, inspirations, relics, members, tree, onGive)
    }
}

/** What they can do, what they carry, what they've learned and who they are. */
@Composable
private fun AboutMember(
    member: BandMemberWithState, unfed: MemberInput, inspirations: List<InspirationInfo>, relics: List<Relic>,
    members: List<BandMemberWithState>, tree: OpenTree?, onGive: (relicId: String, memberId: String) -> Unit
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MealEffect(member, now = unfed, fed = unfed)
        relics.forEach { relic ->
            HorizontalDivider()
            RelicEntry(relic, members, onGive = { onGive(relic.id, it) })
        }
        if (tree != null && tree.chosen.isNotEmpty()) {
            HorizontalDivider()
            LearnedSkills(tree)
        }
        if (member.personality.isNotEmpty()) {
            HorizontalDivider()
            Text(member.personality, style = MaterialTheme.typography.bodySmall)
        }
        inspirations.forEach { inspiration ->
            HorizontalDivider()
            Column {
                Text(inspiration.name, style = MaterialTheme.typography.titleSmall, color = Brass)
                Text(inspiration.text, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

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

internal fun roleAndLevel(member: BandMemberWithState): String =
    "${member.role.replaceFirstChar { it.titlecase() }}, level ${member.level}"
