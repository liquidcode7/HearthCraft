package com.liquidcode7.hearthcraft.engine

import kotlinx.serialization.Serializable

// One snapshot per game-tick emitted by EncounterEngine.resolve().
// The list of these is stored in EncounterTicks so the in-progress screen
// can replay the fight tick-by-tick in real time.
@Serializable
data class TickSnapshot(
    val tick: Int,
    val bossResolve: Float,
    val memberHp: Map<String, Float>,        // memberId → hp at this tick
    val cumDamage: Map<String, Float> = emptyMap(),   // memberId → cumulative damage dealt as of this tick
    val cumHeal: Map<String, Float> = emptyMap(),     // memberId → cumulative healing delivered as of this tick (Keeper and/or Captain, non-zero)
    val wounds: Map<String, Int> = emptyMap(),        // memberId → times knocked down so far, only those who have been
    val memberReserve: Map<String, Float> = emptyMap(), // memberId → current shield/reserve amount at this tick
    val streakActive: Set<String> = emptySet(),       // member ids currently inside a streak (1.5x DPS/heal) window
    val hotTargets: Set<String> = emptySet(),         // member ids currently receiving a Keeper heal-over-time, and/or briefly flashing after Captain's instant burst heal (see Black Arrow/Grace flash precedent)
    val keeperHealing: Boolean = false,               // true if the Keeper's last-resolved action this tick was healing, not DPS
    val hornActive: Boolean = false,                  // Horn of Gondor window active
    val dawnActive: Boolean = false,                  // Red Dawn window active
    val blackArrowFlash: Boolean = false,             // short artificial "just fired" pulse (Black Arrow has no natural window)
    val graceFlash: Boolean = false                   // same, for Grace
)

/** How many seconds of the fight go by in each real second, so a typical fight takes three to five minutes. */
const val FIGHT_SPEED = 3

/** How long a stretch of the fight takes to watch. */
fun watchingMs(fightSeconds: Int): Long = fightSeconds * 1000L / FIGHT_SPEED

// Long enough to smooth out single blows, short enough to show a streak.
private const val METER_WINDOW_TICKS = 15

/** What the meter reads at [tick]: how much [total] has grown lately, for each real second. */
fun perSecond(snapshots: List<TickSnapshot>, tick: Int, total: (TickSnapshot) -> Float): Float {
    if (snapshots.isEmpty()) return 0f
    val now = tick.coerceIn(0, snapshots.lastIndex)
    val before = (now - METER_WINDOW_TICKS).coerceAtLeast(0)
    if (now == before) return 0f
    return (total(snapshots[now]) - total(snapshots[before])) / (now - before) * FIGHT_SPEED
}
