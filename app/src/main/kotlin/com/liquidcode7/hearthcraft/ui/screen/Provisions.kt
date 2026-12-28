package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.platesLeftFor
import kotlinx.coroutines.launch

/** Everyone, their meals and whatever else they take, at home or at a campfire. They sit inside [scroll]. [condition] goes above a person's meal. */
@Composable
internal fun Provisions(members: List<BandMemberWithState>, bandViewModel: BandViewModel, scroll: ScrollState, condition: @Composable (BandMemberWithState) -> Unit = {}) {
    val memberFood by bandViewModel.memberFood.collectAsState()
    val pantry by bandViewModel.pantry.collectAsState()
    val home by bandViewModel.home.collectAsState()
    val prepared by bandViewModel.prepared.collectAsState()
    val leaves by bandViewModel.leaves.collectAsState()
    var feedingId by rememberSaveable { mutableStateOf<String?>(null) }
    val actions = remember(bandViewModel) { SlotActions(bandViewModel::pickAddIn, bandViewModel::tapSkill, bandViewModel::pickPipe, bandViewModel::pickDraught) }

    val scope = rememberCoroutineScope()
    members.forEach { member ->
        val row = remember(member.memberId) { BringIntoViewRequester() }
        // Asking for a whole screen that starts at their name puts the name at the top.
        val toTop: () -> Unit = {
            scope.launch {
                withFrameNanos { }      // their choices are laid out by then, so there's room to scroll
                row.bringIntoView(Rect(0f, 0f, 1f, scroll.viewportSize.toFloat()))
            }
        }
        val id = member.memberId
        val canGo = id in prepared.going
        PlateFor(
            modifier = Modifier.bringIntoViewRequester(row),
            member = member,
            plate = memberFood[id],
            eaten = home.trip?.meals?.get(id)?.let(bandViewModel::mealOf),
            canGo = canGo,
            choices = if (feedingId == id) platesLeftFor(id, pantry, memberFood) else null,
            asFed = { bandViewModel.asFed(member, it) },
            onOpen = { if (feedingId == id) feedingId = null else { feedingId = id; toTop() } },
            onChoose = { bandViewModel.assignFoodToMember(id, it); feedingId = null },
            condition = { condition(member) }
        )
        if (canGo) Slots(id, slotsFor(member, home, prepared, bandViewModel.addIns, bandViewModel.skills, leaves, actions), onOpen = toTop)
    }
    // Room below, so whoever is choosing stays at the top when a filter leaves only a meal or two.
    if (feedingId != null) Spacer(Modifier.height(with(LocalDensity.current) { (scroll.viewportSize / 2).toDp() }))
}

/** Someone and what they're eating. Tapping it opens the meals right underneath, with what each would do for them. */
@Composable
private fun PlateFor(
    modifier: Modifier,                     // for the row with their name
    member: BandMemberWithState,
    plate: PreparedFoodDetail?,
    eaten: PreparedFoodDetail?,             // what they've had already on this trip
    canGo: Boolean,
    choices: List<PreparedFoodDetail>?,     // null while it's closed
    asFed: (Plate?) -> MemberInput,
    onOpen: () -> Unit,
    onChoose: (PreparedFoodDetail?) -> Unit, // null puts back what they have
    condition: @Composable () -> Unit
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
            val effect = remember(member, meal) { mealWords(meal?.plate, asFed(null), asFed(meal?.plate)) }
            Provision(meal, if (plate == null && eaten != null) "$effect, from before" else effect, prompt = "Choose a meal", promptColor = MaterialTheme.colorScheme.primary, onClick = onOpen)
        }
    }
    // The full width of the panel, so the numbers have room.
    if (choices != null && canGo) MealPicker(member, plate, choices, asFed, onChoose)
}

/** A button for one thing someone is taking. It says what to do until something is chosen, then shows it. */
@Composable
private fun Provision(item: PreparedFoodDetail?, effect: String, prompt: String, promptColor: Color, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (item == null) promptColor else DoorLine),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (item == null) {
            Text(prompt, color = promptColor)
            return@OutlinedButton
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.labelLarge, color = Milk)
            Text(effect, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        GradeBadge(item.grade)
    }
}
