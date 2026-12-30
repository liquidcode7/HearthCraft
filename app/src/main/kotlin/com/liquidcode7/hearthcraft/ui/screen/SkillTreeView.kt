package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Possible
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage

// It grows from the bottom up: the first skill low on the trunk, and the strongest at the top.
internal val TREE_HEIGHT = 466.dp
private val ROWS = listOf(400.dp, 270.dp, 134.dp)   // how far down the middle of each circle is
private val TOP = 36.dp                             // and of the last one, where both sides meet
internal val COLOR_NAME = 20.dp                      // the words under each tree
internal const val SMALLEST = 0.82f                  // any shorter, and the names run into the circles
internal val CIRCLE = 46.dp
internal val LAST_CIRCLE = 56.dp
internal val TRUNK = 13.dp                           // as wide as it is at the ground. Branches get thinner
internal val BRANCH = 8.dp
internal val TWIG = 5.dp
private const val WORDS_LINES = 3                   // room for the longest, so the tree doesn't change size with every tap
internal const val GROW_MS = 450                     // how long a skill takes to fill, and its branch to light up
private val TWO_BADGE = 20.dp                       // the 2 on a circle
private val CLEARNESS = listOf(1f, 0.26f, 0.11f)     // of a skill they could learn now, one that's a step off, and any further than that
internal const val TOO_FAR = "Too far off to make out"
private val Bark = Color(0xFF5B4A36)
private val BarkLight = Color(0xFF75614A)

/** Someone's skills, what they've chosen and [found], and what to do when one is learned or given up. [lastFromLevel] is null once the last skills are open. */
internal data class OpenTree(
    val tree: SkillTree, val chosen: Set<String>, val points: Int, val lastFromLevel: Int?, val isAtCampfire: Boolean, val nextPointAt: Int? = null,
    val found: Set<String> = emptySet(), val onTap: (skillId: String) -> Unit
) {
    fun stepsOff(skillId: String): Int = tree.stepsOff(skillId, chosen, found)
    val unspent: Int get() = (points - chosen.size).coerceAtLeast(0)
}

internal val SkillHue.shown: Color get() = when (this) {
    SkillHue.RED -> Danger
    SkillHue.GREEN -> Good
    SkillHue.YELLOW -> Possible
}

internal fun skillColor(tree: SkillTree, skill: Skill): Color = tree.colors.first { skill in it.skills }.color.shown

/** The two skills that can go in the same place as this one, always in the same order. Empty when there's only one. */
internal fun choicesAt(tree: SkillTree, skillId: String): List<Skill> =
    tree.colors.flatMap { it.places }.mapNotNull { place -> place.swap?.let { listOf(place, it) } }.find { pair -> pair.any { it.id == skillId } }.orEmpty()

/** How clearly a skill can be seen, so there's something to find out. */
internal fun clearness(stepsOff: Int): Float = CLEARNESS[stepsOff.coerceAtMost(CLEARNESS.lastIndex)]

@Composable
internal fun clearing(skillId: String, stepsOff: Int): State<Float> = animateFloatAsState(clearness(stepsOff), tween(GROW_MS), label = skillId)

/** Fades each stroke by itself. Fading the whole circle at once would cut its glow off square. */
internal fun Modifier.seenAs(clearness: Float): Modifier = graphicsLayer { alpha = clearness; compositingStrategy = CompositingStrategy.ModulateAlpha }

/** What the button under the tree says. Null when there's nothing it could do. */
internal fun learnWords(open: OpenTree, skill: Skill): String? {
    if (skill.id in open.chosen) return "Give it up"
    val after = afterTapping(open, skill)
    return when {
        skill.id !in after || teachesUnseen(open, after) -> null
        open.tree.otherChoice(skill.id)?.id in open.chosen -> "Swap to this one"
        (open.chosen - after).isNotEmpty() -> "Swap to this side"
        (after - open.chosen).size > 1 -> "Learn it, and what comes before it"
        else -> "Learn it"
    }
}

/** Why it can't be learned yet. */
internal fun closedWords(open: OpenTree, skill: Skill): String {
    val isLast = open.tree.colors.any { it.last?.id == skill.id }
    return when {
        isLast && open.lastFromLevel != null -> "Opens at level ${open.lastFromLevel}"
        teachesUnseen(open, afterTapping(open, skill)) -> "Learn the one before it first"
        else -> "Not enough points"
    }
}

private fun afterTapping(open: OpenTree, skill: Skill): Set<String> = open.tree.tapped(skill.id, open.chosen, open.points, isLastOpen = open.lastFromLevel == null)

