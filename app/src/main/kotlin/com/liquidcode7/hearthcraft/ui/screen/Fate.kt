package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.engine.FIGHT_SPEED
import com.liquidcode7.hearthcraft.engine.FateHit
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.liquidcode7.hearthcraft.ui.theme.FateRed
import com.liquidcode7.hearthcraft.ui.theme.Sage

private const val HIT_SHOWN = 2 * FIGHT_SPEED    // two seconds of watching. A hit itself is over too quickly to read

/** The newest hit from Fate that's still worth showing at [tick]. */
internal fun fateAt(snapshots: List<TickSnapshot>, tick: Int): FateHit? =
    (tick downTo (tick - HIT_SHOWN + 1).coerceAtLeast(0)).firstNotNullOfOrNull { t ->
        snapshots.getOrNull(t)?.fateHits?.maxByOrNull { it.amount }
    }

/** "Fate ×3! Mira hits for 312". The ×3 is how many in a row. */
internal fun fateCall(hit: FateHit, name: String): String =
    "Fate${if (hit.inARow > 1) " ×${hit.inARow}" else ""}! $name ${if (hit.isHealing) "heals" else "hits for"} ${readable(hit.amount)}"

/** "Fate struck 19 times, 4 in a row at best." Null when it never did. */
internal fun fateLine(hits: Int, bestRun: Int): String? = when {
    hits == 0 -> null
    hits == 1 -> "Fate struck once."
    bestRun < 2 -> "Fate struck $hits times."
    else -> "Fate struck $hits times, $bestRun in a row at best."
}

/** The damage that came from Fate, in red, drawn against [most]: whoever did the most. It's part of the damage above it, not on top of it. */
@Composable
internal fun FateBar(fateDamage: Float, most: Float, note: String? = null) {
    if (fateDamage < 1f || most <= 0f) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier.fillMaxWidth().height(LINE_HEIGHT).clip(RoundedCornerShape(5.dp)).background(FateRed.copy(alpha = 0.22f)),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(Modifier.fillMaxWidth((fateDamage / most).coerceIn(0f, 1f)).fillMaxHeight().background(FateRed))
            Row(modifier = Modifier.padding(horizontal = 10.dp)) {
                Text("From Fate", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text(readable(fateDamage), style = MaterialTheme.typography.labelLarge)
            }
        }
        if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = Sage)
    }
}
