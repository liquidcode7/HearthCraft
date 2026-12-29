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
            Camp(stay, travel)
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
            Builds(house, viewModel::build, viewModel::bring)
        }
    }
}

/** What came along, and the way back. */
@Composable
private fun Camp(stay: Stay, travel: TravelViewModel) = ScrollingColumn {
    val journey = stay.journey
    if (journey != null) OnTheWay(stay.land, journey) else RoadTile(travel)
    Tile {
        Text("What came along", style = MaterialTheme.typography.titleSmall)
        Text("Two good pots, your food, your spices, your draughts and your pipe-weed. If you have a stable, the pony came too.", style = MaterialTheme.typography.bodyMedium)
    }
}

/** Everything to fix up at the inn. What's working there is always in view, and the rest folds away. */
@Composable
internal fun InnUpgrades(work: HouseViewModel = hiltViewModel()) {
    val detail by work.detail.collectAsState()
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val inn = detail?.takeIf { it.isInnOpen } ?: return
    inn.working.forEach { Working(it, onStart = { work.start(it.build) }, onCollect = { work.collect(it.build) }) }
    DropBar("Fixing up the inn", "${inn.built.size} of ${inn.built.size + inn.open.size + inn.later.size} done", isOpen, onTap = { isOpen = !isOpen })
    if (!isOpen) return
    Builds(inn, work::build, work::bring)
    inn.built.filter { it.makes == null }.takeIf { it.isNotEmpty() }?.let { done ->
        Heading("Done")
        done.forEach { Entry { Column(Modifier.padding(vertical = 10.dp)) { Text(it.name, style = MaterialTheme.typography.titleSmall); Text(it.note, style = MaterialTheme.typography.bodySmall, color = Sage) } } }
    }
}

@Composable
private fun Builds(house: HouseDetail, onBuild: (HomeBuild) -> Unit, onBring: (HomeBuild) -> Unit) {
    if (house.open.isNotEmpty()) Heading("You can build")
    house.open.forEach { Upgrade(it.name, it.note, it.price, house.gold, onBuild = { onBuild(it) }) }
    // Before there's a house, the rest would only be a wall of things they can't have.
    if (!(house.isTheirs || house.isInnOpen) || house.later.isEmpty()) return
    Heading("Later")
    house.later.forEach { later ->
        val soFar = if (later.of > 1 && !later.canBring && later.soFar > 0) " (${later.soFar} so far)" else ""
        Entry {
            Column(modifier = Modifier.alpha(if (later.canBring) 1f else SHORT_ALPHA).padding(vertical = 10.dp)) {
                Text(later.build.name, style = MaterialTheme.typography.titleSmall)
                Text("Opens with: ${later.build.opensWith}$soFar", style = MaterialTheme.typography.bodySmall)
                if (later.canBring) Button(onClick = { onBring(later.build) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Hand over ${later.of} ${later.bringsName.lowercase()}") }
            }
        }
    }
}

@Composable
private fun Heading(text: String) = Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))

/** The smokehouse, the orchard, the cellar or a still, and what it's doing. */
@Composable
internal fun Working(work: WorkingBuild, onStart: () -> Unit, onCollect: () -> Unit) {
    val now = rememberNow()
    val makes = work.build.makes ?: return
    val isReady = work.readyAt != null && work.readyAt <= now
    Tile(isMarked = isReady) {
        Text(work.title, style = MaterialTheme.typography.titleSmall)
        work.draught?.let { Text(it.text, style = MaterialTheme.typography.bodySmall, color = Sage) }
        when {
            isReady -> Button(onClick = onCollect, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Take ${makes.quantity} ${work.makesName.lowercase()}") }
            work.readyAt != null -> Text("${makes.quantity} ${work.makesName.lowercase()} in ${clock(work.readyAt - now)}", style = MaterialTheme.typography.bodyMedium, color = Sage)
            else -> {
                val (name, only) = work.takes.entries.singleOrNull()?.toPair() ?: (null to null)
                if (only == null) Column(Modifier.padding(top = 8.dp)) { work.takes.forEach { (what, line) -> PotLineRow(line, what) } }
                Button(onClick = onStart, enabled = work.takes.values.all { it.isEnough }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(if (only == null) makes.verb else "${makes.verb} ${only.need} ${name?.lowercase()} (you have ${only.have})")
                }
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
