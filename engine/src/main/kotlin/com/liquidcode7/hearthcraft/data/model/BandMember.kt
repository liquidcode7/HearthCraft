package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

@Serializable
data class BandMember(
    val id: String,
    val bandId: String,
    val name: String,
    val personality: String,
    val foodPreference: String,
    val quirkNote: String,
    val role: String = "",
    val fighterBuild: String? = null,   // "ranged" or "melee" when the player chooses between two Fighters
    val baseHealth: Int = 30,           // health before Vitality adds to it
    val startingMight: Int = 2,
    val startingAgility: Int = 2,
    val startingVitality: Int = 3,
    val startingWill: Int = 3,
    val startingFate: Int = 2
)

/** The people in this playthrough: the whole band, minus the Fighter the player didn't pick. */
fun chosenMembers(members: List<BandMember>, bandId: String, fighterBuild: String): List<BandMember> =
    members.filter { it.bandId == bandId && (it.fighterBuild == null || it.fighterBuild == fighterBuild) }
