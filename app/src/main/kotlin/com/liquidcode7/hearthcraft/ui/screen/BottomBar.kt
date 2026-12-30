// The larger round Home button in the middle, and a tap on the open section going back to its
// start, come from Idle Fantasy's ui/navigation/AppNavigation.kt.
//   Idle Fantasy: Copyright (C) Tristin Baker and contributors, GPL-3.0
//   https://github.com/tristinbaker/IdleFantasy
// Changed for HearthCraft in December 2026: its own sections, look and dots.
package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.Ready
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage

/** The five sections. It stays on screen everywhere. */
@Composable
fun BottomBar(open: Section?, isWaiting: (Section) -> Boolean, ground: Color, onTap: (Section) -> Unit) {
    NavigationBar(containerColor = ground) {
        Section.entries.forEach { section ->
            val isOpen = section == open
            NavigationBarItem(
                selected = isOpen,
                onClick = { onTap(section) },
                icon = { if (section == Section.HOME) HomeIcon(isOpen, isWaiting(section)) else SectionIcon(section, isWaiting(section)) },
                label = { Text(section.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Milk, selectedTextColor = Milk, indicatorColor = Color.Transparent,
                    unselectedIconColor = Sage, unselectedTextColor = Sage
                )
            )
        }
    }
}

@Composable
private fun HomeIcon(isOpen: Boolean, isWaiting: Boolean) = Box {
    Box(
        modifier = Modifier.size(46.dp).clip(CircleShape).background(if (isOpen) Milk else DoorLine),
        contentAlignment = Alignment.Center
    ) {
        Icon(Section.HOME.icon, contentDescription = null, tint = if (isOpen) Door else Milk)
    }
    if (isWaiting) WaitingDot(Modifier.align(Alignment.TopEnd))
}

@Composable
private fun SectionIcon(section: Section, isWaiting: Boolean) {
    Box {
        Icon(section.icon, contentDescription = null)
        // Clear of the icon, or the dot disappears into it when the section is open.
        if (isWaiting) WaitingDot(Modifier.align(Alignment.TopEnd).offset(x = 11.dp, y = (-3).dp))
    }
}

/** Something here needs the player. */
@Composable
fun WaitingDot(modifier: Modifier = Modifier) {
    Badge(modifier = modifier.size(10.dp).semantics { contentDescription = "Something is waiting" }, containerColor = Ready)
}
