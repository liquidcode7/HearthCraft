package com.liquidcode7.hearthcraft.ui.screen

import androidx.activity.compose.BackHandler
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
import com.liquidcode7.hearthcraft.ui.viewmodel.StoryPage

private val STORY_TOP = 24.dp       // the words sit high, so the picture shows below them

/** A few words on their own, before going on. Back puts the page away without going anywhere. */
@Composable
internal fun StoryPageView(page: StoryPage, onReadOn: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    Surroundings(page.picture, isStory = true) {
        Page(buttons = { Button(onClick = onReadOn, modifier = Modifier.fillMaxWidth()) { Text("Go on") } }) {
            Text(page.title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = STORY_TOP))
            Text(page.words, style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** Buttons that stay put under whatever scrolls. */
@Composable
internal fun Page(buttons: @Composable () -> Unit, content: @Composable () -> Unit) {
    Column {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) { content() }
        Column(modifier = Modifier.padding(horizontal = SCREEN_EDGE, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { buttons() }
    }
}
