package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.engine.Inspiration
import com.liquidcode7.hearthcraft.engine.TickSnapshot

// How the pictures are laid out in each clip's file.
private const val FRAME_WIDTH = 192
private const val FRAME_HEIGHT = 32
private const val COLUMNS = 5
private const val FRAME_MS = 50L

/** How many ticks go by before a great blow lands. That's one second, and the 21st picture of both blows. */
private const val BLOW_LANDS_TICKS = 3

/** How many ticks a killing blow stays on screen before the report. That's four seconds. */
internal const val LAST_LOOK_TICKS = 12

/** How much of the picture's width the little character on the left takes up, and how much is left for words before the effect on the right. */
private const val CHARACTER_SHARE = 0.2f
private const val WORDS_SHARE = 0.36f

/** When the character stands in the middle, the words get the left edge instead. */
private const val WORDS_SHARE_BESIDE = 0.3f

/**
 * What someone's inspiration looks like. It plays from [first] to [last] and stays there, or goes back to [loopFrom].
 * [isCentered] means they stand in the middle with the effect around them, not on the left with it far off.
 */
internal enum class Clip(@DrawableRes val sheet: Int, val last: Int, val first: Int = 0, val loopFrom: Int? = null, val isCentered: Boolean = false) {
    ARROW(R.drawable.black_arrow, last = 39),
    FIVE_IRON(R.drawable.five_iron, last = 39, isCentered = true),
    DAWN(R.drawable.red_dawn, last = 59, isCentered = true),
    LAURELIN(R.drawable.laurelin, last = 59, isCentered = true),
    LIGHTNING(R.drawable.lightning, last = 59, loopFrom = 26),         // after he has called it down
    SHIELD(R.drawable.baruk_khazad, last = 29, loopFrom = 0),
    STRIKE_BACK(R.drawable.baruk_khazad, first = 40, last = 59);

    /** Where the words start and how wide they are, as shares of the strip. */
    val wordsStart: Float get() = if (isCentered) 0f else CHARACTER_SHARE
    val wordsWidth: Float get() = if (isCentered) WORDS_SHARE_BESIDE else WORDS_SHARE

    fun frameAt(elapsedMs: Long): Int {
        val frame = first + (elapsedMs.coerceAtLeast(0L) / FRAME_MS).toInt()
        return when {
            frame <= last -> frame
            loopFrom == null -> last
            else -> loopFrom + (frame - loopFrom) % (last + 1 - loopFrom)
        }
    }
}

/** The clip on screen, and the tick it started on. */
internal data class Scene(val what: Inspiration, val clip: Clip, val startsAt: Int)

/** What to play at [tick]. When several inspirations are under way, it's the one that began last. */
internal fun sceneAt(snapshots: List<TickSnapshot>, tick: Int, hasBow: Boolean): Scene? {
    fun isUnderWay(what: Inspiration, at: Int) = what.id in snapshots.getOrNull(at)?.inspired.orEmpty()

    val scenes = Inspiration.entries.filter { isUnderWay(it, tick) }.map { what ->
        val cameAt = generateSequence(tick) { it - 1 }.first { !isUnderWay(what, it - 1) }
        Scene(what, clipFor(what, hasBow), cameAt)
    }
    // The enemy pays the tick after the warden's time is up, so his axe starts to fall a tick early.
    val strikeAt = (tick downTo tick - LAST_LOOK_TICKS + 1).find {
        isUnderWay(Inspiration.BARUK_KHAZAD, it) && it < snapshots.lastIndex && !isUnderWay(Inspiration.BARUK_KHAZAD, it + 1)
    }
    val strike = strikeAt?.let { Scene(Inspiration.BARUK_KHAZAD, Clip.STRIKE_BACK, it) }
    return (scenes + listOfNotNull(strike)).maxByOrNull { it.startsAt }
}

private fun clipFor(what: Inspiration, hasBow: Boolean): Clip = when (what) {
    Inspiration.RED_DAWN -> Clip.DAWN
    Inspiration.BARUK_KHAZAD -> Clip.SHIELD
    Inspiration.LAURELIN -> Clip.LAURELIN
    Inspiration.LIGHTNING -> Clip.LIGHTNING
    Inspiration.BLACK_ARROW -> if (hasBow) Clip.ARROW else Clip.FIVE_IRON
}

/** The fight counts a great blow at once. This holds the numbers back until it lands on screen. */
internal fun tickBeforeBlowLands(tick: Int, scene: Scene?): Int =
    if (scene?.what == Inspiration.BLACK_ARROW && tick - scene.startsAt < BLOW_LANDS_TICKS) (scene.startsAt - 1).coerceAtLeast(0) else tick

/** A fight ends the moment the enemy falls. If one blow did it, this adds a few still seconds so the player sees it land. */
internal fun withLastLook(snapshots: List<TickSnapshot>): List<TickSnapshot> {
    val scene = sceneAt(snapshots, snapshots.lastIndex, hasBow = true) ?: return snapshots
    if (scene.clip != Clip.ARROW && scene.clip != Clip.STRIKE_BACK) return snapshots
    val stillNeeded = scene.startsAt + LAST_LOOK_TICKS - snapshots.size
    return snapshots + List(stillNeeded.coerceAtLeast(0)) { snapshots.last() }
}

/** Plays [clip] across the strip, starting at [startedAtMs]. Drawn in whole pixels, so it stays sharp. */
@Composable
internal fun InspirationClip(clip: Clip, startedAtMs: Long, modifier: Modifier = Modifier) {
    val sheet = ImageBitmap.imageResource(clip.sheet)
    val now = rememberNow(everyMs = FRAME_MS)
    val frame = clip.frameAt(now - startedAtMs)
    Canvas(modifier) {
        val scale = (size.width.toInt() / FRAME_WIDTH).coerceAtLeast(1)
        val drawn = IntSize(FRAME_WIDTH * scale, FRAME_HEIGHT * scale)
        drawImage(
            image = sheet,
            srcOffset = IntOffset(frame % COLUMNS * FRAME_WIDTH, frame / COLUMNS * FRAME_HEIGHT),
            srcSize = IntSize(FRAME_WIDTH, FRAME_HEIGHT),
            dstOffset = IntOffset(0, (size.height.toInt() - drawn.height) / 2),
            dstSize = drawn,
            filterQuality = FilterQuality.None
        )
    }
}
