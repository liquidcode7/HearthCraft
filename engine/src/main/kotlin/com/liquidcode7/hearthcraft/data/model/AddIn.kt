package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.engine.SkillEffect
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val LOVED_TIMES = 1.5f    // how much more of a favorite someone gets

/** The one small thing an extra does for whoever eats it. Two that do the same thing are the same kind. */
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

/** Something rare that goes in a pot, from addins.json, or two of them together, from mixes.json. They do the same in every dish. */
@Serializable
data class AddIn(
    val id: String,
    val name: String,
    val text: String,               // what it does, for the player
    val effect: AddInEffect? = null,    // what a single one does
    val amount: Float,              // a share: 0.2 is a fifth
    val lovedBy: List<String> = emptyList(),    // members who get half as much again out of it
    val skill: SkillEffect? = null,             // what two of them do together, which is something a skill does too
    val of: List<AddInEffect> = emptyList()     // which two kinds they are
) {
    val isMix: Boolean get() = of.isNotEmpty()

    fun isLovedBy(memberId: String): Boolean = memberId in lovedBy

    fun amountFor(memberId: String): Float = if (isLovedBy(memberId)) amount * LOVED_TIMES else amount
}

/** What [picked] does in a pot, out of [all] the single extras and the pairs. Null for nothing, or for things that can't go in together. */
fun extraFor(picked: List<AddIn>, all: List<AddIn>): AddIn? = when (picked.size) {
    1 -> picked.single()
    2 -> all.find { it.isMix && it.of.toSet() == picked.map { one -> one.effect }.toSet() }
    else -> null
}

/** The name of what [memberId] loves in it: the thing itself, or the right one of the two. [singles] is everything there is for the shelf. */
fun AddIn.favoriteOf(memberId: String, singles: List<AddIn>): String? {
    if (!isLovedBy(memberId)) return null
    if (!isMix) return name
    val loved = singles.first { it.effect in of && it.isLovedBy(memberId) }.effect
    return name.split(" and ")[of.indexOf(loved)].replaceFirstChar(Char::uppercase)
}
