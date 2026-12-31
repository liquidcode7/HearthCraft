package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.TabRowDefaults
import com.liquidcode7.hearthcraft.ui.theme.Milk
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Sage
import kotlinx.coroutines.flow.drop
import kotlin.math.abs

/** A section with tabs under its name. Tap a tab or swipe between them. */
@Composable
fun TabbedSection(
    section: Section,
    tab: Int,
    onTab: (Int) -> Unit,
    isWaiting: (Place) -> Boolean = { false },
    beside: @Composable RowScope.() -> Unit = {},   // sits at the right of the section's name
    under: @Composable () -> Unit = {},             // between the name and the tabs
    backdrop: Backdrop? = null,
    nameOf: (Place) -> String = Place::label,
    content: @Composable (Place) -> Unit
) {
    val places = placesIn(section)
    val pager = rememberPagerState(initialPage = tab, pageCount = { places.size })
    val tellTab by rememberUpdatedState(onTab)
    LaunchedEffect(tab) { if (pager.currentPage != tab) pager.animateScrollToPage(tab) }
    // The first value is only where the pager starts. Reporting it would undo a shortcut from Home.
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { tellTab(it) } }

    Box(modifier = Modifier.fillMaxSize()) {
        backdrop?.let { BackdropPicture(it, awayFromTab = { abs(pager.getOffsetDistanceInPages(it.place.tab)) }) }
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(start = SCREEN_EDGE, end = SCREEN_EDGE, top = 12.dp)) {
                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(section.label, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    beside()
                }
                under()
            }
            TabRow(selectedTabIndex = tab, containerColor = Color.Transparent, contentColor = Milk, modifier = Modifier.padding(horizontal = SCREEN_EDGE),
                indicator = { TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(it[tab]), color = Milk) }) {
                places.forEachIndexed { i, place ->
                    Tab(selected = i == tab, onClick = { onTab(i) }, selectedContentColor = Milk, unselectedContentColor = Sage, text = {
                        // The dot sits beside the word, because a badge on top covers its last letter.
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(nameOf(place), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            if (isWaiting(place)) WaitingDot()
                        }
                    })
                }
            }
            HorizontalDivider()
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page -> content(places[page]) }
        }
    }
}
