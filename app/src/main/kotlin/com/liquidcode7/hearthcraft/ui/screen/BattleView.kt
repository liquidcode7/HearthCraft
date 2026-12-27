package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.engine.FIGHT_SPEED
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.liquidcode7.hearthcraft.engine.perSecond
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.FateRed
import com.liquidcode7.hearthcraft.ui.theme.HealthBad
import com.liquidcode7.hearthcraft.ui.theme.HealthGood
import com.liquidcode7.hearthcraft.ui.theme.HealthLow
import com.liquidcode7.hearthcraft.ui.theme.KeeperLightColor
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.NightRaised
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.theme.Sure
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlinx.serialization.json.Json

// A fight recorded by an older version can have things in it that are gone now.
private val recordingJson = Json { ignoreUnknownKeys = true }

/** The fight, second by second. Empty if there's no recording that can be read. */
internal fun recordingOf(ticks: EncounterTicks?): List<TickSnapshot> =
    ticks?.ticksJson?.let { json ->
        try { recordingJson.decodeFromString<List<TickSnapshot>>(json) } catch (_: Exception) { null }
    }.orEmpty()

/** A fight as it happens, or as it happened. Everything on it comes from the saved snapshots. */
@Composable
internal fun BattleView(
    missionName: String,
    stage: Stage?,
    startedAtMs: Long,
    durationMs: Long,
    ticks: EncounterTicks?,
    members: List<BandMemberWithState>,
    coldIds: Set<String>,
    inspirationName: (String) -> String,
    chargeLine: String,                      // empty when the enemy never charges
    onDarkHour: (Boolean) -> Unit,          // so the rest of the screen can go dark too
    onStopWatching: (() -> Unit)? = null    // only when it's a replay
) {
    val now = rememberNow(everyMs = 1000L / FIGHT_SPEED)    // once for each second of the fight

    // Unpacking these is slow, so it happens once for each fight.
    val snapshots: List<TickSnapshot> = remember(ticks?.ticksJson) { recordingOf(ticks) }
    val maxHealth: Map<String, Float> = remember(ticks?.memberMaxHpJson) { numbersById(ticks?.memberMaxHpJson.orEmpty()) }
    val bestSoFar: List<Float> = remember(snapshots) { bestBursts(snapshots) }

    val tick = if (ticks == null || durationMs <= 0) 0 else
        ((now - startedAtMs).coerceAtLeast(0L) * ticks.totalTicks / durationMs).toInt().coerceIn(0, ticks.totalTicks - 1)
    val snapshot = snapshots.getOrNull(tick)

    val hasBow = members.any { it.role.lowercase() == "fighter" && it.fighterBuild == "ranged" }
    val scene = sceneAt(snapshots, tick, hasBow)
    val damageTick = tickBeforeBlowLands(tick, scene)

    val nameOf = { id: String -> firstName(members.find { it.memberId == id }?.name ?: id) }
    val fate = fateAt(snapshots, tick)

    LaunchedEffect(snapshot?.darkHour) { onDarkHour(snapshot?.darkHour == true) }
    DisposableEffect(Unit) { onDispose { onDarkHour(false) } }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(missionName, style = MaterialTheme.typography.headlineSmall)
        if (ticks == null || snapshot == null) return@Column

        if (stage?.objective == FightType.HOLD) {
            // The planned length, not when this fight really ends, so a loss isn't given away.
            HoldClock((stage.durationSec - snapshot.tick).coerceAtLeast(0), stage.durationSec)
        } else {
            EnemyBar(snapshots[damageTick].bossResolve, ticks.bossMaxResolve, givesUpAt = stage?.takeIf { it.objective == FightType.FEND_OFF }?.let { it.breaksAtPct / 100f })
        }
        Moment(
            snapshot, inspirationName, scene,
            sceneStartedAtMs = startedAtMs + (scene?.startsAt ?: 0) * durationMs / ticks.totalTicks,
            isBlowOnItsWay = damageTick != tick,
            chargeLine = chargeLine.takeIf { isCharging(tick, stage?.chargeAtSec ?: 0) },
            fateCall = fate?.let { fateCall(it, nameOf(it.memberId)) }
        )

        val fighting = members.filter { it.memberId in snapshot.memberHp }    // anyone wounded stayed home
        fighting.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { HealthTile(
                    it, snapshot, maxHealth[it.memberId] ?: 1f, isCold = it.memberId in coldIds,
                    strength = if (it.role.lowercase() == "keeper") snapshot.light else null, Modifier.weight(1f)
                ) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        fighting.find { it.role.lowercase() == "keeper" }?.takeIf { snapshot.light <= 0f }?.let {
            Text("${it.name} is too weary to heal. He can only fight now.", style = MaterialTheme.typography.bodyMedium, color = Danger)
        }
        members.find { it.role.lowercase() == "captain" }?.takeIf { snapshot.memberHp[it.memberId] == 0f }?.let {
            Text("${it.name} is down, and the others are losing heart.", style = MaterialTheme.typography.bodyMedium, color = Danger)
        }

        val colorOf = { id: String -> roleColor(members.find { it.memberId == id }?.role.orEmpty()) }
        Meter(
            title = "Damage",
            lines = meterLines(snapshots[damageTick].cumDamage) { id -> perSecond(snapshots, damageTick) { it.cumDamage[id] ?: 0f } },
            nameOf = nameOf, colorOf = colorOf,
            note = "best ${readable(bestSoFar[damageTick])}",
            surging = setOfNotNull(fate?.memberId)
        )
        FateBar(snapshots[damageTick].fateDamage, snapshots[damageTick].cumDamage.values.maxOrNull() ?: 0f)
        Meter(
            title = "Healing",
            lines = meterLines(snapshot.cumHeal) { id -> perSecond(snapshots, tick) { it.cumHeal[id] ?: 0f } },
            nameOf = nameOf, colorOf = colorOf
        )
        if (onStopWatching != null) {
            OutlinedButton(onClick = onStopWatching, modifier = Modifier.fillMaxWidth()) { Text("Back to the report") }
        }
    }
}

