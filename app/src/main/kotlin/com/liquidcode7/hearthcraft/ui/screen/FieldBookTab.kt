package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.Sight
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.FieldPageDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.MapDetail

/** The map, the beautiful places, then a page for everywhere they've gathered. */
@Composable
fun FieldBookTab(map: MapDetail?, sights: List<Sight>, pages: List<FieldPageDetail>) {
    ScrollingColumn {
        map?.let { BreeMap(it) }
        sights.forEach { SightCard(it) }
        if (pages.isEmpty()) Text("Gather somewhere, and you'll write down what you learn.", style = MaterialTheme.typography.bodyMedium)
        pages.forEach { FieldPageCard(it) }
    }
}

/** Bree in the middle, with each way out from it where it would be on a map. */
@Composable
private fun BreeMap(map: MapDetail) {
    val sides = map.sides.associateBy { it.id }
    @Composable
    fun Side(id: String, title: String, modifier: Modifier) {
        val side = sides[id] ?: return
        MapCell(title, side.found, if (side.hasMore) "There's more this way" else "You've seen it all", side.hasMore, modifier)
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Side("north", "North", Modifier.fillMaxWidth())
        Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Side("west", "West", Modifier.weight(1f).fillMaxHeight())
            MapCell("Bree", map.roundBree, null, false, Modifier.weight(1f).fillMaxHeight())
            Side("east", "East", Modifier.weight(1f).fillMaxHeight())
        }
        Side("south", "South", Modifier.fillMaxWidth())
    }
}

@Composable
private fun MapCell(title: String, found: List<String>, status: String?, hasMore: Boolean, modifier: Modifier) {
    Column(
        modifier = modifier.border(1.dp, if (hasMore) Brass else DoorLine, RoundedCornerShape(8.dp)).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        found.forEach { Text(it, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
        status?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = if (hasMore) Brass else Sage, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun SightCard(sight: Sight) {
    Entry { Column(modifier = Modifier.padding(vertical = 12.dp)) { SightPicture(sight) } }
}

/** A beautiful place: its picture, its name, and the line Wes writes for it. */
@Composable
internal fun SightPicture(sight: Sight) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Image(
            bitmap = ImageBitmap.imageResource(pictureOf(sight)), contentDescription = sight.name,
            contentScale = ContentScale.FillWidth, filterQuality = FilterQuality.None, modifier = Modifier.fillMaxWidth()
        )
        Text(sight.name, style = MaterialTheme.typography.titleMedium)
        if (sight.line.isNotEmpty()) Text(sight.line, style = MaterialTheme.typography.bodyMedium)
    }
}

@DrawableRes
private fun pictureOf(sight: Sight): Int = when (sight.picture) {
    "west_view" -> R.drawable.west_view
    else -> error("No picture called ${sight.picture}")
}

@Composable
private fun FieldPageCard(page: FieldPageDetail) {
    Entry {
        Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(page.placeName, style = MaterialTheme.typography.titleMedium)
            Text(page.finds, style = MaterialTheme.typography.labelMedium, color = Sage)
            page.lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (page.linesLeft > 0) Text("There's more to learn here.", style = MaterialTheme.typography.bodySmall, color = Sage)
        }
    }
}