/** One tap can fill the way to a skill, but never with one they haven't seen. */
private fun teachesUnseen(open: OpenTree, after: Set<String>): Boolean = (after - open.chosen).any { open.stepsOff(it) > 0 }

/** The whole tree at once, with what the marked skill does always in view underneath. Give it a height, and the tree shrinks to fit. */
@Composable
internal fun SkillTreeView(open: OpenTree, modifier: Modifier) {
    var lookingAt by rememberSaveable { mutableStateOf(open.tree.skills.lastOrNull { it.id in open.chosen }?.id ?: open.tree.skills.first().id) }
    val skill = open.tree.skills.find { it.id == lookingAt } ?: open.tree.skills.first()
    // A place with two to choose from has one circle, so it stays marked while they look at the other one.
    val shownId = open.tree.colors.flatMap { it.asChosen(open.chosen).places }.map { it.id }.let { shown -> if (skill.id in shown) skill.id else open.tree.otherChoice(skill.id)?.id }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Points", style = MaterialTheme.typography.titleSmall)
            PointDots(open)
            Text(open.nextPointAt?.let { "Next at level $it" }.orEmpty(), style = MaterialTheme.typography.labelMedium, color = Sage, modifier = Modifier.weight(1f))
            HelpButton("Skills", SKILLS_GUIDE)
        }
        BoxWithConstraints(Modifier.weight(1f)) {
            val scale = ((maxHeight - COLOR_NAME) / TREE_HEIGHT).coerceIn(SMALLEST, 1f)
            // It only scrolls on a phone too small for the smallest tree.
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FixedTextSize {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        open.tree.colors.forEach { ColorTree(it.asChosen(open.chosen), open.chosen, shownId, stepsOff = open::stepsOff, hasTwo = { id -> choicesAt(open.tree, id).isNotEmpty() }, scale, onLook = { id -> lookingAt = id }, Modifier.weight(1f)) }
                    }
                }
            }
        }
        AboutSkill(skill, open, onLook = { lookingAt = it })
    }
}

/** Everything they've learned, in words. */
@Composable
internal fun LearnedSkills(open: OpenTree) {
    val learned = open.tree.skills.filter { it.id in open.chosen }
    if (learned.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("What they've learned", style = MaterialTheme.typography.titleSmall)
        learned.forEach { skill ->
            Column {
                Text(skill.name, style = MaterialTheme.typography.labelLarge, color = skillColor(open.tree, skill))
                Text(skill.words, style = MaterialTheme.typography.bodySmall)
            }
        }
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

/** One color, drawn as a tree. Its branches light up in that color as far as they've learned, and fade the further off they are. */
@Composable
private fun ColorTree(color: SkillColor, chosen: Set<String>, lookingAt: String?, stepsOff: (skillId: String) -> Int, hasTwo: (skillId: String) -> Boolean, scale: Float, onLook: (skillId: String) -> Unit, modifier: Modifier) {
    val rows = ROWS.map { it * scale }
    val top = TOP * scale
    val shown = color.color.shown
    val trunk = grown(color.first, chosen)
    val branches = listOf(color.left, color.right).map { side -> side.map { grown(it, chosen) } }
    val lastSkill = color.last
    val last = lastSkill?.let { grown(it, chosen) }
    val branchesSeen = listOf(color.left, color.right).map { side -> side.map { clearing(it.id, stepsOff(it.id)) } }
    val lastSeen = lastSkill?.let { clearing(it.id, stepsOff(it.id)) }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(TREE_HEIGHT * scale).drawBehind {
            val middle = size.width / 2
            val (low, fork, crown) = rows.map { it.toPx() }
            val ground = size.height
            // Roots, then the trunk up to the first skill.
            roots(shown, trunk.value)
            wood(Path().apply { moveTo(middle, ground - 6.dp.toPx()); lineTo(middle, low) }, TRUNK, shown, trunk.value)
            branches.forEachIndexed { i, skills ->
                val x = size.width * (if (i == 0) 0.25f else 0.75f)
                val out = if (i == 0) -1f else 1f
                wood(Path().apply { moveTo(middle, low); cubicTo(middle, low - (low - fork) * 0.55f, x, fork + (low - fork) * 0.5f, x, fork) }, BRANCH, shown, skills[0].value, branchesSeen[i][0].value)
                val bend = out * 9.dp.toPx()
                wood(Path().apply { moveTo(x, fork); cubicTo(x + bend, fork - (fork - crown) * 0.35f, x - bend, crown + (fork - crown) * 0.35f, x, crown) }, TWIG, shown, skills[1].value, branchesSeen[i][1].value)
                // Both sides lead to the last one, but only the side they climbed lights up.
                if (last != null && lastSeen != null) wood(Path().apply { moveTo(x, crown); quadraticTo(x, top.toPx() + 14.dp.toPx(), middle, top.toPx()) }, TWIG, shown, if (skills[1].value > 0f) last.value else 0f, minOf(lastSeen.value, branchesSeen[i][1].value))
            }
        }) {
            val icons = iconsOf(color.color)
            val half = maxWidth / 2
            Circle(color.first, icons[0], shown, trunk.value, lookingAt, seen = 1f, isClear = true, hasTwo(color.first.id), onLook, width = maxWidth, left = 0.dp, middle = rows[0], size = CIRCLE)
            listOf(color.left, color.right).forEachIndexed { side, skills ->
                skills.forEachIndexed { row, skill ->
                    Circle(skill, icons[side + 1], shown, branches[side][row].value, lookingAt, branchesSeen[side][row].value, isClear = stepsOff(skill.id) == 0, hasTwo(skill.id), onLook, width = half, left = half * side, middle = rows[row + 1], size = CIRCLE)
                }
            }
            if (lastSkill != null && last != null && lastSeen != null) Circle(lastSkill, Icons.Default.Star, shown, last.value, lookingAt, lastSeen.value, isClear = stepsOff(lastSkill.id) == 0, hasTwo(lastSkill.id), onLook, width = maxWidth, left = 0.dp, middle = top, size = LAST_CIRCLE)
        }
        Text(color.name, style = MaterialTheme.typography.labelMedium, color = shown, textAlign = TextAlign.Center)
    }
}

