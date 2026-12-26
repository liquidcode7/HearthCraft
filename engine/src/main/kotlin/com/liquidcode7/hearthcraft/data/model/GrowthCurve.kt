package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** How many points each stat gains a level. */
@Serializable
data class GrowthCurve(
    val role: String,
    val might: Float,
    val agility: Float,
    val vitality: Float,
    val will: Float,
    val fate: Float
)
