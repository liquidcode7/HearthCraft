package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.HiddenKind
import com.liquidcode7.hearthcraft.data.model.HiddenNews
import com.liquidcode7.hearthcraft.data.model.HiddenPlace
import com.liquidcode7.hearthcraft.ui.theme.Sage

/** What they found at a place like the waystone. It says what's there, and never why. */
@Composable
internal fun HiddenPage(place: HiddenPlace, news: HiddenNews, isLit: Boolean, onLight: () -> Unit, onDone: () -> Unit) =
    FullPage(onClose = onDone, beside = { Text(place.name, style = MaterialTheme.typography.titleLarge) }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val isBeacon = place.kind == HiddenKind.LIGHT
            val words = if (isBeacon && isLit) (news.words + place.later).distinct() else news.words
            words.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            val kept = if (isBeacon && isLit) listOfNotNull(place.keepsake?.name) else emptyList()
            val found = (news.found + kept).distinct()
            if (found.isNotEmpty()) Text("You bring home: ${found.joinToString(", ") { it.replaceFirstChar(Char::lowercase) }}.", style = MaterialTheme.typography.bodyMedium, color = Sage)
            if (isBeacon && !isLit) OtherButton(onClick = onLight, modifier = Modifier.fillMaxWidth()) { Text("Light it") }
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) { Text("Go on") }
    }
