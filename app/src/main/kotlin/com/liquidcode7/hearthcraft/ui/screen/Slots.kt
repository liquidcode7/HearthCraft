package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.Leaf
import com.liquidcode7.hearthcraft.data.model.Preparation
import com.liquidcode7.hearthcraft.data.model.SPICE_SHELF
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.data.model.addInsLeftFor
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState

private val UNDER_THE_PLATE = 56.dp     // in line with the meal, past the face
private const val WARMING_DRAUGHT = "Warming draught"
private const val ALL_TAKEN = "The others have it all."

/** One thing to settle for someone besides their meal. [words] is what's settled now. Skills open as a [tree], and everything else as a list. */
internal data class Slot(val title: String, val words: String, val isFilled: Boolean, val choices: List<SlotChoice> = emptyList(), val tree: OpenTree? = null)
internal data class SlotChoice(val name: String, val text: String, val isPicked: Boolean, val isOpen: Boolean = true, val onPick: () -> Unit)

/** What the slots can be filled with, and what to do when one is. */
internal class SlotActions(
    val onAddIn: (memberId: String, addInId: String?) -> Unit,
    val onSkill: (member: BandMemberWithState, skillId: String) -> Unit,
    val onPipe: (memberId: String, leafId: String?) -> Unit,
    val onDraught: (memberId: String, isDrinking: Boolean) -> Unit
)

/** Everything someone can take besides a meal. A slot isn't there until they have something to put in it. */
internal fun slotsFor(
    member: BandMemberWithState, home: Household, prepared: Preparation, addIns: List<AddIn>, trees: SkillTrees, leaves: Map<Leaf, Int>, actions: SlotActions
): List<Slot> {
    val id = member.memberId
    return listOfNotNull(
        skillSlot(member, home, trees, actions),
        addInSlot(id, home, addIns, prepared, actions),
        pipeSlot(id, member.role.lowercase(), prepared, leaves, actions),
        draughtSlot(id, home, prepared, actions)
    )
}

/** Not there until they have a point to spend. */
private fun skillSlot(member: BandMemberWithState, home: Household, trees: SkillTrees, actions: SlotActions): Slot? {
    val tree = trees.of(member.role) ?: return null
    val points = trees.pointsAt(member.level)
    if (points == 0) return null
    val chosen = home.skills[member.memberId].orEmpty()
    return Slot(
        "Skills", if (chosen.size < points) "${points - chosen.size} to choose" else "${chosen.size} of $points", isFilled = chosen.isNotEmpty(),
        tree = OpenTree(tree, chosen, points, isAtCampfire = home.trip != null) { actions.onSkill(member, it) }
    )
}

/** Goes in a new meal, so there has to be one. */
private fun addInSlot(id: String, home: Household, all: List<AddIn>, prepared: Preparation, actions: SlotActions): Slot? {
    if (SPICE_SHELF !in home.built || id !in prepared.newMeals) return null
    val offered = all.filter { (home.addIns[it.id] ?: 0) > 0 }
    if (offered.isEmpty()) return null
    val picked = prepared.newAddIns[id]
    return Slot("Extra", picked?.name ?: "none", isFilled = picked != null, listOf(nothing(picked == null) { actions.onAddIn(id, null) }) + offered.map { addIn ->
        val left = home.addInsLeftFor(id, addIn.id, prepared.newAddIns)
        val favorite = if (id in home.favorites && addIn.isLovedBy(id)) " Their favorite." else ""
        // Shown even when there's none left, so nobody wonders where it went.
        SlotChoice("${addIn.name} ×$left", if (left > 0) addIn.text + favorite else ALL_TAKEN, isPicked = addIn == picked, isOpen = left > 0) { actions.onAddIn(id, addIn.id) }
    })
}

private fun pipeSlot(id: String, role: String, prepared: Preparation, leaves: Map<Leaf, Int>, actions: SlotActions): Slot? {
    val offered = leaves.filterKeys { it.comfort?.suits(role, prepared.hasFireNext) == true }
        .mapValues { (leaf, pipefuls) -> pipefuls - prepared.pipes.count { (who, theirs) -> who != id && theirs == leaf } }
    if (offered.isEmpty()) return null
    val picked = prepared.pipes[id]
    return Slot("Pipe", picked?.name ?: "none", isFilled = picked != null, listOf(nothing(picked == null) { actions.onPipe(id, null) }) + offered.map { (leaf, left) ->
        SlotChoice("${leaf.name} ×$left", if (left > 0) leaf.text else ALL_TAKEN, isPicked = leaf == picked, isOpen = left > 0) { actions.onPipe(id, leaf.id) }
    })
}

/** Only before they leave home. It lasts until they're back. */
private fun draughtSlot(id: String, home: Household, prepared: Preparation, actions: SlotActions): Slot? {
    val left = home.draughts - prepared.drinking.count { it != id }
    if (home.trip != null || home.draughts <= 0) return null
    val isDrinking = id in prepared.drinking
    return Slot("Draught", if (isDrinking) "warming" else "none", isDrinking, listOf(
        nothing(!isDrinking) { actions.onDraught(id, false) },
        SlotChoice("$WARMING_DRAUGHT ×$left", if (left > 0) "The cold can't slow them, until they're home." else ALL_TAKEN, isDrinking, isOpen = left > 0) { actions.onDraught(id, true) }
    ))
}

private fun nothing(isPicked: Boolean, onPick: () -> Unit) = SlotChoice("Nothing", "", isPicked, onPick = onPick)

/** A small button for each slot, in line with the meal above. Tapping one opens its choices underneath. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Slots(memberId: String, slots: List<Slot>, onOpen: () -> Unit) {
    var openTitle by rememberSaveable(memberId) { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.padding(start = UNDER_THE_PLATE)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            slots.forEach { slot ->
                FilterChip(
                    selected = slot.isFilled, onClick = { if (openTitle == slot.title) openTitle = null else { openTitle = slot.title; onOpen() } },
                    label = { Text("${slot.title}: ${slot.words.lowercase()}") }
                )
            }
        }
        val open = slots.find { it.title == openTitle }
        open?.tree?.let { SkillTreeView(it) }
        open?.choices?.forEach { choice ->
            Entry(modifier = Modifier.clickable(enabled = choice.isOpen) { choice.onPick(); openTitle = null }) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(choice.name, style = MaterialTheme.typography.titleSmall, color = if (choice.isPicked) MaterialTheme.colorScheme.primary else if (choice.isOpen) Color.Unspecified else Sage)
                    if (choice.text.isNotEmpty()) Text(choice.text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
