package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val LOVED_TIMES = 1.5f    // how much more of a favorite someone gets

/** The one small thing an add-in does for whoever eats it. */
@Serializable
enum class AddInEffect {
    /** Healing gives them this much more. */
    @SerialName("healed_more") HEALED_MORE,
    /** They hit this much harder at the start of a fight. */
    @SerialName("strong_start") STRONG_START,
    /** The first blow to land on them does this much less. */
    @SerialName("first_blow") FIRST_BLOW,
    /** What wears them down all fight does this much less. */
    @SerialName("steady") STEADY,
    /** They have this much more health. */
    @SerialName("healthier") HEALTHIER
}

/** Something rare that goes into one meal, from addins.json. Any of them goes in any dish. */
@Serializable
data class AddIn(
    val id: String,
    val name: String,
    val text: String,               // what it does, for the player
    val effect: AddInEffect,
    val amount: Float,              // a share: 0.2 is a fifth
    val lovedBy: List<String> = emptyList()     // members who get half as much again out of it
) {
    fun isLovedBy(memberId: String): Boolean = memberId in lovedBy

    fun amountFor(memberId: String): Float = if (isLovedBy(memberId)) amount * LOVED_TIMES else amount
}
