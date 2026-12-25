package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.CaptainColor
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.FighterColor
import com.liquidcode7.hearthcraft.ui.theme.KeeperColor
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.theme.WardenColor
import kotlinx.coroutines.delay

// The shapes every screen is made of. Circles are for people and for anything running.
// Everything else is text and thin lines.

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
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.size(size).clip(CircleShape), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = stroke.toPx()
            drawCircle(DoorRaised)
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
    Box(modifier = modifier.height(height).clip(CircleShape).background(DoorLine)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(color))
    }
}

/** One thing in a list: a thin line above it and room around it, instead of a box. */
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

/** The name of a screen, with a way back when it isn't one of the four tabs. */
@Composable
fun ScreenTitle(text: String, onBack: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Pulled left, so the arrow itself lines up with the text below and not its tap area.
        if (onBack != null) IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Text(text, style = MaterialTheme.typography.headlineMedium)
    }
}

/** The time, kept up to date while it's on screen. */
@Composable
fun rememberNow(everyMs: Long = 1000L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(everyMs) { while (true) { now = System.currentTimeMillis(); delay(everyMs) } }
    return now
}
