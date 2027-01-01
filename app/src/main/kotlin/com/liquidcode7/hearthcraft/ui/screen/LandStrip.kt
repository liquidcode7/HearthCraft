package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.RIVENDELL
import com.liquidcode7.hearthcraft.data.model.TROLLSHAWS
import com.liquidcode7.hearthcraft.ui.theme.RivendellStrip
import com.liquidcode7.hearthcraft.ui.theme.TrollshawsStrip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.ui.theme.BreeStrip
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.LoneLandsStrip
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.viewmodel.TravelViewModel

/** Which land they're in, across the top of every page. Once they have their packs, it's also the way to the Road, and the only one. [isOpen] is the Road's own page, and [dark] takes the strip's color away. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandStrip(travel: TravelViewModel, dark: Color?, isOpen: Boolean, onOpen: (Boolean) -> Unit) {
    val stay by travel.stay.collectAsState()
    val roads by travel.roads.collectAsState()
    val canTravel = roads != null
    Row(
        modifier = Modifier.fillMaxWidth().background(dark ?: when (stay.land.id) { LONE_LANDS -> LoneLandsStrip; TROLLSHAWS -> TrollshawsStrip; RIVENDELL -> RivendellStrip; else -> BreeStrip })
            .clickable(enabled = canTravel) { onOpen(true) }.heightIn(min = 40.dp).padding(horizontal = SCREEN_EDGE, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stay.land.name, style = MaterialTheme.typography.titleSmall, color = Milk, modifier = Modifier.weight(1f))
        if (canTravel) Text("The Road ›", style = MaterialTheme.typography.labelLarge, color = Milk)
    }
    if (isOpen && canTravel) ModalBottomSheet(onDismissRequest = { onOpen(false) }, containerColor = DoorRaised) {
        Panel { RoadChoices(travel, onLeave = { onOpen(false) }) }
    }
}
