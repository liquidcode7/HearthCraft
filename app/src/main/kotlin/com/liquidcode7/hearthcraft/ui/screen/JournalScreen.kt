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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.InspirationInfo
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.JournalViewModel

@Composable
fun JournalScreen(
    onBack: () -> Unit,
    viewModel: JournalViewModel = hiltViewModel(),
    bandViewModel: BandViewModel = hiltViewModel()
) {
    val discoveredRecipes by viewModel.discoveredRecipes.collectAsState()
    val members by bandViewModel.members.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // ── Header ────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Journal", style = MaterialTheme.typography.headlineMedium)
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // ── Characters ─────────────────────────────────────────────────
            Spacer(modifier = Modifier.height(8.dp))
            JournalSection("Characters")
            Spacer(modifier = Modifier.height(8.dp))
            members.forEach { member ->
                CharacterCard(member, bandViewModel.inspirationsOf(member))
                Spacer(modifier = Modifier.height(8.dp))
            }

            // ── Stats glossary ────────────────────────────────────────────
            Spacer(modifier = Modifier.height(8.dp))
            JournalSection("Stats")
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    listOf(
                        "Might (MGT)" to "Every hit hurts a little less. The Warden, the Captain and a melee Fighter strike harder with it.",
                        "Agility (AGI)" to "A chance to avoid a hit completely. A ranged Fighter strikes harder with it.",
                        "Vitality (VIT)" to "More health. The surest way to last longer, and the only one that helps against a steady drain.",
                        "Will (WIL)" to "The Keeper's magic and healing, and the Captain's Light and healing hands. Others get little from it for now.",
                        "Fate (FAT)" to "How often someone goes on a streak: a few seconds where everything they do is half again as strong. No food raises it.",
                        "The Captain's presence" to "While he stands, the others hit harder. His Might makes it stronger. It stops the moment he falls."
                    ).forEach { (stat, desc) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(stat, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(desc, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // ── Food effects ──────────────────────────────────────────────
            Spacer(modifier = Modifier.height(20.dp))
            JournalSection("Food")
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    listOf(
                        "Meals" to "A meal raises one of the eater's stats by a percentage, so it does most for someone already strong in it.",
                        "Quality" to "Better cooking gives a bigger percentage: 30% for Crude, 40% for Fine, 55% for Pristine.",
                        "Bree-land food" to "Only the first 7 points of a stat count. A band that outgrows Bree-land needs food from further off.",
                        "Dark Hours" to "When someone can't get back up and a second person is close to it, one of the company may do something extraordinary. The better they ate, the likelier it is.",
                        "Draughts" to "A draught protects whoever drinks it, for one fight. The better it is, the more it keeps out."
                    ).forEach { (effect, desc) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(effect, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(desc, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // ── Discovered recipes ────────────────────────────────────────
            Spacer(modifier = Modifier.height(20.dp))
            JournalSection("Discovered Recipes (${discoveredRecipes.size})")
            Spacer(modifier = Modifier.height(8.dp))
            if (discoveredRecipes.isEmpty()) {
                Text(
                    "Nothing discovered yet. Experiment in the kitchen to find recipes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                discoveredRecipes.forEach { DiscoveredRecipeRow(it) }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun JournalSection(title: String) {
    Text(title, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun DiscoveredRecipeRow(recipe: Recipe) {
    val hazard = recipe.hazardEffect
    val effectLine = when {
        recipe.boosts.isNotEmpty() -> recipe.boosts.joinToString(", ") { STAT_NAMES[it] ?: it }
        hazard != null -> hazard.replaceFirstChar { it.titlecase() }
        else -> "Sustaining"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            recipe.name,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Text(
            effectLine,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun CharacterCard(member: BandMemberWithState, inspirations: List<InspirationInfo>) {
    val (statusLabel, statusColor) = when {
        !member.isAlive -> "Fallen" to MaterialTheme.colorScheme.error
        member.woundStatus == "grievously_wounded" -> "Grievous Wound" to MaterialTheme.colorScheme.error
        member.woundStatus == "wounded" -> "Wounded" to Color(0xFFFF9800)
        else -> "Active" to MaterialTheme.colorScheme.primary
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(member.name, style = MaterialTheme.typography.titleMedium)
                    if (member.role.isNotEmpty()) {
                        Text(
                            "${member.role} — Level ${member.level}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                Text(statusLabel, style = MaterialTheme.typography.labelMedium, color = statusColor)
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (member.personality.isNotEmpty()) {
                Text(
                    member.personality,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (member.isAlive) {
                Spacer(modifier = Modifier.height(12.dp))
                JournalStatBar(label = "VIT", value = member.vitality)
                Spacer(modifier = Modifier.height(4.dp))
                JournalStatBar(label = "MGT", value = member.might)
                Spacer(modifier = Modifier.height(4.dp))
                JournalStatBar(label = "AGI", value = member.agility)
                Spacer(modifier = Modifier.height(4.dp))
                JournalStatBar(label = "WIL", value = member.will)
                Spacer(modifier = Modifier.height(4.dp))
                JournalStatBar(label = "FAT", value = member.fate)
                inspirations.forEach { inspiration ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(inspiration.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(inspiration.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun JournalStatBar(label: String, value: Int, max: Int = 10) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(30.dp))
        LinearProgressIndicator(
            progress = { value.toFloat() / max.coerceAtLeast(value) },
            modifier = Modifier.weight(1f).height(8.dp)
        )
        Text(" $value", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(28.dp))
    }
}
