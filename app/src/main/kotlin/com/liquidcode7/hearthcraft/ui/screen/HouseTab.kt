package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.data.model.TROLLSHAWS
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.BuildPage
import com.liquidcode7.hearthcraft.data.model.HomeBuild
import com.liquidcode7.hearthcraft.data.model.Keepsake
import com.liquidcode7.hearthcraft.data.model.Room
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.HouseDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.HouseViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.Stay

private const val BUILDS_TO_MEND_THE_INN = 4    // from then on its picture has a whole roof. The watch-house's too

// A small fire, far off on the hill in the inn's picture, in the picture's own pixels.
private val BEACON = listOf(
    Triple(97, 112, Color(0x66F2A03C)), Triple(99, 112, Color(0x66F2A03C)), Triple(98, 111, Color(0xFFFFE08A)),
    Triple(98, 112, Color(0xFFFFC04A)), Triple(98, 113, Color(0xFFE9763A)), Triple(98, 110, Color(0x66F2A03C))
)

/** Home: how it looks now, what's kept there, and what could be added. In the Lone-lands it's the inn, once that's open. */
@Composable
fun HouseTab(stay: Stay, viewModel: HouseViewModel = hiltViewModel()) {
    val detail by viewModel.detail.collectAsState()
    val house = detail ?: return
    if (stay.journey != null) return BackInBree("Home is behind you. The next one is up the Road.")
    ScrollingColumn {
        when {
            stay.land.id == BREE_LAND -> BreeHouse(house)
            house.isHome -> HousePicture(awayPicture(stay.land.id, isMended = house.built.size >= BUILDS_TO_MEND_THE_INN), Room.OUTSIDE, house.built, house.isBeaconLit && stay.land.id == LONE_LANDS)
            else -> Camp()
        }
        Keepsakes(house, landId = stay.land.id)
        house.hint?.let { Tile { Text("The map table", style = MaterialTheme.typography.titleSmall); Text(it, style = MaterialTheme.typography.bodyMedium) } }
        UpgradesHere(BuildPage.HOUSE)
    }
}

private val SHELF_NAMES = mapOf(LONE_LANDS to "On the shelf over the bar", TROLLSHAWS to "On the sill over the door")

@DrawableRes
private fun awayPicture(landId: String, isMended: Boolean): Int =
    if (landId == TROLLSHAWS) (if (isMended) R.drawable.watch_mended else R.drawable.watch_ruin)
    else (if (isMended) R.drawable.inn_mended else R.drawable.inn_ruin)

@Composable
private fun BreeHouse(house: HouseDetail) {
    var room by rememberSaveable { mutableStateOf(Room.OUTSIDE) }
    if (house.isHome) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Room.entries.reversed().forEach { FilterChip(selected = it == room, onClick = { room = it }, label = { Text(it.label) }) }
    }
    val shown = if (house.isHome) room else Room.OUTSIDE
    HousePicture(if (shown == Room.OUTSIDE) R.drawable.house_outside else R.drawable.house_inside, shown, house.built)
}

/** Where they start, before there's an inn to stay at. */
@Composable
private fun Camp() = Tile {
    Text("The camp", style = MaterialTheme.typography.titleSmall)
    Text("Two good pots, your food, your spices, your draughts and your pipe-weed. If you have a stable, the pony came too.", style = MaterialTheme.typography.bodyMedium)
}

/** What they've kept, or what's in their pocket until there's somewhere to put it. */
@Composable
private fun Keepsakes(house: HouseDetail, landId: String) {
    if (house.keepsakes.isNotEmpty()) Tile {
        Text(SHELF_NAMES[landId] ?: "On the mantelpiece", style = MaterialTheme.typography.titleSmall)
        house.keepsakes.forEach { KeepsakeLine(it) }
        if (landId == LONE_LANDS) Text("There's room for one more at the end.", style = MaterialTheme.typography.bodySmall, color = Sage, modifier = Modifier.padding(top = 6.dp))
    }
    if (house.inPocket.isNotEmpty()) Tile {
        Text("In your pocket", style = MaterialTheme.typography.titleSmall)
        house.inPocket.forEach { KeepsakeLine(it) }
    }
}

@Composable
private fun KeepsakeLine(keepsake: Keepsake) {
    Text(keepsake.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
    if (keepsake.note.isNotEmpty()) Text(keepsake.note, style = MaterialTheme.typography.bodySmall, color = Sage)
}

/** The house as it looks now, with everything that's built in its place. Drawn in whole steps of the picture's own pixels. */
@Composable
private fun HousePicture(@DrawableRes picture: Int, room: Room, built: List<HomeBuild>, isBeaconLit: Boolean = false) {
    val scene = ImageBitmap.imageResource(picture)
    val pieces = built.filter { it.room == room && it.picture.isNotEmpty() }.map { it to ImageBitmap.imageResource(pictureOf(it)) }
    Canvas(Modifier.fillMaxWidth().aspectRatio(scene.width.toFloat() / scene.height).clip(RoundedCornerShape(8.dp))) {
        val scale = size.width / scene.width
        fun draw(picture: ImageBitmap, x: Int, y: Int) = drawImage(
            picture, dstOffset = IntOffset((x * scale).toInt(), (y * scale).toInt()),
            dstSize = IntSize((picture.width * scale).toInt(), (picture.height * scale).toInt()), filterQuality = FilterQuality.None
        )
        draw(scene, 0, 0)
        pieces.forEach { (build, picture) -> draw(picture, build.x, build.y) }
        if (isBeaconLit) BEACON.forEach { (x, y, color) -> drawRect(color, Offset(x * scale, y * scale), Size(scale + 0.5f, scale + 0.5f)) }
    }
}

@DrawableRes
private fun pictureOf(build: HomeBuild): Int = when (build.picture) {
    "house_spice_shelf"     -> R.drawable.house_spice_shelf
    "house_stone_oven"      -> R.drawable.house_stone_oven
    "house_long_table"      -> R.drawable.house_long_table
    "house_map_table"       -> R.drawable.house_map_table
    "house_mantelpiece"     -> R.drawable.house_mantelpiece
    "house_smokehouse"      -> R.drawable.house_smokehouse
    "house_orchard"         -> R.drawable.house_orchard
    "house_mushroom_cellar" -> R.drawable.house_mushroom_cellar
    "house_beehives"        -> R.drawable.house_beehives
    "inn_hives"             -> R.drawable.inn_hives
    "inn_hazels"            -> R.drawable.inn_hazels
    "inn_bilberries"        -> R.drawable.inn_bilberries
    "inn_smoking_shed"      -> R.drawable.inn_smoking_shed
    "watch_chestnut"        -> R.drawable.watch_chestnut
    "watch_hives"           -> R.drawable.watch_hives
    "watch_shed"            -> R.drawable.watch_shed
    "watch_elder"           -> R.drawable.watch_elder
    "house_stable"          -> R.drawable.house_stable
    "house_packs"           -> R.drawable.house_packs
    else -> error("No picture called ${build.picture}")
}
