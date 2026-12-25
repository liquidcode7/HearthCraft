package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.liquidcode7.hearthcraft.engine.FIGHT_SPEED
import com.liquidcode7.hearthcraft.engine.perSecond
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json

/** Names in a fight have to fit beside a bar. */
internal fun firstName(name: String): String = name.substringBefore(" ")

/** A fight as it happens, or as it happened. Everything on it comes from the saved snapshots. */
@Composable
internal fun BattleCard(
    title: String,
    missionName: String,
    stage: Stage?,
    startedAtMs: Long,
    durationMs: Long,
    ticks: EncounterTicks?,
    members: List<BandMemberWithState>,
    coldIds: Set<String>,
    inspirationName: (String) -> String
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMs) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L / FIGHT_SPEED)    // once for each second of the fight
        }
    }

    // Derive current game tick from elapsed real time.
    val elapsedMs = (now - startedAtMs).coerceAtLeast(0L)
    val currentTick: Int = if (ticks != null && durationMs > 0) {
        val msPerTick = durationMs.toFloat() / ticks.totalTicks.toFloat()
        (elapsedMs / msPerTick).toInt().coerceIn(0, ticks.totalTicks - 1)
    } else 0

    // Parse the tick snapshots once (expensive — memoized by the ticks reference).
    val snapshots: List<TickSnapshot> = remember(ticks?.ticksJson) {
        ticks?.ticksJson?.let { json ->
            try { Json.decodeFromString<List<TickSnapshot>>(json) } catch (_: Exception) { null }
        }.orEmpty()
    }
    val memberMaxHp: Map<String, Float> = remember(ticks?.memberMaxHpJson) {
        ticks?.memberMaxHpJson?.split(",")?.mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) parts[0] to (parts[1].toFloatOrNull() ?: 1f) else null
        }?.toMap() ?: emptyMap()
    }
    val memberPhysFraction: Map<String, Float> = remember(ticks?.memberPhysFractionJson) {
        ticks?.memberPhysFractionJson?.split(",")?.mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) parts[0] to (parts[1].toFloatOrNull() ?: 1f) else null
        }?.toMap() ?: emptyMap()
    }
    val snapshot: TickSnapshot? = snapshots.getOrNull(currentTick)

    // The card goes dark for a moment when the fight is nearly lost, and its text turns light so it can be read.
    val isDark = snapshot?.darkHour == true
    val lit = MaterialTheme.colorScheme.primaryContainer
    val background by animateColorAsState(if (isDark) DARK_HOUR_COLOR else lit, label = "Dark Hour")

    MaterialTheme(colorScheme = if (isDark) darkColorScheme() else MaterialTheme.colorScheme) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = background, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(missionName, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(12.dp))

            // Boss resolve bar
            if (ticks != null && snapshot != null) {
                val fighting = members.filter { it.memberId in snapshot.memberHp }    // anyone wounded stayed home
                val activeBadges = buildList {
                    if (snapshot.darkHour) add("DARK HOUR" to MaterialTheme.colorScheme.error)
                    snapshot.inspired.forEach { add(inspirationName(it).uppercase() to INSPIRATION_COLOR) }
                    if (snapshot.critical > 0f) add("CRITICAL ${snapshot.critical.toInt()}" to MAGICAL_DAMAGE_COLOR)
                }
                if (activeBadges.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        activeBadges.forEach { (label, color) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color.copy(alpha = 0.25f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = color)
                            }
                        }
                    }
                }

                if (stage?.objective == FightType.HOLD) {
                    // The planned length, not when this fight really ends, so a loss isn't given away.
                    HoldClock(secondsLeft = (stage.durationSec - snapshot.tick).coerceAtLeast(0))
                } else {
                    EnemyBar(
                        fraction = (snapshot.bossResolve / ticks.bossMaxResolve).coerceIn(0f, 1f),
                        givesUpAt = if (stage?.objective == FightType.FEND_OFF) stage.breaksAtPct / 100f else null
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                // Per-member HP bars
                Text("Band", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(modifier = Modifier.height(4.dp))
                fighting.forEach { member ->
                    val hp = snapshot.memberHp[member.memberId] ?: 0f
                    val maxHp = memberMaxHp[member.memberId] ?: 1f
                    val hpFraction = (hp / maxHp).coerceIn(0f, 1f)
                    val hpColor = when {
                        hpFraction > 0.5f -> Color(0xFF4CAF50)
                        hpFraction > 0.25f -> Color(0xFFFF9800)
                        else -> MaterialTheme.colorScheme.error
                    }
                    val wounds = snapshot.wounds[member.memberId] ?: 0
                    val hasStreak = member.memberId in snapshot.streakActive
                    val hasHot = member.memberId in snapshot.hotTargets
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                firstName(member.name),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.width(64.dp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            HpBar(fraction = hpFraction, color = hpColor, modifier = Modifier.weight(1f))
                            if (wounds > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "↓$wounds",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        val isCold = member.memberId in coldIds
                        if (hasStreak || hasHot || isCold) {
                            Row(modifier = Modifier.padding(start = 64.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isCold) {
                                    Text("COLD", style = MaterialTheme.typography.labelSmall, color = COLD_COLOR)
                                }
                                if (hasStreak) {
                                    Text("STREAK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                                if (hasHot) {
                                    Text("HEALING", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4CAF50))
                                }
                            }
                        }
                    }
                }
                fighting.find { it.role.lowercase() == "keeper" }?.let { KeeperLight(it.name, snapshot.light) }
                val captain = members.find { it.role.lowercase() == "captain" }
                if (captain != null && snapshot.memberHp[captain.memberId] == 0f) {
                    Text(
                        "${captain.name} is down, and the others are losing heart.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                // ── Live Damage & Healing ─────────────────────────────────────
                val maxCumDamage = snapshot.cumDamage.values.maxOrNull()?.takeIf { it > 0f } ?: 1f
                val maxCumHeal = snapshot.cumHeal.values.maxOrNull()?.takeIf { it > 0f } ?: 1f
                val anyDamageOrHeal = snapshot.cumDamage.values.any { it > 0f } || snapshot.cumHeal.values.any { it > 0f }
                if (anyDamageOrHeal) {
                    Text("Damage and healing", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(modifier = Modifier.height(4.dp))
                    fighting.forEach { member ->
                        val dmg = snapshot.cumDamage[member.memberId] ?: 0f
                        val heal = snapshot.cumHeal[member.memberId] ?: 0f
                        if (dmg > 0f) {
                            val dmgFraction = (dmg / maxCumDamage).coerceIn(0f, 1f)
                            val physFrac = memberPhysFraction[member.memberId] ?: 1f
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    firstName(member.name),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.width(64.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                TypedDamageBar(totalFraction = dmgFraction, physFraction = physFrac, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(6.dp))
                                MeterText(dmg, perSecond(snapshots, currentTick) { it.cumDamage[member.memberId] ?: 0f }, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        if (heal > 0f) {
                            val healFraction = (heal / maxCumHeal).coerceIn(0f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
                                HpBar(fraction = healFraction, color = Color(0xFF4CAF50), modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(6.dp))
                                MeterText(heal, perSecond(snapshots, currentTick) { it.cumHeal[member.memberId] ?: 0f }, Color(0xFF4CAF50))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
    }
}

/** How much healing the Keeper has left to give. */
@Composable
private fun KeeperLight(name: String, left: Float) {
    Spacer(modifier = Modifier.height(6.dp))
    if (left <= 0f) {
        Text(
            "$name's light has faded. He can only fight now.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
        return
    }
    Text("$name's light", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
    Spacer(modifier = Modifier.height(2.dp))
    HpBar(fraction = left, color = LIGHT_COLOR, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun HoldClock(secondsLeft: Int) {
    Text("Hold for", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
    Text(
        minutesAndSeconds(secondsLeft),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer
    )
}

/** The enemy's health. [givesUpAt] is how far down the bar has to go to win, when that isn't all the way. */
@Composable
private fun EnemyBar(fraction: Float, givesUpAt: Float?) {
    Text(
        if (givesUpAt == null) "Enemy" else "Enemy. It gives up at the mark",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer
    )
    Spacer(modifier = Modifier.height(2.dp))
    Box {
        HpBar(fraction = fraction, color = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth())
        if (givesUpAt != null) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.fillMaxWidth(givesUpAt))
                Box(modifier = Modifier.width(2.dp).height(8.dp).background(MaterialTheme.colorScheme.onPrimaryContainer))
            }
        }
    }
}

/** "4210  38/s": everything so far, and how fast it's coming now. */
@Composable
private fun MeterText(total: Float, rate: Float, color: Color) {
    Text(
        "${total.toInt()}  ${rate.toInt()}/s",
        style = MaterialTheme.typography.labelSmall,
        color = color,
        textAlign = TextAlign.End,
        modifier = Modifier.width(84.dp)    // fixed, so the bars don't jump as the numbers grow
    )
}

@Composable
internal fun HpBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
    }
}

private val DARK_HOUR_COLOR = Color(0xFF16141C)
private val INSPIRATION_COLOR = Color(0xFFFFC107)
private val COLD_COLOR = Color(0xFF2196F3)
private val LIGHT_COLOR = Color(0xFFFFE082)
private val PHYSICAL_DAMAGE_COLOR = Color(0xFFFF9800)
private val MAGICAL_DAMAGE_COLOR = Color(0xFF2196F3)

// A damage bar split into a physical-colored portion and a magical-colored portion,
// proportional to physFraction. totalFraction is the bar's overall fill (normalized
// against the current max cumulative damage among party members); physFraction is the
// static post-mitigation physical/magical ratio for this member (EncounterResult's
// physFractionByMember, decoded from EncounterTicks.memberPhysFractionJson). Pure
// physical members (physFraction = 1) render solid orange, pure magical (physFraction = 0)
// render solid blue, Captain splits visibly between the two.
@Composable
private fun TypedDamageBar(totalFraction: Float, physFraction: Float, modifier: Modifier = Modifier) {
    val clampedTotal = totalFraction.coerceIn(0f, 1f)
    val clampedPhysFrac = physFraction.coerceIn(0f, 1f)
    val physWidth = clampedTotal * clampedPhysFrac
    val magicWidth = clampedTotal * (1f - clampedPhysFrac)
    Box(
        modifier = modifier
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(8.dp)) {
            if (physWidth > 0f) {
                Box(modifier = Modifier.fillMaxWidth(physWidth).fillMaxHeight().background(PHYSICAL_DAMAGE_COLOR))
            }
            if (magicWidth > 0f) {
                // A fraction here is a share of what's left of the row, not of the whole bar.
                Box(modifier = Modifier.fillMaxWidth(magicWidth / (1f - physWidth)).fillMaxHeight().background(MAGICAL_DAMAGE_COLOR))
            }
        }
    }
}
