package com.liquidcode7.hearthcraft.data.model

import kotlin.random.Random
import kotlinx.serialization.Serializable

/** A one-of-a-kind thing won from a hidden boss, from relics.json. It's made for one person, who carries it from the moment it's won. */
@Serializable
data class Relic(
    val id: String,
    val name: String,
    val text: String,
    val carriedBy: String,          // whose it is, and nobody else can use it: "captain", "warden", "keeper", "fighter_ranged" or "fighter_melee"
    val foundIn: String,            // the fight it's won from
    val oneIn: Int,                 // a win brings it home one time in this many
    val bane: String,               // the kind of enemy it was made for. See Encounter.enemyCategory
    val baneDamage: Float           // how many times harder its bearer hits that kind
)

/** How many times harder the bearer hits this enemy. 1 means no difference. */
fun Relic.against(enemyCategory: String?): Float = if (enemyCategory == bane) baneDamage else 1f

fun Relic.canBeCarriedBy(role: String, fighterBuild: String?): Boolean =
    growthCurveKeyForRole(role, fighterBuild ?: "ranged") == carriedBy

/** The relic this fight could give next. They come one at a time, in the order they're listed, and never one nobody in the company can use. */
fun nextRelic(all: List<Relic>, encounterId: String, won: Set<String>, company: List<BandMember>): Relic? =
    all.find { relic ->
        relic.foundIn == encounterId && relic.id !in won && company.any { relic.canBeCarriedBy(it.role, it.fighterBuild) }
    }

/** Rolled once, when the band is sent, so closing the app can't roll it again. */
fun rollRelic(next: Relic?, random: Random = Random.Default): Relic? =
    next?.takeIf { random.nextInt(it.oneIn) == 0 }
