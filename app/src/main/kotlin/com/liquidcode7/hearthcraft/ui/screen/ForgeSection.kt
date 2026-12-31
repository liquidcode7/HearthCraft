package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.Gear
import com.liquidcode7.hearthcraft.data.model.GearRules
import com.liquidcode7.hearthcraft.data.model.GearSlot
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Heat
import com.liquidcode7.hearthcraft.data.model.SmithMove
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Possible
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.theme.Sure
import com.liquidcode7.hearthcraft.ui.viewmodel.AtTheAnvil
import com.liquidcode7.hearthcraft.ui.viewmodel.ForgeState
import com.liquidcode7.hearthcraft.ui.viewmodel.ForgeViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PatternDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.SmithMeal
import com.liquidcode7.hearthcraft.ui.viewmodel.wordsFor

private const val FULL = 100f

/** Making things, once the smith will. It's the rest of the forge's page. */
@Composable
internal fun ForgeSection(viewModel: ForgeViewModel = hiltViewModel()) {
    val forge = viewModel.forge.collectAsState().value ?: return
    val made by viewModel.made.collectAsState()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var isWorking by rememberSaveable { mutableStateOf(false) }

    SmithingLevel(forge)
    forge.atAnvil?.let { piece ->
        Tile(isMarked = true) {
            Text("On the anvil", style = MaterialTheme.typography.labelMedium, color = Sage)
            Text(piece.pattern.name, style = MaterialTheme.typography.titleMedium)
            Button(onClick = { isWorking = true }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("Go on with it") }
        }
    }
    GearSlot.entries.forEach { slot ->
        val here = forge.patterns.filter { it.pattern.slot == slot }
        if (here.isNotEmpty()) {
            SectionHeading(if (slot == GearSlot.ARMOR) "Armor" else "Cloaks")
            here.forEach { PatternTile(it, viewModel.gear) { openId = it.pattern.id } }
        }
    }
    forge.patterns.find { it.pattern.id == openId }?.let { open ->
        PatternPage(
            open, forge, viewModel.gear, onClose = { openId = null },
            onStart = { viewModel.start(open.pattern, it); openId = null; isWorking = true },
            onQuick = { viewModel.makeQuickly(open.pattern, it); openId = null }
        )
    }
    if (isWorking) forge.atAnvil?.let { AnvilPage(it, viewModel, onClose = { isWorking = false }) }
    made?.let { MadeDialog(it, viewModel.gear, onDone = { isWorking = false; viewModel.madeSeen() }) }
}

@Composable
private fun SmithingLevel(forge: ForgeState) = Column {
    Row(Modifier.fillMaxWidth()) {
        Text("Smithing level ${forge.level.level}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Text(if (forge.level.needed == 0) "Nothing left to learn" else "XP ${forge.level.earned} / ${forge.level.needed}", style = MaterialTheme.typography.labelMedium, color = Sage)
    }
    Bar(if (forge.level.needed == 0) 1f else forge.level.earned.toFloat() / forge.level.needed, Good, Modifier.fillMaxWidth().padding(top = 6.dp))
}

@Composable
private fun PatternTile(detail: PatternDetail, gear: GearRules, onOpen: () -> Unit) {
    val pattern = detail.pattern
    Tile(onClick = if (detail.isOpen) onOpen else null) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GearPicture(pattern.id, 52.dp, isDim = !detail.isOpen)
            Column(Modifier.weight(1f)) {
                Text(pattern.name, style = MaterialTheme.typography.titleSmall, color = if (detail.isOpen) Milk else Sage)
                if (detail.isOpen) gear.wordsFor(pattern, null).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Sage) }
                else Text("Opens at smithing level ${pattern.level}", style = MaterialTheme.typography.bodySmall, color = Sage)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PatternPage(detail: PatternDetail, forge: ForgeState, gear: GearRules, onClose: () -> Unit, onStart: (SmithMeal) -> Unit, onQuick: (SmithMeal) -> Unit) {
    val pattern = detail.pattern
    var grade by rememberSaveable(pattern.id) { mutableStateOf<Int?>(null) }
    val meal = forge.meals.find { it.meal.grade == grade } ?: forge.meals.firstOrNull()
    val canStart = detail.canPay && meal != null && forge.atAnvil == null
    FullPage(onClose, beside = { Text(pattern.name, style = MaterialTheme.typography.titleLarge) }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GearPicture(pattern.id, 96.dp)
                Text(pattern.text, style = MaterialTheme.typography.bodyMedium)
            }
            gear.wordsFor(pattern, null).forEach { Text(it, style = MaterialTheme.typography.labelLarge) }
            Tile {
                Cost("Gold", "${pattern.gold}", detail.hasGold)
                detail.lines.forEach { Cost(it.id, "${it.have} of ${it.need}", it.isEnough) }
            }
            Text("What will the smith eat?", style = MaterialTheme.typography.titleSmall)
            if (forge.meals.isEmpty()) Text("You have no spare meals. The smith won't start hungry.", style = MaterialTheme.typography.bodyMedium, color = Danger)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                forge.meals.forEach { one -> FilterChip(selected = one == meal, onClick = { grade = one.meal.grade }, label = { Text("${Grade.fromOrdinal(one.meal.grade).displayName}: ${one.moves} moves") }) }
            }
            if (meal != null) Text("You'd give: ${meal.meal.name}", style = MaterialTheme.typography.bodySmall, color = Sage)
            if (forge.atAnvil != null) Text("There's something on the anvil already.", style = MaterialTheme.typography.bodyMedium, color = Danger)
        }
        Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { meal?.let(onStart) }, enabled = canStart, modifier = Modifier.fillMaxWidth()) { Text("Start work") }
            if (detail.canBeQuick) OtherButton(onClick = { meal?.let(onQuick) }, enabled = canStart, modifier = Modifier.fillMaxWidth()) { Text("Make a Fine one right away") }
        }
    }
}

