package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Skill
import com.liquidcode7.hearthcraft.data.model.SkillColor
import com.liquidcode7.hearthcraft.data.model.SkillHue
import com.liquidcode7.hearthcraft.data.model.SkillTree
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Possible
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage

private val ROWS = listOf(30.dp, 132.dp, 240.dp)    // how far down the middle of each circle is
private val TREE_HEIGHT = 304.dp                    // room for two lines of name under the last ones
private val CIRCLE = 44.dp
private val LAST_CIRCLE = 52.dp                     // the strongest skill on a side is the biggest

/** Someone's skills, what they've chosen, and what to do when one is learned or given up. */
internal data class OpenTree(val tree: SkillTree, val chosen: Set<String>, val points: Int, val isAtCampfire: Boolean, val onTap: (skillId: String) -> Unit)

internal val SkillHue.shown: Color get() = when (this) {
    SkillHue.RED -> Danger
    SkillHue.GREEN -> Good
    SkillHue.YELLOW -> Possible
}

internal fun skillColor(tree: SkillTree, skill: Skill): Color = tree.colors.first { skill in it.skills }.color.shown

/** What the button under the tree says. Null when there's nothing it could do. */
internal fun learnWords(open: OpenTree, skill: Skill): String? {
    if (skill.id in open.chosen) return "Give it up"
    val after = open.tree.tapped(skill.id, open.chosen, open.points)
    return when {
        skill.id !in after -> null
        (open.chosen - after).isNotEmpty() -> "Swap to this side"
        (after - open.chosen).size > 1 -> "Learn it, and what comes before it"
        else -> "Learn it"
    }
}

/** The whole tree at once. Tapping a skill says what it does, and the button underneath learns it. */
@Composable
internal fun SkillTreeView(open: OpenTree) {
    var lookingAt by rememberSaveable { mutableStateOf(open.tree.skills.lastOrNull { it.id in open.chosen }?.id ?: open.tree.skills.first().id) }
    val skill = open.tree.skills.find { it.id == lookingAt } ?: open.tree.skills.first()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Points", style = MaterialTheme.typography.titleSmall)
            PointDots(open)
        }
        FixedTextSize {
            Row(modifier = Modifier.fillMaxWidth()) {
                open.tree.colors.forEach { ColorTree(it, open.chosen, skill.id, onLook = { id -> lookingAt = id }, Modifier.weight(1f)) }
            }
        }
        AboutSkill(skill, open)
    }
}

/** A dot for each point, in the color it was spent on, or empty. */
@Composable
internal fun PointDots(open: OpenTree) {
    val spentOn = open.tree.colors.flatMap { color -> color.skills.filter { it.id in open.chosen }.map { color.color.shown } }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(open.points) {
            val color = spentOn.getOrNull(it)
            Box(Modifier.size(11.dp).border(1.dp, color ?: Sage, CircleShape).background(color ?: Color.Transparent, CircleShape))
        }
    }
}

/** One color: a first skill, and a line down each side to the two after it. */
@Composable
private fun ColorTree(color: SkillColor, chosen: Set<String>, lookingAt: String, onLook: (skillId: String) -> Unit, modifier: Modifier) {
    val shown = color.color.shown
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(color.name, style = MaterialTheme.typography.labelMedium, color = shown, textAlign = TextAlign.Center)
        BoxWithConstraints(Modifier.fillMaxWidth().height(TREE_HEIGHT).drawBehind {
            fun line(from: Offset, to: Offset, isTaken: Boolean) = drawLine(if (isTaken) shown else DoorLine, from, to, strokeWidth = (if (isTaken) 3.dp else 2.dp).toPx())
            listOf(color.left to size.width / 4, color.right to size.width * 3 / 4).forEach { (side, x) ->
                line(Offset(size.width / 2, ROWS[0].toPx()), Offset(x, ROWS[1].toPx()), side[0].id in chosen)
                line(Offset(x, ROWS[1].toPx()), Offset(x, ROWS[2].toPx()), side[1].id in chosen)
            }
        }) {
            val icons = iconsOf(color.color)
            val half = maxWidth / 2
            Circle(color.first, icons[0], shown, chosen, lookingAt, onLook, width = maxWidth, left = 0.dp, middle = ROWS[0], size = CIRCLE)
            listOf(color.left, color.right).forEachIndexed { side, skills ->
                skills.forEachIndexed { row, skill ->
                    Circle(skill, icons[side + 1], shown, chosen, lookingAt, onLook, width = half, left = half * side, middle = ROWS[row + 1], size = if (row == 1) LAST_CIRCLE else CIRCLE)
                }
            }
        }
    }
}

/** Each side means the same for everyone, so it has the same picture for everyone. */
private fun iconsOf(color: SkillHue): List<ImageVector> = when (color) {
    SkillHue.RED    -> listOf(Icons.Default.Bolt, Icons.Default.Casino, Icons.Default.Whatshot)
    SkillHue.GREEN  -> listOf(Icons.Default.Favorite, Icons.Default.Healing, Icons.Default.Shield)
    SkillHue.YELLOW -> listOf(Icons.Default.Groups, Icons.Default.WbSunny, Icons.Default.SouthEast)
}

@Composable
private fun Circle(
    skill: Skill, icon: ImageVector, color: Color, chosen: Set<String>, lookingAt: String, onLook: (skillId: String) -> Unit,
    width: Dp, left: Dp, middle: Dp, size: Dp
) {
    val isTaken = skill.id in chosen
    val isOpen = skill.id == lookingAt
    Column(Modifier.offset(x = left, y = middle - size / 2).width(width), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size).clip(CircleShape).background(if (isTaken) color else Door)
                .border(if (isOpen) 3.dp else 1.dp, if (isOpen) Milk else if (isTaken) color else DoorLine, CircleShape)
                .clickable { onLook(skill.id) }.semantics { selected = isTaken; contentDescription = skill.name }
        ) { Icon(icon, contentDescription = null, tint = if (isTaken) Door else Sage, modifier = Modifier.size(size / 2)) }
        Text(skill.name, style = MaterialTheme.typography.labelSmall, color = if (isTaken || isOpen) Milk else Sage, textAlign = TextAlign.Center, maxLines = 2,
            modifier = Modifier.padding(top = 3.dp).background(DoorRaised))    // so the lines don't run through the words
    }
}

@Composable
private fun AboutSkill(skill: Skill, open: OpenTree) {
    Tile {
        Text(skill.name, style = MaterialTheme.typography.titleSmall, color = skillColor(open.tree, skill))
        Text(skill.words, style = MaterialTheme.typography.bodyMedium)
        val words = learnWords(open, skill)
        val button = Modifier.fillMaxWidth().padding(top = 10.dp)
        if (skill.id in open.chosen) OutlinedButton(onClick = { open.onTap(skill.id) }, modifier = button) { Text(words.orEmpty()) }
        else Button(onClick = { open.onTap(skill.id) }, enabled = words != null, modifier = button) { Text(words ?: "Not enough points") }
        if (open.isAtCampfire) Text("Learning is free. Giving one up here means they get no rest at this fire.", style = MaterialTheme.typography.bodySmall, color = Risky, modifier = Modifier.padding(top = 6.dp))
    }
}
