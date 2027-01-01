package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.LogQuest
import com.liquidcode7.hearthcraft.ui.viewmodel.QuestStep
import com.liquidcode7.hearthcraft.ui.viewmodel.QuestViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.Stay

/** Everything anyone has asked of them, by land: what's open, and what's finished, to read again. */
@Composable
fun QuestsTab(stay: Stay, onGoTo: (Place) -> Unit, onOpenRoad: () -> Unit, viewModel: QuestViewModel = hiltViewModel()) {
    val lists by viewModel.lists.collectAsState()
    var isFinished by rememberSaveable { mutableStateOf(false) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val quests = lists ?: return
    val shown = if (isFinished) quests.finished else quests.open

    ScrollingColumn {
        SortSelector(listOf(false to "Open, ${quests.open.values.sumOf { it.size }}", true to "Finished, ${quests.finished.values.sumOf { it.size }}"), isFinished, { isFinished = it; openId = null })
        if (shown.isEmpty()) Text(if (isFinished) "Nothing finished yet." else "Nobody needs anything right now. People ask for help once they know you.", style = MaterialTheme.typography.bodyMedium)
        shown.forEach { (land, inLand) ->
            SectionHeading(land)
            inLand.forEach { quest ->
                if (isFinished) FinishedQuest(quest, isOpen = quest.id == openId, onTap = { openId = quest.id.takeIf { it != openId } })
                else OpenQuest(quest, onTap = { openId = quest.id })
            }
        }
    }
    if (!isFinished) quests.open.values.flatten().find { it.id == openId }?.let { quest ->
        QuestPage(quest, stay, awayIn = viewModel.landName(quest.landId), onClose = { openId = null }, onGoTo = { openId = null; onGoTo(it) }, onOpenRoad = { openId = null; onOpenRoad() })
    }
}

@Composable
private fun OpenQuest(quest: LogQuest, onTap: () -> Unit) = LineTile(quest.title, quest.giver, quest.progress, quest.isReady, onTap)

/** One thing in a line, with how it's going at the end. Tapping it opens its page. */
@Composable
internal fun LineTile(title: String, under: String, status: String, isReady: Boolean, onTap: () -> Unit) = Tile(isMarked = isReady, onClick = onTap) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (under.isNotEmpty()) Text(under, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        Text(status, style = MaterialTheme.typography.labelLarge, color = if (isReady) Good else Milk)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Brass)
    }
}

/** Just the name until it's tapped. Then the whole story, and how it ended. */
@Composable
private fun FinishedQuest(quest: LogQuest, isOpen: Boolean, onTap: () -> Unit) = Tile(onClick = onTap) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(quest.title, style = MaterialTheme.typography.titleMedium)
            Text(quest.giver, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        Icon(if (isOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = if (isOpen) "Close" else "Open", tint = Brass)
    }
    if (isOpen) {
        Words("The story", quest.story)
        Words("How it ended", quest.ending)
        Words("What you got", listOf(quest.reward))
    }
}

/** One open quest, over the whole screen. Nothing is handed over here: the button goes to where that happens. */
@Composable
private fun QuestPage(quest: LogQuest, stay: Stay, awayIn: String, onClose: () -> Unit, onGoTo: (Place) -> Unit, onOpenRoad: () -> Unit) =
    FullPage(onClose, beside = { Text(quest.title, style = MaterialTheme.typography.headlineSmall) }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            QuestWords(quest)
        }
        val isOnTheRoad = stay.journey != null
        val isHere = !isOnTheRoad && stay.land.id == quest.landId
        if (!isHere) Text(
            "You're ${if (isOnTheRoad) "on the Road" else "in ${stay.land.nameInText}"}. This is in $awayIn.",
            style = MaterialTheme.typography.bodySmall, color = Sage, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        if (isHere) Button(onClick = { onGoTo(quest.place) }, modifier = BOTTOM_BUTTON) { Text("Go to the ${nameIn(quest.place, stay)} page") }
        else if (!isOnTheRoad) Button(onClick = onOpenRoad, modifier = BOTTOM_BUTTON) { Text("See the Road") }
    }

/** Who asked, their story, what it takes and what they'll get. The same in the log and at the inn. */
@Composable
internal fun QuestWords(quest: LogQuest) = Column {
    Text(quest.giver, style = MaterialTheme.typography.bodyMedium, color = Sage)
    Words("The story", quest.story)
    Words("What you've heard", quest.heard)
    Steps(quest)
    Words("What you'll get", listOf(quest.reward) + quest.opens)
}

private val BOTTOM_BUTTON = Modifier.fillMaxWidth().padding(vertical = 12.dp)

@Composable
private fun Steps(quest: LogQuest) {
    if (quest.steps.isNotEmpty()) {
        Heading("What it takes")
        quest.steps.forEach { StepLine(it) }
        if (quest.isReady) Text("You have everything it takes.", style = MaterialTheme.typography.bodyMedium, color = Good)
    }
    val tried = quest.tried ?: return
    Heading("What you've tried")
    if (tried.isEmpty()) Text("Nothing yet.", style = MaterialTheme.typography.bodyMedium)
    tried.forEach { (what, said) ->
        Text(what, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
        Text(said, style = MaterialTheme.typography.bodySmall, color = Sage)
    }
}

@Composable
private fun StepLine(step: QuestStep) = Column(Modifier.padding(bottom = 10.dp)) {
    val isDone = step.soFar >= step.of
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(step.words, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (isDone) Text("Done", style = MaterialTheme.typography.labelLarge, color = Good)
        else if (step.of > 1) Text("${step.soFar} of ${step.of}", style = MaterialTheme.typography.labelLarge)
    }
    if (step.of > 1) Bar(step.soFar.toFloat() / step.of, if (isDone) Good else Brass, Modifier.fillMaxWidth().padding(top = 6.dp))
}

@Composable
private fun Heading(words: String) = Text(words, style = MaterialTheme.typography.labelLarge, color = Brass, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))

@Composable
internal fun Words(heading: String, words: List<String>) {
    val said = words.filter { it.isNotEmpty() }
    if (said.isEmpty()) return
    Heading(heading)
    said.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 6.dp)) }
}
