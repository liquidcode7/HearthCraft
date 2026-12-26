package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.InspirationInfo
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.bearersOf

private const val STAT_BAR_FULL = 10    // a bar is full here, unless the stat has gone past it

@Composable
fun CompanyScreen(tab: Int, onTab: (Int) -> Unit, canTreat: Boolean, bandViewModel: BandViewModel = hiltViewModel()) {
    TabbedSection(
        section = Section.COMPANY, tab = tab, onTab = onTab,
        isWaiting = { it == Place.HEALING && canTreat }
    ) { place ->
        if (place == Place.HEALING) HealingTab(bandViewModel) else PeopleTab(bandViewModel)
    }
}

/** The four of them. Tapping one opens everything about them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeopleTab(viewModel: BandViewModel) {
    val members by viewModel.members.collectAsState()
    val hasAliveMembers by viewModel.hasAliveMembers.collectAsState()
    val relics by viewModel.relics.collectAsState()
    val fight by viewModel.activeEncounterSession.collectAsState()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    ScrollingColumn {
        members.forEach { member -> MemberTile(member, isAway = fight != null && member.isFit, onClick = { openId = member.memberId }) }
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
            inspirations = viewModel.inspirationsOf(open),
            relics = relics.filter { open in bearersOf(it, members) },
            members = members,
            onGive = viewModel::giveRelic
        )
    }
}

@Composable
private fun MemberTile(member: BandMemberWithState, isAway: Boolean, onClick: () -> Unit) {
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
    }
}

/** Everything about one person. */
@Composable
private fun MemberPanel(
    member: BandMemberWithState,
    isAway: Boolean,
    inspirations: List<InspirationInfo>,
    relics: List<Relic>,                    // the ones they could carry
    members: List<BandMemberWithState>,
    onGive: (relicId: String, memberId: String) -> Unit
) {
    val (words, color) = conditionOf(member, isAway)
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(start = SCREEN_EDGE, end = SCREEN_EDGE, bottom = 20.dp),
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
        if (member.personality.isNotEmpty()) Text(member.personality, style = MaterialTheme.typography.bodySmall)
        if (!member.isAlive) return@Column
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StatBar("Vitality", member.vitality)
            StatBar("Might", member.might)
            StatBar("Agility", member.agility)
            StatBar("Will", member.will)
            StatBar("Fate", member.fate)
        }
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

@Composable
private fun StatBar(label: String, value: Int) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.width(72.dp))
        Bar(value.toFloat() / STAT_BAR_FULL.coerceAtLeast(value), Sage, Modifier.weight(1f))
        Text(" $value", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(32.dp))
    }
}

private fun roleAndLevel(member: BandMemberWithState): String =
    "${member.role.replaceFirstChar { it.titlecase() }}, level ${member.level}"
