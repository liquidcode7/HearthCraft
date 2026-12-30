package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.Craft
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.CraftDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.CraftSkill
import com.liquidcode7.hearthcraft.ui.viewmodel.CraftViewModel

private const val WORDS_LINES = 2       // room for most of them, so the trees don't change size with every tap

/** How good they are at [craft], with the way to its skills beside it. */
@Composable
internal fun CraftBar(craft: Craft, viewModel: CraftViewModel = hiltViewModel()) {
    val details by viewModel.details.collectAsState()
    val level = details[craft]?.level ?: return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SkillBar(craft.label, level.level, level.earned, level.needed, Modifier.weight(1f))
        SkillsButton(craft, viewModel)
    }
}

/** Opens the skills. A dot says there's a point to spend. */
@Composable
internal fun SkillsButton(craft: Craft, viewModel: CraftViewModel = hiltViewModel()) {
    val details by viewModel.details.collectAsState()
    val detail = details[craft] ?: return
    var isOpen by rememberSaveable(craft) { mutableStateOf(false) }
    OtherButton(onClick = { isOpen = true }) {
        Text("Skills")
        if (detail.hasSomethingToSpend) WaitingDot(Modifier.padding(start = 6.dp))
    }
    if (isOpen) FullPage(onClose = { isOpen = false }, color = DoorRaised) {
        CraftPage(detail, onBack = { isOpen = false }, onAdd = { viewModel.addPoint(craft, it) }, onTakeBack = { viewModel.takeBack(craft) })
    }
}

/** The three trees, with what the marked skill does always in view underneath. */
@Composable
private fun CraftPage(detail: CraftDetail, onBack: () -> Unit, onAdd: (String) -> Unit, onTakeBack: () -> Unit) {
    var pickedId by rememberSaveable(detail.craft) { mutableStateOf(detail.branches.first().skills.first().skill.id) }
    val branch = detail.branches.first { it.skills.any { one -> one.skill.id == pickedId } }
    val at = branch.skills.indexOfFirst { it.skill.id == pickedId }
    Row(modifier = Modifier.padding(start = 6.dp, end = SCREEN_EDGE, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        BackArrow(onBack)
        Column {
            Text("${detail.craft.label} skills", style = MaterialTheme.typography.headlineMedium)
            Text(
                when (detail.pointsLeft) {
                    0    -> "Every level up to 20 gives you a point. You have none to spend now."
                    1    -> "You have 1 point to spend."
                    else -> "You have ${detail.pointsLeft} points to spend."
                },
                style = MaterialTheme.typography.bodyMedium, color = if (detail.pointsLeft > 0) Milk else Sage
            )
        }
    }
    Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE).padding(top = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val scale = ((maxHeight - COLOR_NAME) / TREE_HEIGHT).coerceIn(SMALLEST, 1f)
            // It only scrolls on a phone too small for the smallest tree.
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FixedTextSize { Row { detail.branches.forEach { CraftTree(it, pickedId, scale, onLook = { id -> pickedId = id }, Modifier.weight(1f)) } } }
            }
        }
        SkillWords(branch.skills[at], branchColor(branch.name), before = branch.skills.getOrNull(at - 1)?.skill?.name.orEmpty(), hasPoints = detail.pointsLeft > 0, onAdd = { onAdd(pickedId) })
        if (detail.canTakeBack) TextButton(onClick = onTakeBack, modifier = Modifier.fillMaxWidth()) { Text("Take all these points back. It's free, once a day.") }
        if (detail.isBackTomorrow) Text("You took your points back today. You can do it again tomorrow.", style = MaterialTheme.typography.bodySmall, color = Sage, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** What one point does, what two do, and the button to add one. The line they have now is bright. */
@Composable
private fun SkillWords(one: CraftSkill, color: Color, before: String, hasPoints: Boolean, onAdd: () -> Unit) {
    if (one.isSecret) return TooFar(color, "Put a point in the one before it first.", 2 * WORDS_LINES)
    Tile {
        Text(one.skill.name, style = MaterialTheme.typography.titleSmall, color = color)
        one.skill.words.forEachIndexed { i, words ->
            val isNow = one.points == i + 1
            Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (i == 0) "1 point" else "${i + 1} points", style = MaterialTheme.typography.labelMedium, color = if (isNow) color else Sage, modifier = Modifier.width(56.dp))
                Text(words, style = MaterialTheme.typography.bodyMedium, color = if (isNow || one.points == 0) Milk else Sage, minLines = WORDS_LINES, modifier = Modifier.weight(1f))
            }
        }
        Button(onClick = onAdd, enabled = one.canAdd, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(
                when {
                    one.points == one.most -> "That's as far as it goes"
                    one.isLocked -> "Put a point in $before first"
                    !hasPoints -> "No points to spend"
                    else -> "Add a point"
                }
            )
        }
    }
}
