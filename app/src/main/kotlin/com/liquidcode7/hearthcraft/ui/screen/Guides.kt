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
    GuideEntry("Levels", "Each level is a roll for every stat, and people mostly grow in what they're best at. About one level in ten is a great one, and gives three points in each of their best. Bad luck only goes so far."),
    GuideEntry("The Captain's presence", "While he stands, the others hit harder. His Might makes it stronger. It stops the moment he falls.")
)

internal val SKILLS_GUIDE = listOf(
    GuideEntry("Points", "They get a point at some levels, and each skill costs one. Tap a skill to read what it does, then learn it with the button under the tree."),
    GuideEntry("Faint skills", "A skill gets clear once they learn the one before it, and stays clear after that."),
    GuideEntry("Colors", "Red is damage. Green is staying alive. Yellow helps the others and weakens the enemy."),
    GuideEntry("Left or right", "Each color starts with one skill, then splits. You can only climb one side at a time, and learning on the other side swaps to it. The sides mean the same for everyone. In red, left is lucky blows and right is steady damage. In green, left is healing and saving, and right is taking less damage. In yellow, left lifts friends and right weakens the enemy."),
    GuideEntry("A gold 2", "Two skills fit in that place, and they can have one or the other. Tap the circle to see both."),
    GuideEntry("The last skill", "The star at the top opens at level 12, and either side leads to it."),
    GuideEntry("Changing your mind", "It's free at home, as often as you like. At a campfire, whoever gives up a skill gets no rest there. A fight that's already going keeps the skills it started with."),
    GuideEntry("Two of the same", "If two of them make the enemy hit softer in the same way, only the stronger one counts.")
)

internal val FOOD_GUIDE = listOf(
    GuideEntry("Meals", "A meal adds points to one stat. It adds the same whoever eats it."),
    GuideEntry("Quality", "Better cooking adds more points. In Bree-land a Common meal adds 8, a Fine one 10, a Superb one 13 and a Pristine one 16. Food from further along the Road adds more."),
    GuideEntry("Pipe-weed", "You have to find a leaf growing wild before you can plant it. Old Toby is for the cook: a pipe while you cook with care gives more XP. The others are for the company, and each does one small thing in a fight. Old Toby gets better in the jar. The others are as good fresh. It comes from the West, so past Bree the ground has to be mended before it will grow."),
    GuideEntry("Ale", "Win the competition at the Pony, and they'll sell your ale. The yeast sets how good it can get, and time in the barrel gets it there. A round shared after a win gives a little more XP. The flavor says what it helps with on tap, and it only runs out as it's used."),
    GuideEntry("Cooking level", "Every dish you cook raises it. A higher level means better food, and quicker cooking. Food from each new land is harder to cook, and has more to teach you."),
    GuideEntry("Cooking with care", "This is how you learn. It takes longer, gives better food, and better food gives more XP. Your first few batches are short ones."),
    GuideEntry("Cooking quickly", "It puts food on the table soon, and gives very little XP."),
    GuideEntry("Dark Hours", "It's a Dark Hour when the Keeper can't get anyone else up and two of them are down or close to it. One of the company may do something extraordinary. The better they ate, the likelier it is.")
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
