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
import com.liquidcode7.hearthcraft.data.model.StanceInfo
import com.liquidcode7.hearthcraft.data.model.addInsLeftFor
import com.liquidcode7.hearthcraft.data.model.of
import com.liquidcode7.hearthcraft.engine.Stance
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState

private val UNDER_THE_PLATE = 56.dp     // in line with the meal, past the face
private const val WARMING_DRAUGHT = "Warming draught"

/** One thing to settle for someone besides their meal. [words] is what's settled now. */
internal data class Slot(val title: String, val words: String, val isFilled: Boolean, val choices: List<SlotChoice>)
internal data class SlotChoice(val name: String, val text: String, val isPicked: Boolean, val onPick: () -> Unit)

/** What the slots can be filled with, and what to do when one is. */
internal class SlotActions(
    val onAddIn: (memberId: String, addInId: String?) -> Unit,
    val onStance: (memberId: String, stance: Stance) -> Unit,
    val onPipe: (memberId: String, leafId: String?) -> Unit,
    val onDraught: (memberId: String, isDrinking: Boolean) -> Unit
)

/** Everything someone can take besides a meal. A slot isn't there until they have something to put in it. */
internal fun slotsFor(
    member: BandMemberWithState, home: Household, prepared: Preparation, addIns: List<AddIn>, stances: List<StanceInfo>, leaves: Map<Leaf, Int>, actions: SlotActions
): List<Slot> {
    val id = member.memberId
    return listOfNotNull(
        stanceSlot(id, stances.of(member.role), prepared.stanceOf(id), actions),
        addInSlot(id, home, addIns, prepared, actions),
        pipeSlot(id, member.role.lowercase(), prepared, leaves, actions),
        draughtSlot(id, home, prepared, actions)
    )
}

private fun stanceSlot(id: String, offered: List<StanceInfo>, now: Stance, actions: SlotActions): Slot? {
    val picked = offered.find { it.stance == now } ?: return null
    return Slot("Stance", picked.name, isFilled = now != Stance.USUAL, offered.map { info ->
        SlotChoice(info.name, info.text, isPicked = info == picked) { actions.onStance(id, info.stance) }
    })
}

/** Goes in a new meal, so there has to be one. */
private fun addInSlot(id: String, home: Household, all: List<AddIn>, prepared: Preparation, actions: SlotActions): Slot? {
    if (SPICE_SHELF !in home.built || id !in prepared.newMeals) return null
    val offered = all.filter { home.addInsLeftFor(id, it.id) > 0 }
    if (offered.isEmpty()) return null
    val picked = prepared.newAddIns[id]
    return Slot("Extra", picked?.name ?: "none", isFilled = picked != null, listOf(nothing(picked == null) { actions.onAddIn(id, null) }) + offered.map { addIn ->
        val favorite = if (id in home.favorites && addIn.isLovedBy(id)) " Their favorite." else ""
        SlotChoice("${addIn.name} ×${home.addInsLeftFor(id, addIn.id)}", addIn.text + favorite, isPicked = addIn == picked) { actions.onAddIn(id, addIn.id) }
    })
}

private fun pipeSlot(id: String, role: String, prepared: Preparation, leaves: Map<Leaf, Int>, actions: SlotActions): Slot? {
    val offered = leaves.filterKeys { it.comfort?.suits(role) == true }
        .mapValues { (leaf, pipefuls) -> pipefuls - prepared.pipes.count { (who, theirs) -> who != id && theirs == leaf } }.filterValues { it > 0 }
    if (offered.isEmpty()) return null
    val picked = prepared.pipes[id]
    return Slot("Pipe", picked?.name ?: "none", isFilled = picked != null, listOf(nothing(picked == null) { actions.onPipe(id, null) }) + offered.map { (leaf, left) ->
        SlotChoice("${leaf.name} ×$left", leaf.text, isPicked = leaf == picked) { actions.onPipe(id, leaf.id) }
    })
}

/** Only before they leave home. It lasts until they're back. */
private fun draughtSlot(id: String, home: Household, prepared: Preparation, actions: SlotActions): Slot? {
    val left = home.draughts - prepared.drinking.count { it != id }
    if (home.trip != null || left <= 0) return null
    val isDrinking = id in prepared.drinking
    return Slot("Draught", if (isDrinking) "warming" else "none", isDrinking, listOf(
        nothing(!isDrinking) { actions.onDraught(id, false) },
        SlotChoice("$WARMING_DRAUGHT ×$left", "The cold can't slow them, until they're home.", isDrinking) { actions.onDraught(id, true) }
    ))
}

private fun nothing(isPicked: Boolean, onPick: () -> Unit) = SlotChoice("Nothing", "", isPicked, onPick)

/** A small button for each slot, in line with the meal above. Tapping one opens its choices underneath. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Slots(memberId: String, slots: List<Slot>) {
    var openTitle by rememberSaveable(memberId) { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.padding(start = UNDER_THE_PLATE)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            slots.forEach { slot ->
                FilterChip(
                    selected = slot.isFilled, onClick = { openTitle = if (openTitle == slot.title) null else slot.title },
                    label = { Text("${slot.title}: ${slot.words.lowercase()}") }
                )
            }
        }
        slots.find { it.title == openTitle }?.choices?.forEach { choice ->
            Entry(modifier = Modifier.clickable { choice.onPick(); openTitle = null }) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(choice.name, style = MaterialTheme.typography.titleSmall, color = if (choice.isPicked) MaterialTheme.colorScheme.primary else Color.Unspecified)
                    if (choice.text.isNotEmpty()) Text(choice.text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
