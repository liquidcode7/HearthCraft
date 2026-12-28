package com.liquidcode7.hearthcraft.ui.screen

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.Grown
import com.liquidcode7.hearthcraft.data.model.MemberStats
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.data.model.levelProgress
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState

private const val FILL_MS = 1400
private const val APART_MS = 350     // one after another, so four level-ups are four dings
private const val POP = 1.5f
private const val GREAT_POP = 2.2f   // a great level jumps out further

/** Everyone's XP bar, filling with what the fight gave them. It only plays once for each fight. */
@Composable
internal fun XpGained(foughtAtMs: Long, xp: Int, members: List<BandMemberWithState>, gained: (String, Int, Int) -> Grown, skills: SkillTrees) {
    var hasPlayed by rememberSaveable(foughtAtMs) { mutableStateOf(false) }
    val ding = rememberDing()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("+$xp XP each", style = MaterialTheme.typography.titleMedium, color = Brass)
        members.forEachIndexed { place, member ->
            XpBar(
                member, before = (member.combatXp - xp).coerceAtLeast(0), waitMs = place * APART_MS, isStill = hasPlayed, onLevelUp = ding,
                onFull = { if (place == members.lastIndex) hasPlayed = true }, gained, skills
            )
        }
    }
}

@Composable
private fun XpBar(
    member: BandMemberWithState, before: Int, waitMs: Int, isStill: Boolean, onLevelUp: () -> Unit, onFull: () -> Unit,
    gained: (String, Int, Int) -> Grown, skills: SkillTrees
) {
    val filled = remember(member.memberId) { Animatable(if (isStill) 1f else 0f) }
    val pop = remember(member.memberId) { Animatable(1f) }
    val startLevel = levelProgress(before).level
    val now = levelProgress(before + ((member.combatXp - before) * filled.value).toInt())

    LaunchedEffect(member.memberId) {
        if (filled.value == 1f) return@LaunchedEffect
        filled.animateTo(1f, tween(FILL_MS, delayMillis = waitMs, easing = FastOutSlowInEasing))
        onFull()
    }
    val given = remember(member.memberId, startLevel, now.level) { gained(member.memberId, startLevel, now.level) }
    val isGreat = given.greatLevels.isNotEmpty()

    LaunchedEffect(now.level) {
        if (now.level == startLevel || isStill) return@LaunchedEffect
        onLevelUp()
        pop.snapTo(if (now.level in given.greatLevels) GREAT_POP else POP)
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }

    val hasRisen = now.level > startLevel
    Column {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text(firstName(member.name), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).alignByBaseline())
            Text(
                "Level ${now.level}", style = MaterialTheme.typography.titleSmall, color = if (hasRisen) Brass else Sage,
                modifier = Modifier.alignByBaseline().graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    transformOrigin = TransformOrigin(1f, 0.5f)    // grows inward, so it stays on the screen
                }
            )
        }
        Bar(now.fraction, roleColor(member.role), Modifier.fillMaxWidth(), height = 10.dp)
        AnimatedVisibility(visible = hasRisen) {
            val points = if (skills.of(member.role) == null) 0 else skills.pointsAt(now.level) - skills.pointsAt(startLevel)
            Column(modifier = Modifier.padding(top = 4.dp)) {
                if (isGreat) Text("A great level", style = MaterialTheme.typography.titleLarge, color = Brass)
                Text(
                    listOf(statWords(given.stats), skillPointWords(points)).filter { it.isNotEmpty() }.joinToString(", "),
                    style = if (isGreat) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium, color = Good
                )
            }
        }
    }
}

internal fun skillPointWords(points: Int): String = if (points == 0) "" else "+$points skill ${if (points == 1) "point" else "points"}"

/** "+1 Might, +2 Vitality", leaving out whatever didn't change. */
internal fun statWords(gained: MemberStats): String = listOf(
    "Might" to gained.might, "Agility" to gained.agility, "Vitality" to gained.vitality, "Will" to gained.will, "Fate" to gained.fate
).filter { it.second > 0 }.joinToString(", ") { (stat, points) -> "+$points $stat" }

/** A small bell. It keeps quiet when the phone is on silent or vibrate. */
@Composable
private fun rememberDing(): () -> Unit {
    val context = LocalContext.current
    val sounds = remember {
        SoundPool.Builder().setMaxStreams(4)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build()
    }
    val bell = remember { sounds.load(context, R.raw.level_up, 1) }
    DisposableEffect(Unit) { onDispose { sounds.release() } }
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    return { if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) sounds.play(bell, DING_VOLUME, DING_VOLUME, 1, 0, 1f) }
}

private const val DING_VOLUME = 0.6f
