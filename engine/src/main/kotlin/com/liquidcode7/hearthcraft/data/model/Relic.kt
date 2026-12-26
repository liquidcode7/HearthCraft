package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** A one-of-a-kind thing won from a hidden boss, from relics.json. One person carries it. */
@Serializable
data class Relic(
    val id: String,
    val name: String,
    val text: String,
    val foundIn: String,        // the fight whose first win brings it home
    val bane: String,           // the kind of enemy it was made for. See Encounter.enemyCategory
    val baneDamage: Float       // how many times harder its bearer's weapon hits that kind
)

/** How many times harder the bearer's weapon hits this enemy. 1 means no difference. */
fun Relic.against(enemyCategory: String?): Float = if (enemyCategory == bane) baneDamage else 1f
