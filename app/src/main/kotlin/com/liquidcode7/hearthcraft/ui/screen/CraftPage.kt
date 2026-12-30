package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.data.model.Craft
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.CraftDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.CraftSkill
import com.liquidcode7.hearthcraft.ui.viewmodel.CraftViewModel

private val SKILL_HEIGHT = 84.dp    // room for three lines of a name, so every row lines up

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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SkillsButton(craft: Craft, viewModel: CraftViewModel = hiltViewModel()) {
    val details by viewModel.details.collectAsState()
    val detail = details[craft] ?: return
    var isOpen by rememberSaveable(craft) { mutableStateOf(false) }
    OtherButton(onClick = { isOpen = true }) {
        Text("Skills")
        if (detail.hasSomethingToSpend) WaitingDot(Modifier.padding(start = 6.dp))
    }
    if (isOpen) ModalBottomSheet(onDismissRequest = { isOpen = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = DoorRaised) {
        CraftPage(detail, onAdd = { viewModel.addPoint(craft, it) }, onTakeBack = { viewModel.takeBack(craft) })
    }
}

@Composable
private fun CraftPage(detail: CraftDetail, onAdd: (String) -> Unit, onTakeBack: () -> Unit) {
    var pickedId by rememberSaveable(detail.craft) { mutableStateOf(detail.branches.first().skills.first().skill.id) }
    val all = detail.branches.flatMap { it.skills }
    val picked = all.first { it.skill.id == pickedId }
    Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE).padding(bottom = 16.dp)) {
        Text("${detail.craft.label} skills", style = MaterialTheme.typography.headlineMedium)
        Text(
            when (detail.pointsLeft) {
                0    -> "Every level up to 20 gives you a point. You have none to spend now."
                1    -> "You have 1 point to spend."
                else -> "You have ${detail.pointsLeft} points to spend."
            },
            style = MaterialTheme.typography.bodyMedium, color = if (detail.pointsLeft > 0) Milk else Sage
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            detail.branches.forEach { branch ->
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(branch.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 6.dp))
                    branch.skills.forEachIndexed { i, one ->
                        if (i > 0) Box(Modifier.width(2.dp).height(10.dp).background(if (one.isLocked) DoorLine else Brass))
                        SkillCell(one, isPicked = one.skill.id == pickedId, onTap = { pickedId = one.skill.id })
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        SkillWords(picked, before = all.getOrNull(all.indexOf(picked) - 1)?.skill?.name.orEmpty(), hasPoints = detail.pointsLeft > 0, onAdd = { onAdd(picked.skill.id) })
        Spacer(Modifier.height(16.dp))
        if (detail.canTakeBack) OtherButton(onClick = onTakeBack, modifier = Modifier.fillMaxWidth()) { Text("Take all these points back") }
        if (detail.canTakeBack || detail.isBackTomorrow) Text(
            if (detail.canTakeBack) "It's free, once a day." else "You took your points back today. You can do it again tomorrow.",
            style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/** Dim until the one before it has a point. Tapping it only shows what it does. */
@Composable
private fun SkillCell(one: CraftSkill, isPicked: Boolean, onTap: () -> Unit) {
    Surface(
        onClick = onTap, shape = RoundedCornerShape(10.dp), color = if (one.points > 0) Brass.copy(alpha = 0.18f) else DoorRaised,
        border = BorderStroke(if (isPicked) 2.dp else 1.dp, if (isPicked) Milk else if (one.points > 0) Brass else DoorLine),
        modifier = Modifier.fillMaxWidth().alpha(if (one.isLocked && !isPicked) SHORT_ALPHA else 1f)
    ) {
        Column(modifier = Modifier.heightIn(min = SKILL_HEIGHT).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Text(one.skill.name, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 3)
            Pips(one.points, one.most)
        }
    }
}

@Composable
private fun Pips(points: Int, most: Int) {
    Row(modifier = Modifier.semantics { contentDescription = "$points of $most points" }, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(most) { Box(Modifier.size(9.dp).background(if (it < points) Brass else DoorLine, CircleShape)) }
    }
}

/** What one point does, what two do, and the button to add one. The line they have now is bright. */
@Composable
private fun SkillWords(one: CraftSkill, before: String, hasPoints: Boolean, onAdd: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(one.skill.name, style = MaterialTheme.typography.titleMedium)
        one.skill.words.forEachIndexed { i, words ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (i == 0) "1 point" else "${i + 1} points", style = MaterialTheme.typography.labelMedium, color = Brass, modifier = Modifier.width(56.dp))
                Text(words, style = MaterialTheme.typography.bodyMedium, color = if (one.points == i + 1) Milk else Sage, modifier = Modifier.weight(1f))
            }
        }
        Button(onClick = onAdd, enabled = one.canAdd, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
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
