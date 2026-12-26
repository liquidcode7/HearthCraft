package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.bearersOf

@Composable
fun BandScreen(
    onBack: () -> Unit = {},
    onOpenJournal: () -> Unit = {},
    bandViewModel: BandViewModel = hiltViewModel()
) {
    val activeEncounterSession by bandViewModel.activeEncounterSession.collectAsState()
    val members by bandViewModel.members.collectAsState()
    val hasAliveMembers by bandViewModel.hasAliveMembers.collectAsState()
    val encounters by bandViewModel.encounters.collectAsState()
    val relics by bandViewModel.relics.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SCREEN_EDGE, vertical = 12.dp)
    ) {
        ScreenTitle("The company", onBack)
        Spacer(modifier = Modifier.height(8.dp))

        activeEncounterSession?.let { session ->
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                TimerRing(
                    name = encounters.find { it.encounterId == session.encounterId }?.name ?: session.encounterId,
                    kind = "Fighting", startedAtMs = session.startedAtMs, durationMs = session.durationMs, color = Danger
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        members.forEach { member ->
            MemberRow(member = member, onClick = onOpenJournal)
            Spacer(modifier = Modifier.height(4.dp))
        }

        relics.forEach { RelicEntry(it, members, onGive = { memberId -> bandViewModel.giveRelic(it.id, memberId) }) }

        if (!hasAliveMembers) {
            Spacer(modifier = Modifier.height(16.dp))
            Entry {
                Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 12.dp)) {
                    Text(
                        "The band has fallen.",
                        style = MaterialTheme.typography.titleSmall,
                        color = Danger
                    )
                    Text(
                        "No members remain. There is no one left to send.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Danger
                    )
                }
            }
        }
    }
}

/** A relic, and who carries it. */
@Composable
private fun RelicEntry(relic: Relic, members: List<BandMemberWithState>, onGive: (String) -> Unit) {
    Entry {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Text(relic.name, style = MaterialTheme.typography.titleSmall)
            Text(relic.text, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(8.dp))
            val bearers = bearersOf(relic, members)
            if (bearers.size == 1) {
                Text("${firstName(bearers.first().name)} carries it.", style = MaterialTheme.typography.labelMedium, color = Sage)
                return@Column
            }
            Text("Who carries it", style = MaterialTheme.typography.labelMedium, color = Sage)
            SortSelector(
                options = bearers.map { it.memberId to firstName(it.name) },
                selectedOption = members.find { it.relicId == relic.id }?.memberId.orEmpty(),
                onSelect = onGive
            )
        }
    }
}

@Composable
private fun MemberRow(member: BandMemberWithState, onClick: () -> Unit) {
    val (statusLabel, statusColor) = when {
        !member.isAlive -> "Fallen" to MaterialTheme.colorScheme.error
        member.woundStatus == "grievously_wounded" -> "Grievous Wound" to MaterialTheme.colorScheme.error
        member.woundStatus == "wounded" -> "Wounded" to Risky
        else -> "Ready" to Sage
    }
    Entry(onClick = onClick) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row {
                Face(member.name, member.role)
                Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(member.name, style = MaterialTheme.typography.bodyMedium)
                        if (member.role.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                member.role,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                    if (member.personality.isNotEmpty()) {
                        Text(
                            member.personality,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(statusLabel, style = MaterialTheme.typography.labelSmall, color = statusColor)
            }
            if (member.isAlive) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Vitality ${member.vitality}, Might ${member.might}, Agility ${member.agility}, Will ${member.will}, Fate ${member.fate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
