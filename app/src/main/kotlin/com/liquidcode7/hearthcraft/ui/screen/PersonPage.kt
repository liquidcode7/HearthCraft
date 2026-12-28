package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail

private const val MEAL = "Meal"
private const val PAGE_HEIGHT = 0.94f       // always the same, so it doesn't jump when a tab has less in it
private const val NOT_THEM = 0.45f          // how faint the others' faces are

/** Everything one person takes with them, a tab for each. The faces along the top turn to someone else. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersonPage(
    member: BandMemberWithState,
    others: List<BandMemberWithState>,      // everyone going, them included
    slots: List<Slot>,
    held: PreparedFoodDetail?,
    eaten: PreparedFoodDetail?,             // what they've had already on this trip
    meals: List<PreparedFoodDetail>,
    asFed: (Plate?) -> MemberInput,
    onGive: (PreparedFoodDetail?) -> Unit,  // null puts back what they have
    onTurnTo: (memberId: String) -> Unit,
    onClose: () -> Unit,
    condition: @Composable () -> Unit
) {
    var wanted by rememberSaveable(member.memberId) { mutableStateOf(MEAL) }    // everyone starts at their meal
    val titles = listOf(MEAL) + slots.map { it.title }
    val tab = if (wanted in titles) wanted else MEAL
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = DoorRaised) {
        Column(modifier = Modifier.fillMaxHeight(PAGE_HEIGHT).padding(horizontal = SCREEN_EDGE)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(firstName(member.name), style = MaterialTheme.typography.headlineSmall)
                    Text(roleAndLevel(member), style = MaterialTheme.typography.labelMedium, color = Sage)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { others.forEach { FaceTab(it, isOpen = it == member) { onTurnTo(it.memberId) } } }
            }
            condition()
            FixedTextSize {
                TabRow(selectedTabIndex = titles.indexOf(tab), containerColor = Color.Transparent, modifier = Modifier.padding(top = 8.dp)) {
                    titles.forEach { title ->
                        Tab(selected = title == tab, onClick = { wanted = title }, selectedContentColor = Milk, unselectedContentColor = Sage) {
                            Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1, modifier = Modifier.padding(vertical = 12.dp))
                        }
                    }
                }
            }
            key(member.memberId, tab) {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 14.dp)) {
                    val slot = slots.find { it.title == tab }
                    when {
                        slot == null -> {
                            if (held == null && eaten != null) Text("Still full from the ${eaten.name}.", style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(bottom = 10.dp))
                            MealPicker(member, held, meals, asFed, onGive)
                        }
                        slot.tree != null -> SkillTreeView(slot.tree)
                        else -> SlotChoices(slot.choices)
                    }
                }
            }
        }
    }
}

@Composable
private fun FaceTab(member: BandMemberWithState, isOpen: Boolean, onOpen: () -> Unit) {
    val ring = if (isOpen) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier.alpha(NOT_THEM)
    Box(ring.clip(CircleShape).clickable(onClick = onOpen).padding(4.dp).semantics { selected = isOpen; contentDescription = firstName(member.name) }) {
        Face(member.name, member.role, size = 38.dp)
    }
}

/** A slot's choices, with the one they have marked. */
@Composable
private fun SlotChoices(choices: List<SlotChoice>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { choice ->
            Tile(isMarked = choice.isPicked, onClick = if (choice.isOpen) choice.onPick else null) {
                Text(choice.name, style = MaterialTheme.typography.titleSmall, color = if (choice.isPicked) MaterialTheme.colorScheme.primary else if (choice.isOpen) Milk else Sage)
                if (choice.text.isNotEmpty()) Text(choice.text, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
