package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.viewmodel.Stay
import com.liquidcode7.hearthcraft.ui.viewmodel.TravelViewModel
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.HomeBuild
import com.liquidcode7.hearthcraft.data.model.Room
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.HouseDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.HouseViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.WorkingBuild

/** The house: how it looks now, what's going on there, and what could be built next. */
@Composable
fun HouseScreen(onBack: () -> Unit, viewModel: HouseViewModel = hiltViewModel(), travel: TravelViewModel = hiltViewModel()) {
    val stay by travel.stay.collectAsState()
    val detail by viewModel.detail.collectAsState()
    val found by viewModel.found.collectAsState()
    var room by rememberSaveable { mutableStateOf(Room.OUTSIDE) }
    BackHandler(onBack = onBack)

    Column {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = SCREEN_EDGE, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Brass) }
            Row(Modifier.weight(1f)) { ScreenTitle(if (stay.isInBree) Place.HOUSE.label else CAMP) }
            Purse(detail?.gold ?: 0)
        }
        val house = detail ?: return
        if (!stay.isInBree) {
            Camp(stay, travel, house.still, onStart = viewModel::start, onCollect = viewModel::collect)
            return
        }
        ScrollingColumn {
            if (house.isTheirs) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Room.entries.reversed().forEach { FilterChip(selected = it == room, onClick = { room = it }, label = { Text(it.label) }) }
            }
            HousePicture(if (house.isTheirs) room else Room.OUTSIDE, house.built)
            RoadTile(travel)
            house.working.filter { it.build.room == room }.forEach { Working(it, onStart = { viewModel.start(it.build) }, onCollect = { viewModel.collect(it.build) }) }
            found?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Brass) }
            if (room == Room.INSIDE) house.keepsakes.forEach { Text("On the mantelpiece: $it", style = MaterialTheme.typography.bodyMedium) }
            Builds(house, viewModel::build)
        }
    }
}

/** What came along, what they brew with, and the way back. */
@Composable
private fun Camp(stay: Stay, travel: TravelViewModel, still: WorkingBuild?, onStart: (HomeBuild) -> Unit, onCollect: (HomeBuild) -> Unit) = ScrollingColumn {
    val journey = stay.journey
    if (journey != null) OnTheWay(stay.land, journey) else {
        RoadTile(travel)
        still?.let { Working(it, onStart = { onStart(it.build) }, onCollect = { onCollect(it.build) }) }
    }
    Tile {
        Text("What came along", style = MaterialTheme.typography.titleSmall)
        Text("Two good pots, your food, your spices, your draughts and your pipe-weed. If you have a stable, the pony came too.", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Builds(house: HouseDetail, onBuild: (HomeBuild) -> Unit) {
    if (house.open.isNotEmpty()) Heading("You can build")
    house.open.forEach { Upgrade(it.name, it.note, it.price, house.gold, onBuild = { onBuild(it) }) }
    // Before there's a house, the rest would only be a wall of things they can't have.
    if (!house.isTheirs || house.later.isEmpty()) return
    Heading("Later")
    house.later.forEach { build ->
        Entry(modifier = Modifier.alpha(SHORT_ALPHA)) {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                Text(build.name, style = MaterialTheme.typography.titleSmall)
                Text("Opens with: ${build.opensWith}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Heading(text: String) = Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))

/** The smokehouse, the orchard or the cellar, and what it's doing. */
@Composable
private fun Working(work: WorkingBuild, onStart: () -> Unit, onCollect: () -> Unit) {
    val now = rememberNow()
    val makes = work.build.makes ?: return
    val isReady = work.readyAt != null && work.readyAt <= now
    Tile(isMarked = isReady) {
        Text(work.build.name, style = MaterialTheme.typography.titleSmall)
        when {
            isReady -> Button(onClick = onCollect, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Take ${makes.quantity} ${work.makesName.lowercase()}") }
            work.readyAt != null -> Text("${makes.quantity} ${work.makesName.lowercase()} in ${clock(work.readyAt - now)}", style = MaterialTheme.typography.bodyMedium, color = Sage)
            else -> Button(onClick = onStart, enabled = work.have >= makes.takesQuantity, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("${makes.verb} ${makes.takesQuantity} ${work.takesName.lowercase()} (you have ${work.have})")
            }
        }
    }
}

/** The house as it looks now, with everything that's built in its place. Drawn in whole steps of the picture's own pixels. */
@Composable
private fun HousePicture(room: Room, built: List<HomeBuild>) {
    val scene = ImageBitmap.imageResource(if (room == Room.OUTSIDE) R.drawable.house_outside else R.drawable.house_inside)
    val pieces = built.filter { it.room == room && it.picture.isNotEmpty() }.map { it to ImageBitmap.imageResource(pictureOf(it)) }
    Canvas(Modifier.fillMaxWidth().aspectRatio(scene.width.toFloat() / scene.height).clip(RoundedCornerShape(8.dp))) {
        val scale = size.width / scene.width
        fun draw(picture: ImageBitmap, x: Int, y: Int) = drawImage(
            picture, dstOffset = IntOffset((x * scale).toInt(), (y * scale).toInt()),
            dstSize = IntSize((picture.width * scale).toInt(), (picture.height * scale).toInt()), filterQuality = FilterQuality.None
        )
        draw(scene, 0, 0)
        pieces.forEach { (build, picture) -> draw(picture, build.x, build.y) }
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
    "house_stable"          -> R.drawable.house_stable
    "house_packs"           -> R.drawable.house_packs
    else -> error("No picture called ${build.picture}")
}
