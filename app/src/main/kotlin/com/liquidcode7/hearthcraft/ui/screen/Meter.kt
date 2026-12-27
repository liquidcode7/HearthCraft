package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.FateRed
import com.liquidcode7.hearthcraft.ui.theme.Sage
import java.util.Locale
import kotlin.math.roundToInt

/** One person's line on a damage or healing meter. */
internal data class MeterLine(
    val id: String,
    val total: Float,
    val perSecond: Float,
    val sharePercent: Int,      // of what the whole company did
    val barFraction: Float      // against whoever is on top
)

/** Most first. Anyone who has done nothing is left off. */
internal fun meterLines(totals: Map<String, Float>, perSecond: (String) -> Float): List<MeterLine> {
    val ranked = totals.filterValues { it >= 1f }.entries.sortedByDescending { it.value }
    val company = ranked.sumOf { it.value.toDouble() }.toFloat()
    return ranked.map { (id, total) ->
        MeterLine(id, total, perSecond(id), (100 * total / company).roundToInt(), total / ranked.first().value)
    }
}

/** 42904 as "42,904". */
internal fun readable(number: Float): String = "%,d".format(Locale.US, number.toInt())

private val LINE_HEIGHT = 34.dp
private val LINE_GAP = 4.dp

/** Ranked bars that slide past each other as the lead changes, under the company's speed in big figures. */
@Composable
internal fun Meter(
    title: String,
    lines: List<MeterLine>,
    nameOf: (String) -> String,
    colorOf: (String) -> Color,
    note: String? = null,                   // beside the title
    surging: Set<String> = emptySet(),      // their bars light up
    fate: Map<String, FateShare> = emptyMap()   // the red part of each bar
) {
    if (lines.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(bottom = 6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.alignByBaseline())
            Text(
                note.orEmpty(),
                style = MaterialTheme.typography.labelSmall, color = Sage,
                modifier = Modifier.alignByBaseline().padding(start = 10.dp).weight(1f)
            )
            Text(
                readable(lines.sumOf { it.perSecond.toDouble() }.toFloat()),
                style = MaterialTheme.typography.headlineMedium, color = Brass, modifier = Modifier.alignByBaseline()
            )
            Text(" a second", style = MaterialTheme.typography.labelSmall, color = Sage, modifier = Modifier.alignByBaseline())
        }
        Box(modifier = Modifier.fillMaxWidth().height((LINE_HEIGHT + LINE_GAP) * lines.size)) {
            lines.forEachIndexed { rank, line ->
                key(line.id) {
                    val top by animateDpAsState((LINE_HEIGHT + LINE_GAP) * rank, label = "rank")
                    MeterBar(line, nameOf(line.id), colorOf(line.id), line.id in surging, fate[line.id], Modifier.offset(y = top))
                }
            }
        }
    }
}

@Composable
private fun MeterBar(line: MeterLine, name: String, color: Color, isSurging: Boolean, fate: FateShare?, modifier: Modifier) {
    val length by animateFloatAsState(line.barFraction, label = "bar")
    val fill by animateColorAsState(if (isSurging) lerp(color, Color.White, 0.25f) else color, label = "surge")
    Box(
        modifier = modifier.fillMaxWidth().height(LINE_HEIGHT).clip(RoundedCornerShape(5.dp)).background(color.copy(alpha = 0.22f)),
        contentAlignment = Alignment.CenterStart
    ) {
        // What Fate did is part of what they did, so it's the end of the same bar.
        Box(Modifier.fillMaxWidth(length).fillMaxHeight().background(fill), contentAlignment = Alignment.CenterEnd) {
            if (fate != null) Box(Modifier.fillMaxWidth((fate.amount / line.total).coerceIn(0f, 1f)).fillMaxHeight().background(FateRed))
        }
        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.labelLarge)
            Text(
                fate?.let { "Fate ×${it.strikes}: ${readable(it.amount)}" }.orEmpty(),
                style = MaterialTheme.typography.labelSmall, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
            Text(readable(line.total), style = MaterialTheme.typography.bodySmall)
            // Fixed widths, so the columns stay put as the numbers grow.
            Text(readable(line.perSecond), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.End, modifier = Modifier.width(60.dp))
            Text("${line.sharePercent}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, modifier = Modifier.width(46.dp))
        }
    }
}
