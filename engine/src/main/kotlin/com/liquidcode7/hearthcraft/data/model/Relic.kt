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
    val oneIn: Int,                 // a win brings it home about one time in this many
    val bane: String,               // the kind of enemy it was made for. See Encounter.enemyCategory
    val baneDamage: Float,          // how many times harder its bearer hits that kind
    val found: String = "",         // what they see when they find it
    val lookFor: String = "",       // what its bearer's page says until then
    val foe: String = "the dead"    // [bane], for the middle of a sentence
)

/** How many times harder the bearer hits this enemy. 1 means no difference. */
fun Relic.against(enemyCategory: String?): Float = if (enemyCategory == bane) baneDamage else 1f

fun Relic.canBeCarriedBy(role: String, fighterBuild: String?): Boolean =
    growthCurveKeyForRole(role, fighterBuild ?: "ranged") == carriedBy

/** The most one win can bring home, so finding them all takes a few. */
const val MOST_RELICS_AT_ONCE = 2

/** The relics this fight could still give. Never one they have, or one nobody in the company can use. */
fun relicsLeft(all: List<Relic>, encounterId: String, won: Set<String>, company: List<BandMember>): List<Relic> =
    all.filter { relic ->
        relic.foundIn == encounterId && relic.id !in won && company.any { relic.canBeCarriedBy(it.role, it.fighterBuild) }
    }

/** Each one has its own chance. Rolled once, when the band is sent, so closing the app can't roll it again. */
fun rollRelics(left: List<Relic>, random: Random = Random.Default): List<Relic> =
    left.filter { random.nextInt(it.oneIn) == 0 }.shuffled(random).take(MOST_RELICS_AT_ONCE)
