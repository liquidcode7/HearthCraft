package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.engine.FIGHT_SPEED
import com.liquidcode7.hearthcraft.engine.FateHit
import com.liquidcode7.hearthcraft.engine.TickSnapshot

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

/** What Fate has given one person so far. [bestRun] is the most they had in a row. */
internal data class FateShare(val strikes: Int, val amount: Float, val bestRun: Int) {
    /** "Fate 9, best ×4: 1,261". A best of one isn't a streak, so it's left out. */
    fun line(): String = "Fate $strikes${if (bestRun > 1) ", best ×$bestRun" else ""}: ${readable(amount)}"
}

/**
 * Everyone's share by [tick], either of the damage or of the healing.
 * Some moments are kept on screen by repeating them, so each second only counts once.
 */
internal fun fateShares(snapshots: List<TickSnapshot>, isHealing: Boolean, tick: Int = snapshots.lastIndex): Map<String, FateShare> =
    snapshots.take(tick + 1).distinctBy { it.tick }.flatMap { it.fateHits }.filter { it.isHealing == isHealing }
        .groupBy { it.memberId }.mapValues { (_, hits) -> FateShare(hits.size, hits.sumOf { it.amount.toDouble() }.toFloat(), hits.maxOf { it.inARow }) }
