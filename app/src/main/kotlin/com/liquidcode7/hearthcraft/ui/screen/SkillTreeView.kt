package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Skill
import com.liquidcode7.hearthcraft.data.model.SkillColor
import com.liquidcode7.hearthcraft.data.model.SkillHue
import com.liquidcode7.hearthcraft.data.model.SkillTree
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Possible
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage

private const val TAKEN_TINT = 0.22f    // enough to see at a glance, and still easy to read on

/** Someone's skills, what they've chosen, and what to do when one is tapped. */
internal data class OpenTree(val tree: SkillTree, val chosen: Set<String>, val points: Int, val isAtCampfire: Boolean, val onTap: (skillId: String) -> Unit)

internal val SkillHue.shown: Color get() = when (this) {
    SkillHue.RED -> Danger
    SkillHue.GREEN -> Good
    SkillHue.YELLOW -> Possible
}

internal fun skillColor(tree: SkillTree, skill: Skill): Color = tree.colors.first { skill in it.skills }.color.shown

@Composable
internal fun SkillTreeView(open: OpenTree) {
    Column(modifier = Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Points", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(end = 4.dp))
            val spentOn = open.tree.colors.flatMap { color -> color.skills.filter { it.id in open.chosen }.map { color.color.shown } }
            repeat(open.points) { Dot(spentOn.getOrNull(it)) }
        }
        if (open.isAtCampfire) Text("Adding a skill is free. Giving one up here means they get no rest at this fire.", style = MaterialTheme.typography.bodySmall, color = Risky)
        open.tree.colors.forEach { ColorBranches(it, open) }
    }
}

/** Filled in the color it was spent on, or empty. */
@Composable
private fun Dot(color: Color?) {
    Box(Modifier.size(12.dp).border(1.dp, color ?: Sage, CircleShape).background(color ?: Color.Transparent, CircleShape))
}

/** The first skill across the top, and the two sides underneath it. */
@Composable
private fun ColorBranches(color: SkillColor, open: OpenTree) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(color.name, style = MaterialTheme.typography.titleSmall, color = color.color.shown)
        SkillButton(color.first, color.color.shown, open, isClosed = false, Modifier.fillMaxWidth())
        color.left.zip(color.right).forEach { (left, right) ->
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SkillButton(left, color.color.shown, open, isClosed = color.right.any { it.id in open.chosen }, Modifier.weight(1f).fillMaxHeight())
                SkillButton(right, color.color.shown, open, isClosed = color.left.any { it.id in open.chosen }, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

/** [isClosed] is for the side they didn't take. Tapping it still works, and swaps over. */
@Composable
private fun SkillButton(skill: Skill, color: Color, open: OpenTree, isClosed: Boolean, modifier: Modifier) {
    val isTaken = skill.id in open.chosen
    Surface(
        onClick = { open.onTap(skill.id) },
        modifier = modifier.semantics { selected = isTaken },
        shape = RoundedCornerShape(10.dp),
        color = if (isTaken) color.copy(alpha = TAKEN_TINT) else Color.Transparent,
        border = BorderStroke(1.dp, if (isTaken) color else DoorLine)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(skill.name, style = MaterialTheme.typography.labelLarge, color = if (isTaken) color else if (isClosed) Sage else Milk)
            Text(skill.words, style = MaterialTheme.typography.bodySmall, color = if (isTaken) Milk else Sage)
        }
    }
}
