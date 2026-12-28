package com.liquidcode7.hearthcraft.barrows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.engine.Leaf
import com.liquidcode7.hearthcraft.ui.screen.SCREEN_EDGE
import com.liquidcode7.hearthcraft.ui.screen.Tile
import com.liquidcode7.hearthcraft.ui.screen.firstName
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState

/** The leaves that can do something for this person. Tapping one fills their pipe. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LeafSheet(member: BandMemberWithState, theirs: Leaf?, onPick: (Leaf?) -> Unit, onClose: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("A pipe for ${firstName(member.name)}", style = MaterialTheme.typography.titleLarge)
            Leaf.entries.filter { it.suits(member.role.lowercase()) }.forEach { leaf ->
                Tile(isMarked = leaf == theirs, onClick = { onPick(leaf) }) {
                    Text(nameOf(leaf), style = MaterialTheme.typography.titleSmall)
                    Text(effectOf(leaf), style = MaterialTheme.typography.bodySmall, color = Sage)
                }
            }
            if (theirs != null) OutlinedButton(onClick = { onPick(null) }, modifier = Modifier.fillMaxWidth()) { Text("No pipe") }
        }
    }
}

// Longbottom Leaf, Southern Star, Southlinch, sweet galenas and westmansweed are Tolkien's names. The other two are made up, for Wes to check.
internal fun nameOf(leaf: Leaf): String = when (leaf) {
    Leaf.SECOND_WIND -> "Longbottom Leaf"
    Leaf.COURAGE -> "Southern Star"
    Leaf.LAST_LIGHT -> "Westmansweed"
    Leaf.GOOD_REST -> "Sweet Galenas"
    Leaf.SHRUG_IT_OFF -> "Staddle Brown"
    Leaf.STEADY_HANDS -> "Hornblower's Best"
    Leaf.HOPE -> "Southlinch"
}

internal fun effectOf(leaf: Leaf): String = when (leaf) {
    Leaf.SECOND_WIND -> "The first time they drop below a quarter health, they get 4% back."
    Leaf.COURAGE -> "When Aldric falls, they don't lose heart for the first 30 seconds."
    Leaf.LAST_LIGHT -> "The first time he runs out of mana, he gets 3% back."
    Leaf.GOOD_REST -> "The next campfire gives back 55% of the health they've lost, not half."
    Leaf.SHRUG_IT_OFF -> "Wounds don't make them weaker in this fight."
    Leaf.STEADY_HANDS -> "What their stance costs them is a little smaller."
    Leaf.HOPE -> "Inspirations are 5% likelier, for each of them who smokes it."
}
