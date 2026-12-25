package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.BuildConfig
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.HomeViewModel

/** Something with a timer: a pot, a day out or a fight. */
private data class Running(val kind: String, val name: String, val startedAtMs: Long, val durationMs: Long, val color: Color, val route: String)

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit = {},
    onOpenJournal: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
    bandViewModel: BandViewModel = hiltViewModel()
) {
    val gathering by viewModel.gatheringProgress.collectAsState()
    val cooking by viewModel.cookingProgress.collectAsState()
    val outing by viewModel.gatheringSession.collectAsState()
    val pot0 by viewModel.cookingSession0.collectAsState()
    val pot1 by viewModel.cookingSession1.collectAsState()
    val potName0 by viewModel.cookingRecipeName0.collectAsState()
    val potName1 by viewModel.cookingRecipeName1.collectAsState()
    val fight by viewModel.encounterSession.collectAsState()
    val fightName by viewModel.encounterName.collectAsState()
    val bedsGrowing by viewModel.activeGrowingCount.collectAsState()
    val members by bandViewModel.members.collectAsState()

    val fightTimer = fight?.let { Running("Fighting", fightName.orEmpty(), it.startedAtMs, it.durationMs, Danger, "missions") }
    val fire1 = pot0?.let { Running("Fire 1", potName0 ?: "Cooking", it.startedAtMs, it.durationMs, Brass, "kitchen") }
    val fire2 = pot1?.let { Running("Fire 2", potName1 ?: "Cooking", it.startedAtMs, it.durationMs, Brass, "kitchen") }
    val dayOut = outing?.let { Running("Gathering", "Out gathering", it.startedAtMs, it.durationMs, Good, "gather") }
    val main = fightTimer ?: fire1 ?: fire2 ?: dayOut

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp)
    ) {
        ScreenTitle(
            when (main) {
                null       -> "The hearth is quiet"
                fightTimer -> "The band is away"
                dayOut     -> "Out in the wild"
                else       -> "Something is on the fire"
            }
        )
        Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (main != null) TimerRing(main.name, main.kind, main.startedAtMs, main.durationMs, main.color, onClick = { onNavigate(main.route) })
            else QuietRing(onClick = { onNavigate("kitchen") })
        }
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            if (main == null || main != fire1) SmallTimer("Fire 1", fire1, idle = "Free", onClick = { onNavigate("kitchen") })
            if (main == null || main != fire2) SmallTimer("Fire 2", fire2, idle = "Free", onClick = { onNavigate("kitchen") })
            if (main == null || main != dayOut) {
                SmallTimer("Gathering", dayOut, idle = "Go", onClick = { onNavigate("gather") }, isReady = outing?.pendingResultJson != null)
            }
            SmallTimer(if (bedsGrowing == 1) "Garden bed" else "Garden beds", null, idle = "$bedsGrowing", onClick = { onNavigate("gather") })
        }

        Entry(onClick = { onNavigate("band") }) {
            Row(modifier = Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("The company", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (fight != null) "Out fighting" else companyLine(alive = members.count { it.isAlive }, wounded = members.count { it.isAlive && !it.isFit }),
                        style = MaterialTheme.typography.bodySmall, color = Sage
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { members.forEach { Face(it.name, it.role, size = 38.dp) } }
            }
        }
        Entry {
            Row(modifier = Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                SkillBar("Cooking", cooking.level, cooking.earned, cooking.needed, Modifier.weight(1f))
                SkillBar("Gathering", gathering.level, gathering.earned, gathering.needed, Modifier.weight(1f))
            }
        }
        HomeLink("House of Healing", companyRest(members.count { it.isAlive && !it.isFit }), onClick = { onNavigate("hoh") })
        HomeLink("Journal", "", onClick = onOpenJournal)
        HorizontalDivider()
        Text(
            "Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = Sage,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

@Composable
private fun HomeLink(name: String, status: String, onClick: () -> Unit) {
    Entry(onClick = onClick) {
        Row(modifier = Modifier.padding(vertical = 13.dp)) {
            Text(name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text(status, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
    }
}

/** What's running, large, with its ring filling as the time passes. */
@Composable
internal fun TimerRing(name: String, kind: String, startedAtMs: Long, durationMs: Long, color: Color, onClick: (() -> Unit)? = null) {
    val now = rememberNow()
    val left = (startedAtMs + durationMs - now).coerceAtLeast(0L)
    Ring(
        fraction = 1f - left.toFloat() / durationMs.coerceAtLeast(1L), color = color, size = 224.dp, stroke = 9.dp,
        modifier = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.width(164.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, maxLines = 3)
            Text(clock(left), style = MaterialTheme.typography.displaySmall)
            Text(kind, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
    }
}

@Composable
private fun QuietRing(onClick: () -> Unit) {
    Ring(fraction = 0f, color = Brass, size = 224.dp, stroke = 9.dp, modifier = Modifier.clickable(onClick = onClick)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Both fires are out", style = MaterialTheme.typography.titleSmall)
            Text("Cook something", style = MaterialTheme.typography.labelLarge, color = Brass)
        }
    }
}

@Composable
private fun SmallTimer(label: String, running: Running?, idle: String, onClick: () -> Unit, isReady: Boolean = false) {
    val now = rememberNow()
    val left = running?.let { (it.startedAtMs + it.durationMs - now).coerceAtLeast(0L) } ?: 0L
    Column(modifier = Modifier.width(84.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Ring(
            fraction = when { isReady -> 1f; running == null -> 0f; else -> 1f - left.toFloat() / running.durationMs.coerceAtLeast(1L) },
            color = if (isReady) Brass else running?.color ?: Brass, size = 68.dp, stroke = 5.dp
        ) {
            Text(
                when { isReady -> "Back"; running == null -> idle; else -> clock(left) },
                style = MaterialTheme.typography.labelLarge, color = if (isReady) Brass else MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

/** 96 seconds as "1:36". */
internal fun clock(ms: Long): String = "%d:%02d".format(ms / 60_000, ms / 1000 % 60)

/** How many of the company could go out now. The wounded can't. */
internal fun companyLine(alive: Int, wounded: Int): String = when {
    alive == 0       -> "Nobody left"
    wounded == 0     -> "$alive ready"
    wounded >= alive -> "All wounded"
    else             -> "${alive - wounded} ready, $wounded wounded"
}

private fun companyRest(wounded: Int): String = if (wounded > 0) "$wounded recovering" else "All well"