/** How far a skill has filled in: 1 once it's learned. */
@Composable
private fun grown(skill: Skill, chosen: Set<String>): State<Float> =
    animateFloatAsState(if (skill.id in chosen) 1f else 0f, tween(GROW_MS), label = skill.id)

internal fun DrawScope.roots(color: Color, lit: Float) {
    val middle = size.width / 2
    val ground = size.height
    for (side in listOf(-1f, 1f)) wood(Path().apply { moveTo(middle, ground - 26.dp.toPx()); quadraticTo(middle + side * 3.dp.toPx(), ground - 6.dp.toPx(), middle + side * 20.dp.toPx(), ground - 2.dp.toPx()) }, BRANCH, color, lit)
}

/** A piece of the tree, with the color climbing it as far as [lit]. [seen] is how clearly it shows. */
internal fun DrawScope.wood(path: Path, width: Dp, color: Color, lit: Float, seen: Float = 1f) {
    fun stroke(share: Float) = Stroke(width.toPx() * share, cap = StrokeCap.Round)
    drawPath(path, Bark, alpha = seen, style = stroke(1f))
    drawPath(path, BarkLight, alpha = seen, style = stroke(0.35f))
    if (lit <= 0f) return
    val measure = PathMeasure().apply { setPath(path, false) }
    val climbed = Path().also { measure.getSegment(0f, measure.length * lit, it, true) }
    drawPath(climbed, color, alpha = 0.25f * seen, style = stroke(2.2f))
    drawPath(climbed, color, alpha = seen, style = stroke(0.6f))
}

/** Each side means the same for everyone, so it has the same picture for everyone. */
private fun iconsOf(color: SkillHue): List<ImageVector> = when (color) {
    SkillHue.RED    -> listOf(Icons.Default.Bolt, Icons.Default.Casino, Icons.Default.Whatshot)
    SkillHue.GREEN  -> listOf(Icons.Default.Favorite, Icons.Default.Healing, Icons.Default.Shield)
    SkillHue.YELLOW -> listOf(Icons.Default.Groups, Icons.Default.WbSunny, Icons.Default.SouthEast)
}

/** The picture a skill has on its tree. */
internal fun iconOf(tree: SkillTree, skill: Skill): ImageVector? {
    val color = tree.colors.find { skill in it.skills } ?: return null
    val icons = iconsOf(color.color)
    fun List<Skill>.has() = any { it.id == skill.id || it.swap?.id == skill.id }
    return when {
        listOf(color.first).has() -> icons[0]
        color.left.has() -> icons[1]
        color.right.has() -> icons[2]
        else -> Icons.Default.Star
    }
}

