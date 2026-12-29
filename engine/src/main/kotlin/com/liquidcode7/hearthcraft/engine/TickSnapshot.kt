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
    val light: Float = 0f,                    // how much of the Keeper's light is left, 0 to 1
    val fateHits: List<FateHit> = emptyList(),        // what Fate did this second
    val fateDamage: Float = 0f,                       // and all the damage it has done so far
    val hotTargets: Set<String> = emptySet(),         // member ids currently receiving a Keeper heal-over-time, and/or briefly flashing after Captain's instant burst heal
    val keeperHealing: Boolean = false,               // true if the Keeper's last-resolved action this tick was healing, not DPS
    val darkHour: Boolean = false,                    // true while the screen should be dark
    val inspired: Set<String> = emptySet(),           // ids of the inspirations under way
    val rescuesLeft: Int? = null,             // how many more times the Keeper can get someone up. Null in fights recorded before this
    val rescues: Int = RESCUES,               // and how many he had to begin with
    val shieldsLeft: Int? = null,             // and how many more hits the Warden can take for him
    val shields: Int = WARD_CAP,              // and how many he started with
    val isBleeding: Boolean = false,          // the enemy, from the Fighter's blows
    val openings: Set<String> = emptySet(),   // ids of whoever can strike at an opening
    val poison: Map<String, Float> = emptyMap(),      // memberId → how much poison is in them, only those who have any
    val dread: Map<String, Float> = emptyMap(),       // memberId → how much of their health it covers, only those it does
    val frozen: Set<String> = emptySet(),             // ids of whoever can't act because of it
    val guestHp: Float? = null,                       // null when nobody is fighting beside them
    val effects: Map<String, List<Effect>> = emptyMap()   // memberId or ENEMY → all that's helping or hurting them, only for those it changed for. See effectsOver
)

/** One moment of luck. [inARow] is how many they've had without their luck running out, this one included. */
@Serializable
data class FateHit(val memberId: String, val amount: Float, val isHealing: Boolean, val inARow: Int)

/** How many seconds of the fight go by in each real second, so a typical fight takes three to five minutes. */
const val FIGHT_SPEED = 3

/** How long a stretch of the fight takes to watch. */
fun watchingMs(fightSeconds: Int): Long = fightSeconds * 1000L / FIGHT_SPEED

// Everyone lands a whole number of blows in this long, so a meter doesn't jump about between them.
private const val METER_WINDOW_TICKS = 12

/** What the meter reads at [tick]: how much [total] has grown lately, for each real second. */
fun perSecond(snapshots: List<TickSnapshot>, tick: Int, total: (TickSnapshot) -> Float): Float {
    if (snapshots.isEmpty()) return 0f
    val now = tick.coerceIn(0, snapshots.lastIndex)
    val before = (now - METER_WINDOW_TICKS).coerceAtLeast(0)
    if (now == before) return 0f
    return (total(snapshots[now]) - total(snapshots[before])) / (now - before) * FIGHT_SPEED
}
