package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.CaptainColor
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.FighterColor
import com.liquidcode7.hearthcraft.ui.theme.KeeperColor
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.theme.WardenColor
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlinx.coroutines.delay

// The shapes every screen is made of. Circles are for people and for anything running.

val SCREEN_EDGE = 20.dp

/** Names in a fight have to fit beside a bar. */
internal fun firstName(name: String): String = name.substringBefore(" ")

internal fun roleColor(role: String): Color = when (role.lowercase()) {
    "captain" -> CaptainColor
    "fighter" -> FighterColor
    "keeper"  -> KeeperColor
    else      -> WardenColor
}

/** A circle whose edge fills up as something gets done. */
@Composable
fun Ring(
    fraction: Float,
    color: Color,
    size: Dp,
    stroke: Dp,
    modifier: Modifier = Modifier,
    fill: Color = DoorRaised,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.size(size).clip(CircleShape), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = stroke.toPx()
            drawCircle(fill)
            drawCircle(DoorLine, radius = (this.size.minDimension - width) / 2, style = Stroke(width))
            if (fraction > 0f) drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceAtMost(1f),
                useCenter = false,
                topLeft = Offset(width / 2, width / 2),
                size = Size(this.size.width - width, this.size.height - width),
                style = Stroke(width, cap = StrokeCap.Round)
            )
        }
        content()
    }
}

/** Someone's initial in their own color. */
@Composable
fun Face(name: String, role: String, size: Dp = 44.dp) {
    Box(modifier = Modifier.size(size).clip(CircleShape).background(roleColor(role)), contentAlignment = Alignment.Center) {
        Text(name.take(1), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun Bar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    Box(modifier = modifier.height(height).clip(CircleShape).background(MaterialTheme.colorScheme.outline)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(color))
    }
}

/** A page over the whole screen. Only the arrow or the phone's own Back closes it, so a swipe never does by accident. */
@Composable
internal fun FullPage(onClose: () -> Unit, beside: @Composable RowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) =
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = DoorRaised, contentColor = MaterialTheme.colorScheme.onSurface) {
            Column(modifier = Modifier.systemBarsPadding().padding(top = 8.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = SCREEN_EDGE), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Brass) }
                    beside()
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = SCREEN_EDGE), content = content)
            }
        }
    }

/** A bar across the page. Tapping it drops what's in it down underneath, so there's room for any number of them. */
@Composable
internal fun DropBar(name: String, note: String, isOpen: Boolean, onTap: () -> Unit) {
    Tile(onClick = onTap) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(note, style = MaterialTheme.typography.labelMedium, color = Sage)
            Icon(
                if (isOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (isOpen) "Close" else "Open", tint = Brass, modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

/** A box around one thing. Brass around it when it matters most on the screen. */
@Composable
fun Tile(modifier: Modifier = Modifier, isMarked: Boolean = false, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val tappable = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)
    Column(
        modifier = modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, if (isMarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, shape)
            .then(tappable).padding(horizontal = 16.dp, vertical = 14.dp),
        content = content
    )
}

/** Ignores the phone's text size, for words on something that can't grow to fit bigger ones. */
@Composable
internal fun FixedTextSize(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1f), content = content)

/** How someone is, in a word or two, and its color. */
internal fun conditionOf(member: BandMemberWithState, isAway: Boolean): Pair<String, Color> = when {
    !member.isAlive -> "Fallen" to Danger
    isAway -> "Away" to Sage
    member.woundStatus == "grievously_wounded" -> "Grievous" to Danger
    member.woundStatus == "wounded" -> "Wounded" to Risky
    else -> "Ready" to Sage
}

/** One thing in a list, with a thin line above it. */
@Composable
fun Entry(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val tappable = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)
    Column(modifier = modifier.fillMaxWidth().then(tappable)) {
        HorizontalDivider()
        content()
    }
}

/** A skill's name and level over a bar of the way to the next one. */
@Composable
fun SkillBar(name: String, level: Int, earned: Int, needed: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp), verticalAlignment = Alignment.Bottom) {
            Text("$name $level", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            Text("$earned / $needed", style = MaterialTheme.typography.labelSmall, color = Sage)
        }
        Bar(earned.toFloat() / needed.coerceAtLeast(1), Sage, Modifier.fillMaxWidth())
    }
}

/** Something else they can do. The solid gold button is for the main thing on a page. */
@Composable
internal fun OtherButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) = OutlinedButton(
    onClick = onClick, modifier = modifier, enabled = enabled, content = content,
    border = BorderStroke(1.dp, if (enabled) Brass else DoorLine), colors = ButtonDefaults.outlinedButtonColors(contentColor = Brass, disabledContentColor = Sage)
)

/** The name of a group of things on a page. */
@Composable
internal fun SectionHeading(text: String) = Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp))

/** The name of a screen without tabs. */
@Composable
fun ScreenTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineMedium)
}

/** The time, kept up to date while it's on screen. */
@Composable
fun rememberNow(everyMs: Long = 1000L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(everyMs) { while (true) { now = System.currentTimeMillis(); delay(everyMs) } }
    return now
}