@Composable
private fun Cost(name: String, amount: String, isEnough: Boolean) = Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
    Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Text(amount, style = MaterialTheme.typography.labelLarge, color = if (isEnough) Milk else Danger)
}

private fun wordsOf(heat: Heat): Pair<String, Color> = when (heat) {
    Heat.GLOWING -> "Glowing" to Risky
    Heat.WARM    -> "Warm" to Possible
    Heat.COOLING -> "Cooling" to Sure
}

/** Working a piece. Everything's saved after each move, so leaving is safe. */
@Composable
private fun AnvilPage(at: AtTheAnvil, viewModel: ForgeViewModel, onClose: () -> Unit) = FullPage(onClose, beside = {
    Text(at.pattern.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
    HelpButton("At the anvil", viewModel.rules.guide)
}) {
    val (heat, color) = wordsOf(at.now.heat)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val scene = ImageBitmap.imageResource(R.drawable.riv_anvil)
        Box(Modifier.fillMaxWidth().aspectRatio(scene.width.toFloat() / scene.height).clip(RoundedCornerShape(8.dp)), contentAlignment = Alignment.BottomCenter) {
            Image(scene, contentDescription = null, modifier = Modifier.fillMaxWidth().fillMaxHeight(), filterQuality = FilterQuality.None)
            Text(heat, style = MaterialTheme.typography.titleLarge, color = color, modifier = Modifier.padding(bottom = 10.dp).background(Door.copy(alpha = 0.85f), RoundedCornerShape(8.dp)).padding(horizontal = 16.dp, vertical = 4.dp))
        }
        WorkBar("Finished", at.now.finished, Risky)
        WorkBar("Quality", at.now.quality, Sure, marks = viewModel.rules.grades)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (at.now.movesLeft == 1) "1 move left" else "${at.now.movesLeft} moves left", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            repeat(at.piece.moves) { i -> Box(Modifier.size(10.dp).clip(CircleShape).background(if (i < at.now.movesLeft) Brass else DoorLine)) }
        }
        if (at.now.isSteady) Text("Steady: the next move does twice as much.", style = MaterialTheme.typography.labelLarge, color = Good)
        at.moves.forEach { (move, canDo) -> MoveButton(move, canDo, viewModel) }
    }
}

@Composable
private fun WorkBar(name: String, amount: Float, color: Color, marks: List<Int> = emptyList()) {
    val filled by animateFloatAsState(amount / FULL, label = name)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text("${amount.toInt()}", style = MaterialTheme.typography.labelLarge)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            Bar(filled, color, Modifier.fillMaxWidth(), height = 16.dp)
            marks.forEach { Box(Modifier.offset(x = maxWidth * (it / FULL)).width(2.dp).height(16.dp).background(Door)) }
        }
        if (marks.isNotEmpty()) BoxWithConstraints(Modifier.fillMaxWidth()) {
            FixedTextSize {
                marks.zip(Grade.entries.drop(1)).forEach { (at, grade) ->
                    Text(grade.displayName, style = MaterialTheme.typography.labelSmall, color = Sage, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.offset(x = maxWidth * (at / FULL) - 30.dp).width(60.dp))
                }
            }
        }
    }
}

@Composable
private fun MoveButton(move: SmithMove, canDo: Boolean, viewModel: ForgeViewModel) {
    val words = viewModel.rules.moves.getValue(move)
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).border(1.dp, if (canDo) Brass else DoorLine, shape).clickable(enabled = canDo) { viewModel.work(move) }.padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(words.name, style = MaterialTheme.typography.titleSmall, color = if (canDo) Brass else Sage)
        Text(words.text, style = MaterialTheme.typography.bodySmall, color = if (canDo) Milk else Sage)
    }
}

@Composable
private fun MadeDialog(made: Gear, gear: GearRules, onDone: () -> Unit) {
    val pattern = gear.pattern(made.pattern) ?: return
    val grade = Grade.fromOrdinal(made.grade)
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("${grade.displayName} ${pattern.name.replaceFirstChar(Char::uppercase)}") },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GearPicture(pattern.id, 112.dp)
                gear.wordsFor(pattern, grade).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
                Text("Someone can put it on from the Company page.", style = MaterialTheme.typography.bodySmall, color = Sage, textAlign = TextAlign.Center)
            }
        },
        confirmButton = { Button(onClick = onDone) { Text("Done") } }
    )
}

@Composable
internal fun GearPicture(patternId: String, size: Dp, isDim: Boolean = false) = Image(
    ImageBitmap.imageResource(gearPicture(patternId)), contentDescription = null, modifier = Modifier.size(size), alpha = if (isDim) 0.35f else 1f, filterQuality = FilterQuality.None
)

@DrawableRes
private fun gearPicture(patternId: String): Int = when (patternId) {
    "mountain_armor" -> R.drawable.gear_mountain_armor
    "mountain_cloak" -> R.drawable.gear_mountain_cloak
    "river_armor"    -> R.drawable.gear_river_armor
    "river_cloak"    -> R.drawable.gear_river_cloak
    "wood_armor"     -> R.drawable.gear_wood_armor
    "wood_cloak"     -> R.drawable.gear_wood_cloak
    "forge_armor"    -> R.drawable.gear_forge_armor
    "forge_cloak"    -> R.drawable.gear_forge_cloak
    else -> error("No picture for $patternId")
}
