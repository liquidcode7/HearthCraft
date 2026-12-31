package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.theme.PoisonEdge
import com.liquidcode7.hearthcraft.engine.FROZEN_AT
import com.liquidcode7.hearthcraft.ui.theme.Dread
import com.liquidcode7.hearthcraft.ui.theme.GuestGray
import com.liquidcode7.hearthcraft.ui.theme.Poison
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.data.model.EffectBook
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.engine.ENEMY
import com.liquidcode7.hearthcraft.engine.Effect
import com.liquidcode7.hearthcraft.engine.FIGHT_SPEED
import com.liquidcode7.hearthcraft.engine.State
import com.liquidcode7.hearthcraft.engine.effectsOver
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.liquidcode7.hearthcraft.engine.perSecond
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.FateRed
import com.liquidcode7.hearthcraft.ui.theme.HealthBad
import com.liquidcode7.hearthcraft.ui.theme.HealthGood
import com.liquidcode7.hearthcraft.ui.theme.HealthLow
import com.liquidcode7.hearthcraft.ui.theme.ManaBlue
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
    pausedAtMs: Long,                        // 0 while it's under way
    onPause: () -> Unit,                     // or go on
    ticks: EncounterTicks?,
    members: List<BandMemberWithState>,
    book: EffectBook,
    trees: SkillTrees,
    chosen: Map<String, Set<String>>,        // everyone's skills in this fight
    inspirationName: (String) -> String,
    chargeLine: String,                      // empty when the enemy never charges
    onDarkHour: (Boolean) -> Unit,          // so the rest of the screen can go dark too
    onStopWatching: (() -> Unit)? = null,   // only when it's a replay
    stopLabel: String = "Back to the report"
) {
    val isPaused = pausedAtMs > 0
    val now = if (isPaused) pausedAtMs else rememberNow(everyMs = 1000L / FIGHT_SPEED)    // once for each second of the fight

    // Unpacking these is slow, so it happens once for each fight.
    val snapshots: List<TickSnapshot> = remember(ticks?.ticksJson) { recordingOf(ticks) }
    val maxHealth: Map<String, Float> = remember(ticks?.memberMaxHpJson) { numbersById(ticks?.memberMaxHpJson.orEmpty()) }
    val effects: List<Map<String, List<Effect>>> = remember(snapshots) { effectsOver(snapshots) }
    val bestSoFar: List<Float> = remember(snapshots) { bestBursts(snapshots) }

    val tick = if (ticks == null || durationMs <= 0) 0 else
        ((now - startedAtMs).coerceAtLeast(0L) * ticks.totalTicks / durationMs).toInt().coerceIn(0, ticks.totalTicks - 1)
    val snapshot = snapshots.getOrNull(tick)

    val hasBow = members.any { it.role.lowercase() == "fighter" && it.fighterBuild == "ranged" }
    val scene = sceneAt(snapshots, tick, hasBow)
    val damageTick = tickBeforeBlowLands(tick, scene)

    val nameOf = { id: String -> firstName(members.find { it.memberId == id }?.name ?: id) }
    val fate = fateAt(snapshots, tick)
    val roles = members.associate { it.memberId to it.role.lowercase() }
    val on = { id: String -> effects.getOrNull(tick)?.get(id).orEmpty().mapNotNull { book.about(it, roles, isOnEnemy = id == ENEMY) } }
    var reading by rememberSaveable { mutableStateOf<String?>(null) }       // whoever's effects are open, or ENEMY

    LaunchedEffect(snapshot?.darkHour) { onDarkHour(snapshot?.darkHour == true) }
    DisposableEffect(Unit) { onDispose { onDarkHour(false) } }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(missionName, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            if (snapshot != null) OutlinedButton(onClick = onPause) { Text(if (isPaused) "Go on" else "Pause") }
        }
        if (ticks == null || snapshot == null) return@Column

        if (stage?.objective == FightType.HOLD) {
            // The planned length, not when this fight really ends, so a loss isn't given away.
            HoldClock((stage.durationSec - snapshot.tick).coerceAtLeast(0), stage.durationSec)
        } else {
            EnemyBar(snapshots[damageTick].bossResolve, ticks.bossMaxResolve, givesUpAt = stage?.takeIf { it.breaksAtPct > 0f }?.let { it.breaksAtPct / 100f },
                markWords = stage?.let { markWords(it, snapshot.tick) }.orEmpty())
        }
        Column(Modifier.clip(RoundedCornerShape(8.dp)).clickable { reading = ENEMY }) {
            Text(stage?.label ?: "The enemy", style = MaterialTheme.typography.labelMedium, color = Sage, modifier = Modifier.padding(bottom = 4.dp))
            EffectRow(on(ENEMY), snapshot.tick, trees)
        }
        Moment(
            snapshot, inspirationName, scene,
            pausedAtMs = pausedAtMs,
            sceneStartedAtMs = startedAtMs + (scene?.startsAt ?: 0) * durationMs / ticks.totalTicks,
            isBlowOnItsWay = damageTick != tick,
            chargeLine = chargeLine.takeIf { stage != null && isCharging(tick, stage) },
            fateCall = fate?.let { fateCall(it, nameOf(it.memberId)) }
        )

        stage?.guest?.let { guest -> snapshot.guestHp?.let { GuestBar(guest.name, it, guest.health) } }

        val fighting = members.filter { it.memberId in snapshot.memberHp }    // anyone wounded stayed home
        fighting.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach {
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { reading = it.memberId }) {
                        HealthTile(
                            it, snapshot, effects.getOrNull(tick)?.get(it.memberId).orEmpty(), maxHealth[it.memberId] ?: 1f,
                            mana = if (it.role.lowercase() == "keeper") snapshot.light else null, Modifier.fillMaxWidth()
                        )
                        UnderTile(it.role.lowercase(), snapshot)
                        EffectRow(on(it.memberId), snapshot.tick, trees)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        fighting.find { it.role.lowercase() == "keeper" }?.takeIf { snapshot.light <= 0f }?.let {
            Text("${it.name} is out of mana. He can only fight now.", style = MaterialTheme.typography.bodyMedium, color = Danger)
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
            surging = setOfNotNull(fate?.memberId),
            fate = fateShares(snapshots, isHealing = false, damageTick)
        )
        Meter(
            title = "Healing",
            lines = meterLines(snapshot.cumHeal) { id -> perSecond(snapshots, tick) { it.cumHeal[id] ?: 0f } },
            nameOf = nameOf, colorOf = colorOf,
            fate = fateShares(snapshots, isHealing = true, tick)
        )
        if (onStopWatching != null) {
            OutlinedButton(onClick = onStopWatching, modifier = Modifier.fillMaxWidth()) { Text(stopLabel) }
        }
    }

    val open = reading
    if (open != null && snapshot != null) {
        val now = on(open)
        val theirs = roles[open]?.let { trees.of(it) }?.skills.orEmpty().filter { it.id in chosen[open].orEmpty() }
        EffectSheet(
            name = if (open == ENEMY) stage?.label ?: "The enemy" else nameOf(open),
            effects = now, idle = theirs.filter { skill -> now.none { it.skill == skill } }, tick = snapshot.tick, trees = trees,
            nameOfRole = { role -> members.find { it.role.lowercase() == role }?.let { firstName(it.name) } ?: role },
            isPaused = isPaused, onPause = onPause, onClose = { reading = null }
        )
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

private val MANA_BAR = 8.dp
private val POISON_EDGE = 3.dp
private val NOTCH = 7.dp
private const val FADED = 0.45f
private val MOMENT_HEIGHT = 62.dp    // tall enough for the little characters

/** What just happened, in big letters. It keeps its room when nothing has, so the bars below don't jump. */
@Composable
private fun Moment(snapshot: TickSnapshot, inspirationName: (String) -> String, scene: Scene?, pausedAtMs: Long, sceneStartedAtMs: Long, isBlowOnItsWay: Boolean, chargeLine: String?, fateCall: String?) {
    val (text, color) = when {
        chargeLine != null && scene == null -> chargeLine to Danger
        scene != null -> inspirationName(scene.what.id).takeIf { !isBlowOnItsWay } to Brass
        snapshot.darkHour -> "Dark Hour" to Danger
        fateCall != null -> fateCall to FateRed
        else -> null to Sage
    }
    Box(modifier = Modifier.fillMaxWidth().height(MOMENT_HEIGHT), contentAlignment = Alignment.CenterStart) {
        if (scene != null) InspirationClip(scene.clip, sceneStartedAtMs, pausedAtMs, Modifier.fillMaxSize())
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

/** A person's whole tile is their health bar. [mana] is how much healing the Keeper has left to give, and null for everyone else. */
@Composable
private fun HealthTile(member: BandMemberWithState, snapshot: TickSnapshot, effects: List<Effect>, maxHealth: Float, mana: Float?, modifier: Modifier) {
    val health = snapshot.memberHp[member.memberId] ?: 0f
    val isDown = health <= 0f
    val fraction by animateFloatAsState((health / maxHealth).coerceIn(0f, 1f), label = "health")
    val poison by animateFloatAsState(((snapshot.poison[member.memberId] ?: 0f) / maxHealth).coerceIn(0f, 1f), label = "poison")
    val dread by animateFloatAsState(((snapshot.dread[member.memberId] ?: 0f) / maxHealth).coerceIn(0f, 1f), label = "dread")
    val isFree = effects.any { it.id == State.FREED.name }     // past the mark or not
    val isFrozen = !isDown && member.memberId in snapshot.frozen
    val color by animateColorAsState(
        when { fraction > 0.5f -> HealthGood; fraction > 0.25f -> HealthLow; else -> HealthBad }, label = "health color"
    )
    val state = listOfNotNull(
        "Down".takeIf { isDown },
        "Frozen".takeIf { isFrozen },
        "Can't freeze".takeIf { !isDown && isFree }
    ).joinToString()

    Box(modifier = modifier.height(62.dp).clip(RoundedCornerShape(8.dp)).background(if (snapshot.darkHour) NightRaised else MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(color))
        // It grows toward the end of their health, and they fall when the two meet.
        if (poison > 0f && !isDown) Row(Modifier.fillMaxWidth(poison).fillMaxHeight().background(Poison), horizontalArrangement = Arrangement.End) {
            Box(Modifier.width(POISON_EDGE).fillMaxHeight().background(PoisonEdge))
        }
        // It covers the end of the bar, where the health they can't have would be. Past the mark, they freeze, and while they can't it's faded.
        if (dread > 0f && !isDown) {
            Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(dread).fillMaxHeight().background(if (isFree) Dread.copy(alpha = FADED) else Dread))
            Column(Modifier.align(Alignment.CenterEnd).fillMaxWidth(FROZEN_AT).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                repeat(2) { Box(Modifier.width(3.dp).height(NOTCH).background(Milk)) }      // top and bottom, clear of the numbers
            }
        }
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row {
                Text(
                    firstName(member.name), style = MaterialTheme.typography.titleSmall,
                    color = if (isDown) Sage else Milk, modifier = Modifier.weight(1f).alignByBaseline()
                )
                Text("${health.toInt()} / ${maxHealth.toInt()}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.alignByBaseline())
            }
            Row(modifier = Modifier.padding(bottom = if (mana == null) 0.dp else MANA_BAR)) {
                Text(state, style = MaterialTheme.typography.labelSmall, color = if (isDown) Danger else Milk, maxLines = 1, modifier = Modifier.weight(1f))
                if (mana != null) Text("Mana ${(mana * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Milk, maxLines = 1)
            }
        }
        // The player reads this as mana. The engine calls it light.
        if (mana != null) Bar(mana, ManaBlue, Modifier.align(Alignment.BottomCenter).fillMaxWidth(), height = MANA_BAR)
    }
}

/** Someone who has to last until the end. Nobody can heal them. */
@Composable
private fun GuestBar(name: String, health: Float, maxHealth: Float) {
    val fraction by animateFloatAsState((health / maxHealth).coerceIn(0f, 1f), label = "guest")
    Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(GuestGray))
        Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("${health.toInt()} / ${maxHealth.toInt()}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** What someone has left to spend. It keeps its room when it's empty, so nothing jumps. */
@Composable
private fun UnderTile(role: String, snapshot: TickSnapshot) {
    Row(
        modifier = Modifier.fillMaxWidth().height(22.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (role) {
            "keeper" -> snapshot.rescuesLeft?.let { Charges("Rescues", it, snapshot.rescues) }
            "warden" -> snapshot.shieldsLeft?.let { Charges("Shields", it, snapshot.shields) }
        }
    }
}

/** A dot for each one, filled while it's still there to use. */
@Composable
private fun Charges(name: String, left: Int, outOf: Int) {
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = "$name, $left of $outOf left" },
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, style = MaterialTheme.typography.labelSmall, color = Sage)
        repeat(outOf) { Box(Modifier.size(8.dp).border(1.dp, Milk, CircleShape).background(if (it < left) Milk else Color.Transparent, CircleShape)) }
    }
}

internal fun woundsWords(wounds: Int): String = if (wounds == 1) "1 wound" else "$wounds wounds"

@Composable
private fun HoldClock(secondsLeft: Int, outOf: Int) {
    Column {
        Row(modifier = Modifier.padding(bottom = 4.dp)) {
            Text("Hold for ", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.alignByBaseline())
            Text(minutesAndSeconds(secondsLeft), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.alignByBaseline())
        }
        Bar(secondsLeft.toFloat() / outOf, MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth(), height = 10.dp)
    }
}

/** What the mark on the enemy's health bar means. */
internal fun markWords(stage: Stage, tick: Int): String =
    if (stage.objective != FightType.UNTIL_DAWN) "It gives up at the mark."
    else "Sunrise in ${minutesAndSeconds((stage.durationSec - tick).coerceAtLeast(0))}. It has to be past the mark by then."

/** The enemy's health. [givesUpAt] is how far down the bar has to go to win, when that isn't all the way. */
@Composable
private fun EnemyBar(health: Float, maxHealth: Float, givesUpAt: Float?, markWords: String) {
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
        if (givesUpAt != null) Text(markWords, style = MaterialTheme.typography.labelSmall, color = Sage)
    }
}