/** "aldric:12.5,mira:3" as a map. */
internal fun numbersById(saved: String): Map<String, Float> = saved.split(",").mapNotNull { entry ->
    val (id, number) = entry.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
    id to (number.toFloatOrNull() ?: 0f)
}.toMap()

/** For each moment of a fight, the most damage a second the company had managed by then. */
internal fun bestBursts(snapshots: List<TickSnapshot>): List<Float> =
    snapshots.indices.map { tick -> perSecond(snapshots, tick) { it.cumDamage.values.sum() } }.runningReduce(::maxOf)

private val STRENGTH_BAR = 8.dp
private val MOMENT_HEIGHT = 62.dp    // tall enough for the little characters

/** What just happened, in big letters. It keeps its room when nothing has, so the bars below don't jump. */
@Composable
private fun Moment(snapshot: TickSnapshot, inspirationName: (String) -> String, scene: Scene?, sceneStartedAtMs: Long, isBlowOnItsWay: Boolean, chargeLine: String?, fateCall: String?) {
    val (text, color) = when {
        chargeLine != null && scene == null -> chargeLine to Danger
        snapshot.critical > 0f -> "Critical ${readable(snapshot.critical)}" to Sure
        scene != null -> inspirationName(scene.what.id).takeIf { !isBlowOnItsWay } to Brass
        snapshot.darkHour -> "Dark Hour" to Danger
        fateCall != null -> fateCall to FateRed
        else -> null to Sage
    }
    Box(modifier = Modifier.fillMaxWidth().height(MOMENT_HEIGHT), contentAlignment = Alignment.CenterStart) {
        if (scene != null) InspirationClip(scene.clip, sceneStartedAtMs, Modifier.fillMaxSize())
        when {
            text == null && scene == null ->
                Text("${minutesAndSeconds(snapshot.tick)} into the fight", style = MaterialTheme.typography.bodyMedium, color = color)
            // Fate has more to say than the others, so it's smaller to fit on the line.
            text != null && scene == null -> Text(text, style = if (text == fateCall) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium, color = color, maxLines = 1)
            text != null && scene != null -> Row(modifier = Modifier.fillMaxWidth()) {
                if (scene.clip.wordsStart > 0f) Spacer(Modifier.weight(scene.clip.wordsStart))    // a weight can't be 0
                // Long names take two lines, so they don't cover the picture.
                Text(text, style = MaterialTheme.typography.titleMedium, color = color, maxLines = 2, modifier = Modifier.weight(scene.clip.wordsWidth))
                Spacer(Modifier.weight(1f - scene.clip.wordsStart - scene.clip.wordsWidth))
            }
        }
    }
}

