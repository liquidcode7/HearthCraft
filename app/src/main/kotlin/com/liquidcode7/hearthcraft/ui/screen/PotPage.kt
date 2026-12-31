package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.leadOf
import com.liquidcode7.hearthcraft.data.model.isPair
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.Pipe
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.KitchenViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PotExtras
import com.liquidcode7.hearthcraft.ui.viewmodel.PotState
import com.liquidcode7.hearthcraft.ui.viewmodel.ShelfExtra
import kotlin.math.roundToInt

/** Where the two extras sit, as parts of the picture's width and height. That's where the stew is in it. */
private val SPOTS = listOf(0.395f to 0.41f, 0.595f to 0.41f)
private const val SPOT_SIZE = 0.2f          // of the picture's width
private const val DROP_FROM = 3.4f          // how many times its own height an extra falls
private const val DROP_MS = 420
private const val RIPPLE_MS = 550
private const val SHELF_COLUMNS = 3
private val DOES_HEIGHT = 72.dp             // room for the longest words, so the shelf doesn't jump when they change

/** Each extra's picture. They were made with PixelLab, which lets us use and share them. */
@DrawableRes
internal fun extraPicture(id: String): Int? = when (id) {
    "dark_honey"     -> R.drawable.extra_dark_honey
    "hot_mustard"    -> R.drawable.extra_hot_mustard
    "marrow_bone"    -> R.drawable.extra_marrow_bone
    "rosehips"       -> R.drawable.extra_rosehips
    "smoked_bacon"   -> R.drawable.extra_smoked_bacon
    "smoked_venison" -> R.drawable.extra_smoked_venison
    else             -> null
}

/** Which extra is in which spot. One that's in already stays put, and a new one takes the first empty spot. */
internal fun spotsFor(before: List<String?>, picked: List<String>): List<String?> {
    val staying = before.map { id -> id.takeIf { it in picked } }
    return (picked - staying.filterNotNull().toSet()).fold(staying) { spots, id ->
        val free = spots.indexOf(null)
        if (free < 0) spots else spots.mapIndexed { i, now -> if (i == free) id else now }
    }
}

/** One dish's own page: the pot over the fire, what goes in it, how to cook it, then the button. */
@Composable
internal fun PotPage(pot: PotState, viewModel: KitchenViewModel, isWalking: Boolean, hasFreeFire: Boolean, onFind: (Place, String) -> Unit) {
    val extras by viewModel.extras.collectAsState()
    FullPage(onClose = viewModel::close) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            PotPicture(pot, extras, onTap = viewModel::tapExtra, onBack = viewModel::close)
            PotChoices(pot, extras, viewModel, onFind)
        }
        CookButton(pot, pot.servings, isWalking, hasFreeFire, onCook = { viewModel.startCooking() })
    }
}

@Composable
private fun PotPicture(pot: PotState, extras: PotExtras?, onTap: (String) -> Unit, onBack: () -> Unit) {
    val picture = ImageBitmap.imageResource(R.drawable.cooking_pot)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().aspectRatio(picture.width.toFloat() / picture.height).clipToBounds()) {
        Image(picture, contentDescription = null, contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None, modifier = Modifier.fillMaxSize())
        // Fades into the page at the bottom, and keeps the name easy to read at the top.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Door, 0.14f to Door.copy(alpha = 0.8f), 0.3f to Color.Transparent, 0.78f to Color.Transparent, 1f to Door)))
        if (extras != null) Spots(extras, width = maxWidth, height = maxHeight, onTap)
        Row(modifier = Modifier.padding(start = 6.dp, end = SCREEN_EDGE, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onBack)
            Column {
                Text(pot.entry.dish.name, style = MaterialTheme.typography.headlineMedium)
                Text(pot.entry.effect, style = MaterialTheme.typography.labelMedium, color = Milk)
            }
        }
    }
}

@Composable
private fun Spots(extras: PotExtras, width: Dp, height: Dp, onTap: (String) -> Unit) {
    val picked = extras.offered.filter { it.isPicked }.map { it.addIn }
    var spots by remember { mutableStateOf(listOf<String?>(null, null)) }
    val now = spotsFor(spots, picked.map { it.id })
    SideEffect { spots = now }
    val size = width * SPOT_SIZE
    now.forEachIndexed { i, id ->
        val (x, y) = SPOTS[i]
        Box(modifier = Modifier.offset(width * x - size / 2, height * y - size / 2).size(size), contentAlignment = Alignment.Center) {
            val extra = picked.find { it.id == id }
            if (extra == null) EmptySpot() else key(id) { Dropped(extra, size, onTap = { onTap(extra.id) }) }
        }
    }
}

