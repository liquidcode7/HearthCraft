package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.platesLeftFor

/** Everyone and what they're taking, at home or at a campfire. Tapping someone opens a page of their own. [condition] goes under a person's name. */
@Composable
internal fun Provisions(members: List<BandMemberWithState>, bandViewModel: BandViewModel, condition: @Composable (BandMemberWithState) -> Unit = {}) {
    val memberFood by bandViewModel.memberFood.collectAsState()
    val pantry by bandViewModel.pantry.collectAsState()
    val home by bandViewModel.home.collectAsState()
    val prepared by bandViewModel.prepared.collectAsState()
    val leaves by bandViewModel.leaves.collectAsState()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val actions = remember(bandViewModel) { SlotActions(bandViewModel::tapSkill, bandViewModel::pickPipe, bandViewModel::pickDraught, bandViewModel::pickWeapon) }

    fun eatenBy(id: String) = home.trip?.meals?.get(id)?.let(bandViewModel::mealOf)
    fun slotsOf(member: BandMemberWithState) = slotsFor(member, home, prepared, bandViewModel.draughts, bandViewModel.skills, leaves, actions)

    members.forEach { member ->
        val id = member.memberId
        val canGo = id in prepared.going
        PersonTile(
            member, canGo, plate = memberFood[id], eaten = eatenBy(id), slots = if (canGo) slotsOf(member) else emptyList(),
            words = { meal -> mealWords(meal?.plate, bandViewModel.asFed(member, null), bandViewModel.asFed(member, meal)) },
            onOpen = { openId = id }, condition = { condition(member) }
        )
    }

    val going = members.filter { it.memberId in prepared.going }
    val open = going.find { it.memberId == openId } ?: return
    val id = open.memberId
    PersonPage(
        member = open,
        others = going,
        slots = slotsOf(open),
        held = memberFood[id],
        eaten = eatenBy(id),
        meals = platesLeftFor(id, pantry, memberFood),
        asFed = { bandViewModel.asFed(open, it) },
        isFavorite = { id in home.favorites && it.isLovedBy(id) },
        onGive = { bandViewModel.assignFoodToMember(id, it) },
        onTurnTo = { openId = it },
        onClose = { openId = null },
        condition = { condition(open) }
    )
}

/** Someone, their meal, and a line for the rest. */
@Composable
private fun PersonTile(
    member: BandMemberWithState,
    canGo: Boolean,
    plate: PreparedFoodDetail?,
    eaten: PreparedFoodDetail?,             // what they've had already on this trip
    slots: List<Slot>,
    words: (PreparedFoodDetail?) -> String, // what a meal does for them
    onOpen: () -> Unit,
    condition: @Composable () -> Unit
) {
    Tile(onClick = if (canGo) onOpen else null) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Face(member.name, member.role)
            Column(modifier = Modifier.weight(1f)) {
                Text("${firstName(member.name)}, ${member.role.lowercase()}", style = MaterialTheme.typography.labelSmall, color = Sage)
                if (!member.isFit) {
                    Text("Wounded, and staying home", style = MaterialTheme.typography.bodyMedium, color = Risky)
                    return@Column
                }
                condition()
                if (!canGo) return@Column
                val meal = plate ?: eaten
                if (meal == null) Text("Choose a meal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                else {
                    Text(meal.name, style = MaterialTheme.typography.labelLarge)
                    val effect = remember(member, meal) { words(meal) }
                    Text(if (plate == null) "$effect, from before" else effect, style = MaterialTheme.typography.bodySmall, color = Sage)
                    meal.extra?.let { Text("With ${it.name.lowercase()}", style = MaterialTheme.typography.bodySmall, color = Sage) }
                }
                // The words go under the dots when there are too many dots to share a line.
                FlowRow(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    slots.firstNotNullOfOrNull { it.tree }?.let { PointDots(it) }
                    val taking = slots.filter { it.tree == null && it.isFilled }.joinToString(", ") { it.words }
                    if (taking.isNotEmpty()) Text(taking, style = MaterialTheme.typography.bodySmall, color = Sage)
                }
            }
            (plate ?: eaten)?.takeIf { canGo }?.let { GradeBadge(it.grade) }
        }
    }
}