/** A person's whole tile is their health bar. [strength] is how much healing the Keeper has left to give, and null for everyone else. */
@Composable
private fun HealthTile(member: BandMemberWithState, snapshot: TickSnapshot, maxHealth: Float, isCold: Boolean, strength: Float?, modifier: Modifier) {
    val health = snapshot.memberHp[member.memberId] ?: 0f
    val isDown = health <= 0f
    val fraction by animateFloatAsState((health / maxHealth).coerceIn(0f, 1f), label = "health")
    val color by animateColorAsState(
        when { fraction > 0.5f -> HealthGood; fraction > 0.25f -> HealthLow; else -> HealthBad }, label = "health color"
    )
    val wounds = snapshot.wounds[member.memberId] ?: 0
    val state = listOfNotNull(
        "Down".takeIf { isDown },
        "Healing".takeIf { !isDown && member.memberId in snapshot.hotTargets },
        "Cold".takeIf { isCold },
        "$wounds wound${if (wounds == 1) "" else "s"}".takeIf { wounds > 0 }
    ).joinToString(", ")

    Box(modifier = modifier.height(62.dp).clip(RoundedCornerShape(8.dp)).background(if (snapshot.darkHour) NightRaised else DoorRaised)) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(color))
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row {
                Text(
                    firstName(member.name), style = MaterialTheme.typography.titleSmall,
                    color = if (isDown) Sage else Milk, modifier = Modifier.weight(1f).alignByBaseline()
                )
                Text("${health.toInt()} / ${maxHealth.toInt()}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.alignByBaseline())
            }
            Row(modifier = Modifier.padding(bottom = if (strength == null) 0.dp else STRENGTH_BAR)) {
                Text(state, style = MaterialTheme.typography.labelSmall, color = if (isDown) Danger else Milk, maxLines = 1, modifier = Modifier.weight(1f))
                if (strength != null) Text("Strength ${(strength * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = KeeperLightColor, maxLines = 1)
            }
        }
        // The player reads this as weariness. The engine calls it light.
        if (strength != null) Bar(strength, KeeperLightColor, Modifier.align(Alignment.BottomCenter).fillMaxWidth(), height = STRENGTH_BAR)
    }
}

@Composable
private fun HoldClock(secondsLeft: Int, outOf: Int) {
    Column {
        Row(modifier = Modifier.padding(bottom = 4.dp)) {
            Text("Hold for ", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.alignByBaseline())
            Text(minutesAndSeconds(secondsLeft), style = MaterialTheme.typography.displaySmall, color = Brass, modifier = Modifier.alignByBaseline())
        }
        Bar(secondsLeft.toFloat() / outOf, Brass, Modifier.fillMaxWidth(), height = 10.dp)
    }
}

/** The enemy's health. [givesUpAt] is how far down the bar has to go to win, when that isn't all the way. */
@Composable
private fun EnemyBar(health: Float, maxHealth: Float, givesUpAt: Float?) {
    val fraction by animateFloatAsState((health / maxHealth).coerceIn(0f, 1f), label = "enemy")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(8.dp)).background(HealthBad.copy(alpha = 0.3f))) {
            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(HealthBad))
            if (givesUpAt != null) Box(Modifier.offset(x = maxWidth * givesUpAt).width(3.dp).fillMaxHeight().background(Milk))
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(readable(health.coerceAtLeast(0f)), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text("${(100 * health / maxHealth).toInt().coerceAtLeast(0)}%", style = MaterialTheme.typography.labelLarge)
            }
        }
        if (givesUpAt != null) Text("It gives up at the mark.", style = MaterialTheme.typography.labelSmall, color = Sage)
    }
}
