package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val PICTURE_WIDTH = 206       // how many pixels wide tools/backgrounds.py draws them
private const val WIDEST_SCREEN = 600       // in dp. Past this the picture would push everything else off the screen

private const val GONE_AFTER = 0.4f         // how much of the room is scrolled when it's faded out. Any later and it muddles the tabs' words

/**
 * A picture behind the top of one tab. [rows] is how much of it shows below the tabs, counted in its own pixels.
 * [scroll] is the tab's own scrolling, so the picture moves with the list.
 */
class Backdrop(val place: Place, @param:DrawableRes val picture: Int, private val rows: Int, val scroll: ScrollState) {
    /** The space the tab leaves clear at its top. Zero means the picture isn't shown. */
    val room: Dp @Composable get() = backdropRoom(LocalConfiguration.current.screenWidthDp, rows).dp
}

internal fun backdropRoom(screenWidth: Int, rows: Int): Float =
    if (screenWidth > WIDEST_SCREEN) 0f else rows * screenWidth / PICTURE_WIDTH.toFloat()

/** Draws it from the top of the screen. [awayFromTab] goes from 0 to 1 as the player swipes to another tab. */
@Composable
internal fun BackdropPicture(backdrop: Backdrop, awayFromTab: () -> Float) {
    val room = backdrop.room
    if (room == 0.dp) return
    Image(
        bitmap = ImageBitmap.imageResource(backdrop.picture), contentDescription = null,
        contentScale = ContentScale.FillWidth, filterQuality = FilterQuality.None,
        modifier = Modifier.fillMaxWidth().graphicsLayer {
            val scrolled = backdrop.scroll.value.toFloat()
            translationY = -scrolled
            alpha = (1f - scrolled / (room.toPx() * GONE_AFTER)).coerceIn(0f, 1f) * (1f - awayFromTab().coerceIn(0f, 1f))
        }
    )
}