@Composable
private fun EmptySpot() {
    Canvas(Modifier.fillMaxSize()) {
        val line = 2.dp.toPx()
        drawCircle(Color.Black.copy(alpha = 0.35f))
        drawCircle(Milk.copy(alpha = 0.8f), radius = this.size.minDimension / 2 - line, style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
    }
    Text("+", style = MaterialTheme.typography.titleLarge, color = Milk)
}

/** Falls into the stew and leaves a ripple. Tapping it takes it out. */
@Composable
private fun Dropped(extra: AddIn, size: Dp, onTap: () -> Unit) {
    val fall = remember { Animatable(0f) }
    val ripple = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fall.animateTo(1f, tween(DROP_MS, easing = FastOutLinearInEasing))
        ripple.animateTo(1f, tween(RIPPLE_MS))
    }
    Canvas(Modifier.fillMaxSize()) {
        if (ripple.value == 0f || ripple.value == 1f) return@Canvas
        val wide = this.size.width * (0.5f + ripple.value)
        val tall = wide * 0.45f
        drawOval(Brass.copy(alpha = 1f - ripple.value), topLeft = Offset(center.x - wide / 2, center.y - tall / 2), size = Size(wide, tall), style = Stroke(2.dp.toPx()))
    }
    ExtraPicture(extra, "Take the ${extra.name.lowercase()} out", Modifier.fillMaxSize().offset { IntOffset(0, (-(1f - fall.value) * DROP_FROM * size.toPx()).roundToInt()) }.clickable(onClick = onTap))
}

@Composable
private fun ExtraPicture(extra: AddIn, description: String?, modifier: Modifier) {
    val picture = extraPicture(extra.id) ?: return
    Image(ImageBitmap.imageResource(picture), contentDescription = description, filterQuality = FilterQuality.None, modifier = modifier)
}

@Composable
private fun PotChoices(pot: PotState, extras: PotExtras?, viewModel: KitchenViewModel, onFind: (Place, String) -> Unit) {
    val sources by viewModel.sources.collectAsState()
    val pipes by viewModel.pipes.collectAsState()
    val pipe by viewModel.pickedPipe.collectAsState()
    Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE)) {
        UnderThePot(pot.entry.dish.description, extras)
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
            pot.lines.forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("${line.need} ${viewModel.ingredientName(line.id)}", style = MaterialTheme.typography.bodyMedium)
                    Text("of ${line.have}", style = MaterialTheme.typography.bodyMedium, color = if (line.isEnough) Sage else Danger)
                }
            }
        }
        pot.lines.forEach { line ->
            sources[line.id]?.let { source ->
                if (source.button.isEmpty()) Text(source.words, style = MaterialTheme.typography.bodySmall, color = Sage)
                else Missing(source.words, source.button, onGet = { onFind(Place.MAP, line.id) })
            }
        }
        Beside(pot.entry.dish, viewModel)
        if (extras != null) Shelf(extras.offered, viewModel::tapExtra)
        Spacer(Modifier.height(16.dp))
        Heading("How will you cook it?")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CareChip("Quickly, ${pot.quickMinutes} min", isPicked = !pot.withCare) { viewModel.chooseCare(false) }
            CareChip("With care, ${pot.carefulMinutes} min", isPicked = pot.withCare) { viewModel.chooseCare(true) }
        }
        if (pot.withCare && pot.aleFaster > 0) Text("Your ale on tap takes ${pot.aleFaster}% off.", style = MaterialTheme.typography.bodySmall, color = Milk)
        if (pot.canBeBig) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CareChip("One batch", isPicked = pot.pots == 1) { viewModel.chooseSize(isBig = false) }
            CareChip("A double batch", isPicked = pot.pots > 1) { viewModel.chooseSize(isBig = true) }
        }
        XpNote(pot)
        PipeChoice(pipes, pipe, viewModel::choosePipe)
        Spacer(Modifier.height(8.dp))
        SkillMeter(pot, care = viewModel.rules.care, kitchen = viewModel.rules.kitchen)
        Spacer(Modifier.height(8.dp))
    }
}

/** Another dish in the same pot. Not there at all until Rivendell's cook has shown them. */
@Composable
private fun Beside(dish: Recipe, viewModel: KitchenViewModel) {
    val offered by viewModel.beside.collectAsState()
    if (offered.isEmpty()) return
    Spacer(Modifier.height(16.dp))
    Heading("Another dish in the same pot?")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CareChip("Just this", isPicked = !dish.isPair) { viewModel.chooseBeside(leadOf(dish.id)) }
        offered.forEach { two -> CareChip("With ${two.name.substringAfter(" with ").lowercase()}", isPicked = two.id == dish.id) { viewModel.chooseBeside(two.id) } }
    }
}

