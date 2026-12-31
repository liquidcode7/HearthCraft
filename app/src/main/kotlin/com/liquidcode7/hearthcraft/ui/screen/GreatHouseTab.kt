package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.BuildPage
import com.liquidcode7.hearthcraft.data.model.FORGE_ROOM
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.RoomQuest
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.OnBrass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.RoomDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.RoomQuestDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.RoomViewModel

/** Rivendell: the house in its valley. Tapping a part of it goes inside. */
@Composable
internal fun GreatHouseTab(onGoTo: (Place) -> Unit, viewModel: RoomViewModel = hiltViewModel()) {
    val rooms by viewModel.rooms.collectAsState()
    var insideId by rememberSaveable { mutableStateOf<String?>(null) }
    ScrollingColumn {
        WholeHouse(rooms, onOpen = { insideId = it.room.id })
        Text("Tap a part of the house to go in.", style = MaterialTheme.typography.bodyMedium, color = Sage)
        UpgradesHere(BuildPage.HOUSE)
    }
    rooms.find { it.room.id == insideId }?.let { inside ->
        RoomPage(inside, viewModel, onClose = { insideId = null }, onGoTo = { insideId = null; onGoTo(it) })
    }
}

/** The picture, with a name over each room. A name is brass when someone in there can be helped right now. */
@Composable
private fun WholeHouse(rooms: List<RoomDetail>, onOpen: (RoomDetail) -> Unit) {
    val scene = ImageBitmap.imageResource(R.drawable.riv_house)
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(scene.width.toFloat() / scene.height).clip(RoundedCornerShape(8.dp))) {
        Image(scene, contentDescription = "The house in its valley", modifier = Modifier.fillMaxSize(), filterQuality = FilterQuality.None)
        for (detail in rooms) {
            val area = detail.room.area
            val needsYou = detail.quests.any { it.isReady }
            Box(
                Modifier.offset(maxWidth * area.left, maxHeight * area.top).size(maxWidth * (area.right - area.left), maxHeight * (area.bottom - area.top)).clickable { onOpen(detail) },
                contentAlignment = Alignment.BottomCenter
            ) {
                FixedTextSize {
                    Text(
                        detail.room.name.removePrefix("The ").replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelMedium, color = if (needsYou) OnBrass else Milk, maxLines = 1,
                        modifier = Modifier.background(if (needsYou) Brass else Door.copy(alpha = 0.78f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomPage(detail: RoomDetail, viewModel: RoomViewModel, onClose: () -> Unit, onGoTo: (Place) -> Unit) {
    val room = detail.room
    val thanks by viewModel.thanks.collectAsState()
    var isNew by remember(room.id) { mutableStateOf(detail.isNew) }
    FullPage(onClose = onClose, beside = {
        Text(room.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        HelpButton(room.name, room.guide)
    }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val scene = ImageBitmap.imageResource(roomPicture(detail.picture))
            Image(scene, contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(scene.width.toFloat() / scene.height).clip(RoundedCornerShape(8.dp)), filterQuality = FilterQuality.None)
            detail.looks.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (room.goesTo.isNotEmpty()) Button(onClick = { onGoTo(Place.valueOf(room.goesTo)) }, modifier = Modifier.fillMaxWidth()) { Text(room.button) }
            detail.quests.forEach { quest -> RoomQuestTile(quest, onGive = { viewModel.give(quest) }) }
            if (room.id == FORGE_ROOM) ForgeSection()
        }
        if (isNew) GuideDialog(room.name, room.guide, onClose = { isNew = false; viewModel.visit(room) })
        thanks?.let { RoomThanks(it, onDismiss = viewModel::thanksSeen) }
    }
}

@Composable
private fun RoomQuestTile(detail: RoomQuestDetail, onGive: () -> Unit) {
    val quest = detail.quest
    Tile(isMarked = detail.isReady) {
        Text(quest.who, style = MaterialTheme.typography.labelMedium, color = Sage)
        Text(quest.title, style = MaterialTheme.typography.titleSmall)
        Text(quest.words, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        if (quest.wants.isNotEmpty()) Text("Needs: ${quest.wants}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        detail.things.forEach { Text("${it.id}: ${it.have} of ${it.need}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp)) }
        detail.meals.forEach { meal -> Text("You'd give: ${Grade.fromOrdinal(meal.grade).displayName} ${meal.name}", style = MaterialTheme.typography.bodySmall, color = Milk) }
        OtherButton(onClick = onGive, enabled = detail.isReady, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("Hand it over") }
    }
}

@Composable
private fun RoomThanks(quest: RoomQuest, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(quest.who) },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(quest.thanks)
            Text(quest.gives, style = MaterialTheme.typography.titleSmall, color = Milk)
        }
    },
    confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
)

@DrawableRes
private fun roomPicture(name: String): Int = when (name) {
    "riv_forge"      -> R.drawable.riv_forge
    "riv_forge_bare" -> R.drawable.riv_forge_bare
    "riv_library"    -> R.drawable.riv_library
    "riv_kitchen"    -> R.drawable.riv_kitchen
    "riv_hall"       -> R.drawable.riv_hall
    else -> error("No picture called $name")
}
