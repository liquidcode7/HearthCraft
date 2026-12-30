package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.PatchDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.PipeWeedViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.SoilDetail

/** What the hobbit at the inn wants help with. Once they've said yes, the patch is in the Garden. */
@Composable
internal fun PatchOffer(viewModel: PipeWeedViewModel = hiltViewModel()) {
    val patch by viewModel.patch.collectAsState()
    val offered = patch?.takeIf { !it.isAsked } ?: return
    Tile {
        Text(offered.ground.name, style = MaterialTheme.typography.titleSmall)
        Text(offered.ground.story, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = viewModel::askAboutGround, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text(offered.ground.button) }
    }
}

/** The patch while it's being mended: how it looks, and what it still needs. */
@Composable
internal fun PatchTile(patch: PatchDetail, onDigIn: (String) -> Unit) {
    Tile(isMarked = patch.soil.any { it.canDigIn }) {
        Text(patch.ground.name, style = MaterialTheme.typography.titleSmall)
        patch.looks.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (patch.isMended) Text(patch.ground.ready, style = MaterialTheme.typography.bodyMedium, color = Brass, modifier = Modifier.padding(top = 8.dp))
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
        if (part.canDigIn) Button(onClick = onDigIn) { Text("Dig it in") }
        else if (part.soFar.isNotEmpty()) Text(part.soFar, style = MaterialTheme.typography.labelLarge, color = Brass)
    }
}