/** What the extras in the pot do. Until there are any, it's about the dish. */
@Composable
private fun UnderThePot(description: String, extras: PotExtras?) {
    val does = extras?.does
    Column(modifier = Modifier.fillMaxWidth().heightIn(min = DOES_HEIGHT).padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (does != null) Text(does.name, style = MaterialTheme.typography.titleMedium, color = Brass, textAlign = TextAlign.Center)
        Text(
            when {
                does == null -> description
                extras.isUntried -> "? You haven't cooked these together yet."
                else -> does.text
            },
            style = MaterialTheme.typography.bodyMedium, color = Milk, textAlign = TextAlign.Center
        )
        if (extras != null && does == null) Text("Drop in one or two extras, and the whole batch gets them.", style = MaterialTheme.typography.bodySmall, color = Sage, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Shelf(offered: List<ShelfExtra>, onTap: (String) -> Unit) {
    Spacer(Modifier.height(16.dp))
    Heading("Your spice shelf")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        offered.chunked(SHELF_COLUMNS).forEach { row ->
            Row(modifier = Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { ShelfCell(it, Modifier.weight(1f).fillMaxHeight(), onTap = { onTap(it.addIn.id) }) }
                repeat(SHELF_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ShelfCell(one: ShelfExtra, modifier: Modifier, onTap: () -> Unit) {
    Surface(
        selected = one.isPicked, onClick = onTap, enabled = one.isOpen, shape = RoundedCornerShape(12.dp), color = if (one.isPicked) Brass.copy(alpha = 0.18f) else DoorRaised,
        border = BorderStroke(if (one.isPicked) 2.dp else 1.dp, if (one.isPicked) Brass else DoorLine), modifier = modifier.alpha(if (one.isOpen) 1f else SHORT_ALPHA)
    ) {
        Box(Modifier.padding(8.dp)) {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                ExtraPicture(one.addIn, description = null, Modifier.size(56.dp))
                Text(one.addIn.name, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
            Text("×${one.have}", style = MaterialTheme.typography.labelMedium, color = Brass, modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun Heading(text: String) = Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 6.dp))

@Composable
private fun CareChip(label: String, isPicked: Boolean, onPick: () -> Unit) {
    FilterChip(selected = isPicked, onClick = onPick, label = { Text(label, style = MaterialTheme.typography.labelLarge) })
}

/** What the batch will teach them. */
@Composable
private fun XpNote(pot: PotState) {
    if (pot.entry.isTopLevel) return
    val xp = if (pot.xp.first == pot.xp.last) "+${pot.xp.first} XP" else "+${pot.xp.first} to ${pot.xp.last} XP"
    Spacer(Modifier.height(12.dp))
    Text(xp, style = MaterialTheme.typography.titleSmall, color = Good)
    Text(
        if (pot.withCare) "The better it turns out, the more you learn." else "Cook with care to learn much more.",
        style = MaterialTheme.typography.bodySmall, color = Sage
    )
}

/** A pipe while it cooks. Not there at all without anything to smoke. */
@Composable
private fun PipeChoice(pipes: List<Pipe>, picked: Pipe?, onPick: (Int?) -> Unit) {
    if (pipes.isEmpty()) return
    Spacer(Modifier.height(12.dp))
    Heading("Smoke a pipe while it cooks?")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CareChip("No pipe", isPicked = picked == null) { onPick(null) }
        pipes.forEach { CareChip(it.name, isPicked = it == picked) { onPick(it.jarId) } }
    }
    picked?.let { Text("${practiceWords(it.age)}. Smokes 1 pipeful. You have ${it.pipefuls}.", style = MaterialTheme.typography.bodySmall, color = Milk) }
}

/** The one number, what it's made of, and what it means for this pot. */
@Composable
private fun SkillMeter(pot: PotState, care: Int, kitchen: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("${pot.skill}", style = MaterialTheme.typography.headlineMedium, color = Milk)
        Bar(pot.skill / 100f, Brass, Modifier.weight(1f))
    }
    Text(
        "Your level adds ${pot.entry.fromLevel}" + (if (pot.withCare) ", care $care" else "") + (if (pot.hasKitchen) ", the kitchen $kitchen" else ""),
        style = MaterialTheme.typography.bodySmall, color = Sage
    )
    FlowRow(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        pot.odds.forEach { (grade, chance) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GradeBadge(grade.ordinal)
                Text("$chance%", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** It stays put while the rest scrolls. */
@Composable
private fun CookButton(pot: PotState, servings: Int, isWalking: Boolean, hasFreeFire: Boolean, onCook: () -> Unit) {
    Button(
        onClick = onCook,
        enabled = pot.hasEverything && hasFreeFire,
        modifier = Modifier.fillMaxWidth().padding(horizontal = SCREEN_EDGE, vertical = 8.dp)
    ) {
        Text(
            when {
                !pot.hasEverything -> "Not enough ingredients"
                isWalking -> "Not while they're walking"
                !hasFreeFire -> "No fire is free"
                else -> "Cook $servings servings"
            }
        )
    }
}
