package com.liquidcode7.hearthcraft.barrows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.ui.screen.GradeBadge
import com.liquidcode7.hearthcraft.ui.screen.SCREEN_EDGE
import com.liquidcode7.hearthcraft.ui.screen.Tile
import com.liquidcode7.hearthcraft.ui.screen.firstName
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState

/** What's left to eat, for one person. Tapping a meal gives it to them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PackSheet(member: BandMemberWithState, grade: Grade, trip: Trip, onPick: (Meal?) -> Unit, onClose: () -> Unit) {
    val id = member.memberId
    ModalBottomSheet(
        onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("A meal for ${firstName(member.name)}", style = MaterialTheme.typography.titleLarge)
            trip.eaten[id]?.let { Text("They've had: ${it.name}. A new meal replaces it.", style = MaterialTheme.typography.bodyMedium) }
            trip.packLeft.forEach { (meal, left) ->
                val isTheirs = trip.giving[id] == meal
                if (left == 0 && !isTheirs) return@forEach
                Tile(isMarked = isTheirs, onClick = { onPick(meal) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(meal.name, style = MaterialTheme.typography.titleSmall)
                            Text(effectOf(meal, grade), style = MaterialTheme.typography.bodySmall, color = Sage)
                        }
                        GradeBadge(grade.ordinal)
                        Text("×$left", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            if (id in trip.giving) OutlinedButton(onClick = { onPick(null) }, modifier = Modifier.fillMaxWidth()) {
                Text(trip.eaten[id]?.let { "Stay on the ${it.name}" } ?: "Put it back")
            }
        }
    }
}
