package com.liquidcode7.hearthcraft.ui.screen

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

// How the frames are laid out in black_arrow.png.
private const val FRAME_WIDTH = 192
private const val FRAME_HEIGHT = 32
private const val COLUMNS = 5
private const val FRAMES = 40
private const val FRAME_MS = 50L

/** How many ticks of the fight go by before the arrow strikes. That's one second, and the picture's 21st frame. */
internal const val ARROW_FLIGHT_TICKS = 3

/** How much of the picture's width she takes up, so words can go beside her. */
internal const val ARCHER_SHARE = 0.2f

/** The tick the Black Arrow now on screen came on. Null when there isn't one. */
internal fun arrowCameAt(snapshots: List<TickSnapshot>, tick: Int): Int? {
    fun shows(at: Int) = Inspiration.BLACK_ARROW.id in snapshots.getOrNull(at)?.inspired.orEmpty()
    if (!shows(tick)) return null
    return generateSequence(tick) { it - 1 }.first { !shows(it - 1) }
}

/** The fight counts the hit at once. This holds the numbers back until the arrow gets there. */
internal fun tickBeforeArrowHits(tick: Int, cameAt: Int?): Int =
    if (cameAt != null && tick - cameAt < ARROW_FLIGHT_TICKS) (cameAt - 1).coerceAtLeast(0) else tick

/** The archer looses, and the arrow crosses the screen and strikes. She stays there, and so does the arrow. Drawn in whole pixels, so it stays sharp. */
@Composable
internal fun BlackArrowClip(cameAtMs: Long, modifier: Modifier = Modifier) {
    val sheet = ImageBitmap.imageResource(R.drawable.black_arrow)
    val now = rememberNow(everyMs = FRAME_MS)
    val frame = ((now - cameAtMs) / FRAME_MS).toInt().coerceIn(0, FRAMES - 1)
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
