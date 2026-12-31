package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Coronavirus
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonalInjury
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidcode7.hearthcraft.data.model.EffectInfo
import com.liquidcode7.hearthcraft.data.model.Skill
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.engine.FIGHT_SPEED
import com.liquidcode7.hearthcraft.engine.SkillEffect
import com.liquidcode7.hearthcraft.engine.State
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage

private val CHIP = 26.dp
private val CHIP_HEIGHT = 32.dp
private val CHIP_GAP = 3.dp

// These say how many there are. The other amounts are percentages.
private val COUNTED = setOf(State.WOUNDS.name, State.LUCKY_NEXT.name, SkillEffect.HARDER_EACH_HIT.name, "BAND")

/** What hurts comes first, then what's running out, then what just stays. */
internal fun inReadingOrder(effects: List<EffectInfo>): List<EffectInfo> =
    effects.sortedWith(compareBy({ !it.hurts }, { it.effect.until == 0 }))

/** The number on an effect: the seconds left as the player counts them, or how much there is of it. */
internal fun numberOn(info: EffectInfo, tick: Int): String = with(info.effect) {
    when {
        until > 0 -> "${(until - tick + FIGHT_SPEED - 1).coerceAtLeast(0) / FIGHT_SPEED}s"
        amount == 0 -> ""
        id in COUNTED -> "×$amount"
        else -> "$amount%"
    }
}

/** What's happening to someone as small pictures, green for what's good for them and red for what's bad. It keeps its room, so nothing jumps. */
@Composable
internal fun EffectRow(effects: List<EffectInfo>, tick: Int, trees: SkillTrees, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().height(CHIP_HEIGHT)) {
        val room = ((maxWidth + CHIP_GAP) / (CHIP + CHIP_GAP)).toInt().coerceAtLeast(1)
        val happening = inReadingOrder(effects.filter { !it.isSteady })
        val shown = happening.take(if (happening.size > room) room - 1 else room)
        Row(horizontalArrangement = Arrangement.spacedBy(CHIP_GAP)) {
            shown.forEach { Chip(it, tick, trees) }
            if (happening.size > shown.size) MoreChip(happening.size - shown.size)
        }
    }
}

@Composable
private fun Chip(info: EffectInfo, tick: Int, trees: SkillTrees) {
    val number = numberOn(info, tick)
    val color = if (info.hurts) Danger else Good
    FixedTextSize {
        Column(
            modifier = Modifier.size(CHIP, CHIP_HEIGHT).background(color.copy(alpha = 0.18f), RoundedCornerShape(5.dp)).border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                .clearAndSetSemantics { contentDescription = "${info.name} $number".trim() },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
        ) {
            Icon(iconFor(info, trees), contentDescription = null, tint = color, modifier = Modifier.size(if (number.isEmpty()) 20.dp else 16.dp))
            if (number.isNotEmpty()) Text(number, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp), color = Milk, maxLines = 1)
        }
    }
}

@Composable
private fun MoreChip(more: Int) = FixedTextSize {
    Box(Modifier.size(CHIP, CHIP_HEIGHT), contentAlignment = Alignment.Center) { Text("+$more", style = MaterialTheme.typography.labelSmall, color = Sage) }
}

/** Everything on one person or the enemy, in words. It keeps up with the fight. [idle] are the skills of theirs that aren't in [effects]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EffectSheet(
    name: String, effects: List<EffectInfo>, idle: List<Skill>, tick: Int, trees: SkillTrees, nameOfRole: (String) -> String,
    isPaused: Boolean, onPause: () -> Unit, onClose: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = DoorRaised) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onPause) { Text(if (isPaused) "Go on" else "Pause") }
            }
            val (steady, happening) = effects.partition { it.isSteady }
            val (bad, good) = happening.partition { it.hurts }
            EffectList("Hurting them", bad, Danger, tick, trees, nameOfRole)
            EffectList("Helping them", good, Good, tick, trees, nameOfRole)
            if (happening.isEmpty()) Text("Nothing right now.", style = MaterialTheme.typography.bodyMedium, color = Sage)
            EffectList("From skills and what they brought", steady, Sage, tick, trees, nameOfRole)
            if (idle.isNotEmpty()) {
                Text("Their other skills", style = MaterialTheme.typography.titleSmall, color = Sage)
                idle.forEach { Words(it.name, it.words, Sage) }
            }
        }
    }
}

@Composable
private fun EffectList(title: String, effects: List<EffectInfo>, color: Color, tick: Int, trees: SkillTrees, nameOfRole: (String) -> String) {
    if (effects.isEmpty()) return
    Text(title, style = MaterialTheme.typography.titleSmall, color = color)
    inReadingOrder(effects).forEach { info ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip(info, tick, trees)
            Words(info.name + if (info.skill != null) ", from ${nameOfRole(info.byRole)}" else "", info.text, Milk)
        }
    }
}

@Composable
private fun Words(name: String, text: String, color: Color) = Column {
    Text(name, style = MaterialTheme.typography.titleSmall, color = color)
    Text(text, style = MaterialTheme.typography.bodySmall, color = color)
}

/** A skill keeps its picture from the skill tree. The others are named in effects.json. */
private fun iconFor(info: EffectInfo, trees: SkillTrees): ImageVector =
    info.skill?.let { skill -> trees.of(info.byRole)?.let { iconOf(it, skill) } } ?: when (info.icon) {
        "stopped" -> Icons.Default.Block
        "free" -> Icons.Default.LockOpen
        "dark" -> Icons.Default.DarkMode
        "poison" -> Icons.Default.Coronavirus
        "cold" -> Icons.Default.AcUnit
        "wound" -> Icons.Default.PersonalInjury
        "heartbroken" -> Icons.Default.HeartBroken
        "healing" -> Icons.Default.Healing
        "luck" -> Icons.Default.Casino
        "banner" -> Icons.Default.Flag
        "brave" -> Icons.Default.LocalFireDepartment
        "staff" -> Icons.Default.AutoFixHigh
        "sun" -> Icons.Default.WbSunny
        "draught" -> Icons.Default.LocalDrink
        "relic" -> Icons.Default.Diamond
        "food" -> Icons.Default.Restaurant
        "growing" -> Icons.Default.TrendingUp
        "armor" -> Icons.Default.Security
        "blood" -> Icons.Default.Bloodtype
        "blow" -> Icons.Default.Gavel
        "hunt" -> Icons.Default.Pets
        "quarrel" -> Icons.Default.Forum
        "leaf" -> Icons.Default.SmokingRooms
        else -> Icons.Default.AutoAwesome
    }
