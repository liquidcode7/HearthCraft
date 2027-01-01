package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.LeafGround
import com.liquidcode7.hearthcraft.ui.theme.Milk
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.PatchDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PipeWeedViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.SoilDetail

/** What somebody at the inn wants help with. Once they've said yes, it's in the Garden, and a quest like any other. */
@Composable
internal fun PatchOffer(ground: LeafGround, onHelp: () -> Unit) = Column {
    Text(ground.who, style = MaterialTheme.typography.bodyMedium, color = Sage)
    Words("The story", listOf(ground.story))
    Words("What you'll get", listOf(ground.reward))
    OtherButton(onClick = onHelp, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text(ground.button) }
}

/** The patch while it's being mended: how it looks, and what it still needs. */
@Composable
internal fun PatchTile(patch: PatchDetail, onDigIn: (String) -> Unit) {
    Tile(isMarked = patch.soil.any { it.canDigIn }) {
        Text(patch.ground.name, style = MaterialTheme.typography.titleSmall)
        patch.looks.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (patch.isMended) Text(patch.ground.ready, style = MaterialTheme.typography.bodyMedium, color = Milk, modifier = Modifier.padding(top = 8.dp))
        patch.soil.forEach { SoilRow(it, onDigIn = { onDigIn(it.id) }) }
    }
}

@Composable
private fun SoilRow(part: SoilDetail, onDigIn: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(part.name, style = MaterialTheme.typography.labelLarge)
            Text(if (part.canDigIn) "You have it." else part.from, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        if (part.canDigIn) OtherButton(onClick = onDigIn) { Text("Dig it in") }
        else if (part.soFar.isNotEmpty()) Text(part.soFar, style = MaterialTheme.typography.labelLarge, color = Milk)
    }
}
