package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.GuideEntry
import com.liquidcode7.hearthcraft.ui.theme.Brass

// What the Journal used to explain, now behind a "?" where it's needed. Fights have theirs in fight_guide.json.

internal val STATS_GUIDE = listOf(
    GuideEntry("Might", "Every hit hurts a little less. The Warden, the Captain and a melee Fighter strike harder with it."),
    GuideEntry("Agility", "A chance to avoid a hit completely. A ranged Fighter strikes harder with it."),
    GuideEntry("Vitality", "More health. The surest way to last longer, and the only one that helps against a steady drain."),
    GuideEntry("Will", "The Keeper's magic and healing, and the Captain's Light and healing hands. Others get little from it for now."),
    GuideEntry("Fate", "Now and then, one hit or heal is five times as strong. For a while after, another is much likelier, up to five in a row. No food raises it."),
    GuideEntry("The Captain's presence", "While he stands, the others hit harder. His Might makes it stronger. It stops the moment he falls.")
)

internal val FOOD_GUIDE = listOf(
    GuideEntry("Meals", "A meal adds points to one stat. It adds the most to what the eater is already good at."),
    GuideEntry("Quality", "Better cooking adds more points. For someone's best stat, a Fine meal starts at about 10 and a Pristine one at about 14."),
    GuideEntry("Pipe-weed", "Old Toby is for the cook: a pipe while you cook with care gives more XP. Southlinch is for the company: a pipe before a fight gives everyone more Fate. Both get stronger in the jar."),
    GuideEntry("Ale", "Win the competition at the Pony, and they'll sell your ale. The yeast sets how good it can get, and time in the barrel gets it there. A round shared after a win gives a little more XP."),
    GuideEntry("XP", "Each dish has its own XP. The more you have, the likelier it is to come out well, and the quicker it cooks."),
    GuideEntry("Cooking with care", "This is how you learn. It takes longer, gives better food, and better food gives more XP. Your first few batches are short ones."),
    GuideEntry("Cooking quickly", "It puts food on the table soon, and gives very little XP."),
    GuideEntry("Bree-land food", "It can only add so much, however strong someone gets. A band that outgrows Bree-land needs food from further off."),
    GuideEntry("Dark Hours", "When someone can't get back up and a second person is close to it, one of the company may do something extraordinary. The better they ate, the likelier it is.")
)

/** A round "?" that opens a short explanation. */
@Composable
fun HelpButton(title: String, entries: List<GuideEntry>, modifier: Modifier = Modifier) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { isOpen = true },
        modifier = modifier.size(44.dp).semantics { contentDescription = "$title, explained" },
        shape = CircleShape, border = BorderStroke(1.dp, Brass), contentPadding = PaddingValues(0.dp)
    ) { Text("?", style = MaterialTheme.typography.labelLarge, color = Brass) }
    if (isOpen) GuideDialog(title, entries, onClose = { isOpen = false })
}

/** The way into the battle guide. It has its name on it, because fights take more explaining than a stat does. */
@Composable
fun BattleGuideButton(entries: List<GuideEntry>) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { isOpen = true }, border = BorderStroke(1.dp, Brass)) { Text("Battle guide", color = Brass) }
    if (isOpen) GuideDialog("Battle guide", entries, onClose = { isOpen = false })
}

@Composable
internal fun GuideDialog(title: String, entries: List<GuideEntry>, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                entries.forEach { entry ->
                    Column {
                        Text(entry.name, style = MaterialTheme.typography.labelMedium, color = Brass)
                        Text(entry.text, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
}
