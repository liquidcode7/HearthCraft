package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Ingredient(
    val id: String,
    val name: String,
    val kind: String = "",             // one of POT_KINDS, STAPLE_KIND, or "remedy"
    val region: String = "",
    val rarity: String = "c",
    val gatheringMode: String = "forage",
    val primaryStat: String? = null,
    val cultivatable: Boolean = false,
    val notes: String = "",
    val cooking: String = ""           // staples only: what the cook does with it
)