/** A skill. Learning it fills the circle from the middle and gives it a glow. A 2 on it means there are two to choose from. One that isn't clear yet has no name. */
@Composable
private fun Circle(
    skill: Skill, icon: ImageVector, color: Color, filled: Float, lookingAt: String?, seen: Float, isClear: Boolean, hasTwo: Boolean, onLook: (skillId: String) -> Unit,
    width: Dp, left: Dp, middle: Dp, size: Dp
) {
    val isOpen = skill.id == lookingAt
    val isTaken = filled > 0.5f
    val bright = lerp(color, Color.White, 0.25f)
    Column(Modifier.offset(x = left, y = middle - size / 2).width(width), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(size).seenAs(seen).drawBehind {
                    val radius = this.size.minDimension / 2
                    if (filled > 0f) drawCircle(Brush.radialGradient(0.6f to color.copy(alpha = 0.55f * filled), 1f to Color.Transparent, radius = radius * 1.5f), radius * 1.5f)
                    drawCircle(Door)
                    if (filled > 0f) drawCircle(Brush.radialGradient(0f to bright, 1f to color, radius = radius), radius * filled)
                    drawCircle(if (isOpen) Milk else lerp(color.copy(alpha = 0.5f), bright, filled), radius - 1.dp.toPx(), style = Stroke((if (isOpen) 3.dp else 2.dp).toPx()))
                }.clip(CircleShape).clickable { onLook(skill.id) }.semantics { selected = isTaken; contentDescription = if (!isClear) TOO_FAR else if (hasTwo) "${skill.name}, one of two to choose from" else skill.name }
            ) { Icon(icon, contentDescription = null, tint = if (isTaken) Door else color.copy(alpha = 0.8f), modifier = Modifier.size(size / 2)) }
            if (hasTwo && isClear) Text(
                "2", style = MaterialTheme.typography.labelMedium, color = Door, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp).size(TWO_BADGE).border(2.dp, Door, CircleShape).padding(1.dp).background(Brass, CircleShape)
            )
        }
        if (isClear) Text(
            skill.name, style = MaterialTheme.typography.labelSmall, color = if (isTaken || isOpen) Milk else Sage, textAlign = TextAlign.Center, maxLines = 2,
            modifier = Modifier.padding(top = 4.dp).background(DoorRaised, RoundedCornerShape(4.dp)).padding(horizontal = 2.dp)    // so the wood doesn't run through the words
        )
    }
}

/** One of two skills for the same place. Tapping it only shows what it does. */
@Composable
private fun ChoiceButton(skill: Skill, isShown: Boolean, color: Color, onLook: () -> Unit, modifier: Modifier) =
    OutlinedButton(
        onClick = onLook, modifier = modifier.semantics { selected = isShown }, contentPadding = PaddingValues(horizontal = 8.dp),
        border = BorderStroke(if (isShown) 2.dp else 1.dp, if (isShown) color else Sage.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isShown) color.copy(alpha = 0.18f) else Color.Transparent, contentColor = if (isShown) color else Milk)
    ) { Text(skill.name, maxLines = 1) }

/** What's under the trees while they look at a skill that isn't clear yet. */
@Composable
internal fun TooFar(color: Color, words: String, lines: Int) = Tile {
    Text(TOO_FAR, style = MaterialTheme.typography.titleSmall, color = color)
    Text(words, style = MaterialTheme.typography.bodyMedium, color = Sage, minLines = lines)
    Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("Not yet") }
}

@Composable
private fun AboutSkill(skill: Skill, open: OpenTree, onLook: (skillId: String) -> Unit) {
    if (open.stepsOff(skill.id) > 0) return TooFar(skillColor(open.tree, skill), "Learn the one before it first.", WORDS_LINES)
    val choices = choicesAt(open.tree, skill.id)
    Tile {
        if (choices.isEmpty()) Text(skill.name, style = MaterialTheme.typography.titleSmall, color = skillColor(open.tree, skill))
        else {
            Text("Two skills fit here. Choose one.", style = MaterialTheme.typography.bodySmall, color = Sage)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                choices.forEach { ChoiceButton(it, isShown = it.id == skill.id, skillColor(open.tree, it), onLook = { onLook(it.id) }, Modifier.weight(1f)) }
            }
        }
        Text(skill.words, style = MaterialTheme.typography.bodyMedium, minLines = WORDS_LINES)
        val words = learnWords(open, skill)
        val button = Modifier.fillMaxWidth().padding(top = 10.dp)
        if (skill.id in open.chosen) OutlinedButton(onClick = { open.onTap(skill.id) }, modifier = button) { Text(words.orEmpty()) }
        else Button(onClick = { open.onTap(skill.id) }, enabled = words != null, modifier = button) { Text(words ?: closedWords(open, skill)) }
        if (open.isAtCampfire) Text("Learning is free. Giving one up here means they get no rest at this fire.", style = MaterialTheme.typography.bodySmall, color = Risky, modifier = Modifier.padding(top = 6.dp))
    }
}
